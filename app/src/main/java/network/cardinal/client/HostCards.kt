package network.cardinal.client

import android.content.Context

/*
 * A hosting offer as a card in the conversation with the host, in time
 * order at the offer, for both people. Its state is what `hosting` says,
 * which follows the relationship space's records, so every device of both
 * people shows the same: offered, accepted. `hosting` lists no hosting
 * that has ended, nor when an offer was made, so each device keeps its own
 * cards: when it first saw each offer (where the card stands), and what
 * became of one that is no longer listed. One this device ended says so
 * as it is; one ended elsewhere is said as well as can be told.
 */

enum class CardState { OFFERED, ACCEPTED, DECLINED, WITHDRAWN, ENDED }

/** One card: an offer between this person and [who], [mine] where this person offers. */
data class HostCard(
    val who: String,
    val name: String,
    val mine: Boolean,
    /** When this device first saw the offer, in milliseconds: where the card stands. */
    val since: Long,
    val state: CardState,
    /** Told of in a notification already, or not to be. */
    val told: Boolean = false,
    /** Declined, withdrawn or ended on this device. */
    val endedHere: Boolean = false,
) {
    val open get() = state == CardState.OFFERED || state == CardState.ACCEPTED
}

/**
 * The cards after `hosting` says [now], at [at]: a new offer gets a card
 * of its own, one listed takes its state, and one no longer listed is over.
 */
fun cardsNow(before: List<HostCard>, now: Hostings, at: Long): List<HostCard> {
    val out = before.toMutableList()
    for (h in now.all) {
        val state = if (h.accepted) CardState.ACCEPTED else CardState.OFFERED
        val i = out.indexOfLast { it.mine == h.mine && sameWho(it.who, h.who) }
        val was = out.getOrNull(i)
        if (was != null && was.open) {
            out[i] = was.copy(who = h.who, name = h.name, state = state)
        } else {
            out += HostCard(h.who, h.name, h.mine, at, state)
        }
    }
    for ((i, c) in out.withIndex()) {
        if (!c.open || now.all.any { it.mine == c.mine && sameWho(it.who, c.who) }) continue
        out[i] = c.copy(state = over(c))
    }
    return out
}

/**
 * What became of a card no longer listed. Accepted, it ended. An offer
 * declined or withdrawn here says so; one gone elsewhere was most likely
 * answered by the person offered, so the host's card says declined, and
 * the card of the person offered says only that it ended.
 */
private fun over(c: HostCard) = when {
    c.state == CardState.ACCEPTED -> CardState.ENDED
    c.mine -> if (c.endedHere) CardState.WITHDRAWN else CardState.DECLINED
    else -> if (c.endedHere) CardState.DECLINED else CardState.WITHDRAWN
}

/** This device ended the open card with [who]: its card will say so. */
fun endedHere(cards: List<HostCard>, who: String, here: Boolean = true): List<HostCard> =
    cards.map { if (it.open && sameWho(it.who, who)) it.copy(endedHere = here) else it }

/** The cards of the conversation with [id], in time order. */
fun cardsWith(cards: List<HostCard>, id: String): List<HostCard> =
    cards.filter { sameWho(it.who, id) }.sortedBy { it.since }

/** Offers made to this person that are still to be told of. */
fun toTell(cards: List<HostCard>): List<HostCard> =
    cards.filter { !it.mine && it.state == CardState.OFFERED && !it.told }

/** What a card says. */
fun cardLine(c: HostCard): String = if (c.mine) {
    when (c.state) {
        CardState.OFFERED -> "You offered to keep ${c.name}'s mail"
        CardState.ACCEPTED -> "${c.name} accepted"
        CardState.DECLINED -> "${c.name} declined"
        CardState.WITHDRAWN -> "You withdrew your offer"
        CardState.ENDED -> "Hosting ended"
    }
} else {
    when (c.state) {
        CardState.OFFERED -> "${c.name} offers to keep your mail on their always-on devices."
        CardState.ACCEPTED -> "${c.name} keeps your mail"
        CardState.DECLINED -> "You declined ${c.name}'s offer"
        CardState.WITHDRAWN -> "${c.name}'s offer ended"
        CardState.ENDED -> "Hosting ended"
    }
}

/** A new offer's notification. */
fun offerNotice(name: String) = "$name offers to keep your mail"

/** One item of a conversation, in time order: a message or a card. */
sealed interface ChatItem {
    val key: String

    data class Said(val m: Message) : ChatItem {
        override val key get() = m.id
    }

    data class Card(val c: HostCard) : ChatItem {
        override val key get() = "card ${c.mine} ${c.since} ${c.who}"
    }
}

/**
 * Messages and cards in time order: a card after every message said by
 * its time. A message with no time yet is the newest.
 */
fun chatItems(messages: List<Message>, cards: List<HostCard>): List<ChatItem> {
    val out = mutableListOf<ChatItem>()
    var next = 0
    for (m in messages) {
        while (next < cards.size && m.time != null && m.time > cards[next].since) {
            out += ChatItem.Card(cards[next++])
        }
        if (m.time == null) {
            while (next < cards.size) out += ChatItem.Card(cards[next++])
        }
        out += ChatItem.Said(m)
    }
    while (next < cards.size) out += ChatItem.Card(cards[next++])
    return out
}

/** The cards as kept: a line each, the name last since it may hold anything but a line's end. */
fun cardsText(cards: List<HostCard>): String = cards.joinToString("\n") {
    listOf(it.who, it.mine, it.since, it.state.name, it.told, it.endedHere, it.name.replace('\n', ' '))
        .joinToString("\t")
}

fun cardsFrom(text: String): List<HostCard> = text.lines().mapNotNull { line ->
    val f = line.split('\t', limit = 7)
    if (f.size < 7) return@mapNotNull null
    val state = CardState.entries.firstOrNull { it.name == f[3] } ?: return@mapNotNull null
    HostCard(
        who = f[0], name = f[6], mine = f[1] == "true", since = f[2].toLongOrNull() ?: return@mapNotNull null,
        state = state, told = f[4] == "true", endedHere = f[5] == "true",
    )
}

/** The cards, kept in the app's preferences: the window and the service both change them. */
object HostCards {
    private const val KEY = "cards"
    private val lock = Any()

    fun read(context: Context): List<HostCard> = synchronized(lock) {
        cardsFrom(prefs(context).getString(KEY, null).orEmpty())
    }

    /** Changes the cards as [how] says, and gives them as they are now. */
    fun change(context: Context, how: (List<HostCard>) -> List<HostCard>): List<HostCard> = synchronized(lock) {
        val was = cardsFrom(prefs(context).getString(KEY, null).orEmpty())
        val now = how(was)
        if (now != was) prefs(context).edit().putString(KEY, cardsText(now)).commit()
        now
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("hosting-cards", 0)
}
