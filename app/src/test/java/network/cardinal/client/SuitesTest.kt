package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Test

/** Suites and moved conversations (piece 7), in the GTK window's words (gtk2-7). */
class SuitesTest {
    private fun bytes(b: Int, n: Int = 32) = ByteArray(n) { b.toByte() }

    @Test
    fun a_suite_is_said_and_a_move_asked_first() {
        assertEquals("Suite 2. Signed in a way that holds against quantum computers too.", suiteLine(2))
        assertEquals("Suite 9", suiteLine(9))
        val (title, body) = moveQuestion("Bo", group = false, to = 2)
        assertEquals("Move Bo to suite 2?", title)
        assertEquals(
            "Your conversation with Bo moves to suite 2. Signed in a way that holds against quantum computers too. " +
                "Bo's devices move with it once they hear from yours, if their app has suite 2; otherwise nothing " +
                "changes. What you wrote before stays above a line, as it was.",
            body,
        )
        assertEquals("Moved to suite 2. It is told to Bo once your devices can reach theirs.", movedToLine("Bo", false, 2, sent = false))
        assertEquals("Choir moved to suite 2.", movedToLine("Choir", true, 2, null))
    }

    @Test
    fun a_moved_conversation_shows_where_its_parts_meet() {
        val now = java.util.Date(1_765_000_000_000)
        val first = bytes(9, 16)
        val parts = listOf(Made.part(1, null, now.time), Made.part(2, first, null), Made.part(2, null, null))
        val d = partDividers(parts, now)
        assertEquals(2, d.size)
        assertEquals(
            PartDivider(
                Id(first),
                "Moved from suite 1 to suite 2. Signed in a way that holds against quantum computers too.",
                "Anything that reached the conversation above after ${whenSaid(now.time, now)} is not shown.",
            ),
            d[0],
        )
        assertEquals(PartDivider(null, "Moved to suite 2. Signed in a way that holds against quantum computers too.", null), d[1])
        assertEquals(emptyList<PartDivider>(), partDividers(parts.take(1), now))
        // Among the rows: the first above the message it comes before, the one with nothing yet after the last.
        val m1 = messageFrom(Made.message("old", bytes(8, 16)))
        val m2 = messageFrom(Made.message("new", first))
        val rows = withParts(listOf(Row.Said(m1, true, true), Row.Said(m2, true, true)), d)
        assertEquals(listOf("said", "part", "said", "part"), rows.map { if (it is Row.Part) "part" else "said" })
        // Two dividers alike, with nothing shown after either, are keyed apart.
        val alike = withParts(emptyList(), listOf(PartDivider(null, "Moved.", null), PartDivider(null, "Moved.", null)))
        assertEquals(2, alike.map { it.key }.toSet().size)
    }
}
