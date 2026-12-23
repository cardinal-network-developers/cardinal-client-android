package network.cardinal.client

import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeping copies of each other's things, how many there are, and a device that is full (D329 to D333, D353). */
class StoringTest {
    private val ben = ByteArray(32) { 7 }
    private val id = Id(ben)

    private fun storing(
        mine: Boolean, accepted: Boolean, held: Long? = null, ended: Boolean = false, declined: Boolean = false, devices: Int = 1,
        offeredAt: Long = 5, acceptedAt: Long? = null, endedBy: ByteArray? = null,
    ) = Made.storing(ben, "Ben", mine, accepted, held, ended, declined, List(devices) { if (it == 0) "Den" else "Attic" }, offeredAt, acceptedAt, endedBy)

    private fun all(vararg s: Records.Storing) = Made.storings(s.toList())

    private fun holder(this_: Boolean, lastPass: Long? = null) = Made.holder(if (this_) "Phone" else "Den", this_, lastPass)

    private fun keeper(name: String, files: Long, contact: ByteArray? = null, lastFail: Long? = null) = Made.keeper(name, files, contact, lastFail)

    private fun tally(files: Long, fewer: Long = 0, one: Long = 0, none: Long = 0, away: Long = 0, young: Long? = null) =
        Made.tally(files, fewer, one, none, away, young)

    private fun copies(t: Records.Tally?, holders: List<Records.Holder> = emptyList(), partly: List<Records.Keeper> = emptyList(), wanted: Long = 2, away: Long = 1) =
        Made.copies(t, holders, partly, wanted, away)

    @Test
    fun what_stands_is_said_with_how_much() {
        assertEquals("Ben offers to keep a copy of your things on one of their devices, up to 100.0 GB.", storingLine(storing(false, false)))
        assertEquals("Ben offers to keep a copy of your things on 2 of their devices, up to 100.0 GB on each.", storingLine(storing(false, false, devices = 2)))
        assertEquals("Ben keeps a copy of your things. Nothing is there yet.", storingLine(storing(false, true, held = 0)))
        assertEquals("Ben keeps a copy of your things, 1.2 MB so far.", storingLine(storing(false, true, held = 1_200_000)))
        assertEquals("You keep a copy of Ben's things, 1.2 MB of 100.0 GB.", storingLine(storing(true, true, held = 1_200_000)))
        assertEquals("You offered to keep a copy of Ben's things on Den, up to 100.0 GB. Waiting for an answer.", storingLine(storing(true, false)))
        assertEquals("What you delete goes from there 30 days later.", storingDays(storing(false, true)))
    }

    @Test
    fun the_last_that_has_not_ended_stands_and_what_a_stop_leaves_is_said() {
        val now = storing(true, true, held = 5)
        assertEquals(now, standing(all(storing(true, true, ended = true), now, storing(false, true)), id, true))
        assertNull(leftBehind(all(now), id))
        assertEquals(2_000L, leftBehind(all(storing(true, true, held = 2_000, ended = true)), id)?.second)
        assertEquals("What you kept of Ben's things is still here, 2.0 kB. It goes 30 days after you stopped.", leftBehindLine("Ben", 2_000, 30))
        assertEquals("You will stop keeping a copy of Ben's things. Ben is told, and what is here goes after 30 days.", stopCopySays(now, null))
        assertEquals("Ben will stop keeping a copy of your things. 3 files would then have only one copy.", stopCopySays(storing(false, true), 3))
        assertEquals("Ben will stop keeping a copy of your things.", stopCopySays(storing(false, true), null))
        assertEquals("Your offer to Ben ends. Nothing was kept yet.", stopCopySays(storing(true, false), null))
    }

    @Test
    fun files_with_one_copy_after_a_stop_are_counted_only_where_that_is_known() {
        val his = keeper("Ben", 3, contact = ben)
        assertEquals(3L, oneCopyWithout(copies(tally(3), listOf(holder(true)), listOf(his)), id))
        assertNull(oneCopyWithout(copies(tally(3), listOf(holder(true), holder(false)), listOf(his)), id))
        assertNull(oneCopyWithout(copies(tally(3), listOf(holder(true))), id))
        assertNull(oneCopyWithout(null, id))
    }

    @Test
    fun a_size_is_typed_in_gb() {
        assertEquals(100_000_000_000L, gbTyped("100"))
        assertEquals(50_000_000L, gbTyped(" 0,05 "))
        for (wrong in listOf("", "0", "-1", "ten", "1e40")) assertNull(wrong, gbTyped(wrong))
        for (n in listOf(100_000_000_000L, 50_000_000L, 1L)) assertEquals(n, gbTyped(gbField(n)))
        assertEquals("100", gbField(100_000_000_000))
        // No more is offered at first than the device has room for.
        assertEquals(listOf("100", "100", "1", "0.4", "0.1"), listOf(null, 500_000_000_000, 1_600_000_000, 450_000_000, 5).map { gbFirst(it) })
    }

    @Test
    fun an_offer_is_a_card_beside_the_one_to_keep_messages() {
        val offer = cardsOfStoring(all(storing(false, true, ended = true, endedBy = ben, acceptedAt = 6), storing(false, false, offeredAt = 9)))
        assertEquals(listOf(CardState.ENDED, CardState.OFFERED), offer.map { it.state })
        assertEquals(listOf(false, true), offer.map { it.live })
        assertEquals("Ben no longer keeps a copy of your things", cardLine(offer[0]))
        assertEquals("Ben offers to keep a copy of your things on one of their devices, up to 100.0 GB.", cardLine(offer[1]))
        assertEquals("Ben offers to keep a copy of your things", offerNotice("Ben", things = true))
        // An offer to keep messages at the same moment is another card, told of apart.
        val mail = cardFrom(id, "Ben", false, false, false, false, 9, null, null, null, null)
        assertFalse(mail.sameWay(offer[1]))
        assertTrue(mail.key != offer[1].key)
        assertTrue(newestOfEach(listOf(mail, offer[1])).all { it.live })
    }

    @Test
    fun whether_there_are_enough_is_never_said_of_what_was_not_counted() {
        assertEquals(Enough(NOT_COUNTED), enoughOf(null, otherDevice = false))
        assertEquals(Enough(NOT_COUNTED), enoughOf(copies(null), otherDevice = false))
        val alone = enoughOf(copies(tally(3, fewer = 3, one = 3, away = 3), listOf(holder(true))), otherDevice = false)
        assertEquals("3 files have only one copy, on this device.", alone.says)
        assertEquals(listOf("None of your files has a copy away from your own devices.", WORDS_ALONE), alone.more)
        assertTrue(alone.short)
        // New files on the only device have one copy, however new.
        assertEquals("3 files have only one copy, on this device.", enoughOf(copies(tally(3, young = 3), listOf(holder(true))), otherDevice = false).says)
        val his = listOf(keeper("Ben", 3, contact = ben))
        assertEquals(Enough("Everything you wrote has 2 copies or more."), enoughOf(copies(tally(3), listOf(holder(true)), his), otherDevice = false))
        assertEquals(
            Enough("1 file is new, and still being copied.", listOf("Everything else you wrote has 2 copies or more.")),
            enoughOf(copies(tally(4, young = 1), listOf(holder(true)), his), otherDevice = false),
        )
        assertEquals("2 files have fewer copies than you asked for, 2.0 MB.", enoughOf(copies(tally(4, fewer = 2), listOf(holder(true)), his, wanted = 3), otherDevice = false).says)
        assertEquals("1 file has no copy on any device heard from lately.", enoughOf(copies(tally(4, fewer = 1, none = 1), listOf(holder(true)), his), otherDevice = false).says)
    }

    @Test
    fun who_keeps_the_files_is_listed_with_how_much_and_when() {
        val c = copies(tally(3), listOf(holder(true), holder(false, lastPass = 60_000)), listOf(keeper("Ben", 0, contact = ben), keeper("Tab", 2, lastFail = 4)))
        assertEquals(
            listOf(
                KeeperShown("Phone", "This device · everything"),
                KeeperShown("Den", "Yours · everything · heard from 2 hours ago"),
                KeeperShown("Ben's device", "Keeps a copy for you · 1.2 MB · online"),
                KeeperShown("Tab", "Yours · 2 files · online", "Tab no longer has some of your files. Making another copy."),
            ),
            keepersOf(c, all(storing(false, true, held = 1_200_000))),
        )
    }

    @Test
    fun a_full_device_says_what_stays_and_what_would_help() {
        fun old(files: Long, unchecked: Boolean = false) = Made.old(files, 6_000_000, unchecked)
        assertNull(fullOf(old(0), "Phone", emptyList()))
        val f = fullOf(old(2), "Phone", listOf("Desktop"))!!
        assertEquals(
            "This device, Phone, is full. 2 files here, 6.0 MB, are not on your other devices yet, so removing them to make room would lose them. " +
                "They stay here until they are somewhere else too.",
            f.says,
        )
        assertEquals("Turn on Desktop, if it has room for them.", f.turnOn)
        assertTrue("could be asked just now" in fullOf(old(0, unchecked = true), "Phone", emptyList())!!.says)
    }

    @Test
    fun with_no_large_files_it_is_said_whether_anything_else_keeps_them() {
        val alone = Enough("Your things are on this device only.", listOf(WORDS_ALONE), true)
        assertEquals(alone, enoughOf(copies(tally(0), listOf(holder(true))), otherDevice = false))
        assertEquals(alone, enoughOf(copies(tally(0)), otherDevice = false))
        val more = Enough("You have no large files to count yet.")
        assertEquals(more, enoughOf(copies(tally(0), listOf(holder(true), holder(false))), otherDevice = true))
        // Ben's device keeps the messages, which are not counted.
        assertEquals(more, enoughOf(copies(tally(0), listOf(holder(true)), listOf(keeper("Ben", 0, contact = ben))), otherDevice = false))
        // A device just added, which the count does not know yet.
        assertEquals(Enough(NOT_COUNTED), enoughOf(copies(tally(0), listOf(holder(true))), otherDevice = true))
    }

    @Test
    fun the_words_to_ask_with_go_before_what_is_there() {
        assertEquals(ASK_MESSAGE, putBefore(ASK_MESSAGE, " "))
        assertEquals("$ASK_MESSAGE\nhi", putBefore(ASK_MESSAGE, "hi"))
    }
}
