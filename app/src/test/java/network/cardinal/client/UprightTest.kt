package network.cardinal.client

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A camera's pictures stand upright whichever way the phone is held: the
 * sensor's orientation and the display's rotation together, the front camera
 * the other way about, never mirrored in what is sent; the self-view mirrored
 * for the front camera only.
 */
class UprightTest {
    private val turns = listOf(0, 90, 180, 270)

    @Test
    fun a_display_rotation_is_its_degrees() {
        assertEquals(listOf(0, 90, 180, 270), (0..3).map(::displayDegrees))
    }

    @Test
    fun the_turn_is_androids_for_each_sensor_display_and_facing() {
        // Android's own rule, as for a JPEG's orientation, from the phone's
        // orientation (OrientationEventListener's, clockwise), which is the
        // display's rotation the other way: back adds it, front takes it away.
        for (sensor in turns) for (display in turns) for (front in listOf(false, true)) {
            val device = (360 - display) % 360
            val want = ((sensor + (if (front) -device else device)) % 360 + 360) % 360
            assertEquals("sensor $sensor, display $display, front $front", want, uprightTurn(sensor, display, front))
        }
    }

    @Test
    fun the_usual_phones_cameras() {
        // Most phones: the back camera at 90, the front at 270.
        assertEquals(listOf(90, 0, 270, 180), turns.map { uprightTurn(90, it, front = false) })
        assertEquals(listOf(270, 0, 90, 180), turns.map { uprightTurn(270, it, front = true) })
        // Held on its side (90), both stand as the sensor does: no turn.
        assertEquals(0, uprightTurn(90, 90, false))
        assertEquals(0, uprightTurn(270, 90, true))
        // Some tablets: a sensor at 0.
        assertEquals(listOf(0, 270, 180, 90), turns.map { uprightTurn(0, it, front = false) })
        assertEquals(listOf(0, 90, 180, 270), turns.map { uprightTurn(0, it, front = true) })
    }

    @Test
    fun turning_and_turning_back_are_one_anothers_inverse() {
        val sw = 6
        val sh = 4
        for (t in turns) {
            val (uw, uh) = turnedSize(sw, sh, t)
            assertEquals(if (t % 180 == 0) 6 to 4 else 4 to 6, uw to uh)
            val seen = HashSet<Pair<Int, Int>>()
            for (sy in 0 until sh) for (sx in 0 until sw) {
                val (ux, uy) = toUpright(sx, sy, sw, sh, t)
                assertTrue(ux in 0 until uw && uy in 0 until uh)
                assertEquals(sx to sy, fromSensor(ux, uy, sw, sh, t))
                seen.add(ux to uy)
            }
            assertEquals("every upright place is one sensor place", sw * sh, seen.size)
        }
    }

    @Test
    fun the_sensors_corner_goes_round_clockwise() {
        // The sensor's top left, turned clockwise: top right, bottom right, bottom left.
        val sw = 6
        val sh = 4
        assertEquals(0 to 0, toUpright(0, 0, sw, sh, 0))
        assertEquals(sh - 1 to 0, toUpright(0, 0, sw, sh, 90))
        assertEquals(sw - 1 to sh - 1, toUpright(0, 0, sw, sh, 180))
        assertEquals(0 to sw - 1, toUpright(0, 0, sw, sh, 270))
        // And the sensor's top edge, turned a quarter, is the right-hand edge, top to bottom.
        for (x in 0 until sw) assertEquals(sh - 1 to x, toUpright(x, 0, sw, sh, 90))
    }

    /** A sensor's picture `w` by `h`, flat grey, with luma 200 at (`x`, `y`). */
    private fun marked(w: Int, h: Int, x: Int, y: Int): ByteArray =
        ByteArray(w * h) { 100 }.also { it[y * w + x] = 200.toByte() }

    @Test
    fun the_map_stands_the_picture_up_at_its_shape() {
        val sw = 16
        val sh = 8
        for (t in turns) {
            val (uw, uh) = turnedSize(sw, sh, t)
            val map = uprightMap(sw, sh, t, uw, uh)
            assertEquals(uw * uh, map.size)
            // Each marked place of the sensor's comes out where turning puts it.
            for ((sx, sy) in listOf(0 to 0, 3 to 1, sw - 1 to sh - 1, 5 to 7)) {
                val p = marked(sw, sh, sx, sy)
                val (ux, uy) = toUpright(sx, sy, sw, sh, t)
                val out = IntArray(map.size) { p[map[it]].toInt() and 0xff }
                assertEquals("turn $t, ($sx, $sy)", 200, out[uy * uw + ux])
                assertEquals(1, out.count { it == 200 })
            }
        }
    }

    @Test
    fun the_map_follows_the_planes_strides() {
        // A row padded to 24, two bytes to a pixel: the place is found all the same.
        val map = uprightMap(16, 8, 90, 8, 16, 1, 24, 2)
        val (sx, sy) = fromSensor(2, 5, 16, 8, 90)
        assertEquals(sy * 24 + sx * 2, map[5 * 8 + 2])
    }

    @Test
    fun what_is_sent_is_640_by_360_on_its_side_and_360_by_640_upright() {
        val u = Upright(640, 480, 640, 360)
        assertEquals(640 to 360, u.size(0))
        assertEquals(360 to 640, u.size(90))
        assertEquals(640 to 360, u.size(180))
        assertEquals(360 to 640, u.size(270))
    }

    /** The scene as a front camera at `sensor` sees it, the display turned `display`. */
    private fun sensed(sensor: Int, display: Int, front: Boolean = true): Pair<Yuv, Int> {
        val turn = uprightTurn(sensor, display, front)
        val (uw, uh) = turnedSize(640, 360, turn)
        val scene = turningScene(uw, uh, 0)
        val s = Yuv(640, 360)
        val q = 640 * 360 / 4
        for (sy in 0 until 360) for (sx in 0 until 640) {
            val (ux, uy) = toUpright(sx, sy, 640, 360, turn)
            s.data[sy * 640 + sx] = scene.data[uy * uw + ux]
        }
        for (sy in 0 until 180) for (sx in 0 until 320) {
            val (ux, uy) = toUpright(sx, sy, 320, 180, turn)
            s.data[640 * 360 + sy * 320 + sx] = scene.data[uw * uh + uy * (uw / 2) + ux]
            s.data[640 * 360 + q + sy * 320 + sx] = scene.data[uw * uh + uw * uh / 4 + uy * (uw / 2) + ux]
        }
        return s to turn
    }

    private fun upright(s: Yuv, turn: Int): Yuv {
        val c = 640 * 360
        val q = c / 4
        fun plane(at: Int, n: Int) = java.nio.ByteBuffer.wrap(s.data, at, n).slice()
        return Upright(640, 360, 640, 360).convert(turn, plane(0, c), 640, 1, plane(c, q), plane(c + q, q), 320, 1)
    }

    /** Where the red square is in `p`: the middle of its pixels, as fractions of the picture. */
    private fun red(p: Yuv): Pair<Double, Double> {
        var n = 0
        var x = 0.0
        var y = 0.0
        val base = p.width * p.height
        val q = base / 4
        for (cy in 0 until p.height / 2) for (cx in 0 until p.width / 2) {
            val i = cy * (p.width / 2) + cx
            val u = p.data[base + i].toInt() and 0xff
            val v = p.data[base + q + i].toInt() and 0xff
            if (u == 90 && v == 240) {
                n++; x += cx * 2.0; y += cy * 2.0
            }
        }
        assertTrue("the red square is there", n > 0)
        return x / n / p.width to y / n / p.height
    }

    @Test
    fun the_scene_stands_up_however_the_phone_is_held() {
        for (sensor in turns) for (display in turns) for (front in listOf(true, false)) {
            val (s, turn) = sensed(sensor, display, front)
            val p = upright(s, turn)
            val (uw, uh) = turnedSize(640, 360, turn)
            assertEquals(uw to uh, p.width to p.height)
            assertArrayEquals("sensor $sensor, display $display, front $front", turningScene(uw, uh, 0).data, p.data)
            // Blue above, green below, the red square to the left: upright, not mirrored.
            assertEquals(41, p.data[(p.height / 8) * p.width + p.width / 2].toInt() and 0xff)
            assertEquals(145, p.data[(p.height * 7 / 8) * p.width + p.width / 2].toInt() and 0xff)
            val (rx, ry) = red(p)
            assertTrue("left: $rx", rx < 0.3)
            assertTrue("just above the middle: $ry", ry in 0.3..0.5)
        }
    }

    @Test
    fun a_turn_not_followed_leaves_it_on_its_side() {
        // The fault reported: the phone turned, the pictures turned as when the call began.
        val (s, turn) = sensed(270, 90)
        val began = uprightTurn(270, 0, true)
        assertTrue(turn != began)
        val p = upright(s, began)
        val (uw, uh) = turnedSize(640, 360, turn)
        assertFalse(p.width == uw && p.height == uh)
    }

    @Test
    fun the_self_view_is_a_mirror_for_the_front_camera_only() {
        assertEquals(listOf(3, 2, 1, 0), (0..3).map { selfViewColumn(it, 4, mirrored = true) })
        assertEquals(listOf(0, 1, 2, 3), (0..3).map { selfViewColumn(it, 4, mirrored = false) })
    }
}
