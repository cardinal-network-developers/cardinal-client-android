package network.cardinal.client

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A group call's faces (`basics/video.md#groups`) as a phone lays them out. */
class FacesTest {
    private fun v(n: Int) = anId("%02x".format(n).repeat(8))
    private fun levels(l: Layout) = l.levels().map { (v, level) -> v.hex.take(2).toInt(16) to level }.sortedBy { it.first }

    // A phone held upright, its room above the call's buttons, in pixels.
    private val upW = 1064.0
    private val upH = 1700.0

    @Test
    fun with_nobody_speaking_most_the_faces_are_a_grid() {
        val f = Faces()
        for (n in 1..3) f.spoke(v(n), 1.0, 0)
        val l = f.layout(upW, upH, PHONE_FACES, Level.LARGE, 0)
        assertEquals(Mode.GRID, l.mode)
        assertEquals(3, l.tiles.size)
        // Three upright: one above another, each the room's width, alike.
        val r = l.tiles.map { it.rect }
        assertTrue(r.all { it.x == 0.0 && it.w == upW })
        assertTrue(r[0].y < r[1].y && r[1].y < r[2].y)
        assertEquals(1, r.map { it.w to it.h }.toSet().size)
        // Each is wider than large's threshold, so each is asked for large.
        assertEquals(listOf(1 to 2, 2 to 2, 3 to 2), levels(l))
        // On its side, four are two by two, too narrow for large: small, each.
        f.spoke(v(4), 1.0, 0)
        val side = f.layout(900.0, 560.0, PHONE_FACES, Level.LARGE, 0)
        val s = side.tiles.map { it.rect }
        assertEquals(s[0].y, s[1].y, 0.0)
        assertEquals(s[2].y, s[3].y, 0.0)
        assertTrue(s[2].y > s[0].y)
        assertTrue(side.tiles.all { it.rect.w < LARGE_FROM && it.level == Level.SMALL })
    }

    @Test
    fun the_one_speaking_most_is_large_and_the_others_small_along_the_bottom() {
        val f = Faces()
        f.heard(v(1), 0)
        f.spoke(v(2), 0.2, 0)
        f.spoke(v(3), 0.1, 100)
        for (i in 0 until 100) f.spoke(v(4), 0.02, 200L + 20 * i)
        val l = f.layout(upW, upH, PHONE_FACES, Level.LARGE, 2200)
        assertEquals(Mode.SPEAKER, l.mode)
        // The large one first, then the latest to speak, then one who never did.
        assertEquals(listOf(4, 3, 2, 1), l.tiles.map { it.voice.hex.take(2).toInt(16) })
        assertEquals(Level.LARGE, l.tiles[0].level)
        assertTrue(l.tiles.drop(1).all { it.level == Level.SMALL })
        val big = l.tiles[0].rect
        assertEquals(Rect(0.0, 0.0, upW, big.h), big)
        assertTrue(l.tiles.drop(1).all { it.rect.y >= big.bottom && it.rect.bottom <= upH + 1e-6 })
        assertTrue(l.tiles.drop(1).all { it.rect.w < big.w / 2.5 })
        assertEquals(4, l.largest()!!.voice.hex.take(2).toInt(16))
        assertEquals(4, l.corner()!!.voice.hex.take(2).toInt(16))
    }

    @Test
    fun the_floor_is_given_up_when_others_speak_as_much() {
        val f = Faces()
        f.spoke(v(1), 2.0, 0)
        f.heard(v(2), 0)
        f.heard(v(3), 0)
        assertEquals(Mode.SPEAKER, f.layout(upW, upH, 4, Level.LARGE, 0).mode)
        for (n in 1..3) f.spoke(v(n), 0.5, 12_000)
        assertEquals(Mode.GRID, f.layout(upW, upH, 4, Level.LARGE, 12_000).mode)
    }

    @Test
    fun a_face_pinned_is_large_whoever_speaks_and_tapped_again_is_let_go() {
        val f = Faces()
        f.spoke(v(1), 3.0, 0)
        f.heard(v(2), 0)
        f.heard(v(3), 0)
        f.pin(v(3))
        val l = f.layout(upW, upH, 4, Level.LARGE, 0)
        assertEquals(Mode.SPEAKER, l.mode)
        assertEquals(v(3), l.tiles[0].voice)
        assertTrue(l.tiles[0].pinned && l.tiles[0].level == Level.LARGE)
        assertEquals(listOf(1 to 1, 2 to 1, 3 to 2), levels(l))
        f.pin(v(3))
        val after = f.layout(upW, upH, 4, Level.LARGE, 0)
        assertEquals(v(1), after.tiles[0].voice)
        assertTrue(after.tiles.none { it.pinned })
    }

    @Test
    fun past_four_the_rest_are_asked_for_nothing_and_metered_small_at_most() {
        val f = Faces()
        for (n in 1..6) f.spoke(v(n), 0.3, n * 10L)
        val l = f.layout(upW, upH, PHONE_FACES, Level.LARGE, 100)
        assertEquals(4, l.tiles.size)
        // Those quiet longest are left out.
        assertEquals(listOf(v(1), v(2)), l.hidden.sortedBy { it.hex })
        assertEquals(6, l.levels().size)
        assertTrue(l.levels().filter { it.first in l.hidden }.all { it.second == Level.NONE })
        // A phone that shows none asks nothing of anyone.
        val none = f.layout(upW, upH, 0, Level.LARGE, 100)
        assertTrue(none.tiles.isEmpty() && none.levels().all { it.second == Level.NONE })
        // On a metered link, small at most: the faces are as they were.
        val metered = f.layout(upW, upH, PHONE_FACES, Level.SMALL, 100)
        assertTrue(metered.levels().all { it.second <= Level.SMALL })
        assertEquals(4, metered.levels().count { it.second == Level.SMALL })
        assertEquals(l.tiles.map { it.rect }, metered.tiles.map { it.rect })
    }

    @Test
    fun one_not_heard_from_for_fifteen_seconds_is_forgotten_with_a_pin_on_them() {
        val f = Faces()
        f.heard(v(1), 0)
        f.heard(v(2), 0)
        f.pin(v(2))
        f.heard(v(1), 10_000)
        assertEquals(2, f.present(10_000).size)
        assertEquals(listOf(v(1)), f.present(GONE_AFTER_MS))
        assertNull(f.pinned)
    }

    @Test
    fun levels_are_said_as_they_change_and_none_to_one_no_longer_shown() {
        val said = HashMap<Id, Int>()
        val first = listOf(v(1) to 2, v(2) to 1, v(3) to 0)
        // None is where a sender starts: it is not said.
        assertEquals(setOf(v(1) to 2, v(2) to 1), toSay(said, first).toSet())
        assertTrue(toSay(said, first).isEmpty())
        assertEquals(setOf(v(1) to 1, v(3) to 2), toSay(said, listOf(v(1) to 1, v(2) to 1, v(3) to 2)).toSet())
        // Two left the call, each asked for something: each is told none.
        assertEquals(setOf(v(2) to 0, v(3) to 0), toSay(said, listOf(v(1) to 1)).toSet())
        assertEquals(listOf(v(1) to 0), toSay(said, listOf(v(1) to 0)))
        assertTrue(said.isEmpty())
    }

    @Test
    fun pictures_are_encoded_at_two_sizes() {
        assertEquals(320 to 180, encodedSize(Level.SMALL, 960, 540))
        assertEquals(960 to 540, encodedSize(Level.LARGE, 960, 540))
        // A phone's camera is 640 by 360: large is all of it, never more.
        assertEquals(640 to 360, encodedSize(Level.LARGE, 640, 360))
        // Cut to an upright receiver's shape: the same pixels, taller, within the crop.
        val (w, h) = encodedSize(Level.SMALL, 208, 360)
        assertTrue(w % 2 == 0 && h % 2 == 0 && w < h && w <= 208 && h <= 360)
        assertTrue(kotlin.math.abs(w * h - 320.0 * 180) < 320.0 * 180 * 0.05)
        assertEquals(2 to 2, encodedSize(Level.LARGE, 3, 3))
    }

    @Test
    fun a_grid_and_a_speaker_row_stay_in_their_room() {
        assertEquals(listOf(Rect(0.0, 0.0, 800.0, 450.0)), gridRects(800.0, 450.0, 1))
        assertEquals(listOf(Rect(0.0, 0.0, 800.0, 450.0)), speakerRects(800.0, 450.0, 1))
        for ((w, h) in listOf(upW to upH, 1700.0 to 820.0, 400.0 to 300.0)) {
            for (n in 1..PHONE_FACES) {
                for (r in gridRects(w, h, n) + speakerRects(w, h, n)) {
                    assertTrue("$w x $h, $n: $r", r.x >= -1e-6 && r.y >= -1e-6 && r.right <= w + 1e-6 && r.bottom <= h + 1e-6)
                }
            }
        }
        // Two side by side in a wide room, one above another in a tall one.
        val wide = gridRects(1700.0, 820.0, 2)
        assertEquals(wide[0].y, wide[1].y, 0.0)
        val tall = gridRects(upW, upH, 2)
        assertEquals(tall[0].x, tall[1].x, 0.0)
    }

    @Test
    fun a_packet_lost_is_seen_by_its_number() {
        assertTrue(!lostBetween(7, 8))
        assertTrue(lostBetween(7, 9))
        assertTrue("an old one late is no loss", !lostBetween(9, 7))
        assertTrue(!lostBetween(65535, 0))
        assertTrue(lostBetween(65534, 1))
        assertTrue(!lostBetween(5, 5))
    }

    @Test
    fun the_self_view_sits_on_the_picture_as_drawn_at_most_a_third_of_it() {
        // Shown whole upright, 16:9 in a tall room: a band across the middle.
        val band = contained(640, 360, 1080, 2000)
        assertEquals(Rect(0.0, (2000 - 607.5) / 2, 1080.0, 607.5), band)
        // An upright self-view on that band is held to a third of its height.
        val (w, h) = selfViewSize(208, 360, band.w, band.h, 336.0)
        assertEquals(band.h / 3, h, 1e-9)
        assertEquals(h * 208 / 360, w, 1e-9)
        // On a large face, no wider than asked.
        val (w2, _) = selfViewSize(640, 352, 1064.0, 1200.0, 336.0)
        assertEquals(336.0, w2, 1e-9)
    }

    @Test
    fun a_picture_scaled_keeps_its_colours_where_they_were() {
        // Four quarters of a 32 by 16 picture, each its own grey and colour.
        val p = Yuv(32, 16)
        for (y in 0 until 16) for (x in 0 until 32) p.data[y * 32 + x] = (if (x < 16) 40 else 200).toByte()
        val q = 32 * 16 / 4
        for (y in 0 until 8) for (x in 0 until 16) {
            p.data[32 * 16 + y * 16 + x] = (if (y < 4) 90 else 160).toByte()
            p.data[32 * 16 + q + y * 16 + x] = (if (y < 4) 100 else 30).toByte()
        }
        val s = p.scale(16, 8)
        assertEquals(16, s.width)
        assertEquals(16 * 8 * 3 / 2, s.data.size)
        assertEquals(40, s.data[0].toInt() and 0xff)
        assertEquals(200, s.data[15].toInt() and 0xff)
        val sq = 16 * 8 / 4
        assertEquals(90, s.data[16 * 8].toInt() and 0xff)
        assertEquals(160, s.data[16 * 8 + 3 * 8].toInt() and 0xff)
        assertEquals(30, s.data[16 * 8 + sq + 3 * 8].toInt() and 0xff)
        assertArrayEquals(p.data, p.scale(32, 16).data)
    }
}
