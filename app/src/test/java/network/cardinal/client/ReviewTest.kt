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
        assertEquals("3 things written with Laptop are set aside until you say they were yours.", setAsideLine(3, "Laptop"))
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
                "Removed Phone. The last things it wrote, and whatever of its still arrives, are set aside, here and for " +
                    "the people you share with, until you say it was you. Nothing is lost.",
                "Phone added Tablet, which stay your devices until you remove them too.",
                "Phone added Eve to Choir; they stay until its owner takes them out.",
            ),
            removedLines(Made.removed("Phone", keys = listOf("Tablet"), members = listOf("Choir" to listOf("Eve"))), lost = true),
        )
        assertEquals(
            listOf(
                "Removed Phone. Everything it wrote that has arrived is kept. If something it wrote arrives only later, " +
                    "you are asked about that.",
            ),
            removedLines(Made.removed("Phone"), lost = false),
        )
        // Only of one somebody might have used is anything set aside (D374).
        assertEquals(listOf(Gone.MaybeUsed), Gone.entries.filter { it.lost })
        // And of one nobody could have, whom the person guards is said too.
        assertNull(stillHeldLine("Phone", Made.guarding()))
        assertEquals(
            "Phone held what you need to guard Lu and Mo. If somebody ever gets into it, tell them, so they can make you " +
                "their guardian again.",
            stillHeldLine("Phone", Made.guarding(accepted = listOf("Lu", "Mo"), named = listOf("Lu"))),
        )
    }

    @Test
    fun keep_everything_says_what_it_does_and_what_is_left() {
        assertEquals("Says of all 3 places at once that it was you.", everythingSays(3))
        assertEquals("This says that what waits in all 3 places was you. It cannot be taken back.", keepEverythingAsks(3, 0))
        assertEquals(
            "This says that what waits in all 3 places was you. It cannot be taken back. What you marked as not you is left out.",
            keepEverythingAsks(3, 1),
        )
        assertEquals("Kept what was yours in 2 places.", everythingKeptLine(2, 0))
        assertEquals("Kept what was yours in 2 places. 1 place could not be kept.", everythingKeptLine(2, 1))
        assertEquals("Nothing could be kept. Each one says why.", everythingKeptLine(0, 2))
        assertEquals("Not kept: Shopping. That space is not open yet.", notKeptLine("Shopping", "that space is not open yet"))
    }

    @Test
    fun back_with_the_words_each_other_device_is_asked_of() {
        fun one(n: Int, name: String, here: Boolean = false) =
            Device(key = Id(bytes(n)), name = name, note = if (here) THIS_DEVICE else "", online = false)
        val all = listOf(one(1, "New phone", here = true), one(2, "Old phone"), one(3, "Tablet"))
        val others = otherDevices(all, listOf(Id(bytes(3).copyOf(8))))
        assertEquals(listOf("Old phone" to false, "Tablet" to true), others.map { it.device.name to it.kept })
        assertEquals(emptyList<OtherDevice>(), otherDevices(all.take(1), emptyList()))
    }

    @Test
    fun not_me_from_here_in_the_conversation_goes_with_the_reviews_keep() {
        val m = messageFrom(Made.message("hi", bytes(9, 16)))
        assertEquals(false, awaitsReview(m))
        assertEquals(true, awaitsReview(m.copy(mine = true, unconfirmed = true)))
        assertEquals(false, awaitsReview(m.copy(mine = true, unconfirmed = true, notTheirs = true)))
        assertEquals(false, awaitsReview(m.copy(unconfirmed = true)))
        // A group's space is its conversation; a person's is found by `who` (D300); else none.
        val group = Made.reviewOf("Choir", bytes(1), group = true, who = null)
        assertEquals(ConversationId.of(Id(bytes(1))), reviewShown(group).chat)
        val bo = Made.reviewOf("Bo", bytes(2), group = false, who = bytes(5, 8))
        assertEquals(ConversationId.with(Id(bytes(5, 8))), reviewShown(bo).chat)
        assertNull(reviewShown(Made.reviewOf("Bo", bytes(2), group = false, who = null)).chat)
        // The keep leaves out what was ticked here and what was marked in that conversation alone.
        val chat = ConversationId.with(Id(bytes(5, 8)))
        val marks = mapOf(
            Id(bytes(7, 16)) to chat,
            Id(bytes(6, 16)) to ConversationId.with(Id(bytes(6, 8))),
            Id(bytes(9, 16)) to chat,
        )
        assertEquals(listOf(Id(bytes(9, 16)), Id(bytes(7, 16))), notMeMarked(chat, marks, listOf(Id(bytes(9, 16)))))
        assertEquals(emptyList<Id>(), notMeMarked(null, marks, emptyList()))
        assertEquals("This wasn't me", lastNotMe(conversation = true))
        assertEquals("The last change wasn't me", lastNotMe(conversation = false))
        assertEquals("Everything before it is kept.", restKept(1))
        assertEquals("Everything else is kept.", restKept(2))
        assertEquals("1 more marked as not you in the conversation.", markedThereLine(1))
        assertEquals("2 more marked as not you in the conversation.", markedThereLine(2))
    }

    @Test
    fun a_group_change_is_asked_of_once_and_not_me_goes_with_the_keep() {
        val id = bytes(3)
        val change = Made.change(listOf("Bo"), "Ana's phone", lost = true, waits = true, id = id, at = 7)
        // Among what was written the service gives it another id, and the same time.
        val r = reviewShown(Made.reviewChanged("Choir", bytes(1), listOf(Made.message("Moved it", bytes(4), time = 7)), listOf(change)))
        assertEquals(listOf(Id(id) to "Your lost phone removed Bo from Choir, and the group waits for you to say so."), r.changes)
        assertEquals(emptyList<Pair<Id, String>>(), r.latest)
        assertNull(r.note)
        val wrote = reviewShown(Made.reviewChanged("Choir", bytes(1), listOf(Made.message("Moved it", bytes(5), time = 9)), listOf(change)))
        assertEquals(listOf(Id(bytes(5))), wrote.latest.map { it.first })
        assertEquals(listOf(Id(id)), reviewKeep(r.space, listOf(r.changes[0].first)).notMe!!.map(::Id))
        assertEquals("Done", keepWords(1, nothingElse = true))
        assertEquals("Keep the rest", keepWords(1))
        assertEquals("Keep all", keepWords(0, nothingElse = true))
    }
}
