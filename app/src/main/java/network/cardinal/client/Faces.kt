package network.cardinal.client

/**
 * The faces of a group call (`basics/video.md#groups`): which of those on it
 * this phone shows, where, and the level it asks of each.
 *
 * The one speaking most of late is shown large, asked for large, with those
 * who spoke before them small along the bottom, asked for small; when nobody
 * has the floor, everyone shows alike in a grid, each asked for the size its
 * square is drawn at. A person pinned is always large. A phone shows up to
 * four faces; those past that are asked for nothing, as are those not heard
 * from for a while. Voices are the service's eight bytes, as hex.
 */
object Level {
    const val NONE = 0
    const val SMALL = 1
    const val LARGE = 2
}

/** How many faces a phone shows at once. */
const val PHONE_FACES = 4

/** In a grid, a face drawn at least this many pixels wide is asked for large. */
const val LARGE_FROM = 480.0

/** A voice not heard from for this long, in sound, viewport or picture, has left the call. */
const val GONE_AFTER_MS = 15_000L

/** How quickly speaking is forgotten: half of it every three seconds. */
private const val HALF_LIFE_S = 3.0

/** One has the floor with at least this share of what was said of late, and keeps it down to the lower. */
private const val FLOOR = 0.6
private const val KEEP_FLOOR = 0.45

/** At least this much speaking, in seconds as remembered, to have the floor at all. */
private const val ENOUGH = 0.5

/** Where a face is drawn, in pixels of the room for the call's faces. */
data class Rect(val x: Double, val y: Double, val w: Double, val h: Double) {
    val right get() = x + w
    val bottom get() = y + h
}

/** A face shown: whose, where, and the level asked of them. */
data class Tile(val voice: String, val rect: Rect, val level: Int, val pinned: Boolean)

enum class Mode { SPEAKER, GRID }

/** How the faces are laid out, and those on the call not shown, asked for none. */
data class Layout(val mode: Mode, val tiles: List<Tile>, val hidden: List<String>) {
    /** The level asked of each voice on the call. */
    fun levels(): List<Pair<String, Int>> = tiles.map { it.voice to it.level } + hidden.map { it to Level.NONE }

    /** The largest face: whose shape this phone says as its viewport. */
    fun largest(): Tile? = tiles.maxByOrNull { it.rect.w * it.rect.h }

    /** The face the self-view sits on: the large one, or in a grid the lowest and furthest right. */
    fun corner(): Tile? = when (mode) {
        Mode.SPEAKER -> tiles.firstOrNull()
        Mode.GRID -> tiles.maxWithOrNull(compareBy<Tile>({ it.rect.bottom }, { it.rect.right }))
    }
}

/** Those on a group call as this phone has heard them, who has the floor, and who is pinned. */
class Faces {
    private class Seen(val voice: String, var heard: Long) {
        var spoke: Long? = null
        /** Seconds of speaking, fading by [HALF_LIFE_S], as of [at]. */
        var talk = 0.0
        var at = heard

        fun talk(now: Long): Double = talk * Math.pow(0.5, (now - at).coerceAtLeast(0) / 1000.0 / HALF_LIFE_S)
    }

    private val seen = ArrayList<Seen>()
    private var floor: String? = null
    var pinned: String? = null
        private set

    private fun entry(voice: String, now: Long): Seen {
        val s = seen.firstOrNull { it.voice == voice } ?: Seen(voice, now).also { seen.add(it) }
        s.heard = maxOf(s.heard, now)
        return s
    }

    /** Something came from `voice`: a viewport or a picture. */
    @Synchronized
    fun heard(voice: String, now: Long) {
        entry(voice, now)
    }

    /** `voice` spoke for `seconds`: in a group, sound is sent only while someone speaks. */
    @Synchronized
    fun spoke(voice: String, seconds: Double, now: Long) {
        val s = entry(voice, now)
        s.talk = s.talk(now) + seconds
        s.at = now
        s.spoke = now
    }

    /** Pins `voice`, or lets it go if it is pinned: a pinned face is large. */
    @Synchronized
    fun pin(voice: String) {
        pinned = if (pinned == voice) null else voice
    }

    /** Those on the call now; any not heard from for [GONE_AFTER_MS] are forgotten, with a pin on them. */
    @Synchronized
    fun present(now: Long): List<String> {
        seen.removeAll { now - it.heard >= GONE_AFTER_MS }
        if (seen.none { it.voice == pinned }) pinned = null
        if (seen.none { it.voice == floor }) floor = null
        return seen.map { it.voice }
    }

    private fun floor(now: Long): String? {
        val total = seen.sumOf { it.talk(now) }
        fun share(s: Seen) = if (total > 0) s.talk(now) / total else 0.0
        val keeps = seen.firstOrNull { it.voice == floor }?.takeIf { it.talk(now) >= ENOUGH && share(it) >= KEEP_FLOOR }
        floor = keeps?.voice ?: seen.filter { it.talk(now) >= ENOUGH && share(it) >= FLOOR }.maxByOrNull { it.talk(now) }?.voice
        return floor
    }

    /** The faces in a room `w` by `h` pixels, at most `most` of them, each asked for no more than `ceiling`. */
    @Synchronized
    fun layout(w: Double, h: Double, most: Int, ceiling: Int, now: Long, gap: Double = GAP): Layout {
        present(now)
        val large = pinned ?: floor(now)
        // The large one first, then the most recent speakers, then the others as they came.
        val order = seen.sortedWith(compareBy<Seen>({ it.voice != large }, { -(it.spoke ?: Long.MIN_VALUE / 2) }))
        val shown = minOf(order.size, most.coerceAtLeast(0))
        val mode = if (large != null && shown > 0) Mode.SPEAKER else Mode.GRID
        val rects = if (mode == Mode.SPEAKER) speakerRects(w, h, shown, gap) else gridRects(w, h, shown, gap)
        val tiles = order.take(shown).zip(rects).mapIndexed { i, (s, r) ->
            val level = when {
                mode == Mode.SPEAKER && i == 0 -> Level.LARGE
                mode == Mode.SPEAKER -> Level.SMALL
                r.w >= LARGE_FROM -> Level.LARGE
                else -> Level.SMALL
            }
            Tile(s.voice, r, minOf(level, ceiling), s.voice == pinned)
        }
        return Layout(mode, tiles, order.drop(shown).map { it.voice })
    }

    companion object {
        /** Space between faces, in pixels. */
        const val GAP = 8.0
    }
}

/** One large face above, the others small in a row along the bottom. */
fun speakerRects(w: Double, h: Double, n: Int, gap: Double = Faces.GAP): List<Rect> {
    if (n <= 0) return emptyList()
    if (n == 1) return listOf(Rect(0.0, 0.0, w, h))
    val k = (n - 1).toDouble()
    // A strip a quarter of the room high, of the camera's shape; narrower
    // where the room is too narrow for them all.
    var strip = (h * 0.24).coerceIn(60.0, maxOf(60.0, h * 0.4))
    var smallW = strip * 16 / 9
    if (k * smallW + (k - 1) * gap > w) {
        smallW = ((w - (k - 1) * gap) / k).coerceAtLeast(1.0)
        strip = smallW * 9 / 16
    }
    val large = Rect(0.0, 0.0, w, (h - strip - gap).coerceAtLeast(1.0))
    val row = k * smallW + (k - 1) * gap
    val left = (w - row) / 2
    return listOf(large) + (0 until n - 1).map { Rect(left + it * (smallW + gap), h - strip, smallW, strip) }
}

/** Everyone alike: the columns and rows that give each face the most room of the camera's shape, the last row centred. */
fun gridRects(w: Double, h: Double, n: Int, gap: Double = Faces.GAP): List<Rect> {
    if (n <= 0) return emptyList()
    fun cell(cols: Int): Triple<Int, Double, Double> {
        val rows = (n + cols - 1) / cols
        return Triple(rows, (w - (cols - 1) * gap) / cols, (h - (rows - 1) * gap) / rows)
    }
    fun room(cols: Int): Double {
        val (_, cw, ch) = cell(cols)
        val fit = minOf(cw, ch * 16 / 9)
        return fit * fit
    }
    // The most room; of two alike, fewer columns.
    val cols = (1..n).maxWith(compareBy<Int> { room(it) }.thenByDescending { it })
    val (rows, cw, ch) = cell(cols)
    val out = ArrayList<Rect>(n)
    for (r in 0 until rows) {
        val inRow = minOf(n - r * cols, cols)
        val used = inRow * cw + (inRow - 1) * gap
        val left = (w - used) / 2
        for (c in 0 until inRow) out.add(Rect(left + c * (cw + gap), r * (ch + gap), cw, ch))
    }
    return out
}

/**
 * What changed of the levels asked: those to say, given what was said. A voice
 * newly asked for none is not said, since none is where every sender starts;
 * one asked before is told none when it is no longer shown.
 */
fun toSay(said: MutableMap<String, Int>, now: List<Pair<String, Int>>): List<Pair<String, Int>> {
    val out = ArrayList<Pair<String, Int>>()
    for ((v, level) in now) if ((said[v] ?: Level.NONE) != level) out.add(v to level)
    for ((v, level) in said) if (level != Level.NONE && now.none { it.first == v }) out.add(v to Level.NONE)
    said.clear()
    for ((v, level) in now) if (level != Level.NONE) said[v] = level
    return out
}

/**
 * The size a picture is encoded at for a crop `cw` by `ch` of the camera:
 * about 320 pixels wide for small and 960 for large at the camera's shape,
 * the same number of pixels at another shape, never more than the crop has,
 * and even each way, as the encoder wants.
 */
fun encodedSize(size: Int, cw: Int, ch: Int): Pair<Int, Int> {
    val pixels = if (size == Level.LARGE) 960.0 * 540 else 320.0 * 180
    val fw = cw.coerceAtLeast(2).toDouble()
    val fh = ch.coerceAtLeast(2).toDouble()
    val aspect = fw / fh
    var w = Math.sqrt(pixels * aspect)
    var h = w / aspect
    if (w > fw || h > fh) {
        val s = minOf(fw / w, fh / h)
        w *= s
        h *= s
    }
    fun even(x: Double) = ((x / 2).toInt() * 2).coerceAtLeast(2)
    return even(w) to even(h)
}

/**
 * Whether an RTP packet numbered `seq`, after `last`, says that one between
 * was lost: it comes later than the next, and not so much later that it is an
 * old one arriving late.
 */
fun lostBetween(last: Int, seq: Int): Boolean {
    val ahead = (seq - last) and 0xffff
    return ahead in 2 until 0x8000
}

/** Where a picture `w` by `h` is drawn whole in a room `rw` by `rh`: as large as fits, centred. */
fun contained(w: Int, h: Int, rw: Int, rh: Int): Rect {
    val s = minOf(rw.toDouble() / w.coerceAtLeast(1), rh.toDouble() / h.coerceAtLeast(1))
    val dw = w * s
    val dh = h * s
    return Rect((rw - dw) / 2, (rh - dh) / 2, dw, dh)
}

/**
 * The self-view's size for a picture `w` by `h` on a picture drawn `pw` by
 * `ph`: no wider than `most`, and at most a third of it each way.
 */
fun selfViewSize(w: Int, h: Int, pw: Double, ph: Double, most: Double): Pair<Double, Double> {
    val aspect = w.coerceAtLeast(1).toDouble() / h.coerceAtLeast(1)
    var sw = minOf(most, pw / 3)
    var sh = sw / aspect
    if (sh > ph / 3) {
        sh = ph / 3
        sw = sh * aspect
    }
    return sw to sh
}
