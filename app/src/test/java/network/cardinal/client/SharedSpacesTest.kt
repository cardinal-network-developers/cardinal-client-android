package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spaces of applications: offered, joined, shared and left, and going back to the app that asked. */
class SharedSpacesTest {
    private val space = ByteArray(32) { 7 }
    private val offer = spaceOfferFrom(
        Made.appOffer(space, "Family shopping", "Ben", "Shopping list", " What to buy, ticked off by whoever gets it. "),
    )

    @Test
    fun an_offer_says_who_shares_what_and_in_which_application() {
        assertEquals(
            listOf("Ben shared Family shopping with you, in Shopping list.", "What to buy, ticked off by whoever gets it."),
            spaceOfferLines(offer),
        )
        assertEquals("Ben shared Family shopping with you, in Shopping list", spaceOfferNotice(offer))
        val plain = spaceOfferFrom(Made.appOffer(space, "Choir dates", "Ben", " "))
        assertEquals(listOf("Ben shared Choir dates with you."), spaceOfferLines(plain))
        // Named as its application is, it is said once.
        val same = spaceOfferFrom(Made.appOffer(space, "Shopping list", "Ben", "Shopping List"))
        assertEquals(listOf("Ben shared Shopping list with you."), spaceOfferLines(same))
        val handed = spaceOfferFrom(Made.appOffer(space, "Choir dates", "Ben", "Calendar", handedOn = "Ben handed Choir dates to you"))
        assertEquals(listOf("Ben handed Choir dates to you. In Calendar."), spaceOfferLines(handed))
    }

    @Test
    fun it_is_joined_or_not_and_asks_of_an_always_on_device_only_where_there_is_one() {
        val card = spaceOfferCard(offer, emptyList(), appHere = true)
        assertEquals(listOf("Join", "No thanks"), card.answers.map { it.words })
        assertNull((card.answers[0].ask as Asks.AppJoin).reach)
        assertTrue(card.answers[1].ask is Asks.AppDecline)
        val asked = spaceOfferCard(offer, listOf("203.0.113.7:4433"), appHere = true)
        assertEquals(listOf(JOIN_SHARING, JOIN_NOT_SHARING, "No thanks"), asked.answers.map { it.words })
        assertEquals(listOf(true, false), asked.answers.take(2).map { (it.ask as Asks.AppJoin).reach })
        assertTrue(asked.lines.last().endsWith("can see its address, 203.0.113.7:4433."))
    }

    @Test
    fun with_no_app_for_it_here_the_card_says_so_and_still_joins() {
        val card = spaceOfferCard(offer, emptyList(), appHere = false)
        assertTrue(card.lines.last().startsWith("No app on this phone shows things like this (Shopping list) yet. You can join now"))
        assertEquals("Join", card.yes)
        assertEquals("You joined Family shopping. It is in Lists now.", joinedLine("Family shopping", listOf("Lists")))
        assertEquals(
            "You joined Family shopping, on all your devices. To see it, open the app Ben uses for it, putting it on this phone first if it is not here. " +
                "Family shopping is there already, so there is nothing to start.",
            joinedNoApp("Family shopping", "Ben"),
        )
        assertTrue(joinedNoApp("Family shopping", null).contains("open the app it was shared from, putting it"))
    }

    @Test
    fun what_was_joined_says_which_apps_have_it() {
        val given = TakenSpace(Id(ByteArray(16)), offer.space, "Family shopping", "Shopping list", listOf("Lists"))
        assertEquals("Shopping list. Given to Lists on this phone.", takenLine(given))
        assertEquals("Shopping list. No app on this phone has it yet.", takenLine(given.copy(programs = emptyList())))
        assertEquals("Revoked: no app is given it.", takenLine(given.copy(application = null, revoked = true)))
    }

    @Test
    fun its_owner_asks_the_person_to_look_after_it() {
        val card = spaceTakeOnFrom(Made.appTaken(space, "Kitchen", takeOnFrom = "Ben", ownerLeaves = true))!!
        assertEquals(listOf("Ben wants to hand Kitchen to you and step out of it. You would look after it. Take it on?"), card.lines)
        assertEquals(listOf("Take it on", "No thanks"), card.answers.map { it.words })
        assertEquals(listOf(true, false), card.answers.map { (it.ask as Asks.AppTakeOn).yes })
        assertEquals("Kitchen", card.subject)
        val stays = spaceTakeOnFrom(Made.appTaken(space, "Kitchen", takeOnFrom = "Ben"))!!
        assertEquals(listOf("Ben wants to hand Kitchen to you. You would look after it. Take it on?"), stays.lines)
        assertNull(spaceTakeOnFrom(Made.appTaken(space, "Kitchen")))
        assertNull(spaceTakeOnFrom(Made.appTaken(space, "Kitchen", left = true, takeOnFrom = "Ben")))
        assertEquals("You said no to taking Kitchen on.", tookOnLine("Kitchen", false))
        assertTrue(tookOnLine("Kitchen", true).startsWith("You are taking Kitchen on."))
    }

    private fun member(name: String, n: Int, role: String = "writer", you: Boolean = false, left: Boolean = false) = Member(
        id = Id(ByteArray(8) { n.toByte() }), name = name, shown = null, you = you, contact = !you,
        admin = role == "owner" || role == "admin", left = left, role = role,
    )

    @Test
    fun leaving_from_settings_is_the_question_a_program_asks() {
        val me = member("You", 1, "owner", you = true)
        val alone = leavingOf("Shopping", listOf(me, member("Kit", 4, left = true)), Made.leaving(alone = true, ended = true))
        assertEquals("Delete Shopping?", alone.title)
        assertEquals("It ended for you, and this deletes what you kept to read. You can bring it back for 30 days.", alone.says)
        assertTrue(alone.choose.isEmpty())
        // Its owner, with nobody else who could add anyone, says who looks after it.
        val both = leavingOf("Shopping", listOf(me, member("Ben", 2), member("Cy", 3)), Made.leaving(alone = false))
        assertEquals("Leave Shopping?", both.title)
        assertEquals("The others keep it. You can come back for 30 days.", both.says)
        assertEquals(listOf("Ben", "Cy"), both.choose.map { it.name })
        assertTrue(leavingOf("Shopping", listOf(me, member("Ben", 2, "admin")), Made.leaving(alone = false)).choose.isEmpty())
        val theirs = leavingOf("Shopping", listOf(member("You", 1, you = true), member("Ben", 2, "owner")), Made.leaving(alone = false, ask = listOf("Ben", "Cy")))
        assertEquals("The others keep it. To come back, Ben or Cy would have to add you again.", theirs.says)
        assertTrue(!theirs.alone && theirs.choose.isEmpty())
        assertEquals("You deleted Shopping. It is under Recently deleted.", leftLine(alone, emptyList()))
        assertEquals("You left Shopping. It is under Recently deleted.", leftLine(both, emptyList()))
        assertEquals("Ben looks after it now", leftLine(both, listOf("Ben")))
        assertEquals("Ben and Cy look after it now", lookAfterLine(listOf("Ben", "Cy")))
    }

    @Test
    fun only_the_app_that_asked_and_brought_this_up_is_gone_back_to() {
        val lists = "network.cardinal.look " + "ab".repeat(32)
        assertEquals("network.cardinal.look", backTo(lists, "network.cardinal.look", emptyList()))
        // Brought up by the launcher, by another app, or by nothing since it left the screen.
        assertNull(backTo(lists, "com.android.launcher3", emptyList()))
        assertNull(backTo(lists, null, emptyList()))
        // A program of this app's own is no app to go to.
        assertNull(backTo("/data/app/lib/libcalendar_a.so", "network.cardinal.look", emptyList()))
        // More is asked still.
        val more = appQuestionFrom(Made.appQuestion(Records.AppQuestion.ASKS_NEW_SPACE, 4, "Lists"))
        assertNull(backTo(lists, "network.cardinal.look", listOf(more)))
    }

    @Test
    fun a_question_to_start_something_is_titled_by_its_name() {
        val q = appQuestionFrom(Made.appQuestion(Records.AppQuestion.ASKS_NEW_SPACE, 4, "Lists", spaceName = "Recipes"))
        assertEquals("Start “Recipes”?", questionTitle(q))
        assertEquals("Whoever you share it with will see its whole history, current and deleted.", shareHistoryNote(emptyList(), null))
        assertEquals("Ben will see Shopping's whole history, current and deleted.", shareHistoryNote(listOf("Ben"), "Shopping"))
    }

    @Test
    fun approvals_of_a_space_left_are_not_under_the_start_of_an_id() {
        val a = approvalFrom(Made.approval(ByteArray(16), "Lists", offer.space.hex.take(16), space))
        assertEquals(NOT_IN_IT, heading(ApprovedSpace(a.covers, a.space, listOf(a))))
        val named = ApprovedSpace("Shopping", a.space, listOf(a), mine = true)
        assertEquals("Shopping", heading(named))
        // Those left are together, after the rest.
        val left = ApprovedSpace(a.covers, a.space, listOf(a))
        assertEquals(listOf(1, 2), leftLast(listOf(left, named, left)).map { it.approvals.size })
    }
}
