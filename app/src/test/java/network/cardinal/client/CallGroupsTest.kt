package network.cardinal.client

import java.util.Calendar
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Groups made for a call (D92-D94): what the window decides of them. */
class CallGroupsTest {
    private fun member(json: String) = memberFrom(fixture(json))
    private val you = member("""{"name":"You","id":"aa","you":true,"role":"owner"}""")
    private val bo = member("""{"name":"Bo","id":"b0","contact":true,"role":"member"}""")
    private val cy = member("""{"name":"Cy","id":"c0","contact":true,"role":"member"}""")
    private val di = member("""{"name":"Di","id":"d0","role":"member"}""")

    private fun group(id: String, at: Long?, how: String = "over") =
        CallGroup(anId(id), "x", at?.let { LastCall(how, it) }, person = groupFrom(fixture("""{"group":"$id","name":"x"}""")))

    @Test
    fun the_name_made_for_one_is_the_names_they_suggest_with_this_persons_first() {
        assertEquals("Maria, Bo, Cy", callGroupName("Maria", listOf("Bo", "Cy")))
        assertEquals("Maria, Bo, Cy, Di", callGroupName("Maria", listOf("Bo", "Cy", "Di")))
        // More than four people: the first three, and how many others.
        assertEquals("Maria, Bo, Cy and 2 others", callGroupName("Maria", listOf("Bo", "Cy", "Di", "Ed")))
    }

    @Test
    fun the_name_suggested_is_theirs_never_the_petname() {
        val petnamed = personFrom(fixture("""{"id":"b0","name":"Bobby","own":true,"suggested":"Bo"}"""))
        assertEquals("Bo", suggestedName(petnamed))
        val theirs = personFrom(fixture("""{"id":"b0","name":"Bo","own":false}"""))
        assertEquals("Bo", suggestedName(theirs))
        val unknown = personFrom(fixture("""{"id":"b0","name":"Bobby","own":true}"""))
        assertEquals(SOMEONE, suggestedName(unknown))
    }

    @Test
    fun a_call_group_is_shown_by_its_members_as_this_person_names_them() {
        assertEquals("Bo, Cy", callGroupShown(listOf(you, bo, cy)))
        assertEquals("Bo, Cy, Di", callGroupShown(listOf(you, bo, cy, di)))
        val ed = member("""{"name":"Ed","id":"e0"}""")
        assertEquals("Bo, Cy and 2 others", callGroupShown(listOf(you, bo, cy, di, ed)))
        // Who left is not shown.
        val left = member("""{"name":"Cy","id":"c0","left":true}""")
        assertEquals("Bo", callGroupShown(listOf(you, bo, left)))
        // Nobody else in it: shown by the name it holds, as on the Linux client.
        assertNull(callGroupShown(listOf(you)))
    }

    @Test
    fun the_call_group_found_is_of_exactly_these_people_and_this_person() {
        val a = group("01", 10) to listOf(you, bo, cy)
        val b = group("02", 20) to listOf(you, bo, cy, di)
        val c = group("03", 5) to listOf(you, bo, cy)
        assertEquals(anId("01"), findCallGroup(listOf(a, b, c), setOf(anId("b0"), anId("c0")))?.group)
        assertEquals(anId("02"), findCallGroup(listOf(a, b, c), setOf(anId("B0"), anId("c0"), anId("d0")))?.group)
        assertNull(findCallGroup(listOf(a, b, c), setOf(anId("b0"))))
        // Someone who left is not in it; and nor is a group this person left.
        val leftCy = member("""{"name":"Cy","id":"c0","left":true}""")
        assertEquals(anId("04"), findCallGroup(listOf(group("04", 1) to listOf(you, bo, leftCy)), setOf(anId("b0")))?.group)
        val youLeft = member("""{"name":"You","id":"aa","you":true,"left":true}""")
        assertNull(findCallGroup(listOf(group("05", 1) to listOf(youLeft, bo, cy)), setOf(anId("b0"), anId("c0"))))
        // One only offered is not one this person is in.
        val offered = CallGroup(anId("06"), "x", null, offer = Waiting(listOf("x"), emptyList()))
        assertNull(findCallGroup(listOf(offered to listOf(you, bo, cy)), setOf(anId("b0"), anId("c0"))))
    }

    @Test
    fun calls_are_listed_most_recent_first_with_none_here_last() {
        val all = listOf(group("01", null), group("02", 30), group("03", 50), group("04", null), group("05", 10))
        assertEquals(listOf(anId("03"), anId("02"), anId("05"), anId("01"), anId("04")), callsInOrder(all).map { it.group })
    }

    @Test
    fun a_row_says_how_and_when_its_last_call_ended() {
        val now = Date()
        val earlier = Calendar.getInstance().apply { time = now; add(Calendar.MINUTE, -1) }.timeInMillis
        assertEquals("Missed · " + whenShort(earlier, now), callRowLine(group("01", earlier, "missed"), "Bo", now))
        assertEquals("Declined · " + whenShort(earlier, now), callRowLine(group("01", earlier, "declined"), "Bo", now))
        assertEquals("Ended · " + whenShort(earlier, now), callRowLine(group("01", earlier, "over"), "Bo", now))
        assertEquals("No calls on this phone", callRowLine(group("01", null), "Bo"))
        // The Linux client's words for how a call ended.
        assertEquals("No answer", howEnded("not_answered"))
        assertEquals("They declined", howEnded("they_declined"))
        assertEquals("Cancelled", howEnded("cancelled"))
        val offer = CallGroup(anId("07"), "x", LastCall("missed", earlier), offer = Waiting(listOf("x"), emptyList()), from = "Ana")
        assertEquals("Missed group call from Ana", callRowLine(offer, "Bo, Cy", now))
        assertEquals("Ana added you to Bo, Cy.", callRowLine(offer.copy(lastCall = null), "Bo, Cy", now))
    }

    @Test
    fun the_last_call_is_read_from_groups() {
        val g = fixture("""{"last_call":{"how":"missed","at":1764000000000,"id":"ab"}}""")
        assertEquals(LastCall("missed", 1764000000000), lastCallFrom(g.optRec("last_call")))
        assertNull(lastCallFrom(g.optRec("nothing")))
    }

    @Test
    fun which_buttons_are_enabled_for_which_role() {
        assertTrue(mayAddPeople("owner"))
        assertTrue(mayAddPeople("admin"))
        assertFalse(mayAddPeople("member"))
        assertFalse(mayAddPeople("reader"))
        assertFalse(mayAddPeople(""))
        assertEquals("Only Ana and Bo can add people.", whoCanAdd(listOf("Ana", "Bo")))
        assertEquals("Only the people who look after this group can add people.", whoCanAdd(emptyList()))
        // Make admin: by the owner or an admin, of a member or a reader, never of oneself.
        assertTrue(mayMakeAdmin("owner", "member", false))
        assertTrue(mayMakeAdmin("admin", "reader", false))
        assertFalse(mayMakeAdmin("admin", "admin", false))
        assertFalse(mayMakeAdmin("member", "member", false))
        assertFalse(mayMakeAdmin("owner", "owner", false))
        assertFalse(mayMakeAdmin("owner", "member", true))
        // Lowering and taking out stay the owner's.
        assertEquals(emptyList<String>(), rolesOffered("admin", "admin"))
        assertTrue(mayTakeOut("owner", "admin", false))
        assertFalse(mayTakeOut("admin", "member", false))
        assertEquals("Ana · Owner", memberLabel(member("""{"name":"Ana","role":"owner"}""")))
        assertEquals("Bo · Admin", memberLabel(member("""{"name":"Bo","role":"admin"}""")))
    }

    @Test
    fun the_ringing_screen_is_headed_by_the_caller_and_says_group_call_with_the_others_and_who_looks_after_it() {
        val r = Ring("Ana, Bo", "Ana", listOf("Bo"), listOf("Ana", "Cy"), joins = false, reach = Reach())
        assertEquals("Ana", r.heading)
        assertEquals(listOf("Group call with Bo", "Looked after by Ana and Cy"), ringLines(r))
        // Where the service does not say who, the group heads it, and nobody is guessed.
        val unsaid = r.copy(caller = null, others = listOf("Ana", "Bo"))
        assertEquals("Ana, Bo", unsaid.heading)
        assertEquals(listOf("Group call with Ana and Bo", "Looked after by Ana and Cy"), ringLines(unsaid))
        // Nobody besides: just "Group call"; who looks after it is said though it is the caller.
        assertEquals(listOf("Group call", "Looked after by Ana"), ringLines(r.copy(others = emptyList(), admins = listOf("Ana"))))
        assertEquals(listOf("Answer" to null), ringAnswers(r))
    }

    @Test
    fun a_ring_that_joins_says_so_and_asks_about_the_always_on_device_only_where_told() {
        val r = Ring("Ana, Bo", "Ana", listOf("Bo"), listOf("Ana"), joins = true, reach = Reach())
        assertEquals("Answering adds you to this group.", ringLines(r).last())
        assertEquals(listOf("Answer" to null), ringAnswers(r))
        val asked = r.copy(reach = reachFrom(fixture("""{"ask":true,"who":["Bo"],"what":["1.2.3.4:5"]}""")))
        assertEquals(notConnected(listOf("Bo"), listOf("1.2.3.4:5")), ringLines(asked).last())
        assertEquals(listOf(ANSWER_SHARING to true, ANSWER_NOT_SHARING to false), ringAnswers(asked))
        assertEquals("Answer and share it", ANSWER_SHARING)
        assertEquals("Answer without sharing it", ANSWER_NOT_SHARING)
    }

    @Test
    fun a_missed_group_call_says_who_called_or_the_group() {
        assertEquals("Missed group call from Ana",
            missedRingLine(fixture("""{"group":"aa","caller":{"name":"Ana"}}"""), "Bo, Cy"))
        assertEquals("Missed group call in Bo, Cy", missedRingLine(fixture("""{"group":"aa"}"""), "Bo, Cy"))
        assertEquals("Missed call from Sam", missedRingLine(fixture("""{"who":"bb","group":null}"""), "Sam"))
    }

    @Test
    fun what_is_drawn_over_a_picture_reads_over_black_white_and_busy_pictures() {
        // Black, white, grey, and the colours of a busy test picture.
        val pictures = listOf(0xFF000000, 0xFFFFFFFF, 0xFF808080, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFF00, 0xFF00FFFF)
        for (p in pictures) {
            val back = overColour(OverPicture.BACKDROP, p)
            // Words, small ones too: 4.5 to 1 at least.
            assertTrue("words over $p", contrast(OverPicture.WORDS, back) >= 4.5)
            assertTrue("quiet words over $p", contrast(overColour(OverPicture.QUIET, back), back) >= 4.5)
            assertTrue("trouble over $p", contrast(OverPicture.TROUBLE, back) >= 4.5)
            // An icon on a button's face: 3 to 1 at least, as for any control.
            assertTrue("a lit button beside one that is not, over $p",
                contrast(OverPicture.WORDS, overColour(OverPicture.BUTTON, back)) >= 3.0 && contrast(OverPicture.LIT, OverPicture.WORDS) >= 4.5)
            assertTrue("icons over $p", contrast(OverPicture.WORDS, overColour(OverPicture.BUTTON, back)) >= 3.0)
            // And the backdrop is dark: light words, not dark ones, whatever the theme.
            assertTrue("dark backdrop over $p", luminance(back) < 0.1)
        }
        assertEquals(21.0, contrast(0xFFFFFFFF, 0xFF000000), 0.01)
    }

    @Test
    fun the_ring_notice_says_who_is_calling_over_group_call_and_the_group() {
        assertEquals("Ana is calling" to "Group call · Bo, Cy", ringNotice("Ana", "Bo, Cy"))
        assertEquals("Bo, Cy" to "Group call", ringNotice(null, "Bo, Cy"))
    }

    @Test
    fun what_adding_people_says_before_anything_is_done() {
        assertEquals(
            "A group call with Bo, Cy and Di is started, and this call ends. Everyone, Bo included, is rung and joins by answering.",
            widenSays("Bo", listOf("Cy", "Di")),
        )
        assertEquals("Add people to Bo, Cy?", addTitle("Bo, Cy"))
        assertEquals(
            "Dee can read what Bo, Cy already holds, its messages and files. They are rung into this call.",
            addSays(listOf("Dee"), "Bo, Cy"),
        )
        assertEquals("Make Bo an admin?", makeAdminTitle("Bo"))
        assertEquals(
            "An admin can add people to Walk, and so to its calls. Bo stays an admin unless the group is " +
                "replaced: this cannot be taken back otherwise.",
            makeAdminSays("Bo", "Walk"),
        )
        assertEquals("This replaces Walk for everyone, and a call under way in it ends.", replacesLine("Walk"))
        assertEquals("Walk is kept as a group.", keptLine("Walk"))
        assertEquals("Its messages go with it, on all your devices.", leavingCallGroupLine(true, false))
        assertEquals("Its messages and files go with it, on all your devices.", leavingCallGroupLine(true, true))
        assertNull(leavingCallGroupLine(false, false))
    }

    @Test
    fun the_new_requests_are_numbered_as_the_spec_says() {
        val make = request("group-create", "name" to "Maria, Bo", "people" to listOf(HexId("b0")), "for_call" to true)
        assertEquals("{0: 71, 1: \"Maria, Bo\", 2: [h'b0'], 3: 1}", Base.render(Base.decode(Api.encode(make))))
        val keep = request("group-set", "group" to HexId("aa"), "name" to "Walk", "for_call" to false)
        assertEquals("{0: 79, 1: h'aa', 2: \"Walk\", 4: 0}", Base.render(Base.decode(Api.encode(keep))))
        val ring = request("call-start", "group" to HexId("aa"), "ring" to listOf(HexId("b0")))
        assertEquals("{0: 101, 2: h'aa', 5: [h'b0']}", Base.render(Base.decode(Api.encode(ring))))
        val answer = request("call-answer", "reach" to false)
        assertEquals("{0: 102, 3: 0}", Base.render(Base.decode(Api.encode(answer))))
        // Answering a ring that joins a group says so.
        val joining = request("call-answer", "join" to true, "reach" to true)
        assertEquals("{0: 102, 3: 1, 4: 1}", Base.render(Base.decode(Api.encode(joining))))
    }
}
