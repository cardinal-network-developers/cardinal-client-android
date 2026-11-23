package network.cardinal.client

import kotlin.math.roundToInt

/**
 * Viewports (`basics/video.md`, Viewports): each device showing a person's
 * video says the shape of the area it fills, and fills it with the centre of
 * the picture. The sender's self-view shows the union of what its receivers
 * keep, and in a group a reticle around the intersection, what all of them do.
 */

/** A centred part of a picture: the fractions of its width and height kept. */
data class Crop(val width: Double, val height: Double) {
    companion object {
        val WHOLE = Crop(1.0, 1.0)
    }
}

/**
 * What a receiver keeps of a picture `pw`×`ph` in a viewport `vw`×`vh`: of a
 * picture whose width over height is S, in a viewport whose is R, a fraction
 * min(1, R/S) of its width and min(1, S/R) of its height, centred.
 */
fun crop(pw: Int, ph: Int, vw: Int, vh: Int): Crop {
    if (pw <= 0 || ph <= 0 || vw <= 0 || vh <= 0) return Crop.WHOLE
    // R/S = (vw/vh) / (pw/ph), kept in integers until the end.
    val rs = vw.toDouble() * ph / (vh.toDouble() * pw)
    return Crop(minOf(1.0, rs), minOf(1.0, 1 / rs))
}

/** All that anyone sees: the widest width and tallest height; the whole picture with none. */
fun union(crops: Collection<Crop>): Crop =
    if (crops.isEmpty()) Crop.WHOLE else Crop(crops.maxOf { it.width }, crops.maxOf { it.height })

/** What everyone sees: the narrowest width and shortest height; the whole picture with none. */
fun intersection(crops: Collection<Crop>): Crop =
    if (crops.isEmpty()) Crop.WHOLE else Crop(crops.minOf { it.width }, crops.minOf { it.height })

/**
 * The reticle within a self-view showing `shown`: the centred `w_min / w_max`
 * of its width by `h_min / h_max` of its height. Null with fewer than two
 * receivers, where the union is the intersection.
 */
fun reticle(crops: Collection<Crop>, shown: Crop = union(crops)): Crop? {
    if (crops.size < 2) return null
    val all = intersection(crops)
    return Crop(minOf(1.0, all.width / shown.width), minOf(1.0, all.height / shown.height))
}

/** A shape in lowest terms, as a viewport is best said. */
fun lowest(w: Int, h: Int): Pair<Int, Int> {
    tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    val g = gcd(w, h).coerceAtLeast(1)
    var x = w / g
    var y = h / g
    // Each side fits in two bytes.
    while (x > 65535 || y > 65535) {
        x = (x + 1) / 2
        y = (y + 1) / 2
    }
    return x.coerceAtLeast(1) to y.coerceAtLeast(1)
}

/**
 * The pixels of a picture `w`×`h` kept for `c`: centred, each side even, and
 * a multiple of 16 where it is cut, as encoders like; never less than `c`.
 */
fun cropPixels(w: Int, h: Int, c: Crop): IntArray {
    fun side(full: Int, f: Double): Int {
        if (f >= 1.0) return full
        val want = kotlin.math.ceil(full * f).toInt()
        val aligned = (want + 15) / 16 * 16
        return if (aligned >= full) full else maxOf(16, aligned)
    }
    val cw = side(w, c.width)
    val ch = side(h, c.height)
    // Even offsets keep chroma aligned.
    val x = (w - cw) / 2 / 2 * 2
    val y = (h - ch) / 2 / 2 * 2
    return intArrayOf(x, y, cw, ch)
}

/**
 * The middle of a picture `w`×`h` at the shape of `tw`×`th`: what is kept
 * when it is to be sent at that size, so that scaling it stretches nothing
 * (a circle stays round). Sides and offsets even, never more than the picture.
 */
fun fitCut(w: Int, h: Int, tw: Int, th: Int): IntArray {
    if (w <= 0 || h <= 0 || tw <= 0 || th <= 0) return intArrayOf(0, 0, w, h)
    // Wider than the target: the sides go; taller: the top and bottom.
    val cw: Int
    val ch: Int
    if (w.toLong() * th > tw.toLong() * h) {
        ch = h
        cw = minOf(w, ((h.toDouble() * tw / th) / 2).roundToInt() * 2).coerceAtLeast(2)
    } else {
        cw = w
        ch = minOf(h, ((w.toDouble() * th / tw) / 2).roundToInt() * 2).coerceAtLeast(2)
    }
    return intArrayOf((w - cw) / 2 / 2 * 2, (h - ch) / 2 / 2 * 2, cw, ch)
}

/**
 * The viewports of those receiving this person's video, by voice (the empty
 * string between two people). One not said again within [FORGET_MS] is gone.
 */
class Viewports(private val now: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private val seen = HashMap<String, Triple<Int, Int, Long>>()

    @Synchronized
    fun put(voice: String, w: Int, h: Int) {
        if (w > 0 && h > 0) seen[voice] = Triple(w, h, now())
    }

    /** The viewports still current. */
    @Synchronized
    fun current(): Map<String, Pair<Int, Int>> {
        val at = now()
        seen.entries.removeAll { at - it.value.third > FORGET_MS }
        return seen.mapValues { it.value.first to it.value.second }
    }

    /** What each receiver keeps of a picture `w`×`h`. */
    fun crops(w: Int, h: Int): List<Crop> = current().values.map { (vw, vh) -> crop(w, h, vw, vh) }

    companion object {
        const val FORGET_MS = 12_000L
    }
}
