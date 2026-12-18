package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Ref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** After a loss: the review, the marks, removing a device (piece 3), in the GTK window's words (gtk2-3). */
class ReviewTest {
    private fun bytes(b: Int, n: Int = 32) = ByteArray(n) { b.toByte() }

    @Test
    fun the_review_is_shown_and_kept_in_clients_md_words() {
        assertNull(reviewsWaitingLine(null))
        assertNull(reviewsWaitingLine(0))
        assertEquals("1 of your spaces waits for your review.", reviewsWaitingLine(1))
        assertEquals("3 of your spaces wait for your review.", reviewsWaitingLine(3))
        val now = java.util.Date(1_765_000_000_000)
        val bo = Made.review("Bo", bytes(1), held = true, latest = listOf(Made.message("not mine", bytes(9, 16)) to now.time))
        val shown = reviewShown(bo, now = now)
        assertEquals(listOf(Id(bytes(9, 16)) to "${whenSaid(now.time, now)}: not mine"), shown.latest)
        assertNull(shown.note)
        assertEquals("Keep all", keepWords(0))
        assertEquals(KEEP_THE_REST, keepWords(1))
        // As the service reads it: the space, and the message marked, by their bytes.
        org.junit.Assert.assertArrayEquals(
            network.cardinal.client.wire.Wire.encode(Asks.ReviewKeep(space = Ref.Id(bytes(1)), notMe = listOf(bytes(9, 16)))),
            network.cardinal.client.wire.Wire.encode(reviewKeep(shown.space, listOf(Id(bytes(9, 16))))),
        )
        assertEquals("Kept what was yours in Bo.", reviewKeptLine("Bo", 0))
        assertEquals("Kept what was yours in Bo, but for what you marked and what came after it.", reviewKeptLine("Bo", 1))
        // The journal is one line; a space not here yet cannot be kept here.
        val journal = reviewShown(Made.review("Your journal", bytes(2), held = true, latest = listOf(Made.message("x", bytes(8, 16)) to null)))
        assertEquals(JOURNAL_NOTE, journal.note)
        assertEquals(emptyList<Pair<Id, String>>(), journal.latest)
        assertEquals(
            "Not on this device yet: it is reviewed here when it arrives.",
            reviewShown(Made.review("Cy", bytes(3), held = false)).note,
        )
        assertEquals("Keep all keeps what the device wrote here.", reviewShown(Made.review("Cy", bytes(3), held = true)).note)
    }

    @Test
    fun messages_of_a_removed_device_are_marked_as_the_spec_says() {
        val m = messageFrom(Made.message("hi", bytes(9, 16)))
        assertNull(setAsideMark(m, "Ana"))
        val un = m.copy(unconfirmed = true)
        assertEquals("Ana hasn't confirmed this yet: the device it came from was removed.", setAsideMark(un, "Ana"))
        assertEquals("Ana was recovered and hasn't confirmed this yet.", setAsideMark(un, "Ana", recovered = true))
        assertEquals("Ana lost the device this came from and hasn't confirmed it yet.", setAsideMark(un, "Ana", recovered = false))
        assertEquals("You haven't confirmed this yet: the device it came from was removed.", setAsideMark(un.copy(mine = true), "Ana"))
        assertEquals("Ana says they didn't write this.", setAsideMark(m.copy(notTheirs = true), "Ana"))
        assertEquals("You said this wasn't you.", setAsideMark(m.copy(notTheirs = true, mine = true), "Ana"))
        assertEquals("3 things written with Laptop wait for your review, and are shown marked until then.", setAsideLine(3, "Laptop"))
    }

    @Test
    fun a_removal_says_whom_you_guard_and_what_stays() {
        assertEquals(
            "Your lost device held your guardian keys for Lu.",
            lostHeldLine(Made.guarding(lostHeld = listOf("Lu"), words = "your lost device held your guardian keys for Lu")),
        )
        assertEquals(
            "Your lost device held what you need to guard Lu and Mo. Tell them, so they can make you their guardian again.",
            lostHeldLine(Made.guarding(lostHeld = listOf("Lu", "Mo"))),
        )
        assertNull(lostHeldLine(Made.guarding()))
        assertEquals("Remove Phone?", removeDeviceTitle("Phone"))
        assertEquals(
            "The recovery words are needed to remove an admin device. Type your 24 recovery words to remove it.",
            removeWordsSays("the recovery words are needed to remove an admin device"),
        )
        assertEquals(
            listOf(
                "Removed Phone. What it wrote that your other devices had not seen waits for your review.",
                "Phone added Tablet, which stay your devices until you remove them too.",
                "Phone added Eve to Choir; they stay until its owner takes them out.",
            ),
            removedLines(Made.removed("Phone", keys = listOf("Tablet"), members = listOf("Choir" to listOf("Eve"))), lost = true),
        )
        assertEquals(
            listOf("Removed Phone. What it wrote that reached your other devices is kept."),
            removedLines(Made.removed("Phone"), lost = false),
        )
    }
}
