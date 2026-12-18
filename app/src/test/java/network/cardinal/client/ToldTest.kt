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
            "This device's secrets are kept safe by Android Keystore." to false,
            secretsLine(Made.secrets(keyIn = "Android Keystore")),
        )
        assertEquals(
            "Cardinal keeps this device's secrets in files only your account can read: no store answered. " +
                "The disk they are on is not encrypted: encrypting it protects them." to true,
            secretsLine(Made.secrets(why = "missing", whyWords = "no store answered", disk = "not encrypted")),
        )
        assertEquals(
            "Cardinal keeps this device's secrets in files only your account can read, as you chose. " +
                "The disk they are on is encrypted." to false,
            secretsLine(Made.secrets(why = "chosen", disk = "encrypted")),
        )
        assertEquals(
            "Cardinal keeps this device's secrets in files only your account can read, since it starts before " +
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
}
