package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A hosting offer as a card in the conversation with the host, from what `hosting` says. */
class HostCardsTest {
    private val sam = "aabbccdd00112233"
    private val me = "ffeeddcc00112233"

    /** One entry of `hosting`, as the node gives it (0.1.24): times, place, and how it ended. */
    private fun entry(
        mine: Boolean = false,
        accepted: Boolean = false,
        ended: Boolean = false,
        declined: Boolean = false,
        endedBy: String? = null,
        offeredAt: Long = 1_000,
        after: String? = null,
        who: String = sam,
        name: String = "Sam",
    ): String {
        val f = mutableListOf(
            "\"who\": \"$who\"", "\"name\": \"$name\"", "\"mine\": $mine", "\"accepted\": $accepted",
            "\"ended\": $ended", "\"declined\": $declined", "\"offered_at\": $offeredAt", "\"sees\": \"it sees\"",
            "\"serving\": [{\"name\": \"Sam's laptop\", \"outside\": true, \"services\": [\"mailbox\"]}]",
        )
        if (accepted) f += "\"accepted_at\": ${offeredAt + 10}"
        if (ended) f += "\"ended_at\": ${offeredAt + 20}"
        endedBy?.let { f += "\"ended_by\": \"$it\"" }
        after?.let { f += "\"after\": \"$it\"" }
        return "{" + f.joinToString(", ") + "}"
    }

    private fun hostings(vararg e: String) =
        hostingsFrom(fixture("""{"can": [], "hosting": [${e.joinToString(", ")}]}"""))

    private fun msg(id: String, time: Long?) = Message(anId(id), false, id, time, null)

    @Test
    fun theNewFieldsAreRead() {
        val h = hostings(entry(accepted = true, ended = true, endedBy = sam, after = "m1"))
        val e = h.history.single()
        assertEquals(1_000L, e.offeredAt)
        assertEquals(1_010L, e.acceptedAt)
        assertEquals(1_020L, e.endedAt)
        assertEquals(anId(sam), e.endedBy)
        assertEquals(anId("m1"), e.after)
        assertTrue(e.ended)
        // What stands now leaves out what ended.
        assertTrue(h.all.isEmpty())
    }

    @Test
    fun eachStateSaysItsLineToBothSides() {
        fun line(vararg e: String) = cardsOf(hostings(*e)).last().let(::cardLine)
        assertEquals("Sam offers to keep your messages while you're offline.", line(entry()))
        assertEquals("✓ Sam keeps your messages", line(entry(accepted = true)))
        assertEquals("You declined Sam's offer", line(entry(ended = true, declined = true, endedBy = me)))
        assertEquals("Sam took back their offer", line(entry(ended = true, endedBy = sam)))
        assertEquals("Sam stopped keeping your messages", line(entry(accepted = true, ended = true, endedBy = sam)))
        assertEquals("You stopped Sam keeping your messages", line(entry(accepted = true, ended = true, endedBy = me)))
        fun host(vararg e: String) = cardsOf(hostings(*e)).last().let(::cardLine)
        assertEquals("You offered to keep Sam's messages · Waiting", host(entry(mine = true)))
        assertEquals("Sam accepted", host(entry(mine = true, accepted = true)))
        assertEquals("Sam declined", host(entry(mine = true, ended = true, declined = true, endedBy = sam)))
        assertEquals("You stopped keeping Sam's messages", host(entry(mine = true, accepted = true, ended = true, endedBy = me)))
        assertEquals("Sam offers to keep your messages", offerNotice("Sam"))
    }

    @Test
    fun onlyTheNewestOfARelationshipIsLive() {
        val cards = cardsOf(
            hostings(
                entry(ended = true, declined = true, endedBy = me, offeredAt = 100, after = "a"),
                entry(accepted = true, ended = true, endedBy = sam, offeredAt = 200, after = "b"),
                entry(offeredAt = 300, after = "c"),
                // The other direction is a relationship of its own.
                entry(mine = true, offeredAt = 150, after = "a"),
            ),
        )
        assertEquals(listOf(false, false, true, true), cards.map { it.newest })
        assertEquals(1, cards.count { it.live })
        assertTrue(cards[2].live)
        // An offer this person made is never live with buttons here.
        assertFalse(cards[3].live)
        // Told of once: a live one, until it is told.
        assertEquals(listOf(cards[2]), toTell(cards, emptySet()))
        assertTrue(toTell(cards, setOf(cards[2].key)).isEmpty())
    }

    @Test
    fun aCardStandsAfterTheMessageHostingNames() {
        val cards = cardsOf(
            hostings(
                entry(offeredAt = 50, after = null, ended = true, declined = true, endedBy = me),
                entry(offeredAt = 250, after = "b"),
            ),
        )
        val items = chatItems(listOf(msg("a", 100), msg("b", 200), msg("c", 300)), cards)
        assertEquals(
            listOf("card ${cards[0].key}", anId("a"), anId("b"), "card ${cards[1].key}", anId("c")),
            items.map { it.key },
        )
        // Placed by the service, not by time: a card after "a" stands there whatever its clock says.
        val early = cardsOf(hostings(entry(offeredAt = 999_999, after = "a")))
        assertEquals(listOf(anId("a"), "card ${early[0].key}", anId("b")), chatItems(listOf(msg("a", 1), msg("b", 2)), early).map { it.key })
        // One whose message is not shown stands by its time.
        val lost = cardsOf(hostings(entry(offeredAt = 150, after = "gone")))
        assertEquals(listOf(anId("a"), "card ${lost[0].key}", anId("b")), chatItems(listOf(msg("a", 100), msg("b", 200)), lost).map { it.key })
        assertEquals(1, chatItems(emptyList(), lost).size)
    }

    @Test
    fun aSystemLineCarriesItsTime() {
        val c = cardsOf(hostings(entry(accepted = true, offeredAt = System.currentTimeMillis()))).single()
        assertTrue(cardSystemLine(c).startsWith("✓ Sam keeps your messages · "))
        val none = cardsOf(hostingsFrom(fixture("""{"can": [], "hosting": [{"who": "$sam", "name": "Sam"}]}"""))).single()
        assertNull(none.at)
        assertEquals(cardLine(none), cardSystemLine(none))
    }

    @Test
    fun theCardsOfAConversationAreThoseWithItsPerson() {
        val cards = cardsOf(hostings(entry(), entry(who = "1234567890", name = "Bo")))
        assertEquals(listOf("Sam"), cardsWith(cards, anId("aabbcc")).map { it.name })
        assertTrue(cardsWith(cards, anId("ffff")).isEmpty())
    }
}
