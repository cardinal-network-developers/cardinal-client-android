package network.cardinal.client

import android.content.Context

/*
 * A hosting offer as a card in the conversation with the host, for both
 * people, and one to keep a copy of someone's things (`storing`, D331).
 * Everything a card says is what `hosting` says, which lists ended
 * and declined offers too, each with its times and its place among the
 * messages (`after`), all from the relationship space's records: every
 * device of both people shows the same cards in the same places. Only the
 * newest offer of a relationship (one direction between the two) can be
 * live; every other is a one-line system entry with its time. The device
 * keeps only which offers it has told of in a notification.
 */

enum class CardState { OFFERED, ACCEPTED, DECLINED, WITHDRAWN, ENDED }

/** One card: an offer between this person and [who], [mine] where this person offers. */
data class HostCard(
    val who: Id,
    val name: String,
    val mine: Boolean,
    val state: CardState,
    /** When it was offered, by the offerer's clock, in milliseconds. */
    val offeredAt: Long?,
    /** When it came to its [state]: offered, accepted or ended. */
    val at: Long?,
    /** The message it comes just after, in `messages` order; null where it comes before every one. */
    val after: Id?,
    /** Ended by the other person, not by this one. */
    val endedByThem: Boolean = false,
    /** The newest offer of its relationship: the only one that can be live. */
    val newest: Boolean = true,
    /** It is of keeping a copy of all their things (D331), not of keeping messages: what the offer says. */
    val things: Things? = null,
) {
    /** A card with its buttons: an offer to this person, still to be answered. */
    val live get() = newest && state == CardState.OFFERED && !mine

    /** What names it among the notifications told of: who, which side, and when it was offered. */
    val key get() = "$who $mine ${offeredAt ?: 0}" + if (things != null) " things" else ""

    /** The same thing offered by the same side to the same person. */
    fun sameWay(o: HostCard) = o.mine == mine && (o.things != null) == (things != null) && sameWho(o.who, who)
}

/** The cards, as `hosting` says, in the order offered. */
fun cardsOf(h: Hostings): List<HostCard> = newestOfEach(
    h.history.map { e ->
        cardFrom(e.who, e.name, e.mine, e.accepted, e.ended, e.declined, e.offeredAt, e.acceptedAt, e.endedAt, e.endedBy, e.after)
    },
)

/** One offer's card: what became of it, and when. */
fun cardFrom(
    who: Id, name: String, mine: Boolean, accepted: Boolean, ended: Boolean, declined: Boolean,
    offeredAt: Long?, acceptedAt: Long?, endedAt: Long?, endedBy: Id?, after: Id?, things: Things? = null,
): HostCard {
    val state = when {
        !ended && accepted -> CardState.ACCEPTED
        !ended -> CardState.OFFERED
        declined -> CardState.DECLINED
        // A service that lists what ended says when it was accepted, if it was.
        accepted || acceptedAt != null -> CardState.ENDED
        else -> CardState.WITHDRAWN
    }
    val at = when (state) {
        CardState.OFFERED -> offeredAt
        CardState.ACCEPTED -> acceptedAt ?: offeredAt
        else -> endedAt ?: offeredAt
    }
    return HostCard(
        who = who, name = name, mine = mine, state = state, offeredAt = offeredAt, at = at,
        after = after, endedByThem = endedBy != null && sameWho(endedBy, who), things = things,
    )
}

/** Each card, with whether it is the last offered in its relationship. */
fun newestOfEach(cards: List<HostCard>): List<HostCard> =
    cards.mapIndexed { i, c -> c.copy(newest = cards.drop(i + 1).none { it.sameWay(c) }) }

/** The cards of the conversation with [id]. */
fun cardsWith(cards: List<HostCard>, id: Id): List<HostCard> = cards.filter { sameWho(it.who, id) }

/** Offers made to this person, still open, that are not yet told of. */
fun toTell(cards: List<HostCard>, told: Set<String>): List<HostCard> =
    cards.filter { it.live && it.key !in told }

/** What a live card says, or a system line says before its time. */
fun cardLine(c: HostCard): String = if (c.things != null) {
    thingsLine(c, c.things)
} else if (c.mine) {
    when (c.state) {
        CardState.OFFERED -> "You offered to keep ${c.name}'s messages · Waiting"
        CardState.ACCEPTED -> "${c.name} accepted"
        CardState.DECLINED -> "${c.name} declined"
        CardState.WITHDRAWN -> "You took back your offer to ${c.name}"
        CardState.ENDED -> if (c.endedByThem) "${c.name} stopped you keeping their messages"
            else "You stopped keeping ${c.name}'s messages"
    }
} else {
    when (c.state) {
        CardState.OFFERED -> if (c.newest) "${c.name} offers to keep your messages while you're offline."
            else "${c.name} offered to keep your messages"
        CardState.ACCEPTED -> "✓ ${c.name} keeps your messages"
        CardState.DECLINED -> "You declined ${c.name}'s offer"
        CardState.WITHDRAWN -> "${c.name} took back their offer"
        CardState.ENDED -> if (c.endedByThem) "${c.name} stopped keeping your messages"
            else "You stopped ${c.name} keeping your messages"
    }
}

/** A system line: what became of it, and when. */
fun cardSystemLine(c: HostCard, now: java.util.Date = java.util.Date()): String =
    listOfNotNull(cardLine(c), c.at?.let { whenShort(it, now) }).joinToString(" · ")

/** A new offer's notification. */
fun offerNotice(name: String, things: Boolean = false) =
    if (things) "$name offers to keep a copy of your things" else "$name offers to keep your messages"

/** One item of a conversation, in order: a day, a message or a card. */
sealed interface ChatItem {
    /** What names it in its list: an id, or a card's text. */
    val key: java.io.Serializable

    data class Said(val m: Message) : ChatItem {
        override val key: Id get() = m.id
    }

    data class Card(val c: HostCard) : ChatItem {
        override val key get() = "card ${c.key}"
    }
}

/**
 * Messages and cards in order: each card just after the message `hosting`
 * says it comes after, or before every message where it says none. A card
 * whose message is not among those shown (deleted, or earlier than the
 * page) stands by its time, so that it is never lost.
 */
fun chatItems(messages: List<Message>, cards: List<HostCard>): List<ChatItem> {
    val ids = messages.mapTo(HashSet<Id>()) { it.id }
    val placed = cards.groupBy { c -> c.after?.takeIf { it in ids } }
    val byTime = cards.filter { it.after != null && it.after !in ids }
    val out = mutableListOf<ChatItem>()
    placed[null].orEmpty().filter { it.after == null }.forEach { out += ChatItem.Card(it) }
    var next = 0
    val timed = byTime.sortedBy { it.offeredAt ?: 0 }
    for (m in messages) {
        while (next < timed.size && m.time != null && m.time > (timed[next].offeredAt ?: 0)) {
            out += ChatItem.Card(timed[next++])
        }
        out += ChatItem.Said(m)
        placed[m.id]?.forEach { out += ChatItem.Card(it) }
    }
    while (next < timed.size) out += ChatItem.Card(timed[next++])
    return out
}

/** Which offers this device has told of, kept in the app's preferences: the window and the service both read them. */
object HostCards {
    private const val KEY = "told"
    private val lock = Any()

    fun told(context: Context): Set<String> = synchronized(lock) {
        prefs(context).getString(KEY, null).orEmpty().lines().filter { it.isNotBlank() }.toSet()
    }

    /** Marks [keys] told of, keeping only those of offers still listed ([listed]). */
    fun tell(context: Context, keys: Set<String>, listed: Set<String>) = synchronized(lock) {
        val was = told(context)
        val now = (was + keys).filter { it in listed }.toSet()
        if (now != was) prefs(context).edit().putString(KEY, now.joinToString("\n")).commit()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("hosting-cards", 0)
}
