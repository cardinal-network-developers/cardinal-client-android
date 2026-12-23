package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A program is asked about once (D366). */
class OneQuestionTest {
    private fun bytes(n: Int, size: Int = 32) = ByteArray(size) { n.toByte() }
    private fun space(n: Int, name: String, given: Boolean? = null) = Made.appSpace(name, bytes(n), given)
    private fun question(vararg apps: Records.AskedApplication) = appQuestionFrom(
        Made.appQuestion(Records.AppQuestion.ASKS_APPLICATIONS, 4, "Lists", applications = apps.toList()),
    )

    @Test
    fun everything_is_ticked_at_first_and_of_one_that_has_some_those() {
        val q = question(
            Made.asked("Chores", "What is to be done. "),
            Made.asked("Recipes", "To cook.", space(1, "Baking"), space(2, "")),
        )
        assertEquals("What is to be done.", q.applications[0].sentence)
        assertNull(haveAlready(q, q.applications[0]))
        assertEquals("You have 2 already.", haveAlready(q, q.applications[1]))
        val said = q.copy(what = "Lists wants to keep your things in Cardinal. You have 2 already.", applications = q.applications.drop(1))
        assertNull("the sentence says it of the only one", haveAlready(said, said.applications[0]))
        val c = choicesAsked(q)
        assertEquals(listOf("Recipes"), c.of.map { it.first })
        assertEquals(listOf("Baking" to true, UNNAMED_SPACE to true), c.of[0].second.map { it.name to it.on })
        val more = question(Made.asked("Recipes", "", space(1, "Baking", true), space(2, "Soups")))
        assertEquals(listOf(true, false), more.applications[0].spaces.map { it.on })
        // None ticked is an empty list; everything names none.
        assertEquals(emptyList<Any>(), allowAnswer(q, emptyList()).spaces)
        assertNull(allowAnswer(q, null).spaces)
        assertEquals(1, allowAnswer(q, listOf(Id(bytes(1)))).spaces!!.size)
        assertNull(appAnswer(q, false).spaces)
    }

    @Test
    fun a_program_is_listed_once_with_how_much_it_has_and_may_be_changed() {
        val two = arrayOf(space(1, "Baking", true), space(2, "Soups", false))
        val reply = Made.approvals(
            listOf(Made.refused(bytes(5, 16), "Chores")),
            Made.allowed(bytes(1, 16), "Recipes", true, *two, device = "Laptop"),
            Made.allowed(bytes(2, 16), "Recipes", false, *two),
            Made.allowed(bytes(3, 16), "Shopping", true, revoked = true),
            Made.approval(bytes(6, 16), "Lists", "Baking", bytes(1), under = bytes(2, 16)),
            Made.approval(bytes(7, 16), "Old", "Kitchen", bytes(9)),
        )
        assertTrue(asksOnce(reply))
        assertFalse(asksOnce(Made.approvals(null)))
        val shown = programsShown(reply)
        assertEquals(listOf("on this phone", "on Laptop"), shown.map { it.on })
        assertEquals(
            listOf(
                "You said no, and it does not ask any more.",
                "Can see and change Baking, and what it starts itself.",
                "Has nothing of yours in it.",
            ),
            shown[0].apps.map(::allowedLine),
        )
        assertEquals(listOf("Not allowed", "Only those chosen", "Off"), shown[0].apps.map { it.allowed.word })
        assertEquals("Can see and change everything of yours in it, now and later.", allowedLine(shown[1].apps[0]))
        // One from before stands by itself; one that goes with an application's row does not.
        assertEquals(listOf("Kitchen"), oneAtATime(reply).map { it.covers })
        assertEquals("You have nothing in Chores yet. Lists gets only what it starts itself.", choicesSet(shown[0], shown[0].apps[0]).says)
        // Each once, but what was joined from somebody, which is listed as that.
        assertEquals(listOf("Baking", "Soups"), yoursOf(shown, emptyList()).map { it.name })
        val joined = TakenSpace(Id(bytes(8, 16)), Id(bytes(1)), "Baking", null, emptyList())
        assertEquals(listOf("Soups"), yoursOf(shown, listOf(joined)).map { it.name })
        assertEquals(2, yoursOf(shown, listOf(joined.copy(left = true))).size)
        val none = Asks.ApprovalSet(id = shown[0].apps[1].id.ref, spaces = emptyList())
        assertNull(none.all)
        assertEquals(0, none.spaces!!.size)
    }
}
