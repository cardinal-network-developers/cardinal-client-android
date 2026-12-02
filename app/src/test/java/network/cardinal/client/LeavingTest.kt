package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Leaving a group and coming back (D89): what is asked, what is said, and what is sent. */
class LeavingTest {
    private fun member(json: String) = memberFrom(fixture(json))

    @Test
    fun leaving_is_sent_with_the_admins_chosen_and_anyway() {
        val req = request(
            "group-leave", "group" to HexId("aa"), "admins" to listOf(HexId("0b"), HexId("0c")), "anyway" to true,
        )
        assertEquals("{0: 74, 1: h'aa', 2: [h'0b', h'0c'], 3: 1}", Base.render(Base.decode(Api.encode(req))))
        assertEquals("{0: 86, 1: h'aa'}", Base.render(Base.decode(Api.encode(request("group-leaving", "group" to HexId("aa"))))))
        // Rejoin names the group by its id in text, which node d89 finds it by.
        assertEquals("{0: 87, 1: \"aabbccdd\"}", Base.render(Base.decode(Api.encode(request("group-rejoin", "group" to "aabbccdd")))))
        // Nothing chosen and no warning: only the group goes.
        val plain = request("group-leave", "group" to HexId("aa"), "admins" to null, "anyway" to null)
        assertEquals("{0: 74, 1: h'aa'}", Base.render(Base.decode(Api.encode(plain))))
    }

    @Test
    fun what_leaving_leaves_behind_is_read_from_the_reply() {
        val wire = Record()
            .with(0, 0L)
            .with(2, listOf<Any>())
            .with(3, 1L)
            .with(4, "aa".hexBytes()!!)
            .with(5, "Test Group")
            .with(6, listOf(Record().with(1, "Kids").with(2, "0b".hexBytes()!!).with(3, "Claude").with(4, "0c".hexBytes()!!)))
        val ask = leaveAskFrom(Api.reply(request("group-leaving"), Base.encode(wire)), anId("zz"), "Other")
        assertEquals(LeaveAsk(anId("aa"), "Test Group", emptyList(), true, listOf(RelayedFor("Kids", anId("0b"), "Claude", anId("0c")))), ask)
        // An empty reply keeps what the window knew.
        val none = leaveAskFrom(fixture("{}"), anId("aa"), "Garden club")
        assertEquals(LeaveAsk(anId("aa"), "Garden club"), none)
        assertNull(relayedLine(none.relayedFor, none.name))
    }

    @Test
    fun the_leaver_is_asked_who_looks_after_it_and_warned_in_the_specs_words() {
        assertEquals("Who looks after Garden club?", whoLooksAfter("Garden club"))
        assertEquals(
            "Your devices have been passing messages between Kids and Claude, and neither has shared an always-on device with " +
                "Garden club. They may not reach each other once you leave.",
            relayedLine(listOf(RelayedFor("Kids", anId("0b"), "Claude", anId("0c"))), "Garden club"),
        )
        assertEquals(
            "Your devices have been passing messages between Kids and Claude, and between Ana and Bo, and none of " +
                "them has shared an always-on device with Garden club. Some may not reach each other once you leave.",
            relayedLine(listOf(RelayedFor("Kids", anId("0b"), "Claude", anId("0c")), RelayedFor("Ana", anId("0d"), "Bo", anId("0e"))), "Garden club"),
        )
        val all = listOf(
            member("""{"name":"You","you":true,"role":"owner","id":"01"}"""),
            member("""{"name":"Kids","role":"member","id":"0b"}"""),
            member("""{"name":"Lea","role":"member","left":true,"id":"0f"}"""),
            member("""{"name":"Cy","role":"reader","id":"0c"}"""),
        )
        assertEquals(listOf("Kids", "Cy"), mayLookAfter(all).map { it.name })
        assertEquals(anId("0b"), all[1].id)
    }

    @Test
    fun each_member_is_said_to_be_reached_in_words() {
        val direct = member("""{"name":"Ana","reach":"contact","reaches_you":true}""")
        val host = member("""{"name":"Bo","reach":"host","reaches_you":false}""")
        val through = member("""{"name":"Claude","reach":"through","through":"Ana","reaches_you":true}""")
        val none = member("""{"name":"Kids","reach":"none","reaches_you":false}""")
        val old = member("""{"name":"Old"}""")
        assertEquals("Reached directly", reachWords(direct))
        assertEquals("Reached through their always-on device; they can't reach you", reachWords(host))
        assertEquals("Reached through Ana", reachWords(through))
        assertEquals("Not reachable: nobody in the group connects you", reachWords(none))
        // An older service says nothing of it, and neither does the window.
        assertNull(reachWords(old))
        assertNull(old.reachesYou)
        assertFalse(none.reachesYou!!)
        assertNull(reachWords(member("""{"name":"You","you":true}""")))
    }

    @Test
    fun the_conversation_says_whom_nothing_connects_this_person_with() {
        val members = listOf(
            member("""{"name":"You","you":true}"""),
            member("""{"name":"Ana","reach":"contact","reaches_you":true}"""),
            member("""{"name":"Kids","reach":"none","reaches_you":false}"""),
            member("""{"name":"Bo","reach":"host","reaches_you":false}"""),
            member("""{"name":"Lea","reach":"none","left":true}"""),
            member("""{"name":"Old"}"""),
        )
        assertEquals(
            listOf(
                "You can't reach Kids right now: nobody in Test Group connects you.",
                "Bo can't reach you right now: nobody in Test Group connects you.",
            ),
            noRouteLines(members, "Test Group"),
        )
        assertTrue(noRouteLines(members.take(2), "Test Group").isEmpty())
    }

    @Test
    fun groups_left_are_listed_to_come_back_to() {
        val r = rejoinFrom(fixture("""{"group":"aa","name":"Test Group","members":2}"""))
        assertEquals(Rejoin(anId("aa"), "Test Group", 2), r)
        assertEquals("Groups you left", GROUPS_YOU_LEFT)
        assertEquals("Rejoin", REJOIN)
    }
}
