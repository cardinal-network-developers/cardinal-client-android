package network.cardinal.client

import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deleting and leaving (D367), sharing or sending a copy, and a copy in a conversation (D368). */
class AskingTest {
    private val ben = ByteArray(8) { 2 }
    private val cy = ByteArray(8) { 3 }
    private val group = ByteArray(32) { 9 }
    private fun space(n: Int, name: String, group: Boolean? = null) = Made.appSpace(name, ByteArray(32) { n.toByte() }, group = group)

    @Test
    fun a_program_asks_to_delete_or_to_leave() {
        val alone = appQuestionFrom(Made.appQuestion("leave", 4, "Lists", spaceName = "Recipes", leaving = Made.leaving(alone = true))).leaving!!
        assertEquals("Delete Recipes?", alone.title)
        assertEquals("Delete", alone.yes)
        assertEquals("You can bring it back for 30 days.", alone.says)
        val q = appQuestionFrom(
            Made.appQuestion(
                "leave", 4, "Lists", spaceName = "Recipes", leaving = Made.leaving(alone = false, days = 1),
                chooseAdmins = listOf(Made.someone(ben, "Ben")), relayedFor = listOf(Made.relayed("Ben", ben, "Cy", cy)),
            ),
        )
        val l = q.leaving!!
        assertEquals("Leave Recipes?", l.title)
        assertEquals("The others keep it. You can come back for 1 day.", l.says)
        assertEquals(listOf(Someone(Id(ben), "Ben")), l.choose)
        assertEquals(listOf("Ben and Cy may lose touch with each other here."), l.mayLoseTouch)
        // The person was told who may lose touch, and says so again with the yes.
        val yes = leaveAnswer(q, l, listOf(Id(ben)))
        assertEquals(true, yes.anyway)
        assertEquals(1, yes.admins!!.size)
        val plain = leaveAnswer(q, alone, emptyList())
        assertNull(plain.anyway)
        assertNull(plain.admins)
    }

    @Test
    fun what_the_service_says_must_be_answered_first_is_asked_and_anything_else_is_a_reason() {
        val l = Leaving("Recipes", alone = true)
        assertNull(l.again(ServiceError("nobody is here")))
        val again = l.again(ServiceError("choose", chooseAdmins = listOf(Someone(Id(ben), "Ben"))))!!
        assertTrue(!again.alone && again.choose.size == 1)
        val warned = ServiceError("or leave anyway", relayedFor = listOf(RelayedFor("Ben", Id(ben), "Cy", Id(cy))))
        val told = again.again(warned)!!
        assertEquals(1, told.choose.size)
        assertEquals(1, told.relayed.size)
        // The same again is no new question: the service's words are said.
        assertNull(told.again(warned))
    }

    @Test
    fun a_share_may_be_a_copy_and_says_so() {
        val q = appQuestionFrom(
            Made.appQuestion(
                "share", 4, "Lists", spaceName = "Recipes", copy = Made.copyAsked("Recipes", "24 recipes"),
                spaces = listOf(space(1, "Ben"), space(9, "Family", group = true)),
            ),
        )
        assertEquals("Share Recipes", shareTitle(q))
        assertEquals(listOf("Ben", "Family (group)"), q.spaces.map(::placeToSend))
        assertEquals("24 recipes", holdsLine(q.copy!!.holds, q.copy!!.size))
        assertEquals("24 recipes · ${sizeWord(12_000_000)}", holdsLine("24 recipes", 12_000_000))
        assertNull(holdsLine(" ", 900))
        val yes = copyAnswer(q, Id(group))
        assertEquals(true, yes.copy)
        assertNull(yes.people)
        assertNull(yes.role)
        // Sharing says nothing of a copy.
        assertNull(appAnswer(q, true, people = listOf(Id(ben)), role = "writer").copy)
        val one = appQuestionFrom(
            Made.appQuestion("send-copy", 5, "Lists", spaceName = "Recipes", copy = Made.copyAsked("Bread", null, thing = true)),
        )
        assertEquals("Send a copy of Bread", shareTitle(one))
        // Asked for a copy alone, there is nothing to tell apart.
        assertNull(copyAnswer(one, Id(group)).copy)
    }

    @Test
    fun a_name_is_one_line_and_no_longer_than_it_may_be() {
        assertEquals("Bread and cakes", nameTyped("Bread and \n cakes"))
        assertEquals("Bread ", nameTyped("Bread "))
        // Counted as a person counts them, and none cut in half.
        assertEquals("🍞".repeat(LONGEST_NAME), nameTyped("🍞".repeat(LONGEST_NAME + 3)))
        // What a question is about is by the name it has now.
        val q = appQuestionFrom(Made.appQuestion("share", 4, "Lists", spaceName = "Baking", copy = Made.copyAsked("Recipes", null)))
        assertEquals("Share Baking", shareTitle(q))
    }

    @Test
    fun who_asks_is_named_as_the_phone_names_it() {
        val lists = "network.cardinal.look " + "ab".repeat(32)
        val q = appQuestionFrom(Made.appQuestion("share", 4, "Lists", program = lists))
        assertEquals("Asked by the app Lists (network.cardinal.look)", askedBy(q) { "Lists" })
        assertEquals("Asked by Calendar", askedBy(appQuestionFrom(Made.appQuestion("share", 4, "Calendar"))) { null })
    }

    private fun copy(text: String, c: Records.MessageCopy) = messageFrom(Made.message(text, ByteArray(16) { 5 }, copy = c)).copy!!

    @Test
    fun a_copy_offers_what_can_be_done_with_it() {
        val whole = copy("A copy of Recipes, 24 recipes", Made.copySent("Recipes", "24 recipes"))
        assertTrue(whole.says("A copy of Recipes, 24 recipes"))
        assertTrue(!whole.says("A copy of Recipes, as I promised"))
        assertEquals("A copy of Recipes", whole.title)
        assertEquals(CopyOffer.Keep, copyOffer(whole, mine = false))
        assertEquals(CopyOffer.Nothing, copyOffer(whole, mine = true))
        val dinners = space(1, "Dinners")
        val baking = space(2, "Baking")
        val one = copy("", Made.copySent("Bread", null, thing = true, places = listOf(dinners)))
        assertEquals("Dinners", (copyOffer(one, false) as CopyOffer.AddTo).at.name)
        val some = copy("", Made.copySent("Bread", null, thing = true, places = listOf(dinners, baking)))
        assertEquals(listOf("Dinners", "Baking"), (copyOffer(some, false) as CopyOffer.Which).of.map { it.name })
        assertEquals(CopyOffer.Keep, copyOffer(copy("", Made.copySent("Bread", null, thing = true)), false))
        val kept = copy("", Made.copySent("Bread", null, thing = true, kept = baking, places = listOf(dinners)))
        assertEquals("Baking", (copyOffer(kept, false) as CopyOffer.In).at.name)
        // Said to a screen reader too.
        assertEquals("In Baking.", copyCardSaid(kept, null, opens = true, from = "Ana"))
        assertEquals(
            "In Baking. It opens in the app Ana uses for it, once you have that app here.",
            copyCardSaid(kept, null, opens = false, from = "Ana"),
        )
        assertEquals("Fetching…", copyCardSaid(whole, Keeping.Fetching, opens = false, from = "Ana"))
        assertNull(copyCardSaid(whole, null, opens = false, from = "Ana"))
    }

    @Test
    fun why_a_copy_was_not_kept_is_said_in_plain_words() {
        assertEquals(
            Keeping.Failed("Not all of it is here yet. Try again when Ana is online."),
            notKept("not all of it is here, and nobody who has the rest is in touch right now", "Ana"),
        )
        assertEquals(Keeping.Damaged, notKept("this copy is malformed: a node twice", "Ana"))
        assertEquals(Keeping.Damaged, notKept("it cannot be kept: no such kind", "Ana"))
        assertEquals(Keeping.Failed("The disk is full."), notKept("the disk is full", "Ana"))
    }
}
