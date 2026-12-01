package network.cardinal.client

import java.util.Calendar
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A conversation as drawn: day lines, runs, and one item per message for a screen reader. */
class TimelineTest {
    private val now: Date = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, 24, 15, 0, 0)
    }.time
    private fun at(daysAgo: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        time = now
        add(Calendar.DAY_OF_YEAR, -daysAgo)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }.timeInMillis

    private fun said(id: String, mine: Boolean, time: Long?, from: String? = null) =
        ChatItem.Said(Message(anId(id), mine, id, time, if (mine) "sent" else null, from = from))

    @Test
    fun aDayLineComesBeforeEachDaysFirstMessage() {
        val rows = timeline(
            listOf(said("a", false, at(1, 9)), said("b", false, at(0, 9)), said("c", true, at(0, 10))),
            now,
        )
        assertEquals(listOf("day", anId("a"), "day", anId("b"), anId("c")), rows.map { if (it is Row.Day) "day" else it.key })
        assertEquals(listOf("Yesterday", "Today"), rows.filterIsInstance<Row.Day>().map { it.label })
    }

    @Test
    fun aRunIsOneSendersMessagesWithinFiveMinutes() {
        val rows = timeline(
            listOf(
                said("a", false, at(0, 9, 0)),
                said("b", false, at(0, 9, 4)),
                said("c", false, at(0, 9, 20)),
                said("d", true, at(0, 9, 21)),
                said("e", true, null),
            ),
            now,
        ).filterIsInstance<Row.Said>()
        assertEquals(listOf(true, false, true, true, false), rows.map { it.first })
        assertEquals(listOf(false, true, true, false, true), rows.map { it.last })
    }

    @Test
    fun inAGroupEachSenderHasTheirOwnRun() {
        val rows = timeline(
            listOf(said("a", false, at(0, 9), "Bo"), said("b", false, at(0, 9, 1), "Cy")),
            now,
        ).filterIsInstance<Row.Said>()
        assertTrue(rows.all { it.first && it.last })
    }

    @Test
    fun timesAreShort() {
        assertEquals("Yesterday", whenShort(at(1, 9), now))
        assertEquals(clockOf(at(0, 9)), whenShort(at(0, 9), now))
        assertEquals(false, whenShort(at(3, 9), now).contains(":"))
        assertEquals("Today", dayLabel(at(0, 1), now))
    }

    @Test
    fun aMessageIsOneItemForAScreenReader() {
        val m = Message(anId("x"), false, "Great!", at(0, 11, 52), null)
        assertEquals("Sam, ${clockOf(at(0, 11, 52))}: Great!", messageSaid(m, "Sam"))
        val mine = Message(anId("y"), true, "See you", at(0, 12), "read")
        assertEquals("You, ${clockOf(at(0, 12))}: See you. Read.", messageSaid(mine, "Sam"))
        val waiting = Message(anId("z"), true, "hello", null, "waiting")
        assertEquals("You: hello. Waiting for Sam.", messageSaid(waiting, "Sam"))
    }
}
