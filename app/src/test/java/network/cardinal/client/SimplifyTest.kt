package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Wire
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the app shows and says of the simplified specification (node
 * `simplify`, interface 4): programs asking for one space (D105), work a
 * successor did not carry (D106), a contact reached again (D109), whom an
 * invitation was meant for (D110), a base this version does not know
 * (D112), and a device too old to sync (D113).
 */
class SimplifyTest {
    private fun bytes(b: Int, n: Int = 32) = ByteArray(n) { b.toByte() }

    /** A request's fields as the service reads them: key 0 its number. */
    private fun fields(a: network.cardinal.client.wire.Args<*>) = Base.decodeRecord(Wire.encode(a)).fields

    @Test
    fun the_service_of_this_node_is_this_windows() {
        // The app's own service, of the 2 line, says interface 5; the 1 line's are not read.
        assertNull(awayFrom(Made.hello(5, "0.2.0")))
        assertEquals(NOT_READ, awayFrom(Made.hello(4, "0.1.29")))
        assertEquals(NOT_READ, awayFrom(Made.hello(4, "0.1.31")))
    }

    @Test
    fun a_program_asks_for_one_space_and_the_picked_one_is_named() {
        val garden = bytes(1)
        val rota = bytes(2)
        val q = appQuestionFrom(
            Made.appQuestion(
                Records.AppQuestion.ASKS_SPACE, 7, "Calendar",
                what = "Calendar wants to see a calendar: Garden club, Rota. Only the one you pick. " +
                    "Any program on this device could read all of your Cardinal data.",
                spaces = listOf(Made.appSpace("Garden club", garden), Made.appSpace("", rota)),
            ),
        )
        assertEquals(listOf("Garden club", UNNAMED_SPACE), q.spaces.map { it.name })
        // The service's words are shown as they are: of a program of this
        // app's own, that any program here could read it all; of another
        // app's, which Android keeps apart, not.
        assertTrue(q.what.endsWith("Any program on this device could read all of your Cardinal data."))
        assertEquals("Calendar asks to use one of your things", questionTitle(q))
        // Nothing picked, no yes; one the question does not list, none either.
        assertFalse(canAllow(q, null, emptyList()))
        assertFalse(canAllow(q, Id(bytes(3)), emptyList()))
        assertTrue(canAllow(q, Id(rota), emptyList()))
        val yes = appAnswer(q, true, Id(rota))
        val f = fields(yes)
        assertEquals(221L, f[0L])
        assertEquals(7L, f[1L])
        assertArrayEquals(rota, f[5L] as ByteArray)
        assertNull(f[3L])
        assertNull(f[4L])
        // A no names nothing.
        val no = fields(appAnswer(q, false, Id(rota)))
        assertNull(no[5L])
        assertEquals(setOf(0L, 1L, 2L), no.keys)
        // A program from before, with one space listed: picked for the person already.
        val one = appQuestionFrom(Made.appQuestion(Records.AppQuestion.ASKS_SPACE, 8, "Calendar", spaces = listOf(Made.appSpace("Rota", rota))))
        assertEquals(1, one.spaces.size)
    }

    @Test
    fun a_share_names_people_and_role_and_a_new_space_only_yes() {
        val share = appQuestionFrom(Made.appQuestion(Records.AppQuestion.ASKS_SHARE, 3, "Calendar", role = "writer"))
        assertEquals("writer", share.role)
        assertFalse(canAllow(share, null, emptyList()))
        val sam = Id(bytes(9))
        assertTrue(canAllow(share, null, listOf(sam)))
        val f = fields(appAnswer(share, true, people = listOf(sam), role = "reader"))
        assertEquals("reader", f[4L])
        assertArrayEquals(sam.bytes, (f[3L] as List<*>).single() as ByteArray)
        assertNull(f[5L])
        val start = appQuestionFrom(Made.appQuestion(Records.AppQuestion.ASKS_NEW_SPACE, 4, "Calendar"))
        assertTrue(canAllow(start, null, emptyList()))
        assertEquals("Calendar asks to start something new", questionTitle(start))
        assertEquals(setOf(0L, 1L, 2L), fields(appAnswer(start, true)).keys)
    }

    @Test
    fun approvals_are_shown_by_the_space_they_cover() {
        val garden = bytes(1)
        val rota = bytes(2)
        val all = listOf(
            Made.approval(bytes(10, 16), "Calendar", "Rota", rota, change = true, thisDevice = true),
            Made.approval(bytes(11, 16), "Planner", "Garden club", garden, device = "Ana's laptop", revoked = true),
            Made.approval(bytes(12, 16), "Calendar", "Garden club", garden, device = "Ana's laptop"),
            Made.approval(bytes(13, 16), "Old calendar", "nothing: it was made for every space of an application, and covers none now", null),
        ).map(::approvalFrom)
        val shown = approvalsBySpace(all)
        assertEquals(
            listOf("Garden club", "Rota", "nothing: it was made for every space of an application, and covers none now"),
            shown.map { it.covers },
        )
        assertEquals(Id(garden), shown[0].space)
        assertNull(shown[2].space)
        // In force first, then the revoked.
        assertEquals(listOf("Calendar", "Planner"), shown[0].approvals.map { it.name })
        assertEquals("Can see it · on Ana's laptop", approvalLine(shown[0].approvals[0]))
        assertEquals("Revoked · on Ana's laptop", approvalLine(shown[0].approvals[1]))
        assertEquals("Can see and change it · on this phone", approvalLine(shown[1].approvals[0]))
        assertTrue(approvalsBySpace(emptyList()).isEmpty())
        val revoke = fields(Asks.ApprovalRevoke(id = all[0].id.ref))
        assertArrayEquals(bytes(10, 16), revoke[1L] as ByteArray)
    }

    @Test
    fun a_contact_reached_again_and_a_name_meant_for_another() {
        assertEquals("Reached Ana again", reachedAgain("Ana"))
        // `watch`'s events name the person by the start of their identity,
        // 8 bytes, as `contacts` and `conversations` do.
        val ana = bytes(5, 8)
        val reached = Made.roundTrip(Records.Watch.Reached(ana, "Ana", null, null, null), Records.Watch.KINDS) as Records.Watch.Reached
        assertEquals("Ana", reached.name)
        assertEquals(Id(ana), Id(reached.identity))
        val listed = listOf(
            Person("Choir", ConversationId.of(Id(ana)), true, false, 0, ""),
            Person("Ana B.", ConversationId.with(Id(ana)), true, false, 0, ""),
        )
        // Called what the list calls them, a group of the same bytes aside; one not listed has no name here.
        assertEquals("Ana B.", calledInList(listed, Id(reached.identity)))
        assertNull(calledInList(listed, Id(bytes(6, 8))))
        val thunder = Made.roundTrip(Records.Watch.NewContact(ana, "Bob", "Thunder", "Bob", null, null), Records.Watch.KINDS)
            as Records.Watch.NewContact
        val m = meantForFrom(thunder)!!
        assertEquals(Id(ana), m.who)
        assertEquals(ConversationId.with(m.who), listed[1].id)
        assertEquals("You meant this for Bob. They call themselves Thunder.", meantForLine(m))
        assertEquals("Call them Thunder", useTheirName(m))
        // The same name, no name meant (the invitee's device), or none suggested: nothing to say.
        assertNull(meantForFrom(Records.Watch.NewContact(ana, "Bob", "bob ", "Bob", null, null)))
        assertNull(meantForFrom(Records.Watch.NewContact(ana, "Thunder", "Thunder", null, null, null)))
        assertNull(meantForFrom(Records.Watch.NewContact(ana, "Bob", null, "Bob", null, null)))
        // A whole identity is not what the events carry now.
        assertTrue(runCatching { Wire.encode(Records.Watch.Reached(bytes(5), "Ana", null, null, null)) }.isFailure)
        // `invite` says whom it is for, field 5; an empty one is not sent.
        val f = fields(Asks.Invite(meantFor = "Bob"))
        assertEquals("Bob", f[5L])
        assertNull(fields(Asks.Invite())[5L])
        // `group-create` sends no `history` (D111): only the name and the people.
        assertEquals(setOf(0L, 1L, 2L), fields(Asks.GroupCreate(name = "Choir", people = emptyList())).keys)
    }

    @Test
    fun what_this_app_cannot_read_is_said_in_d132s_words() {
        // A contact of a base this app does not know (D112): the service's sentence.
        val ben = bytes(6)
        assertEquals(
            "Ben speaks something this app doesn't",
            unreadableLine(Made.contact("Ben", ben, "Ben speaks something this app doesn't ")),
        )
        assertNull(unreadableLine(Made.contact("Ben", ben, "")))
        // A group that moved on to one this app cannot read: the 2 line's
        // sentence (node core.rs), not ended, and never "update".
        val ended = Moves(ended = "This app can't follow Garden club: it uses a format this app doesn't read")
        assertEquals(
            "This app can't follow Garden club: it uses a format this app doesn't read. " +
                "What was written here stays, to read, and nothing new can be written here.",
            endedLine("Garden club", ended),
        )
        val p = Person("Garden club", ConversationId.of(Id(bytes(7))), true, false, 0, "", moves = ended)
        assertEquals("This app can't follow it", presenceLine(p))
        // The 1 line's sentence is an ending like any other here.
        assertEquals("Ended", presenceLine(p.copy(moves = Moves(ended = "Update to follow Garden club"))))
        assertEquals("Ended", presenceLine(p.copy(moves = Moves(ended = "you were left out of what took its place"))))
        // A device too old to sync with this one (D113).
        val old = deviceFrom(Made.device("Ana's old laptop", bytes(8, 8), oldSoftware = true))
        assertTrue(old.oldSoftware)
        assertEquals("Speaks something this app doesn't, so the two sync nothing.", OLD_SOFTWARE)
        // Nothing the app says of other software says update, newer or older (D132).
        for (said in listOf(NOT_READ, UNKNOWN_HERE, OLD_SOFTWARE, BLUETOOTH_DIFFERENT, presenceLine(p), endedLine("Garden club", ended)!!)) {
            for (word in listOf("update", "newer", "older", "version")) assertFalse("$word: $said", said.lowercase().contains(word))
        }
        assertFalse(deviceFrom(Made.device("Ana's phone", bytes(9, 8))).oldSoftware)
    }

    @Test
    fun what_was_not_carried_is_counted_to_send_again() {
        val two = Moves(heldBack = 2, notPosted = 1)
        assertEquals("2 things you wrote were not carried into Garden club when it moved on.", heldBackLine("Garden club", two))
        assertEquals(
            "1 thing you wrote was not carried into Garden club when it moved on, and your role in it no longer " +
                "lets you send it again.",
            notPostedLine("Garden club", two),
        )
        assertEquals("Send again", POST_AGAIN)
        assertEquals(setOf(0L, 1L), fields(Asks.GroupPostAgain(group = Id(bytes(4)).ref)).keys)
    }
}
