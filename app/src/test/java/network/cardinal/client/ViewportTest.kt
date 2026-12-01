package network.cardinal.client

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewportTest {
    private fun near(want: Double, got: Double) = assertEquals(want, got, 1e-9)

    @Test
    fun a_receiver_keeps_the_centre_that_fills_its_viewport() {
        // `basics/video.md`: a 16:9 camera to a phone held upright keeps 81/256
        // of the width and all the height; to a 16:10 laptop, 9/10 of the width.
        val phone = crop(16, 9, 9, 16)
        near(81.0 / 256, phone.width)
        near(1.0, phone.height)
        val laptop = crop(1280, 720, 16, 10)
        near(9.0 / 10, laptop.width)
        near(1.0, laptop.height)
        // An upright picture in a wide viewport keeps all its width and less height.
        val wide = crop(360, 640, 16, 9)
        near(1.0, wide.width)
        near(81.0 / 256, wide.height)
        // The same shape keeps everything; one of the two is always 1.
        assertEquals(Crop.WHOLE, crop(640, 360, 16, 9))
        for ((vw, vh) in listOf(1 to 1, 3 to 4, 21 to 9, 9 to 19)) {
            val c = crop(640, 360, vw, vh)
            assertTrue(c.width == 1.0 || c.height == 1.0)
            assertTrue(c.width <= 1.0 && c.height <= 1.0)
        }
        // A viewport without a shape keeps the whole picture.
        assertEquals(Crop.WHOLE, crop(640, 360, 0, 9))
    }

    @Test
    fun the_union_is_all_anyone_sees_and_the_intersection_what_everyone_does() {
        val phone = crop(16, 9, 9, 16)
        val laptop = crop(16, 9, 16, 10)
        val sideways = crop(16, 9, 32, 9)
        val all = listOf(phone, laptop, sideways)
        // The widest is the sideways window's, all of the width.
        val u = union(all)
        near(1.0, u.width)
        near(1.0, u.height)
        near(9.0 / 10, union(listOf(phone, laptop)).width)
        val i = intersection(all)
        near(81.0 / 256, i.width)
        near(sideways.height, i.height)
        near(0.5, i.height)
        // With nobody, the whole picture, both ways.
        assertEquals(Crop.WHOLE, union(emptyList()))
        assertEquals(Crop.WHOLE, intersection(emptyList()))
        // With one receiver the union is the intersection.
        assertEquals(union(listOf(phone)), intersection(listOf(phone)))
    }

    @Test
    fun the_reticle_is_the_intersection_within_the_union_and_only_in_a_group() {
        val phone = crop(16, 9, 9, 16)
        val laptop = crop(16, 9, 16, 10)
        val r = reticle(listOf(phone, laptop))!!
        // The spec's example: 81/256 of the camera in a self-view of 9/10 of it.
        near((81.0 / 256) / (9.0 / 10), r.width)
        near(1.0, r.height)
        assertNull(reticle(listOf(phone)))
        assertNull(reticle(emptyList()))
        // Against what is really shown, a little more than the union.
        val shown = Crop(0.95, 1.0)
        near((81.0 / 256) / 0.95, reticle(listOf(phone, laptop), shown)!!.width)
    }

    @Test
    fun the_pixels_cut_hold_the_union_centred_on_even_lines() {
        // 81/256 of 640 is 202.5: 208 kept, from 216.
        assertArrayEquals(intArrayOf(216, 0, 208, 360), cropPixels(640, 360, crop(16, 9, 9, 16)))
        assertArrayEquals(intArrayOf(0, 0, 640, 360), cropPixels(640, 360, Crop.WHOLE))
        // 9/10 of 640 is 576, already a multiple of 16.
        assertArrayEquals(intArrayOf(32, 0, 576, 360), cropPixels(640, 360, crop(16, 9, 16, 10)))
        // Upright, in a wide viewport: 81/256 of 640 tall.
        val (x, y, w, h) = cropPixels(360, 640, crop(360, 640, 16, 9)).toList()
        assertEquals(listOf(0, 360), listOf(x, w))
        assertEquals(208, h)
        assertEquals(216, y)
        for (c in listOf(Crop(0.01, 1.0), Crop(0.3333, 0.7), Crop(0.99, 1.0))) {
            val (cx, cy, cw, ch) = cropPixels(640, 360, c).toList()
            assertTrue(cw >= 640 * c.width && ch >= 360 * c.height)
            assertTrue(cx % 2 == 0 && cy % 2 == 0 && cw % 2 == 0 && ch % 2 == 0)
            assertTrue(cx + cw <= 640 && cy + ch <= 360)
        }
    }

    @Test
    fun a_picture_is_cut_plane_by_plane() {
        val w = 8
        val h = 4
        val p = Yuv(w, h)
        for (i in 0 until w * h) p.data[i] = i.toByte()
        for (i in 0 until w * h / 4) {
            p.data[w * h + i] = (100 + i).toByte()
            p.data[w * h + w * h / 4 + i] = (200 + i).toByte()
        }
        val c = p.cut(2, 2, 4, 2)
        assertEquals(4, c.width)
        assertEquals(2, c.height)
        assertArrayEquals(byteArrayOf(18, 19, 20, 21, 26, 27, 28, 29), c.data.copyOfRange(0, 8))
        // Chroma row 1, columns 1 and 2 of 4.
        assertArrayEquals(byteArrayOf(105, 106), c.data.copyOfRange(8, 10))
        assertArrayEquals(byteArrayOf((205).toByte(), (206).toByte()), c.data.copyOfRange(10, 12))
        assertTrue(p.cut(0, 0, w, h) === p)
    }

    @Test
    fun a_viewport_is_said_in_lowest_terms() {
        assertEquals(16 to 9, lowest(1920, 1080))
        assertEquals(9 to 19, lowest(1080, 2280))
        assertEquals(1080 to 2341, lowest(1080, 2341))
        assertEquals(7 to 1, lowest(7, 1))
        val (w, h) = lowest(131071, 3)
        assertTrue(w <= 65535 && h >= 1)
    }

    @Test
    fun a_viewport_not_said_again_for_twelve_seconds_is_gone() {
        var now = 0L
        val v = Viewports { now }
        v.put(anId(""), 9, 16)
        v.put(anId("ab"), 16, 10)
        assertEquals(2, v.current().size)
        now = 11_000
        v.put(anId("ab"), 16, 10)
        now = 12_500
        assertEquals(mapOf(anId("ab") to (16 to 10)), v.current())
        assertEquals(listOf(crop(640, 360, 16, 10)), v.crops(640, 360))
        now = 23_000
        assertEquals(1, v.current().size)
        now = 23_001
        assertTrue(v.current().isEmpty())
        // A shape without sides is not one.
        v.put(anId("cd"), 0, 9)
        assertTrue(v.current().isEmpty())
    }

    @Test
    fun a_viewport_goes_to_the_service_and_comes_back_with_who_said_it() {
        val out = Base.decodeRecord(Frames.viewport(9, 16))
        assertEquals(3L, out[0])
        assertEquals(9L, out[1])
        assertEquals(16L, out[2])
        val from = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val came = Frames.read(Base.encode(Record().with(0, 3L).with(1, 16L).with(2, 10L).with(3, from)))!!
        assertEquals(16 to 10, came.viewport)
        assertArrayEquals(from, came.from)
        assertTrue(!came.audio)
        // Sides out of range are no viewport.
        assertNull(Frames.read(Base.encode(Record().with(0, 3L).with(1, 0L).with(2, 10L))))
        assertNull(Frames.read(Base.encode(Record().with(0, 3L).with(1, 70000L).with(2, 10L))))
    }

    /**
     * A household's group call: four receivers of one sender's picture, each
     * by its voice. The self-view shows the widest and tallest any of them
     * keeps, the reticle what every one keeps; one gone, both follow.
     */
    @Test
    fun with_four_receivers_the_union_and_intersection_follow_each() {
        var now = 0L
        val v = Viewports { now }
        v.put(anId("01".repeat(8)), 9, 19) // a phone upright
        v.put(anId("02".repeat(8)), 16, 10) // a laptop
        v.put(anId("03".repeat(8)), 1, 1) // a square face in a grid
        v.put(anId("04".repeat(8)), 21, 9) // a wide monitor
        val crops = v.crops(640, 360)
        assertEquals(4, crops.size)
        val s = 16.0 / 9
        val u = union(crops)
        // All the width (the monitor), all the height (the others).
        near(1.0, u.width)
        near(1.0, u.height)
        val i = intersection(crops)
        near((9.0 / 19) / s, i.width)
        near(s / (21.0 / 9), i.height)
        val r = reticle(crops)!!
        near(i.width, r.width)
        near(i.height, r.height)
        // The monitor and the phone gone: the laptop and the square remain.
        now = 6_000
        v.put(anId("02".repeat(8)), 16, 10)
        v.put(anId("03".repeat(8)), 1, 1)
        now = Viewports.FORGET_MS + 1
        val left = v.crops(640, 360)
        assertEquals(2, left.size)
        near(0.9, union(left).width)
        near(1.0, union(left).height)
        val r2 = reticle(left)!!
        near((9.0 / 16) / 0.9, r2.width)
        near(1.0, r2.height)
        // A receiver saying the same shape again is still one receiver.
        v.put(anId("03".repeat(8)), 1, 1)
        assertEquals(2, v.crops(640, 360).size)
    }

    @Test
    fun a_groups_frames_go_and_come_by_the_table() {
        val voice = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        // A level asked of a sender: {0: 4, 1: level, 3: from}.
        val level = Base.decodeRecord(Frames.level(voice, 2))
        assertEquals(4L, level[0])
        assertEquals(2L, level[1])
        assertArrayEquals(voice, level[3] as ByteArray)
        // A key picture asked of a sender: {0: 6, 3: from, 4: size}.
        val key = Base.decodeRecord(Frames.key(voice, 1))
        assertEquals(listOf(6L, 1L), listOf(key[0], key[4]))
        assertArrayEquals(voice, key[3] as ByteArray)
        // A picture sent of a size: {0: 2, 1: packet, 2: format, 4: size}; between two, no size.
        val sent = Base.decodeRecord(Frames.other(byteArrayOf(9), VIDEO_FORMAT_BYTES, 2))
        assertEquals(2L, sent[4])
        assertNull(Base.decodeRecord(Frames.other(byteArrayOf(9), VIDEO_FORMAT_BYTES))[4])
        // One that came, whose and of which size.
        val came = Frames.read(
            Base.encode(Record().with(0, 2L).with(1, byteArrayOf(7)).with(2, VIDEO_FORMAT_BYTES).with(3, voice).with(4, 1L)),
        )!!
        assertEquals(1, came.size)
        assertArrayEquals(voice, came.from)
        // The sizes asked of this person: {0: 5, 1: small, 2: large}, with no from.
        assertEquals(true to false, Frames.read(Base.encode(Record().with(0, 5L).with(1, 1L).with(2, 0L)))!!.asked)
        assertEquals(false to true, Frames.read(Base.encode(Record().with(0, 5L).with(1, 0L).with(2, 1L)))!!.asked)
        // Both are always sent: without one it is not a frame.
        assertThrows(Malformed::class.java) { Frames.read(Base.encode(Record().with(0, 5L).with(2, 1L))) }
        // A key picture asked of this person: {0: 6, 4: size}; a size out of range is none.
        val asked = Frames.read(Base.encode(Record().with(0, 6L).with(4, 2L)))!!
        assertEquals(2, asked.key)
        assertNull(asked.from)
        assertNull(Frames.read(Base.encode(Record().with(0, 6L).with(4, 3L))))
    }
}
