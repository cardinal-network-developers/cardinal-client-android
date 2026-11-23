package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Video by consent between two (`basics/video.md`, Turning it off). */
class ConsentTest {
    private val voice = "b3e966f6aa7edff73816f82022426be1f9c77dee4822cb654674bf6c17177c94"
    private val both = Items(listOf(voice, VIDEO_FORMAT_ID))
    private val alone = Items(listOf(voice))

    /** Answer takes voice alone; Show video answers again taking video too. */
    @Test
    fun an_answer_takes_voice_until_show_video() {
        assertEquals(listOf(VOICE_FORMAT), taking(false))
        assertEquals(listOf(VOICE_FORMAT, VIDEO_FORMAT), taking(true))
    }

    /** This person's camera goes out only while the other side takes video. */
    @Test
    fun the_camera_is_sent_only_to_one_taking_video() {
        assertTrue(theyTakeVideo(both, alone))
        assertFalse(theyTakeVideo(alone, both))
        // A service from before they_take: what the answer took.
        assertTrue(theyTakeVideo(null, both))
        assertFalse(theyTakeVideo(null, alone))
        assertFalse(theyTakeVideo(null, null))
        assertFalse(theyTakeVideo(Items(emptyList()), both))
    }

    /** A call carries video to take whenever the ring offered it. */
    @Test
    fun formats_named_are_found_by_id() {
        assertTrue(names(both, VIDEO_FORMAT_ID))
        assertFalse(names(alone, VIDEO_FORMAT_ID))
        assertFalse(names(null, VIDEO_FORMAT_ID))
    }

    /** Nothing of theirs is sent here until yes, so whether they share is not known. */
    @Test
    fun the_quiet_line_says_their_video_is_hidden() {
        assertEquals("Video from Sam is hidden. Show?", hiddenVideoLine("Sam"))
        assertEquals("Video from the others is hidden. Show?", GROUP_VIDEO_HIDDEN)
    }
}
