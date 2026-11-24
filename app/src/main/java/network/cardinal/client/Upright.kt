package network.cardinal.client

/*
 * A camera's pictures stood upright for the way the phone is held now.
 *
 * A camera's sensor is fixed in the phone, and says how far its pictures are
 * to be turned, clockwise, to stand upright with the phone in its natural
 * position (its sensor orientation). Turned, the phone's display says how far
 * it turned (its rotation, counter-clockwise as the phone goes): a back camera
 * then needs that much less, a front one, which faces the other way, that much
 * more (Android's own rule, as for a JPEG's orientation). What comes of it is
 * the picture as others see it, never mirrored: only the self-view is a
 * mirror, and only for the front camera.
 */

/** The degrees of one of Android's `Surface.ROTATION_*` (0 to 3). */
internal fun displayDegrees(rotation: Int): Int = (rotation and 3) * 90

/**
 * How far, clockwise, a camera's picture is turned to stand upright: from
 * its sensor's orientation, the display's rotation in degrees, and whether
 * it faces the person (front).
 */
internal fun uprightTurn(sensor: Int, display: Int, front: Boolean): Int {
    val s = ((sensor % 360) + 360) % 360
    val d = ((display % 360) + 360) % 360
    return if (front) (s + d) % 360 else (s - d + 360) % 360
}

/** The size of a `w` by `h` picture turned by `turn` degrees. */
internal fun turnedSize(w: Int, h: Int, turn: Int): Pair<Int, Int> = if (turn % 180 != 0) h to w else w to h

/**
 * The place in a sensor's picture `sw` by `sh` that the place (`ux`, `uy`)
 * of the upright picture comes from, the sensor's turned clockwise by `turn`.
 */
internal fun fromSensor(ux: Int, uy: Int, sw: Int, sh: Int, turn: Int): Pair<Int, Int> = when (turn) {
    90 -> uy to sh - 1 - ux
    180 -> sw - 1 - ux to sh - 1 - uy
    270 -> sw - 1 - uy to ux
    else -> ux to uy
}

/** Where the place (`sx`, `sy`) of a sensor's picture `sw` by `sh` goes, turned clockwise by `turn`. */
internal fun toUpright(sx: Int, sy: Int, sw: Int, sh: Int, turn: Int): Pair<Int, Int> = when (turn) {
    90 -> sh - 1 - sy to sx
    180 -> sw - 1 - sx to sh - 1 - sy
    270 -> sy to sw - 1 - sx
    else -> sx to sy
}

/**
 * For each place of an upright picture `outW` by `outH`, the index in a
 * plane of the sensor's picture `srcW` by `srcH` it comes from, at one in
 * `step` each way (2 for chroma), with the plane's row and pixel strides:
 * the sensor's turned by `turn`, then its middle cut to the shape sent and
 * scaled to it, stretching nothing.
 */
internal fun uprightMap(
    srcW: Int, srcH: Int, turn: Int, outW: Int, outH: Int,
    step: Int = 1, stride: Int = srcW / step, pixel: Int = 1,
): IntArray {
    val sw = srcW / step
    val sh = srcH / step
    val (uw, uh) = turnedSize(sw, sh, turn)
    val ow = outW / step
    val oh = outH / step
    val scale = minOf(uw.toFloat() / ow, uh.toFloat() / oh)
    val x0 = (uw - ow * scale) / 2
    val y0 = (uh - oh * scale) / 2
    return IntArray(ow * oh) { i ->
        val ux = (x0 + (i % ow) * scale).toInt().coerceIn(0, uw - 1)
        val uy = (y0 + (i / ow) * scale).toInt().coerceIn(0, uh - 1)
        val (sx, sy) = fromSensor(ux, uy, sw, sh, turn)
        sy.coerceIn(0, sh - 1) * stride + sx.coerceIn(0, sw - 1) * pixel
    }
}

/**
 * Stands a sensor's pictures upright, `width` by `height` as the phone is
 * held (the long side across when on its side), and keeps its maps until the
 * turn or the planes' strides change.
 */
internal class Upright(private val srcW: Int, private val srcH: Int, private val width: Int, private val height: Int) {
    private var map = IntArray(0)
    private var chroma = IntArray(0)
    private var mappedFor = ""

    /** The size sent for a turn: the long side across when the picture is turned sideways or not at all. */
    fun size(turn: Int): Pair<Int, Int> {
        val (uw, uh) = turnedSize(srcW, srcH, turn)
        return if (uw >= uh) maxOf(width, height) to minOf(width, height) else minOf(width, height) to maxOf(width, height)
    }

    /** The upright picture of planes Y, U and V, each with its row and pixel strides. */
    fun convert(
        turn: Int,
        y: java.nio.ByteBuffer, yRow: Int, yPixel: Int,
        u: java.nio.ByteBuffer, v: java.nio.ByteBuffer, cRow: Int, cPixel: Int,
    ): Yuv {
        val (outW, outH) = size(turn)
        val key = "$turn,$yRow,$yPixel,$cRow,$cPixel"
        if (key != mappedFor) {
            map = uprightMap(srcW, srcH, turn, outW, outH, 1, yRow, yPixel)
            chroma = uprightMap(srcW, srcH, turn, outW, outH, 2, cRow, cPixel)
            mappedFor = key
        }
        val f = Yuv(outW, outH)
        f.turn = turn
        val m = map
        for (i in m.indices) f.data[i] = y.get(m[i].coerceAtMost(y.limit() - 1))
        val c = chroma
        val base = outW * outH
        val q = base / 4
        for (i in c.indices) {
            f.data[base + i] = u.get(c[i].coerceAtMost(u.limit() - 1))
            f.data[base + q + i] = v.get(c[i].coerceAtMost(v.limit() - 1))
        }
        return f
    }
}
