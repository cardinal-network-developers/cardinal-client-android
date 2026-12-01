package network.cardinal.client

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A circle sent stays round: cut is fine, stretched is not. Pictures are
 * sent whole, then in a group made a size each way a multiple of 16; the
 * middle is cut to that size's shape before scaling. (Older senders cut to
 * the union of viewports first; those cuts are kept round too.)
 */
class AspectTest {
    /** The width over the height of the white disc in `p`: its bright pixels' bounds. */
    private fun discRatio(p: Yuv): Double {
        var x0 = Int.MAX_VALUE
        var x1 = -1
        var y0 = Int.MAX_VALUE
        var y1 = -1
        for (y in 0 until p.height) for (x in 0 until p.width) {
            if ((p.data[y * p.width + x].toInt() and 0xff) > 200) {
                x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
            }
        }
        assertTrue("a disc is there", x1 >= x0 && y1 >= y0)
        return (x1 - x0 + 1).toDouble() / (y1 - y0 + 1)
    }

    /** The camera's 640 by 360, dark, with a disc in the middle. */
    private fun camera(r: Int = 60): Yuv = Yuv(640, 360).also {
        java.util.Arrays.fill(it.data, 0, 640 * 360, 16.toByte())
        java.util.Arrays.fill(it.data, 640 * 360, it.data.size, 128.toByte())
        disc(it, 320, 180, r)
    }

    private fun aligned(side: Int) = maxOf(16, side / 16 * 16)

    @Test
    fun the_middle_cut_to_a_shape_keeps_it() {
        // Taller than wanted: the top and bottom go; wider: the sides.
        assertArrayEquals(intArrayOf(0, 4, 640, 352), fitCut(640, 360, 640, 352))
        assertArrayEquals(intArrayOf(0, 4, 208, 352), fitCut(208, 360, 208, 352))
        assertArrayEquals(intArrayOf(4, 0, 632, 360), fitCut(640, 360, 632, 360))
        assertArrayEquals(intArrayOf(160, 0, 320, 360), fitCut(640, 360, 16, 18))
        assertArrayEquals(intArrayOf(0, 0, 640, 360), fitCut(640, 360, 320, 180))
        // Never more than the picture, nor less than two each way.
        val c = fitCut(10, 1000, 1000, 10)
        assertTrue(c[2] <= 10 && c[3] >= 2)
    }

    @Test
    fun each_size_sent_in_a_group_keeps_a_circle_round() {
        // Every union a phone's or a desktop's viewport makes of the camera's
        // 640 by 360, at small and large.
        val p = camera()
        for ((vw, vh) in listOf(16 to 9, 9 to 16, 4 to 3, 1 to 1, 9 to 19, 21 to 9, 3 to 4)) {
            val (x, y, w, h) = cropPixels(640, 360, crop(640, 360, vw, vh)).toList()
            val cut = p.cut(x, y, w, h)
            for (size in listOf(Level.SMALL, Level.LARGE)) {
                val (ew, eh) = encodedSize(size, w, h).let { (a, b) -> aligned(a) to aligned(b) }
                val sent = cut.fit(ew, eh)
                assertEquals(ew, sent.width)
                assertEquals(eh, sent.height)
                val r = discRatio(sent)
                // Within a pixel or two of round, at the smallest disc.
                assertEquals("$vw:$vh at $size sent ${ew}x$eh: the disc's ratio $r", 1.0, r, 0.04)
            }
        }
    }

    @Test
    fun a_group_sends_the_whole_picture_at_its_own_shape() {
        // Held either way, both sizes are the camera's whole picture, in
        // sixteens: within a few rows of its own shape, the disc round.
        for ((cw, ch) in listOf(640 to 360, 360 to 640)) {
            val p = Yuv(cw, ch).also {
                java.util.Arrays.fill(it.data, 0, cw * ch, 16.toByte())
                java.util.Arrays.fill(it.data, cw * ch, it.data.size, 128.toByte())
                disc(it, cw / 2, ch / 2, 60)
            }
            for (size in listOf(Level.SMALL, Level.LARGE)) {
                val (ew, eh) = encodedSize(size, cw, ch).let { (a, b) -> aligned(a) to aligned(b) }
                assertTrue("$cw x $ch at $size: ${ew}x$eh is no larger", ew <= cw && eh <= ch)
                assertEquals("$cw x $ch at $size: ${ew}x$eh", cw.toDouble() / ch, ew.toDouble() / eh, 0.05 * cw / ch)
                assertEquals(1.0, discRatio(p.fit(ew, eh)), 0.04)
            }
        }
        assertEquals(640 to 352, encodedSize(Level.LARGE, 640, 360).let { (a, b) -> aligned(a) to aligned(b) })
        assertEquals(320 to 176, encodedSize(Level.SMALL, 640, 360).let { (a, b) -> aligned(a) to aligned(b) })
    }

    @Test
    fun scaling_each_side_to_sixteens_alone_would_stretch_it() {
        // What the phone did before: 640 by 360 made 640 by 352 squashes a
        // circle by 2%; cut first, it stays round.
        val p = camera(150)
        val stretched = discRatio(p.scale(640, 352))
        val kept = discRatio(p.fit(640, 352))
        assertTrue("stretched $stretched", stretched > 1.015)
        assertEquals(1.0, kept, 0.01)
    }

    @Test
    fun the_test_picture_disc_is_round() {
        val p = camera(40)
        assertEquals(1.0, discRatio(p), 0.03)
        // Cut for a 9:16 receiver, as between two: 208 by 360, round still.
        val (x, y, w, h) = cropPixels(640, 360, crop(640, 360, 9, 16)).toList()
        assertEquals(208 to 360, w to h)
        assertEquals(1.0, discRatio(p.cut(x, y, w, h)), 0.03)
    }

    @Test
    fun nothing_is_asked_of_anyone_until_show_video() {
        // The levels said while not shown are none: of a sender asked before, none.
        val said = HashMap<Id, Int>()
        assertEquals(emptyList<Pair<Id, Int>>(), toSay(said, emptyList()))
        assertEquals(listOf(anId("aa") to Level.LARGE), toSay(said, listOf(anId("aa") to Level.LARGE)))
        assertEquals(listOf(anId("aa") to Level.NONE), toSay(said, emptyList()))
    }
}
