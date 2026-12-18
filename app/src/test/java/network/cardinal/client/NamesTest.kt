package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Names (piece 5): whose each name is, and the same-name warning, in the GTK window's words (gtk2-5). */
class NamesTest {
    private fun bytes(b: Int, n: Int = 8) = ByteArray(n) { b.toByte() }

    @Test
    fun the_same_name_warning_says_whose_each_name_is() {
        assertNull(sameNameLine(null))
        assertNull(sameNameLine(emptyList()))
        val choir = Person("Choir", ConversationId.of(Id(bytes(9, 32))), true, false, 0, "")
        val carol = Person("Carol", ConversationId.with(Id(bytes(7))), true, false, 0, "")
        val same = listOf(
            Made.same("Bo", bytes(1), "petname"),
            Made.same("Bo", bytes(1), "self-given"),
            Made.same("Bo", bytes(2), "self-given"),
            Made.same("Bobby", bytes(3), "past-self-given"),
            Made.same("Bo", bytes(4), "group", group = bytes(9, 32)),
            Made.same("Bo", bytes(5), "introducer", introducer = bytes(7)),
            Made.same("Bo", bytes(6), "passed-on", introducer = bytes(7)),
        )
        assertEquals(
            "Same name as Bo, \u201cBo\u201d, \u201cBobby\u201d, as they called themselves before, Bo, as Choir calls them, " +
                "Bo, as Carol calls them and \u201cBo\u201d, as Carol passed it on",
            sameNameLine(same, sameBy(listOf(choir, carol))),
        )
        assertEquals("Same name as \u201cBo\u201d.", sameNameSaid(listOf(Made.same("Bo", bytes(2), "self-given"))))
    }

    @Test
    fun a_contact_made_says_whose_name_was_kept() {
        assertEquals("Connected.", connectedLine("Sam", null, null, null))
        assertEquals("Connected. They call themselves \u201cSam\u201d.", connectedLine("Sam", false, "Sam", null))
        assertEquals("Connected. Saved as Samuel. They call themselves \u201cSam\u201d.", connectedLine("Samuel", true, "Sam", null))
        assertEquals("Connected. Saved as Sam.", connectedLine("Sam", true, "sam", null))
        assertEquals(
            "Connected. They call themselves \u201cBo\u201d. Same name as Bo.",
            connectedLine("Bo", false, "Bo", listOf(Made.same("Bo", bytes(1), "petname"))),
        )
        assertEquals("You introduce them as Rob.", publicNameLine(" Rob "))
        assertEquals("You introduce them by the name they give themselves.", publicNameLine(""))
    }

    @Test
    fun beneath_a_name_of_the_persons_own_is_the_one_they_give_themselves() {
        val p = Person("Samuel", ConversationId.with(Id(bytes(1))), true, false, 0, "", own = true, suggested = "Sam")
        assertEquals("Calls themselves \u201cSam\u201d", callsThemselves(p))
        assertNull(callsThemselves(p.copy(suggested = "samuel")))
        assertNull(callsThemselves(p.copy(own = false)))
        assertNull(callsThemselves(p.copy(suggested = null)))
    }

    @Test
    fun the_names_sheet_says_whose_each_name_is() {
        val n = Made.names(
            "Robert", "Rob", "Bob",
            past = listOf("Bobby" to 1_700_000_000_000, "Bob" to 1_765_000_000_000),
            introducedAs = listOf("Carol" to "Robert from accounting"),
            groups = listOf("Garden club" to "Robert H.", "Choir" to null),
        )
        assertEquals(
            listOf(
                NameLine("Saved as", "Robert"),
                NameLine("Introduce as", "Rob"),
                NameLine("Calls themselves", "\u201cBob\u201d"),
                NameLine("Before", "Called themselves \u201cBobby\u201d until D1765000000000"),
                NameLine("Introduced as", "Carol calls them Robert from accounting"),
                NameLine("Seen in", "Garden club calls them Robert H."),
                NameLine("Seen in", "In Choir"),
            ),
            namesLines(n) { "D$it" },
        )
    }

    @Test
    fun the_persons_own_name_leads_plain_and_theirs_in_quotation_marks() {
        val p = Person("Sam", ConversationId.with(Id(bytes(1))), true, false, 0, "", own = false, suggested = "Sam B.")
        assertEquals("\u201cSam B.\u201d", listLead(p))
        assertEquals("\u201cSam\u201d", listLead(p.copy(suggested = null)))
        assertEquals("Samuel", listLead(p.copy(name = "Samuel", own = true)))
        assertEquals("Choir", listLead(Person("Choir", ConversationId.of(Id(bytes(2, 32))), true, false, 0, "", own = false)))
    }

    @Test
    fun people_seen_are_said_by_where_they_were_seen() {
        val eve = seenShown(Made.seen("Eve", own = false, notContact = true, seenIn = listOf("Choir" to "Eve R."), heard = listOf("Eve" to "hello"))) { "D$it" }
        assertEquals("\u201cEve\u201d", eve.lead)
        assertEquals(false, eve.contact)
        assertEquals(listOf("In Choir, as Eve R.", "Called themselves \u201cEve\u201d, when you met, D1"), eve.lines)
        val bo = seenShown(Made.seen("Bo", own = true, notContact = null))
        assertEquals("Bo", bo.lead)
        assertEquals(true, bo.contact)
        val someone = seenShown(Made.seen("Robert H.", own = false, notContact = true, seenIn = listOf("Garden club" to null)))
        assertEquals("Robert H.", someone.lead)
        assertEquals(listOf("In Garden club"), someone.lines)
    }

    @Test
    fun an_introduction_warns_of_a_name_another_shares() {
        val i = Made.introduction("Carol", "Bo", same = listOf(Made.same("Bo", bytes(1), "petname")))
        assertEquals(listOf("Carol would like you to meet Bo.", "Same name as Bo"), introductionFrom(i).lines)
    }

    @Test
    fun a_member_leads_as_clients_md_says() {
        val m = Member(Id(bytes(1)), "Robert", "Robert H.", false, true, false)
        assertEquals("Robert", memberLead(m.copy(own = true, suggested = "Bob")))
        assertEquals("Rob", memberLead(m.copy(publicName = "Rob")))
        assertEquals("\u201cBob\u201d", memberLead(m.copy(own = false, suggested = "Bob")))
        val stranger = m.copy(contact = false)
        assertEquals("\u201cBob\u201d", memberLead(stranger.copy(suggested = "Bob")))
        assertEquals("Robert H.", memberLead(stranger))
        assertEquals("Robert H. \u00b7 Admin", memberLabel(stranger.copy(role = "admin")))
    }
}
