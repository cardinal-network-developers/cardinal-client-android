package network.cardinal.client

import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
