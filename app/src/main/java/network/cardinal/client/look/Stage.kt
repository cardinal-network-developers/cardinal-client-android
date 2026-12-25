package network.cardinal.client.look

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import android.view.Choreographer
import android.webkit.MimeTypeMap
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutManagerCompat
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.Executors
import network.cardinal.client.CardinalDocuments
import network.cardinal.client.Copies
import network.cardinal.client.mayKeep
import network.cardinal.client.opensSoon
import org.json.JSONArray
import org.json.JSONObject

/** The part of the screen a look has, in dp, and how many of its dots are one; how large the person has their words, and whether the phone is dark. */
data class Room(val width: Int, val height: Int, val bar: Int, val dots: Float, val text: Float, val dark: Boolean)

/** Something to say to the person, and whether it can be undone. */
class Said(val words: String, val undo: Boolean)

/** The person is at one that goes round: which time round it is, is asked, and about how often it will be. */
class Lap(val thing: String, val field: Long, val lap: Long, val laps: Long?)

/** How a picture is looked at that has the screen to itself: how much larger, and how far aside. */
class Zoom {
    var by by mutableStateOf(1f)
    var off by mutableStateOf(Offset.Zero)
}

/** A thing in the hand, or a group: where it stood, where it was taken hold of, and how far down the page was. */
class Held(val thing: String, val stood: Place, val grid: Boolean, val from: Offset, val page: Int)

/**
 * What stands on the sheet of a thing, [what] being what the library says of
 * it, and what was typed there and is not in the space yet. It is here, for
 * the page is made anew when the phone is turned.
 */
class OnSheet(val what: JSONObject) {
    val kinds = what.getJSONArray("kinds").map { getJSONObject(it) }
    var typed by mutableStateOf(Typed(kinds[0]))
        private set

    /** One of another kind is to be made. */
    fun of(kind: JSONObject) {
        if (kind !== typed.kind) typed = Typed(kind)
    }
}

/** The fields of a sheet as they are now, by their keys, and what it is called. */
class Typed(val kind: JSONObject) {
    val lines = kind.getJSONArray("lines").map { getJSONObject(it) }
    val now = mutableStateMapOf<Long, String>().apply { lines.forEach { put(it.getLong("key"), it.getString("text")) } }
    var title by mutableStateOf(kind.getString("title"))

    /** What the files that are no pictures are called. */
    val called = mutableStateMapOf<Long, String>().apply { lines.forEach { l -> l.words("file")?.let { put(l.getLong("key"), it) } } }
}

/**
 * Apps, and the one that is open: what is shown, and everything a person can
 * do to it. What a thing does is the library's; this only hands it on.
 */
class Stage private constructor(val context: Context) {
    val words = Words(context.assets)
    val look = Look(context, words, ::hear)
    private val main = Handler(Looper.getMainLooper())
    private val still = { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }

    /** The page before one is open: those there are; none while one is. */
    var start by mutableStateOf<JSONObject?>(JSONObject("""{"known": false, "none": true}"""))
        private set
    var screen by mutableStateOf<JSONObject?>(null)
    var tree by mutableStateOf<Node?>(null)
    var said by mutableStateOf<Said?>(null)
    var sheet by mutableStateOf<OnSheet?>(null)
    var finding by mutableStateOf<String?>(null)
    var lap by mutableStateOf<Lap?>(null)

    /** The picture that has the screen to itself. */
    var looking by mutableStateOf<String?>(null)
    private val zooms = HashMap<String, Zoom>()

    /** What is open is worked through with the hands full, for hours. */
    val work get() = screen?.optBoolean("work") == true

    /** Counts what shows that somebody is at it. */
    var stirs by mutableStateOf(0)
    private var rested = 0L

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

    /** So many times in a row the service was not there. */
    private var lost = 0
    private var returning = false

    /** Counts what was heard, which may have changed who is in what. */
    private var places by mutableStateOf(0)
    private var tickets = HashMap<Long, (String?) -> Unit>()

    // ---- Pages on their way into a space ----

    /** How it stands, as the library says: none is under way where there is none. */
    var desk by mutableStateOf<JSONObject?>(null)
        private set
    private val prefs = context.getSharedPreferences("import", Context.MODE_PRIVATE)
    private var onIt by mutableStateOf(false)

    /** Its page is on the screen. That is kept: the phone may stop this app while the person is in another. */
    var bringing
        get() = onIt && desk != null
        set(on) {
            onIt = on
            prefs.edit().putLong("at", if (on) System.currentTimeMillis() else 0).apply()
        }

    /** How it will look is on the screen, in place of what is open; and what was on it first. */
    var trial by mutableStateOf(false)
        private set
    var first: String? = null
        private set
    private var begun = true

    /** How many answers were read: the last may be the very same as the one before. */
    var answers by mutableStateOf(0)
        private set

    /** So many pages are being made. */
    var making by mutableStateOf(false)
        private set
    private val apart = Executors.newSingleThreadExecutor()

    /** Asks the library about it. What it will not have is said, and none is the answer. */
    private fun import(what: String, vararg about: Any?): Any? {
        val ask = if (about.isEmpty()) what else JSONObject().put(what, if (about.size == 1) about[0] else JSONArray(about.map { it ?: JSONObject.NULL }))
        val a = look.ask("Import", ask)
        val not = (a as? JSONObject)?.words("not") ?: return a
        say(not)
        return null
    }

    /** Does something to it, and has how it stands then. */
    private fun does(what: String, vararg about: Any?): Boolean {
        desk = import(what, *about) as? JSONObject ?: return false
        if (what in ANSWERS) answers++
        return true
    }

    private fun now() = System.currentTimeMillis()

    /** Begins one for the space that is open. */
    fun bring() {
        sheet = null
        if (does("Begin")) bringing = true
    }

    /** What another app sent: an answer for the one that is under way, or one by itself. */
    fun sent(text: String) {
        shown()
        if (trial) tryOn(false)
        if (does("Sent", text, now())) bringing = true
    }

    fun noPages() = does("NoPages")

    fun note(text: String) = does("Say", text)

    fun goal(space: String?, name: String) = does("To", space, name)

    fun question() = import("Text") as? String ?: ""

    fun given(text: String) = does("Given", text, now())

    /** Pages, beside those there are; or in their place. */
    fun pages(all: List<Uri>, afresh: Boolean) {
        if (all.isEmpty() || making) return
        if (afresh) does("NoPages")
        val had = desk?.getJSONArray("pages")?.length() ?: return
        val source = desk!!.getString("source")
        making = true
        apart.execute {
            val said = try {
                val pdf = Pages(context).of(all, desk!!.getInt("most") - had) { f -> main.post { does("Page", f.path) } }
                if (pdf != null && had == 0) pdf.renameTo(File(source)) else File(source).delete()
                pdf?.delete()
                null
            } catch (e: Pages.Not) {
                e.message
            } catch (e: Exception) {
                Log.w("import", "pages", e)
                "It cannot be read."
            } catch (_: OutOfMemoryError) {
                "That is too large for this device."
            }
            main.post {
                making = false
                said?.let(::say)
            }
        }
    }

    /** A file an AI made: its answer as text, or an archive with that and pictures. */
    fun file(uri: Uri) {
        making = true
        apart.execute {
            val at = File.createTempFile("given", null, context.cacheDir)
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)!!.use { i -> at.outputStream().use { i.copyTo(it) } }
                at.inputStream().use { it.readNBytes(4) }
            }.getOrNull()
            main.post {
                when {
                    bytes == null -> say("It cannot be read.")
                    String(bytes, Charsets.ISO_8859_1) == "PK\u0003\u0004" -> {
                        val pictures = (import("Package", at.path, now()) as? JSONArray)?.map { File(getString(it)) }.orEmpty()
                        apart.execute {
                            pictures.forEach(Pages(context)::anew)
                            main.post { does("Settled", now()) }
                        }
                    }
                    at.length() > 4 shl 20 -> say("That is longer than any answer is.")
                    else -> given(at.readText())
                }
                making = false
                at.delete()
            }
        }
    }

    /** Has how it will look on the screen, or no longer. */
    fun tryOn(on: Boolean) {
        val a = import("Trial", on) as? JSONObject ?: return
        trial = on
        // named alike in the next one
        pictures(look.pictures.keys.filter { it.startsWith("page:") || it.startsWith("file:") })
        looking = null
        lap = null
        if (!on && !a.isNull("start")) return leave(a.getJSONObject("start"))
        first = null
        begun = !on
        draw(false)
    }

    private fun pictures(gone: List<String>) = gone.forEach {
        look.pictures.remove(it)
        zooms.remove(it)
        look.forget(it)
    }

    fun keep() {
        if (trial) tryOn(false)
        does("Keep")
    }

    /** What is put in with nobody asked is not in yet. */
    var laying = false
        private set

    /** Puts in an answer and its pages, which are taken: what comes with a trial. */
    fun lay(answer: String, pages: List<File>): Boolean {
        laying = does("Sent", answer, now()) && pages.all { does("Page", it.path) } && does("Settled", now()) && does("Keep")
        return laying
    }

    /** The person goes on with something else: it is kept as it is, unless nothing was done yet. */
    fun aside() {
        val d = desk ?: return
        val any = d.getJSONArray("pages").length() > 0 || d.getString("note").isNotBlank() || !d.isNull("came") || !d.isNull("wrong") || making
        if (any) bringing = false else giveUp()
    }

    fun giveUp() {
        if (trial) tryOn(false)
        import("Leave")
        desk = null
        bringing = false
    }

    val opened get() = screen?.words("opened")
    var change by mutableStateOf(false)
    val page get() = pages.getOrPut(opened.orEmpty()) { ScrollState(0) }

    /** Hears of the spaces from now on, if it does not yet. */
    fun wake() {
        if (dialled) return
        dialled = true
        look.ask("Dial")
        does("Look")
        onIt = waited(context)
    }

    init {
        // what is today is another then, and an hour may be
        val other = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (screen != null) draw(false)
            }
        }
        val changes = IntentFilter().apply { listOf(Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED).forEach(::addAction) }
        ContextCompat.registerReceiver(context, other, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    /** The list is on the screen. */
    fun shown() {
        wake()
        look.ask("Spaces")
    }

    /** Goes to a space, by its whole id or the start of it: at once, or as it arrives, with [until] said for as long. */
    fun go(space: String, until: String) {
        // what it came back with is for this one, or for none
        val before = was?.let { runCatching { JSONObject(it) }.getOrNull() } ?: again
        was = null
        again = null
        if (screen?.getString("space") == space.take(32)) return
        again = before?.takeIf { it.getString("space") == space.take(32) }
        patience = SystemClock.uptimeMillis() + PATIENCE
        tapped = null
        wake()
        said = null
        now(look.ask("Go", JSONArray(listOf(space, until))) as? JSONObject ?: return)
    }

    /** Whether anything is shared with somebody, by the start of their identity. */
    fun with(who: String): Boolean {
        places
        return look.ask("With", who) == true
    }

    /** A space is on its way, and that is said. */
    val waiting get() = start?.words("until") != null

    /** The page of the applications comes on the screen, or the one of what is shared with [who]. */
    fun begin(who: String?) {
        look.ask("Begin", who)
    }

    /** What stands on it. */
    fun kinds(): JSONObject {
        places
        return look.ask("Kinds") as JSONObject
    }

    fun fold(key: String, away: Boolean) {
        look.ask("Fold", JSONArray(listOf(key, away)))
    }

    /** One application's page, with the spaces that have [words]; null where there is no such application now. */
    fun one(key: String, who: String?, words: String): JSONObject? {
        places
        return look.ask("One", JSONArray(listOf(key, who ?: JSONObject.NULL, words))) as? JSONObject
    }

    /** Nothing of an application's is on the screen. */
    fun close() {
        again = null
        if (start?.words("until") != null || start == null) leave(look.ask("Close") as JSONObject)
    }

    // ---- Drawing ----

    fun draw(moves: Boolean = true) {
        val r = room ?: return
        if (SystemClock.uptimeMillis() < linger) return
        ticked = null
        clock()
        val s = look.ask("Draw", "width" to r.width, "height" to r.height, "bar" to r.bar, "dots" to r.dots, "text" to r.text, "dark" to r.dark, "now" to now()) as? JSONObject ?: return
        s.words("said")?.let { say(it) }
        if (s.getInt("visit") != screen?.getInt("visit")) {
            pages.clear()
            look.away.clear()
        }
        if (s.words("opened") != opened && !returning) pages.remove(s.words("opened"))
        returning = false
        screen = s
        if (!begun) first = opened
        begun = true
        change = s.getBoolean("change")
        start = null
        show(moves)
        goOn()
    }

    // ---- What is kept while the phone has the app taken away ----

    /** What was open and typed when it was, until all of it is there again; and how long that is waited for. */
    private var again: JSONObject? = null
    private var patience = 0L
    private var tapped: String? = null

    /** Where the person is, and what of the sheet is only there: what they typed that may be kept. */
    private fun left(): String? {
        again?.let { return "$it" }
        val s = screen?.takeIf { !trial && !bringing } ?: return null
        val on = JSONObject().put("space", s.getString("space")).put("name", s.getString("name"))
        opened?.let { on.put("opened", look.ask("Mark", it)) }
        sheet?.let { o ->
            val t = o.typed
            val lines = JSONObject()
            // the rest is as it was, or as somebody else has it by then
            for (l in t.lines) {
                val it = t.now[l.getLong("key")] ?: continue
                // a file just chosen is the service's for as long as this program runs, and is chosen again
                if (it == l.getString("text") || it.isNotEmpty() && l.getString("type") == "file" || !mayKeep(context, it)) continue
                lines.put(l.getString("key"), it)
            }
            val sheet = JSONObject().put("kind", t.kind.getLong("kind")).put("lines", lines)
            o.what.words("thing")?.let { sheet.put("thing", look.ask("Mark", it)) }
            if (t.title != t.kind.getString("title") && mayKeep(context, t.title)) sheet.put("title", t.title)
            on.put("sheet", sheet)
        }
        return "$on"
    }

    /** Apps is on the screen: it goes on where it was, if it was taken away. */
    fun comeBack() {
        val it = runCatching { JSONObject(was ?: return) }.getOrNull() ?: return
        go(it.getString("space"), opensSoon(it.getString("name")))
    }

    /** Opens what was open and the sheet that was on it, once the space has come that far; not over what the person does now. */
    private fun goOn() {
        val all = again ?: return
        if (SystemClock.uptimeMillis() > patience) { again = null; return }
        all.optJSONObject("opened")?.let { mark ->
            val id = look.ask("Marked", mark) as? String ?: return
            if (opened != id) {
                // it will not open
                if (tapped == id) { again = null; return }
                tapped = id
                look.ask("Tap", JSONObject().put("Open", JSONObject().put("thing", id)))
                // which comes here once more
                return draw(false)
            }
        }
        val was = all.optJSONObject("sheet")
        val thing = was?.optJSONObject("thing")?.let { look.ask("Marked", it) as? String ?: return }
        val on = was?.let { sheetOf(thing) ?: return }
        again = null
        val kind = on?.kinds?.firstOrNull { it.getLong("kind") == was.getLong("kind") } ?: return
        on.of(kind)
        was.words("title")?.let { on.typed.title = it }
        val lines = was.getJSONObject("lines")
        for (key in on.typed.now.keys.toList()) lines.words("$key")?.let { on.typed.now[key] = it }
        sheet = on
    }

    private var place: Pair<ZoneId, Boolean>? = null

    /** Says where the phone is and how it writes an hour, once for each: its clocks since 1970, and for the next ten years. */
    private fun clock() {
        val here = ZoneId.systemDefault() to DateFormat.is24HourFormat(context)
        if (place == here) return
        place = here
        val rules = here.first.rules
        val from = JSONArray(listOf(Long.MIN_VALUE, rules.getOffset(Instant.EPOCH).totalSeconds / 60))
        val until = Instant.now().plus(3653, ChronoUnit.DAYS)
        val changes = generateSequence(rules.nextTransition(Instant.EPOCH)) { rules.nextTransition(it.instant) }.takeWhile { it.instant < until }
        val zone = changes.fold(JSONArray(listOf(from))) { all, c -> all.put(JSONArray(listOf(c.instant.toEpochMilli(), c.offsetAfter.totalSeconds / 60))) }
        look.ask("Clock", "zone" to zone, "twelve" to !here.second)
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
        h.getJSONArray("put").map { getJSONArray(it) }.forEach { tickets.remove(it.getLong(0))?.invoke(if (it.isNull(1)) null else it.getString(1)) }
        h.getJSONArray("away").map { getJSONArray(it) }.filter { it.getString(0) !in look.pictures }.forEach { look.away[it.getString(0)] = it.getString(1) }
        h.getJSONArray("gone").map { getString(it) }.takeIf { it.isNotEmpty() }
            ?.let { ShortcutManagerCompat.disableShortcuts(context, it, "It is no longer among your apps") }
        h.getJSONArray("files").map { getJSONArray(it) }.forEach { opens(File(it.getString(0)), if (it.isNull(1)) null else it.getString(1)) }
        // the window says so itself, and starts it again: soon where both have only just been started
        if (h.getBoolean("lost")) main.postDelayed({
            look.ask("Dial")
            // what was asked for is asked for anew
            look.away.clear()
        }, if (++lost <= SOON) 150 else 3000) else lost = 0
        h.optJSONObject("import")?.let { desk = it }
        // it was not taken
        if (laying && desk?.isNull("done") == true) laying = false
        if (h.getBoolean("brought")) {
            if (!laying) desk?.let { say("It is in ${it.getString("name")}.") }
            laying = false
            desk = null
            bringing = false
            trial = false
        }
        now(h)
        places++
    }

    /** One is open, or none is; and what is to be said. */
    private fun now(h: JSONObject) {
        h.getJSONArray("said").map { say(getString(it)) }
        h.optJSONObject("start")?.let { if (!trial) leave(it); return }
        if (!h.getBoolean("open")) return
        start = null
        stirs++
        draw()
    }

    private fun leave(to: JSONObject) {
        start = to
        screen = null
        tree = null
        sheet = null
        finding = null
        lap = null
        looking = null
        zooms.clear()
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

    /** Answers whether it was taken: a second tap of a tired hand is not. */
    fun tap(n: Node): Boolean {
        again = null
        val now = SystemClock.uptimeMillis()
        if (Log.isLoggable("look", Log.DEBUG)) timed(now)
        if (n.band) {
            if (now < rested) return false
            rested = now + REST
        }
        if (n.taps == "Tick" && ticked == n.tap.toString()) return false
        if (n.kind == "Picture" && n.taps == "Change") {
            val file = n.body.getString("file")
            // what is not there is looked for, and not looked at
            if (file in look.away) look.again(file) else looking = file.also(look::large)
            return true
        }
        val answer = look.ask("Tap", n.tap) as? JSONObject
        answer?.words("sheet")?.let { open(it); return true }
        answer?.words("file")?.let {
            // in a folder of its own, by the name it has there
            val name = File(answer.getString("called")).name.takeIf { n -> n == answer.getString("called") } ?: "file"
            val dir = File(File(context.cacheDir, Copies.OPENED), "app-${System.nanoTime()}").apply { mkdirs() }
            look.ask("File", JSONArray(listOf(it, File(dir, name).path)))
            return true
        }
        answer?.optJSONObject("lap")?.let {
            lap = Lap(it.getString("thing"), it.getLong("field"), it.getLong("lap"), if (it.isNull("laps")) null else it.getLong("laps"))
            return true
        }
        if (n.taps == "Tick" && !still()) {
            ticked = n.tap.toString()
            linger = SystemClock.uptimeMillis() + LINGER
            main.postDelayed({ draw() }, LINGER + 5)
        }
        if (n.taps == "Open") finding = null
        act(answer)
        if (n.taps == "Do" && n.tap?.optJSONObject("Do")?.optString("does").equals("here", ignoreCase = true)) top()
        return true
    }

    /** Hands a copy of a file to the app this phone opens such files with. */
    private fun opens(file: File, media: String?) {
        val type = media ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "application/octet-stream"
        val uri = FileProvider.getUriForFile(context, CardinalDocuments.filesAuthority(context), file)
        give(Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "No app on this phone opens ${file.name}.")
    }

    /** An address or a number somebody wrote goes to the phone's own app for it, when it is tapped. */
    fun follow(link: String) {
        val uri = Uri.parse(link)
        val (does, what) = when (uri.scheme) {
            "https", "http" -> Intent.ACTION_VIEW to "web addresses"
            "mailto" -> Intent.ACTION_SENDTO to "email addresses"
            // it is shown there, and rings only when the person says so
            "tel" -> Intent.ACTION_DIAL to "telephone numbers"
            else -> return
        }
        give(Intent(does, uri), "This phone has no app for $what.")
    }

    private fun give(what: Intent, none: String) = try {
        context.startActivity(what.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        say(none)
    } catch (_: SecurityException) {
        say(none)
    }

    /** Says how long it takes until a tap is seen, where that is asked for (`setprop log.tag.look DEBUG`). */
    private fun timed(from: Long) {
        main.post {
            val done = SystemClock.uptimeMillis()
            // the frame that draws it, and the one after, when it is out
            Choreographer.getInstance().postFrameCallback { Choreographer.getInstance().postFrameCallback {
                Log.d("look", "a tap: worked out in ${done - from} ms, drawn in ${SystemClock.uptimeMillis() - from}")
            } }
        }
    }

    /** The person is at this one, the [n]th time round. */
    fun here(l: Lap, n: Long) {
        lap = null
        act(look.ask("Here", "thing" to l.thing, "field" to l.field, "lap" to n))
        top()
    }

    /** Where the person is now stands at the top. */
    private fun top() {
        pages.remove(opened.orEmpty())
        show()
    }

    fun zoom(file: String) = zooms.getOrPut(file) { Zoom() }

    fun delete(thing: String) {
        act(look.ask("Delete", thing))
    }

    /** One step back: from one thing to its list, and from the list [out] of it. */
    fun back(out: () -> Unit) {
        again = null
        if (trial && opened == first) return tryOn(false)
        if (opened == null) {
            // what could be undone was said of the list that is left
            said = null
            finding = null
            close()
            return out()
        }
        look.ask("Back")
        returning = true
        draw(false)
    }

    fun find(text: String?) {
        finding = text
        look.ask("Find", text.orEmpty())
        draw()
    }

    /** The sheet of a thing, or of a new one. */
    fun open(thing: String?) {
        again = null
        sheet = sheetOf(thing)
    }

    private fun sheetOf(thing: String?) =
        (look.ask("Sheet", thing) as JSONObject).takeIf { it.getJSONArray("kinds").length() > 0 }?.let(::OnSheet)

    /** Puts a file in the space, by [name] where it is no picture, and hands on what it is there: none where it could not be, which is said. */
    fun put(path: String, name: String? = null, media: String? = null, then: (String?) -> Unit) {
        val ticket = SystemClock.elapsedRealtimeNanos()
        tickets[ticket] = then
        look.ask("Put", "ticket" to ticket, "path" to path, "called" to name?.let { JSONArray(listOf(it, media ?: JSONObject.NULL)) })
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

    /** A thing or a group goes so many places on. */
    fun step(id: String, by: Int) {
        act(look.ask("Step", JSONArray(listOf(id, by))))
    }

    fun drop() {
        held = null
        act(look.ask("Drop"))
    }

    companion object {
        /** How long a tick is seen before its line goes. */
        const val LINGER = 280L

        /** So many times the service is looked for at once, some five seconds, and then now and then. */
        const val SOON = 30

        /** So soon after a band was tapped it is not tapped again. */
        const val REST = 450L

        /** Whether the page for bringing in was on the screen when this app was last seen, not long ago. */
        fun waits(context: Context) = one?.bringing ?: waited(context)

        private fun waited(context: Context) = System.currentTimeMillis() - context.getSharedPreferences("import", Context.MODE_PRIVATE).getLong("at", 0) < DAY

        private val ANSWERS = setOf("Given", "Sent", "Settled")
        private const val DAY = 24 * 60 * 60_000L

        /** So long after it came back what it was at may still open by itself. */
        private const val PATIENCE = 60_000L

        private var one: Stage? = null
        val made get() = one != null

        /** What Android kept of the one before, until Apps is on the screen again. */
        var was: String? = null

        /** What there is to go on with later, in words: none where none is open. */
        fun left(): String? = was ?: one?.left()

        /** For as long as the program runs: the window may be made again, and the library is not. */
        fun of(context: Context) = one ?: Stage(context.applicationContext).also { one = it }
    }
}
