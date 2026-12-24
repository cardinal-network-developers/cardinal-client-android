package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recently deleted (D369). */
class DeletedTest {
    @Test
    fun each_says_how_long_it_is_kept_and_what_bringing_it_back_does() {
        val whole = deletedFrom(Made.deleted("Bread", 12, "whole"), false)
        assertEquals("Recipes. 12 days left on this device.", whole.line)
        assertNull(whole.back)
        assertTrue(whole.mayBringBack && whole.mayErase && !whole.mayClear)
        assertEquals("Bring back adds you to it again.", deletedFrom(Made.deleted("Bread", 1, "rejoin"), false).back)
        assertEquals("It ended. Bring back lets you read what you had.", deletedFrom(Made.deleted("Bread", 1, "read"), false).back)
        val ask = deletedFrom(Made.deleted("", 1, "ask", listOf("Ben", "Cy", "Dora"), application = null), false)
        assertEquals("1 day left on this device.", ask.line)
        assertEquals("Ben, Cy or Dora can add you again.", ask.back)
        assertTrue(!ask.mayBringBack && ask.mayErase)
        assertEquals(UNNAMED_SPACE, ask.name)
        assertEquals("Someone in it can add you again.", deletedFrom(Made.deleted("Bread", 3, "ask"), false).back)
    }

    @Test
    fun one_that_waits_counts_no_days_and_one_left_earlier_is_cleared_away() {
        val waits = Made.deleted("Bread", null, "whole", waits = true)
        assertEquals("Recipes. Kept until you have looked at what the device you removed did.", deletedFrom(waits, true).line)
        assertEquals("Recipes. Kept while someone else may have your recovery words.", deletedFrom(waits, false).line)
        val earlier = deletedFrom(Made.deleted("Bread", null, "ask", listOf("Ben")), false)
        assertEquals("Recipes. Left earlier, still kept here.", earlier.line)
        assertTrue(earlier.mayClear && !earlier.mayBringBack && !earlier.mayErase && earlier.back == null)
    }

    @Test
    fun erasing_says_whom_it_does_not_reach() {
        val mine = deletedFrom(Made.deleted("Bread", 3, "whole"), false)
        assertEquals(
            "It can't be brought back. Your other devices erase it when they next connect. Ben's device lets it go within 30 days.",
            eraseSays(mine, listOf(Made.storing("Ben", 30), Made.storing("Cy", 30, mine = true))),
        )
        assertTrue(eraseSays(deletedFrom(Made.deleted("Bread", 3, "rejoin"), false), emptyList()).endsWith("Others who had it still do."))
        assertEquals("abandon ability able", wordsTyped(" abandon \n ability  able "))
        assertEquals(WORDS_WRONG, wordsRefused("phrase checksum does not match; check for a mistyped word"))
    }

    @Test
    fun what_the_service_does_not_say_is_not_said() {
        assertEquals("", deleteSays(ended = false, days = null))
        assertEquals("The others keep it.", leaveSays(null, null))
        assertEquals("The others keep it. To come back, one of them would have to add you again.", leaveSays(30, emptyList()))
    }
}
