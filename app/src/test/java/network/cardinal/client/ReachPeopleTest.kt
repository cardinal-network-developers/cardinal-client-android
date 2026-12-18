package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Test

/** Recovery's step 6, Reach your people, in the GTK window's words (gtk2-4). */
class ReachPeopleTest {
    private fun bytes(b: Int) = ByteArray(8) { b.toByte() }

    @Test
    fun reach_your_people_lists_every_contact_with_the_device_that_recorded_them() {
        val c = Made.contacts(
            Made.contactToReach("Dee", bytes(1), unreached = true, addedBy = "Laptop"),
            Made.contactToReach("Eve", bytes(2), unreached = true),
            Made.contactToReach("Fay", bytes(3), unreached = true, addedBy = "Laptop", refused = true),
            Made.contactToReach("Bo", bytes(4), unreached = null),
        )
        assertEquals(
            listOf(
                ToReach(Id(bytes(1)), "Dee", "Recorded by your Laptop"),
                ToReach(Id(bytes(2)), "Eve", "Recorded by a device of yours whose name is not known"),
            ),
            toReach(c),
        )
        assertEquals(listOf(Id(bytes(4)) to "Bo"), backInTouch(c))
        assertEquals("Getting back: Reach your people (2 people left).", gettingBackLine(2))
        assertEquals("Getting back: Reach your people (1 person left).", gettingBackLine(1))
        assertEquals("Asked Bo to put you back in touch with Dee.", askedLine("Bo", "Dee"))
    }
}
