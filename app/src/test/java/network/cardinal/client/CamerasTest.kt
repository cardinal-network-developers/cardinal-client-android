package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Whose camera is on, and who is asked about (`basics/video.md#cameras`). */
class CamerasTest {
    private val them = Cameras.THEM

    /** Nothing is asked at the start of a call with every camera off. */
    @Test
    fun nothing_is_asked_while_cameras_are_off() {
        val c = Cameras()
        c.update(emptySet(), false)
        assertEquals(emptyList<String>(), c.asking())
        assertTrue(c.shown().isEmpty())
    }

    /** Their camera coming on asks; a yes shows them. */
    @Test
    fun a_camera_coming_on_asks_and_a_yes_shows() {
        val c = Cameras()
        c.update(emptySet(), false)
        c.update(setOf(them), false)
        assertEquals(listOf(them), c.asking())
        assertFalse(c.shows(them))
        c.yes()
        assertTrue(c.shows(them))
        assertEquals(emptyList<String>(), c.asking())
    }

    /** A camera already on at the start is asked about. */
    @Test
    fun a_camera_on_at_the_start_is_asked_about() {
        val c = Cameras()
        c.update(setOf(them), false)
        assertEquals(listOf(them), c.asking())
    }

    /** With this person's own camera on, nothing is asked: they are shown. */
    @Test
    fun with_ones_own_camera_on_they_are_shown_without_asking() {
        val c = Cameras()
        c.update(emptySet(), true)
        c.update(setOf(them), true)
        assertEquals(emptyList<String>(), c.asking())
        assertTrue(c.shows(them))
        // And one asked about is shown once this person's camera comes on.
        val d = Cameras()
        d.update(setOf(anId("a"), anId("b")), false)
        assertEquals(listOf(anId("a"), anId("b")), d.asking())
        d.own(true)
        assertEquals(emptyList<String>(), d.asking())
        assertEquals(setOf(anId("a"), anId("b")), d.shown())
    }

    /** A camera going off hides them and asks nothing; on again, a yes stands. */
    @Test
    fun a_camera_going_off_hides_without_asking() {
        val c = Cameras()
        c.update(setOf(them), false)
        c.yes()
        c.update(emptySet(), false)
        assertFalse(c.shows(them))
        assertEquals(emptyList<String>(), c.asking())
        c.update(setOf(them), false)
        assertTrue(c.shows(them))
        // Not said yes to, a camera going off ends the question.
        val d = Cameras()
        d.update(setOf(them), false)
        d.update(emptySet(), false)
        assertEquals(emptyList<String>(), d.asking())
    }

    /** Hide video takes back every yes; those sharing are asked about again. */
    @Test
    fun hide_video_asks_again() {
        val c = Cameras()
        c.update(setOf(anId("a"), anId("b")), true)
        assertEquals(setOf(anId("a"), anId("b")), c.shown())
        c.hide()
        assertTrue(c.shown().isEmpty())
        assertEquals(listOf(anId("a"), anId("b")), c.asking())
        // Own camera still on, a newcomer is shown without asking; the hidden stay hidden.
        c.update(setOf(anId("a"), anId("b"), anId("x")), true)
        assertEquals(setOf(anId("x")), c.shown())
        assertEquals(listOf(anId("a"), anId("b")), c.asking())
    }

    /** In a group each sender is asked about apart, in the order the call names them. */
    @Test
    fun in_a_group_each_is_asked_about_apart() {
        val c = Cameras()
        c.update(setOf(anId("a")), false)
        assertEquals(listOf(anId("a")), c.asking())
        c.yes()
        c.update(setOf(anId("a"), anId("b")), false)
        assertEquals(listOf(anId("b")), c.asking())
        assertEquals(setOf(anId("a")), c.shown())
    }

    @Test
    fun the_line_names_those_sharing() {
        assertNull(sharingVideoLine(emptyList()))
        assertEquals("Sam is sharing video. Show?", sharingVideoLine(listOf("Sam")))
        assertEquals("Sam and Ana are sharing video. Show?", sharingVideoLine(listOf("Sam", "Ana")))
        assertEquals("Sam, Ana and Bo are sharing video. Show?", sharingVideoLine(listOf("Sam", "Ana", "Bo")))
    }

    /** The window's camera word: {0: 7, 1: on}. */
    @Test
    fun the_camera_word_goes_by_the_table() {
        val on = Base.decodeRecord(Frames.camera(true))
        assertEquals(7L, on[0])
        assertEquals(1L, on[1])
        val off = Base.decodeRecord(Frames.camera(false))
        assertEquals(0L, off[1])
    }
}
