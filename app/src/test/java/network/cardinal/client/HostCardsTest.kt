package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A hosting offer as a card in the conversation with the host. */
class HostCardsTest {
    private fun hosted(who: String, name: String, mine: Boolean, accepted: Boolean) =
        Hosted(who, name, mine, accepted, emptyList(), null, null, null, "")

    private fun hostings(vararg h: Hosted) = Hostings(emptyList(), h.toList(), null)

    private fun msg(id: String, time: Long?) = Message(id, false, id, time, null)

    @Test
    fun anOfferIsACardThatFollowsItsHosting() {
        var cards = cardsNow(emptyList(), hostings(hosted("aabbcc", "Sam", false, false)), 100)
        assertEquals(1, cards.size)
        val c = cards[0]
        assertEquals(CardState.OFFERED, c.state)
        assertEquals(100L, c.since)
        assertEquals("Sam offers to keep your mail on their always-on devices.", cardLine(c))
        assertEquals(listOf(c), toTell(cards))
        assertEquals("Sam offers to keep your mail", offerNotice("Sam"))
        // Accepted, here or on another of the person's devices: the same card.
        cards = cardsNow(cards, hostings(hosted("aabbcc", "Sam", false, true)), 200)
        assertEquals(1, cards.size)
        assertEquals(100L, cards[0].since)
        assertEquals("Sam keeps your mail", cardLine(cards[0]))
        assertTrue(toTell(cards).isEmpty())
        // Ended: no longer listed.
        cards = cardsNow(cards, hostings(), 300)
        assertEquals("Hosting ended", cardLine(cards[0]))
        // A new offer after it is a card of its own.
        cards = cardsNow(cards, hostings(hosted("aabbcc", "Sam", false, false)), 400)
        assertEquals(listOf(CardState.ENDED, CardState.OFFERED), cards.map { it.state })
        assertEquals(listOf(100L, 400L), cardsWith(cards, "aabb").map { it.since })
        assertTrue(cardsWith(cards, "ffee").isEmpty())
    }

    @Test
    fun declinedHereSaysSoAndGoneElsewhereSaysWhatCanBeTold() {
        val offered = cardsNow(emptyList(), hostings(hosted("aabb", "Sam", false, false)), 1)
        val declined = cardsNow(endedHere(offered, "aabb"), hostings(), 2)
        assertEquals("You declined Sam's offer", cardLine(declined[0]))
        assertEquals("Sam's offer ended", cardLine(cardsNow(offered, hostings(), 2)[0]))
        // Taken back where the service did not end it.
        assertEquals(offered, endedHere(endedHere(offered, "aabb"), "aabb", false))

        val mine = cardsNow(emptyList(), hostings(hosted("ccdd", "Grandma", true, false)), 1)
        assertEquals("You offered to keep Grandma's mail", cardLine(mine[0]))
        assertTrue(toTell(mine).isEmpty())
        assertEquals("Grandma accepted", cardLine(cardsNow(mine, hostings(hosted("ccdd", "Grandma", true, true)), 2)[0]))
        assertEquals("Grandma declined", cardLine(cardsNow(mine, hostings(), 2)[0]))
        assertEquals("You withdrew your offer", cardLine(cardsNow(endedHere(mine, "ccdd"), hostings(), 2)[0]))
    }

    @Test
    fun bothSidesBetweenTheSameTwoAreTwoCards() {
        val cards = cardsNow(
            emptyList(),
            hostings(hosted("aabb", "Sam", true, true), hosted("aabb", "Sam", false, false)),
            5,
        )
        assertEquals(2, cards.size)
        assertEquals(setOf("Sam accepted", "Sam offers to keep your mail on their always-on devices."),
            cards.map(::cardLine).toSet())
    }

    @Test
    fun aCardStandsAmongTheMessagesAtTheOffer() {
        val card = HostCard("aabb", "Sam", false, 150, CardState.OFFERED)
        val items = chatItems(listOf(msg("a", 100), msg("b", 200), msg("c", null)), listOf(card))
        assertEquals(listOf("a", card.let { ChatItem.Card(it).key }, "b", "c"), items.map { it.key })
        // After every message, or with none.
        assertEquals(listOf("a", ChatItem.Card(card).key),
            chatItems(listOf(msg("a", 100)), listOf(card)).map { it.key })
        assertEquals(1, chatItems(emptyList(), listOf(card)).size)
        // Before a message not yet given a time.
        assertEquals(listOf(ChatItem.Card(card).key, "c"),
            chatItems(listOf(msg("c", null)), listOf(card)).map { it.key })
    }

    @Test
    fun cardsAreKeptAndReadBack() {
        val cards = listOf(
            HostCard("aabb", "Sam\twith\ttabs", false, 7, CardState.DECLINED, told = true, endedHere = true),
            HostCard("ccdd", "Two\nlines", true, 9, CardState.ACCEPTED),
        )
        val back = cardsFrom(cardsText(cards))
        assertEquals(cards[0], back[0])
        assertEquals(cards[1].copy(name = "Two lines"), back[1])
        assertTrue(cardsFrom("").isEmpty())
        assertTrue(cardsFrom("broken\tline").isEmpty())
    }
}
