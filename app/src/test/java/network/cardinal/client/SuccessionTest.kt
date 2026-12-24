package network.cardinal.client

import org.json.JSONObject
import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuccessionTest {
    private fun group(json: String) = groupFrom(fixture(JSONObject(json)))

    @Test
    fun a_group_says_how_it_moved_on_ended_or_holds_back() {
        val choir = group(
            """{"group":"bb","name":"Choir","members":2,"was":"aa","ended":null,"held_back":2,"not_posted":1,
            "moved":{"by":"Ana","at":1700000000000,"taken_out":["Bo"],"roles":[]},
            "did_not_stand":["cc"],"did_not_stand_changes":[{"group":"cc","taken_out":["Cy"],"roles":[]}]}""",
        )
        val club = group(
            """{"group":"dd","name":"Club","members":3,"was":null,"ended":"you were left out of what took its place",
            "held_back":0,"not_posted":0,"moved":null,"did_not_stand":[],"did_not_stand_changes":[]}""",
        )
        val band = group("""{"group":"ee","name":"Band","members":3}""")
        assertEquals(anId("aa"), choir.moves.was)
        assertTrue(choir.open && !club.open && band.open)
        assertEquals(
            "Ana moved Choir on: Bo was taken out of it. It carries on here with what it had.",
            movedLine(choir.name, choir.moves),
        )
        // What the successor did not carry, to send again (D106).
        assertEquals("2 things you wrote were not carried into Choir when it moved on.", heldBackLine(choir.name, choir.moves))
        assertEquals(
            "1 thing you wrote was not carried into Choir when it moved on, and your role in it no longer lets you " +
                "send it again.",
            notPostedLine(choir.name, choir.moves),
        )
        // One who may write there: it is what they changed that is missing.
        assertEquals(
            "2 things you wrote were not carried into Choir when it moved on, and can't be sent again: they changed " +
                "things of somebody else's that aren't there.",
            notPostedLine(choir.name, choir.moves.copy(notPosted = 2, writes = true)),
        )
        assertEquals(
            "A change you made to who is in Choir, taking Cy out, did not take: another change was made at the " +
                "same time, and that one stands. Look at who is in it now, and make it again if you still want to.",
            didNotStandLine(choir.name, choir.moves),
        )
        assertEquals("2 people", presenceLine(choir))
        // Ended: why, in the service's words, and kept to read.
        assertEquals(
            "Club has ended: you were left out of what took its place. What was written here until then stays, " +
                "to read. Nothing new can be written here.",
            endedLine(club.name, club.moves),
        )
        assertEquals("Ended", presenceLine(club))
        assertNull(movedLine(club.name, club.moves))
        assertEquals(listOf(endedLine(club.name, club.moves)), quietLines(club.name, club.moves))
        // A service that says none of it says nothing.
        assertTrue(quietLines(band.name, band.moves).isEmpty())
        assertNull(heldBackLine(band.name, band.moves))
        // A group that ended holds nothing back to post.
        val endedHolding = club.moves.copy(heldBack = 1, notPosted = 1)
        assertNull(heldBackLine("Club", endedHolding))
        assertNull(notPostedLine("Club", endedHolding))
        val one = band.moves.copy(heldBack = 1, didNotStand = listOf(anId("a"), anId("b")))
        assertEquals("1 thing you wrote was not carried into Band when it moved on.", heldBackLine("Band", one))
        // A service that gives only the ids still says how many.
        assertTrue(didNotStandLine("Band", one)!!.startsWith("2 changes you made to who is in Band did not take"))
        for (line in quietLines(choir.name, choir.moves) + listOfNotNull(heldBackLine(choir.name, choir.moves))) {
            for (word in listOf("space", "succe", "key", "epoch", "identity")) {
                assertFalse(line, word in line.lowercase())
            }
        }
    }

    @Test
    fun how_it_moved_is_said_until_seen_and_not_to_whoever_moved_it() {
        val roles = group(
            """{"group":"bb","name":"Choir","was":"aa","moved":{"by":"Ana","at":1,"taken_out":[],
            "roles":[{"name":"You","from":"member","to":"reader"},{"name":"Cy","from":"member","to":"admin"}]}}""",
        )
        assertEquals(
            "Ana moved Choir on: you are now a reader and Cy is now an admin. It carries on here with what it had.",
            movedLine(roles.name, roles.moves),
        )
        // Seen, or a week gone: the service says no more of it.
        val seen = group("""{"group":"bb","name":"Choir","was":"aa","moved":null}""")
        assertNull(movedLine(seen.name, seen.moves))
        // Whoever moved it needs no note of that.
        val mine = group("""{"group":"bb","name":"Choir","was":"aa","moved":{"by":"You","taken_out":["Bo"],"roles":[]}}""")
        assertNull(movedLine(mine.name, mine.moves))
        // Unless another of their devices handed it on, and nothing of theirs keeps it yet: their Yes keeps it.
        val other = group(
            """{"group":"bb","name":"Garden club","was":"aa","confirm":["aa"],
            "moved":{"by":"You","device":"phone","taken_out":[],"roles":[],"handed_to":"Bo"}}""",
        )
        assertEquals(listOf(anId("aa")), other.moves.confirm)
        assertEquals("Your phone handed Garden club to Bo. Was this you?", movedLine(other.name, other.moves))
        // Every hand-on awaiting the person's word is shown, oldest first, and the Yes names exactly those.
        val pending = group(
            """{"group":"dd","name":"Garden club","confirm":["cc","aa"],
            "moved":{"by":"You","taken_out":[],"roles":[],"handed_to":"Cy"},
            "to_confirm":[
              {"group":"cc","to":"dd","by":"You","taken_out":[],"roles":[],"handed_to":"Cy"},
              {"group":"aa","to":"cc","by":"You","device":"Ana's phone","taken_out":[],"roles":[],"handed_to":"Bo"}]}""",
        )
        assertEquals(listOf(anId("cc"), anId("aa")), pending.moves.toConfirm.map { it.left })
        assertEquals(anId("dd"), pending.moves.toConfirm[0].to)
        assertEquals(
            "Your phone handed Garden club to Bo. Another of your devices handed Garden club to Cy. Was this you?",
            movedLine(pending.name, pending.moves),
        )
        assertEquals(listOf(anId("cc") to anId("dd"), anId("aa") to anId("cc")), movesShown(pending.moves))
        val yes = confirmAsk(pending.id, movesShown(pending.moves))
        assertEquals(listOf(anId("cc"), anId("aa")), yes.moves!!.map(::Id))
        assertEquals(listOf(anId("dd"), anId("cc")), yes.to!!.map(::Id))
        // A service that lists no moves to confirm: the earlier groups it lists.
        assertEquals(listOf(anId("aa") to null), movesShown(other.moves))
        assertNull(confirmAsk(other.id, movesShown(other.moves)).to)
        assertEquals(emptyList<Pair<Id, Id?>>(), movesShown(group("""{"group":"bb","name":"Choir"}""").moves))
        // A hand-on someone else made, once followed.
        val handed = group("""{"group":"bb","name":"Choir","was":"aa","moved":{"by":"Ana","taken_out":[],"roles":[],"handed_to":"Bo"}}""")
        assertEquals("Ana handed Choir to Bo. It carries on here with what it had.", movedLine(handed.name, handed.moves))
        // A record that says nothing of what changed says what moving on is.
        val bare = group("""{"group":"bb","name":"Choir","was":"aa","moved":{"by":"Ana","taken_out":[],"roles":[]}}""")
        assertEquals(
            "Ana moved Choir on: its owner took someone out of it, or changed what someone may do there. It " +
                "carries on here with what it had.",
            movedLine(bare.name, bare.moves),
        )
        val two = group(
            """{"group":"bb","name":"Choir","was":"aa","moved":{"by":"Ana","taken_out":["Bo","Di"],"roles":[]}}""",
        )
        assertTrue(movedLine(two.name, two.moves)!!.startsWith("Ana moved Choir on: Bo and Di were taken out of it."))
        val lost = group(
            """{"group":"bb","name":"Choir","did_not_stand":["x","y"],"did_not_stand_changes":[
            {"group":"x","taken_out":["Bo"],"roles":[]},{"group":"y","taken_out":[],"roles":[{"name":"Cy","from":"member","to":"reader"}]}]}""",
        )
        assertTrue(
            didNotStandLine(lost.name, lost.moves)!!
                .startsWith("2 changes you made to who is in Choir, taking Bo out and making Cy a reader, did not take"),
        )
    }

    @Test
    fun a_group_open_under_its_old_id_is_found_under_its_new_one() {
        val list = listOf(
            group("""{"group":"bb","name":"Choir","was":"aa"}"""),
            group("""{"group":"cc","name":"Band"}"""),
        )
        assertEquals(aChat("g:bb"), movedTo(list, aChat("g:aa")))
        assertNull(movedTo(list, aChat("g:bb")))
        assertNull(movedTo(list, aChat("g:zz")))
        assertNull(movedTo(list, aChat("someone")))
    }

    @Test
    fun a_group_listed_no_more_is_gone_and_one_moved_on_or_not_listed_yet_is_not() {
        val before = listOf(group("""{"group":"aa","name":"Choir"}"""), group("""{"group":"cc","name":"Band"}"""))
        val now = listOf(group("""{"group":"bb","name":"Choir","was":"aa"}"""))
        assertTrue(groupGone(before, now, aChat("g:cc")))
        assertFalse(groupGone(before, now, aChat("g:aa")))
        assertFalse(groupGone(before, now, aChat("g:dd")))
        assertFalse(groupGone(before, before, aChat("g:cc")))
    }

    @Test
    fun roles_offered_are_the_ones_this_person_may_give() {
        assertEquals(listOf("reader", "member", "admin"), rolesOffered("owner", "member"))
        assertEquals(listOf("reader", "member", "admin"), rolesOffered("owner", "admin"))
        assertTrue(rolesOffered("owner", "owner").isEmpty())
        assertTrue(rolesOffered("owner", "taken out").isEmpty())
        assertEquals(listOf("member", "admin"), rolesOffered("admin", "reader"))
        assertEquals(listOf("admin"), rolesOffered("admin", "member"))
        assertTrue(rolesOffered("admin", "admin").isEmpty())
        assertTrue(rolesOffered("member", "reader").isEmpty())
        assertTrue(rolesOffered("", "member").isEmpty())
        assertTrue(mayTakeOut("owner", "admin", false))
        assertFalse(mayTakeOut("owner", "owner", true))
        assertFalse(mayTakeOut("owner", "taken out", false))
        assertFalse(mayTakeOut("admin", "member", false))
        assertEquals("Reader", roleName("reader"))
        assertEquals("You can read Choir, and not write in it.", readerLine("Choir"))
        assertEquals("Bo is now a reader in Choir.", roleChangedLine("Bo", "reader", "Choir"))
        assertEquals("Bo is now an admin in Choir.", roleChangedLine("Bo", "admin", "Choir"))
        assertEquals("Take Bo out of Choir?", takeOutTitle("Bo", "Choir"))
        assertEquals(
            "Choir carries on without Bo, for everyone else. Bo keeps what they already have from it, and will not " +
                "see anything new. They are told the group ended for them.",
            takeOutSays("Bo", "Choir"),
        )
        assertEquals("Bo is out of Choir. It carries on without them.", takenOutLine("Bo", "Choir"))
    }

    @Test
    fun members_taken_out_are_shown_as_such_and_roles_beside_names() {
        val all = listOf(
            memberFrom(fixture("""{"name":"You","you":true,"role":"reader"}""")),
            memberFrom(fixture("""{"name":"Ana","role":"owner"}""")),
            memberFrom(fixture("""{"name":"Cy","role":"member","left":true}""")),
            memberFrom(fixture("""{"name":"Bo","role":"taken out","taken_out":true,"left":true}""")),
        )
        assertEquals(listOf("You", "Ana"), membersShown(all).map { it.name })
        assertEquals("Taken out of the group: Bo", takenOutMembersLine(all))
        // Someone taken out has not left of their own accord.
        assertEquals("Left the group: Cy", leftLine(all))
        assertNull(takenOutMembersLine(membersShown(all)))
        assertEquals("You · Reader", memberLabel(all[0]))
        // Who looks after a group: Owner, Admin, beside a member's name (clients.md).
        assertEquals("Ana · Owner", memberLabel(all[1]))
        assertEquals("reader", roleIn(all, Moves()))
        // Nothing may be done in a group that ended for this person.
        assertEquals("", roleIn(all, Moves(ended = "you were left out")))
    }

    @Test
    fun a_change_kept_after_a_recovery_says_what_it_did_and_what_undo_does() {
        val kept = keptChangesFrom(
            fixture(JSONObject(
                """{"under_way":false,"kept_changes":[
                {"to":"bb","group":"aa","name":"Choir","by":"You","at":null,"device":"Ana's laptop","taken_out":["Bo"],
                 "roles":[],"handed_to":null,"can_undo":true,"undone":null,"undo":"Undo moves Choir on again: it adds back Bo."},
                {"to":"dd","group":"cc","name":"Club","by":"You","at":null,"device":null,"taken_out":[],
                 "roles":[{"name":"Cy","from":"member","to":"owner"}],"handed_to":"Cy","can_undo":false,"undone":null,
                 "undo":"Undo cannot take Club back: it was handed on to Cy, who holds it now. Only they can hand it back."},
                {"to":"ff","group":"ee","name":"Garden","by":"You","device":"Ana's phone","taken_out":["Di"],"roles":[],
                 "can_undo":true,"undone":"99","undo":"Undo moves Garden on again: it adds back Di."},
                {"group":"gg","name":"No id"}]}""",
            )),
        )
        assertEquals(listOf(anId("bb"), anId("dd"), anId("ff")), kept.map { it.to })
        assertEquals("Your lost laptop removed Bo from Choir.", keptChangeLine(kept[0]))
        assertTrue(kept[0].canUndo)
        assertEquals("Undo moves Choir on again: it adds back Bo.", kept[0].undo)
        assertEquals("A device you lost handed Club to Cy.", keptChangeLine(kept[1]))
        assertFalse(kept[1].canUndo)
        // One undone is not offered again.
        assertTrue(kept[2].undone)
        assertFalse(kept[2].canUndo)
        assertEquals(
            "What a device you lost changed in your groups. Undo any of it that wasn't you.",
            KEPT_CHANGES_HEADING,
        )
        assertEquals(emptyList<KeptChange>(), keptChangesFrom(fixture("""{"under_way":false}""")))
    }

    @Test
    fun a_lost_devices_change_that_fell_is_said_by_the_device() {
        val g = groupFrom(
            Made.groupFell(
                "Garden club", ByteArray(32) { 4 },
                listOf(
                    Made.change(listOf("Cy"), "Phone", lost = true),
                    Made.change(emptyList(), "Phone", lost = true, roles = listOf(Triple("Bo", "member", "admin"))),
                    Made.change(listOf("Dee"), "Laptop", lost = null),
                ),
            ),
        )
        assertEquals(
            listOf(
                "Your lost Phone removed Cy from Garden club. That was undone.",
                "Your lost Phone made Bo an admin in Garden club. That was undone.",
            ),
            g.moves.fell.map { it.line },
        )
        assertTrue(g.moves.fell.none { it.waits || it.handedTo != null })
        // The one change not of a lost device is said as before, alone.
        val lines = quietLines(g.name, g.moves)
        assertEquals(3, lines.size)
        assertEquals(
            "A change you made to who is in Garden club, taking Dee out, did not take: another change was made at " +
                "the same time, and that one stands. Look at who is in it now, and make it again if you still want to.",
            lines[0],
        )
    }

    @Test
    fun a_lost_devices_change_waits_for_the_review_and_its_hand_on_for_a_yes() {
        val to = ByteArray(32) { 5 }
        val g = groupFrom(
            Made.groupFell(
                "Garden club", ByteArray(32) { 4 },
                listOf(
                    Made.change(listOf("Cy"), "Ana's phone", lost = true, waits = true),
                    Made.change(emptyList(), "Ana's phone", lost = true, handedTo = "Bo", to = to),
                ),
            ),
        )
        assertEquals(
            listOf(
                Fallen("Your lost phone removed Cy from Garden club, and the group waits for you to say so.", waits = true),
                Fallen("Your lost phone handed Garden club to Bo. That was undone. Was it you?", handedTo = Id(to)),
            ),
            g.moves.fell,
        )
    }

    @Test
    fun whom_a_lost_device_added_is_said_with_what_can_be_done() {
        val kept = keptMembersFrom(
            listOf(
                Made.keptMember("Family", "Cy", mine = true, device = "Ana's phone"),
                Made.keptMember("Choir", "Dee", role = "admin", owner = "Bo", device = "Ana's phone"),
                Made.keptMember("Club", "Eve"),
            ),
        )
        assertEquals("Your lost phone added Cy to Family. Take them out, if this wasn't you.", keptMemberLine(kept[0]))
        assertEquals(
            "Your lost phone added Dee to Choir, as an admin. If this wasn't you, ask Bo to take them out.",
            keptMemberLine(kept[1]),
        )
        assertEquals("A device you lost added Eve to Club. Nobody can take them out.", keptMemberLine(kept[2]))
        // OK names exactly those shown, and no change.
        val seen = keptMembersAsk(kept.take(1))
        assertNull(seen.to)
        assertEquals(listOf(kept[0].space to kept[0].who), seen.members!!.map { Id(it.space) to Id(it.who) })
    }
}
