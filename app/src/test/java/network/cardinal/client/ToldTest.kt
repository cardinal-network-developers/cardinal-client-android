package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a window MUST tell (piece 2), in clients.md's words and the GTK window's (gtk2-2). */
class ToldTest {
    private fun bytes(b: Int, n: Int = 32) = ByteArray(n) { b.toByte() }

    @Test
    fun what_watch_tells_is_said_in_plain_words() {
        val ana = bytes(5, 8)
        val called = { id: Id -> if (id == Id(ana)) "Ana B." else null }
        assertEquals(Told("Saved as Robert.", card = false), toldOf(Records.Watch.Renamed(ana, "Robert", null), called))
        assertEquals(
            Told("Saved as Bo. Same name as Bo.", card = false),
            toldOf(Records.Watch.Renamed(ana, "Bo", listOf(Made.same("Bo", bytes(6, 8), "petname"))), called),
        )
        assertEquals(
            Told("Ana could not use your invitation.", card = true),
            toldOf(Records.Watch.InvitationRefused(ana, " ana could not use your invitation "), called),
        )
        assertNull(toldOf(Records.Watch.InvitationRefused(ana, "  "), called))
        // Events 6 and 7, which a window MUST tell: cards until OK, naming the person as the list does.
        val six = toldOf(Records.Watch.SpaceKeyRefused(ana, "Ana", bytes(9), 2), called)!!
        assertTrue(six.card)
        assertEquals(
            "One of Ana B.'s devices listed something this app refused, so what that device writes in some of " +
                "your conversations is not accepted here.",
            six.line,
        )
        val seven = toldOf(Records.Watch.MovedAtOnce(bytes(6, 8), "Bo"), called)!!
        assertEquals(
            "You and Bo both moved your conversation at once, in ways that don't fit together. Nothing changed: " +
                "either of you may move it again.",
            seven.line,
        )
        assertTrue(seven.card)
        // A change is not told in words.
        assertNull(toldOf(Records.Watch.Changed(3), called))
        // A told card's one answer sends nothing.
        val card = toldCard(seven.line)
        assertEquals(listOf(SEEN), card.answers.map { it.words })
        assertTrue(card.answers.single().requests.isEmpty())
    }

    @Test
    fun writes_waiting_and_secrets_on_a_disk_not_encrypted_are_told() {
        assertEquals("What you write waits until your recovery is settled.", writesWaitLine(" what you write waits until your recovery is settled"))
        assertNull(writesWaitLine(" "))
        assertNull(writesWaitLine(null))
        assertEquals(
            "This device's secrets are kept safe by the Secret Service." to false,
            secretsLine(Made.secrets(keyIn = "the Secret Service")),
        )
        // The service's "the app" is this app's key, from the Android Keystore (D147).
        assertEquals(
            "This device's secrets are kept safe by the Android Keystore." to false,
            secretsLine(Made.secrets(keyIn = "the app")),
        )
        assertEquals(
            "Cardinal Contact keeps this device's secrets in files only your account can read: no store answered. " +
                "The disk they are on is not encrypted: encrypting it protects them." to true,
            secretsLine(Made.secrets(why = "missing", whyWords = "no store answered", disk = "not encrypted")),
        )
        assertEquals(
            "Cardinal Contact keeps this device's secrets in files only your account can read, as you chose. " +
                "The disk they are on is encrypted." to false,
            secretsLine(Made.secrets(why = "chosen", disk = "encrypted")),
        )
        assertEquals(
            "Cardinal Contact keeps this device's secrets in files only your account can read, since it starts before " +
                "anyone signs in. Whether the disk they are on is encrypted is not known: encrypting it protects them." to true,
            secretsLine(Made.secrets(why = "starts at boot", disk = "unknown")),
        )
        assertNull(secretsLine(null))
    }

    @Test
    fun someone_contested_or_frozen_is_marked_and_the_service_says_why() {
        val ana = personFrom(Made.conversation("Ana", bytes(1, 8), untrusted = "two people hold Ana's recovery words", contested = true))
        assertEquals("Contested", ana.mark)
        assertEquals("Two people hold Ana's recovery words.", untrustedLine(ana.untrusted))
        val eve = personFrom(Made.conversation("Eve", bytes(2, 8), untrusted = "x", contested = true, frozen = true))
        assertEquals("Can no longer be trusted", eve.mark)
        val bo = personFrom(Made.conversation("Bo", bytes(3, 8)))
        assertNull(bo.mark)
        assertNull(untrustedLine(bo.untrusted))
        // D199 in D275's words, by what the list calls them.
        val id = ConversationId.with(Id(bytes(1, 8)))
        val contacts = Made.contacts(Made.contactMet("Ana Smith", bytes(1, 8), true), Made.contactMet("Bo", bytes(3, 8), null))
        assertEquals(
            "Ana's devices say the one you met was removed. Meet Ana again to talk.",
            metRemovedFrom(contacts, id, listOf(ana)),
        )
        assertNull(metRemovedFrom(contacts, ConversationId.with(Id(bytes(3, 8))), listOf(bo)))
        assertNull(metRemovedFrom(contacts, ConversationId.of(Id(bytes(1))), listOf(ana)))
    }

    @Test
    fun a_member_who_can_no_longer_be_trusted_is_said_as_clients_md_says() {
        val eve = frozenFrom(Made.frozen(bytes(7, 8), "Eve", added = listOf("Fay", "Gus")))
        assertEquals(listOf("Eve can no longer be trusted.", "They added Fay and Gus."), frozenLines(eve))
        assertTrue(offersTakeThemOut("owner", eve))
        assertFalse(offersTakeThemOut("admin", eve))
        val hal = frozenFrom(Made.frozen(bytes(8, 8), "Hal", owner = true))
        assertEquals(
            listOf("Hal can no longer be trusted. Nobody can take them out. Any of you can start again in a new group."),
            frozenLines(hal),
        )
        assertFalse(offersTakeThemOut("owner", hal))
        val g = groupFrom(Made.group("Choir", bytes(4), frozen = listOf(Made.frozen(bytes(7, 8), "Eve"))))
        assertEquals(listOf(FrozenShown(Id(bytes(7, 8)), "Eve", false)), g.trust.frozen)
    }

    @Test
    fun people_refused_in_a_group_are_counted_and_told_until_seen() {
        assertNull(refusedLine(0, "Choir"))
        assertEquals("1 person you refused is in Choir.", refusedLine(1, "Choir"))
        assertEquals("3 people you refused are in Choir.", refusedLine(3, "Choir"))
        val choir = bytes(4)
        val told = refusedAddedFrom(Made.group("Choir", choir, refused = 2, refusedAdded = 1_765_000_000_000))!!
        assertEquals(listOf("2 people you refused are in Choir."), told.lines)
        assertEquals(listOf(SEEN), told.answers.map { it.words })
        assertEquals(Asks.GroupRefusedSeen(group = Ref.Id(choir)), told.answers.single().ask)
        // Counted at least once where it says one was added; nothing once seen, or of a group ended here.
        assertEquals(listOf("1 person you refused is in Choir."), refusedAddedFrom(Made.group("Choir", choir, refusedAdded = 5))!!.lines)
        assertNull(refusedAddedFrom(Made.group("Choir", choir, refused = 2)))
        assertNull(refusedAddedFrom(Made.group("Choir", choir, refusedAdded = 5, ended = "you left")))
        // The count stays in the group's notes.
        val g = groupFrom(Made.group("Choir", choir, refused = 2))
        assertEquals(listOf("2 people you refused are in Choir."), groupTrustLines(g.name, g.trust, true))
        assertEquals(emptyList<String>(), groupTrustLines(g.name, g.trust, false))
    }

    @Test
    fun a_group_moved_by_someone_frozen_and_what_was_carried_are_said() {
        val g = groupFrom(
            Made.group("Orchard", bytes(4), moved = Made.moved("Hal"), movedByFrozen = true, carriedBy = "Hal"),
        )
        assertEquals(
            listOf(
                "Hal moved Orchard here, and can no longer be trusted.",
                "What Orchard held before you came was put here by Hal; your devices could not check it.",
            ),
            groupTrustLines(g.name, g.trust, true),
        )
        assertEquals("Its owner moved Orchard here, and can no longer be trusted.", movedByFrozenLine("Orchard", " "))
        assertEquals("Put here by Hal; your devices could not check it", carriedLine(g.trust.carriedBy))
        assertEquals("Put here by someone; your devices could not check it", carriedLine(null))
        assertTrue(messageFrom(Made.message("hello", bytes(9, 16), carried = true)).carried)
        assertFalse(messageFrom(Made.message("hello", bytes(9, 16))).carried)
    }

    @Test
    fun a_group_handed_on_is_offered_in_the_services_words() {
        val barn = bytes(4)
        val w = handedOnFrom(Made.offer("Barn", barn, handedOn = "Ana handed Barn on to Bo", was = bytes(3)))!!
        assertEquals(listOf("Ana handed Barn on to Bo."), w.lines)
        assertEquals(listOf(STAY_IN_IT, "No thanks"), w.answers.map { it.words })
        assertEquals(Asks.GroupJoin(group = Ref.Id(barn)), w.answers[0].ask)
        assertEquals(Asks.GroupDecline(group = Ref.Id(barn)), w.answers[1].ask)
        assertNull(handedOnFrom(Made.offer("Barn", barn)))
    }

    @Test
    fun nothing_told_uses_a_never_word() {
        val said = listOf(
            spaceKeyRefusedLine("Ana"), movedAtOnceLine("Ana"), metDeviceRemovedLine("Ana"),
            frozenLines(FrozenShown(Id(bytes(1, 8)), "Eve", true, listOf("Fay"))).joinToString(" "),
            movedByFrozenLine("Orchard", "Hal"), carriedByLine("Orchard", "Hal")!!, carriedLine("Hal"),
        )
        for (s in said) for (w in listOf(" key", "epoch", "identity", "session")) assertFalse("$w: $s", s.contains(w))
    }

    @Test
    fun locked_out_spaces_and_notices_say_which_and_since_when() {
        val now = java.util.Date(1_765_000_000_000)
        val choir = bytes(4, 8)
        val cards = lockedOutCards(
            listOf(Made.space(choir, "Choir", lockedOut = ByteArray(16), since = now.time), Made.space(bytes(5, 8), "Band")),
            now,
        )
        assertEquals(1, cards.size)
        assertEquals(
            listOf(
                "You can't read what is new in Choir since ${whenSaid(now.time, now)}: when someone last changed who " +
                    "can read it, you were left out. The others in it are told, and any of them can let you in again.",
                LOCKED_OUT_YOURSELF,
            ),
            cards[0].lines,
        )
        // Let everyone in again: refresh of that space, and only that, on the person's word.
        assertEquals(listOf(LET_IN_AGAIN), cards[0].answers.map { it.words })
        assertEquals(Asks.Refresh(space = Ref.Id(choir)), cards[0].answers[0].ask)
        assertEquals("Choir", cards[0].subject)

        val space = bytes(6)
        val may = lockedOutNoticeCard(
            Made.notice("Bo", "Choir", space, mayRotate = true, current = false, saidAt = now.time,
                startedByName = "Ana", startedAt = now.time), now,
        )
        assertEquals(
            listOf(
                "Bo can't read what is new in Choir, since ${whenSaid(now.time, now)}.",
                "Ana last changed who can read it, ${whenSaid(now.time, now)}.",
                "It has been changed again since.",
            ),
            may.lines,
        )
        assertEquals(Asks.Refresh(space = Ref.Id(space)), may.answers.single().ask)
        val not = lockedOutNoticeCard(Made.notice("Eve", "Choir", space, mayRotate = false, frozen = true, whyNot = "only a writer can"), now)
        assertEquals(
            listOf(
                "Eve can't read what is new in Choir.",
                "Eve can no longer be trusted, so letting everyone in again would leave them out as well.",
                "Only a writer can.",
            ),
            not.lines,
        )
        assertTrue(not.answers.isEmpty())
        assertEquals("Everyone in Choir can read it again.", letInLine("Choir", emptyList()))
        assertEquals("Everyone in Choir can read it again, but Eve.", letInLine("Choir", listOf("Eve")))
        assertEquals(
            listOf(
                "Eve and Hal can no longer be trusted, in Choir, which you own. Take them out: until then, whoever " +
                    "holds their devices can still write there.",
            ),
            succeedWithoutCards(listOf(Made.space(choir, "Choir", succeedWithout = listOf("Eve", "Hal")), Made.space(bytes(5, 8), "Band"))).map { it.line },
        )
    }

    @Test
    fun every_add_says_who_will_see_the_history_and_new_groups_ask_about_the_host() {
        assertEquals(
            "Bo and Cy, and anyone added later, will see Barn's whole history: its messages and files, current and deleted.",
            historyNote(listOf("Bo", "Cy"), "Barn", new = true),
        )
        assertEquals(
            "Whoever you add will see Choir's whole history: its messages and files, current and deleted.",
            historyNote(emptyList(), "Choir", new = false),
        )
        assertEquals(
            "Sharing your always-on device helps the people in Barn reach you when your other devices are off. They, " +
                "and anyone added later, can see its address.",
            shareWithNewGroup("Barn"),
        )
        // People by id where the list knows them; a group of the same name is not a person.
        val bo = Person("Bo", ConversationId.with(Id(bytes(2, 8))), true, false, 0, "")
        val boGroup = Person("Bo", ConversationId.of(Id(bytes(3))), true, false, 0, "")
        assertEquals(listOf(Ref.Id(bytes(2, 8)), Ref.Typed("Zed")), peopleRefs(listOf(boGroup, bo), listOf("Bo", "Zed")))
    }

    @Test
    fun a_recovery_under_way_is_told_on_every_device_with_object() {
        val g = Made.guardians(
            Made.recovery("amber river", 2, 0, inEffect = false, objected = false, pending = true),
            Made.recovery("blue stone", 1, 0, inEffect = false, objected = false, pending = false),
            Made.recovery("cold lake", 2, 2, inEffect = true, objected = false, pending = true),
        )
        val cards = recoveryAlerts(g)
        assertEquals(1, cards.size)
        assertEquals(
            listOf(
                "A recovery of you is under way. If this isn't you, object.",
                "Someone asked your guardians to recover who you are, on a new device that shows \u201camber river\u201d: " +
                    "2 of them agreed, 0 confirmed.",
            ),
            cards[0].lines,
        )
        assertEquals(Asks.GuardiansObject(fingerprint = "amber river"), cards[0].answers.single().ask)
        // Once objected it stays, saying so, with nothing to press.
        val objected = recoveryAlerts(Made.guardians(Made.recovery("amber river", 2, 0, inEffect = false, objected = true, pending = true)))
        assertEquals(OBJECTED, objected.single().lines.last())
        assertTrue(objected.single().answers.isEmpty())
    }

    @Test
    fun an_introduction_says_each_name_with_whose_it_is() {
        fun line(i: Records.Introduction) = introductionFrom(i).line
        assertEquals("Carol would like you to meet Ben.", line(Made.introduction("Carol", "Ben")))
        assertEquals(
            "Carol would like you to meet Robert from accounting, who calls themselves \u201cBob\u201d.",
            line(Made.introduction("Carol", "Robert from accounting", selfGiven = "Bob")),
        )
        // The 2 line's introducer gives no claim unless they say one: then only the name they give themselves.
        assertEquals("Lea would like you to meet \u201cKim\u201d.", line(Made.introduction("Lea", "", selfGiven = "Kim")))
        assertEquals("Lea would like you to meet someone.", line(Made.introduction("Lea", " ")))
        assertEquals("Carol would like you to meet Ben.", line(Made.introduction("Carol", "Ben", selfGiven = "ben")))
        assertEquals(
            "Carol introduced you to Robert, who calls themselves \u201cBob\u201d, and they said yes.",
            line(Made.introduction("Carol", "Robert", selfGiven = "Bob", kind = "introduced")),
        )
        assertEquals("Carol introduced you to Ben, who said yes.", line(Made.introduction("Carol", "Ben", kind = "introduced")))
        // D257, in D282's words: someone already a contact wants to reach the person again.
        val again = introductionFrom(Made.introduction("Carol", "Ana", contact = true, contactName = "Mum", contactOwn = true))
        assertEquals("Carol says Ana wants to reach you again. This is your contact Mum.", again.line)
        assertEquals("Meet again", again.yes)
        assertEquals(
            "Carol says \u201cAna\u201d wants to reach you again. This is your contact \u201cAna\u201d.",
            line(Made.introduction("Carol", "", selfGiven = "Ana", contact = true, contactName = "Ana", contactOwn = false)),
        )
    }

    @Test
    fun a_group_is_handed_on_started_fresh_and_who_was_not_added_is_said() {
        val barn = bytes(4)
        val bo = bytes(2, 8)
        val asked = groupFrom(Made.group("Barn", barn, role = "owner", askedTakeOn = listOf("Bo" to bo), notAdded = listOf("Dee" to bytes(3, 8))))
        assertEquals(listOf(Id(bo) to "Bo"), asked.trust.askedTakeOn)
        assertEquals(listOf("Dee" to Id(bytes(3, 8))), asked.trust.notAdded)
        assertEquals("Bo hasn't taken it on yet.", notTakenOnYet("Bo"))
        assertEquals(
            "You added Dee to Barn just as it moved on, so they aren't in it now. Add them again, or leave them out.",
            notAddedLine("Dee", "Barn"),
        )
        assertEquals("Hand Barn on to Bo?", handOnTitle("Barn", "Bo"))
        val m = Member(Id(bo), "Bo", null, false, true, false)
        assertTrue(mayHandOn("owner", m, emptyList()))
        assertFalse(mayHandOn("admin", m, emptyList()))
        assertFalse(mayHandOn("owner", m.copy(you = true), emptyList()))
        assertFalse(mayHandOn("owner", m, listOf(FrozenShown(Id(bo), "Bo", false))))
        val card = takeOnFrom(Made.group("Barn", barn, takeOn = "Ana"))!!
        assertEquals(listOf("Ana wants to hand Barn to you. You would look after it. Take it on?"), card.lines)
        assertEquals(listOf(Asks.GroupTakeOn(group = Ref.Id(barn), yes = true), Asks.GroupTakeOn(group = Ref.Id(barn), yes = false)), card.answers.map { it.ask })
        assertNull(takeOnFrom(Made.group("Barn", barn)))
        assertEquals("Started Barn fresh. What was deleted was left behind.", startedFreshLine("Barn"))
    }

    @Test
    fun a_request_to_introduce_stands_as_the_service_says() {
        val open = requestFrom(Made.request("Ana", "Mom", "Jane Smith", own = true, contact = true))
        assertEquals(listOf("Ana asks to meet Mom, in Choir.", "That is your contact Jane Smith."), open.lines)
        assertEquals(listOf("Introduce them", "No thanks"), open.answers.map { it.words })
        val notContact = requestFrom(Made.request("Ana", "Bob", "Bob", own = false, contact = false, group = null))
        assertEquals(
            listOf("Ana asks you to put them back in touch with Bob.", "That is \u201cBob\u201d, who is not your contact, so you cannot introduce them."),
            notContact.lines,
        )
        assertEquals(listOf("No thanks"), notContact.answers.map { it.words })
        val asked = requestFrom(Made.request("Ana", "Mom", "Jane", own = true, contact = true, introduced = true))
        assertEquals("You asked Jane whether to meet Ana. This waits for their answer.", asked.lines.last())
        assertTrue(asked.answers.isEmpty())
        val no = requestFrom(Made.request("Ana", "Mom", "Jane", own = true, contact = true, introduced = true, refused = true))
        assertEquals("Jane said no.", no.lines.last())
        assertEquals(listOf("No thanks"), no.answers.map { it.words })
    }

    @Test
    fun storage_names_the_journal_by_its_kind() {
        assertEquals("Your journal", usageFrom(Made.usage("3f2a19", "journal")).name)
        assertEquals("Choir", usageFrom(Made.usage("Choir", "other")).name)
        assertEquals("A space", usageFrom(Made.usage("", null)).name)
    }

    @Test
    fun rejoining_says_whether_the_always_on_device_is_shared() {
        assertEquals("You are back in Choir.", rejoinedLine("Choir", null, null))
        assertEquals("You are back in Choir. Your always-on device is still shared with Choir.", rejoinedLine("Choir", true, false))
        assertEquals("You are back in Choir. Your always-on device is not shared with Choir.", rejoinedLine("Choir", false, null))
        assertEquals(
            "You are back in Choir. Your always-on device cannot be reached right now. It will be shared with Choir when it can.",
            rejoinedLine("Choir", true, true),
        )
    }

    @Test
    fun a_group_says_whether_introductions_asked_for_are_made_unasked() {
        assertEquals(true, groupFrom(Made.group("Choir", bytes(4), introduceUnasked = true)).introduceUnasked)
        assertEquals(false, groupFrom(Made.group("Choir", bytes(4), introduceUnasked = false)).introduceUnasked)
        assertNull(groupFrom(Made.group("Choir", bytes(4))).introduceUnasked)
        assertEquals("Introduce people who ask to meet", INTRODUCE_UNASKED)
    }

    @Test
    fun a_member_contested_or_frozen_is_said_beside_them() {
        assertNull(memberUntrusted(false, false, "x"))
        assertEquals("Contested. Two people hold Eve's recovery words.", memberUntrusted(false, true, "two people hold Eve's recovery words"))
        assertEquals("Can no longer be trusted", memberUntrusted(true, true, null))
    }

    @Test
    fun a_group_message_says_who_wrote_it_by_its_author() {
        val bo1 = Member(Id(bytes(1, 8)), "Bo", null, false, true, false)
        val bo2 = Member(Id(bytes(2, 8)), "Bo (Choir)", null, false, false, false)
        val m = messageFrom(Made.message("hi", bytes(9, 16))).copy(from = "Bo", author = Id(bytes(2, 8)))
        assertEquals("Bo (Choir)", writerName(m, listOf(bo1, bo2)))
        assertEquals("Bo", writerName(m.copy(author = null), listOf(bo1, bo2)))
        assertEquals("Bo", writerName(m.copy(author = Id(bytes(3, 8))), listOf(bo1, bo2)))
        // Runs break where the author changes, though the name is the same.
        assertFalse(sameRun(m, m.copy(author = Id(bytes(1, 8)))))
    }
}
