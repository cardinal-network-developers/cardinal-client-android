package network.cardinal.client

import kotlinx.coroutines.runBlocking
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

/** People far apart: what an invitation says of where it works, waiting for someone to be on, and a contact's help to come back. */
class FarAwayTest {
    private fun reach(asked: Boolean = false, through: String? = null, could: String? = null, nearby: Boolean? = null) =
        invitationReach(Made.invited("cardinal:abc", through, could, nearby), asked)

    @Test
    fun an_invitation_says_where_it_works() {
        // This person's own device can be reached: nothing is said.
        assertEquals(emptyList<String>(), invitationReachLines(reach()))
        assertEquals(listOf(WORKS_NEARBY), invitationReachLines(reach(nearby = true)))
        assertEquals(
            listOf(
                WORKS_NEARBY,
                "Ben's always-on device can bring them to you from anywhere. Whoever you send this to can see its address.",
            ),
            invitationReachLines(reach(nearby = true, could = "Ben")),
        )
        assertEquals(
            listOf("This works from anywhere, through Ben's always-on device."),
            invitationReachLines(reach(asked = true, through = "Ben")),
        )
    }

    @Test
    fun a_yes_that_could_not_be_done_is_said_and_no_dead_end() {
        val said = invitationReachLines(reach(asked = true, nearby = true, could = "Ben"))
        assertEquals(NOT_FAR_NOW, said.last())
        assertEquals(WORKS_NEARBY, said.first())
        assertEquals(listOf(WORKS_NEARBY, NOT_FAR_NOW), invitationReachLines(reach(asked = true, nearby = true)))
    }

    private val nobody = ServiceError("none of their devices is on now", Records.STATUS_NOBODY_ON)

    /** Runs [untilSomeoneIsOn] over [answers] in order, null being the yes: what came, asks, and times it was said to wait. */
    private fun looks(answers: List<Exception?>): Triple<Result<String>, Int, Int> {
        var asked = 0
        var waits = 0
        val r = runCatching {
            runBlocking {
                untilSomeoneIsOn({ waits++ }, pause = {}) {
                    answers[asked++]?.let { throw it }
                    "yes"
                }
            }
        }
        return Triple(r, asked, waits)
    }

    @Test
    fun it_waits_while_nobody_is_on_and_goes_on_when_someone_is() {
        val (r, asked, waits) = looks(listOf(nobody, nobody, nobody, null))
        assertEquals("yes", r.getOrNull())
        assertEquals(4, asked)
        assertTrue(waits > 0)
    }

    @Test
    fun another_error_ends_it_at_once_where_it_has_not_waited() {
        val no = ServiceError("this invitation was used")
        val (r, asked, waits) = looks(listOf(no, null))
        assertSame(no, r.exceptionOrNull())
        assertEquals(1, asked)
        assertEquals(0, waits)
        assertTrue(looks(listOf(IOException("gone"), null)).first.exceptionOrNull() is IOException)
    }

    @Test
    fun once_waiting_it_bears_a_network_lost_for_a_while_and_gives_up_after_five() {
        val no = ServiceError("no network")
        val gone = IOException("gone")
        assertEquals("yes", looks(listOf(nobody, no, gone, no, gone, null)).first.getOrNull())
        // Nobody on starts the count again.
        assertEquals("yes", looks(listOf(nobody, no, no, no, no, nobody, no, no, no, no, null)).first.getOrNull())
        val (r, asked) = looks(listOf(nobody, no, no, no, no, no, null))
        assertSame(no, r.exceptionOrNull())
        assertEquals(6, asked)
    }

    @Test
    fun leaving_the_page_or_stop_ends_the_waiting_and_the_code() {
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        val show = model.substringAfter("fun show(next: Screen) {").substringBefore("refresh()")
        assertTrue(show.contains("stopLooking()"))
        assertTrue(show.contains("if (next != screen) endHelp()"))
        assertTrue(model.substringAfter("override fun onCleared() {").substringBefore("super.").contains("endHelp()"))
        val page = File("src/main/java/network/cardinal/client/Places.kt").readText()
            .substringAfter("fun UseInvitationPage(").substringBefore("\n}\n")
        assertTrue(page.contains("NobodyOn { app.stopLooking() }"))
    }

    @Test
    fun a_yes_for_people_far_away_is_never_carried_to_another_invitation() {
        val page = File("src/main/java/network/cardinal/client/Places.kt").readText()
            .substringAfter("fun InvitePage(").substringBefore("\n}\n")
        assertEquals(1, Regex("fromAfar").findAll(page).count())
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        assertTrue(model.contains("fromAfar: Boolean = false) = act {"))
    }

    @Test
    fun helping_someone_come_back_warns_first_and_says_where_the_code_works() {
        val id = ByteArray(16) { 7 }
        val far = helpCode(Made.helpBack("cardinal:help", id, "Ana", "Ben"))
        assertEquals(Id(id), far.id)
        assertEquals("This works from anywhere, through Ben.", helpBackReach(far))
        val near = helpCode(Made.helpBack("cardinal:help", id, "Ana"))
        assertNull(near.through)
        assertEquals(
            "$WORKS_NEARBY If Ana is far away, someone else they know may be able to help.",
            helpBackReach(near),
        )
        assertEquals(
            "Do this only if you are sure it is Ana, in person or by voice. Whoever uses this code with Ana's 24 words becomes Ana here.",
            helpBackWarning("Ana"),
        )
        assertTrue(helpBackMessage(near).endsWith("\n\ncardinal:help"))
    }
}
