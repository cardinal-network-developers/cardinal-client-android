package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A message the owner of a group took down (D335): who may, what is shown where it stood, and that nothing tells of it. */
class TakenDownTest {
    private fun id(n: Int) = ByteArray(16) { n.toByte() }
    private val ana = Member(Id(ByteArray(32) { 1 }), "Ana", null, you = false, contact = true, admin = true, role = "owner")
    private val me = Member(Id(ByteArray(32) { 2 }), "Me", null, you = true, contact = false, admin = false)
    private val gone = messageFrom(Made.takenDown("Bo", id(1)))

    @Test
    fun where_it_stood_everyone_reads_who_removed_whose() {
        assertTrue(gone.takenDown)
        val mine = messageFrom(Made.takenDown("Me", id(1), mine = true))
        assertEquals("The group's owner removed a message from Bo", takenDownLine(gone, listOf(ana, me), "member", false))
        assertEquals("The group's owner removed a message from you", takenDownLine(mine, listOf(ana, me), "member", false))
        assertEquals("You removed a message from Bo", takenDownLine(gone, listOf(ana.copy(you = true)), "owner", false))
        // Handed to them: who took it down is not known.
        assertEquals("The group's owner removed a message from Bo", takenDownLine(gone, listOf(ana.copy(you = true)), "owner", true))
        assertEquals("Replying to a message that was removed", replyingTo(gone, "Bo"))
    }

    @Test
    fun only_the_owner_takes_down_and_only_what_someone_else_wrote() {
        val theirs = messageFrom(Made.message("hello", id(2)))
        assertTrue(mayTakeDown(theirs, group = true, myRole = "owner"))
        assertFalse(mayTakeDown(theirs, group = true, myRole = "admin"))
        assertFalse(mayTakeDown(theirs, group = false, myRole = "owner"))
        assertFalse(mayTakeDown(theirs.copy(mine = true), group = true, myRole = "owner"))
        assertFalse(mayTakeDown(gone, group = true, myRole = "owner"))
    }

    @Test
    fun it_is_a_line_of_its_own_and_no_notification_tells_of_it() {
        val before = messageFrom(Made.message("one", id(2))).copy(time = 1)
        val after = before.copy(id = Id(id(3)), time = 9)
        val rows = timeline(listOf(before, gone.copy(from = before.from), after).map { ChatItem.Said(it) }).filterIsInstance<Row.Said>()
        assertEquals(listOf(true, true, true), rows.map { it.first && it.last })
        val said = saidOf(listOf(Made.message("one", id(2)), Made.takenDown("Bo", id(1))))
        assertEquals(listOf("one"), noticeLines(said, 1).map { it.text })
    }
}
