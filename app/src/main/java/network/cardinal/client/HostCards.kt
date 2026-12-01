package network.cardinal.client

import android.content.Context

/*
 * A hosting offer as a card in the conversation with the host, for both
 * people. Everything a card says is what `hosting` says, which lists ended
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
) {
    /** A card with its buttons: an offer to this person, still to be answered. */
    val live get() = newest && state == CardState.OFFERED && !mine

    /** What names it among the notifications told of: who, which side, and when it was offered. */
    val key get() = "$who $mine ${offeredAt ?: 0}"
}

/** The cards, as `hosting` says, in the order offered. */
fun cardsOf(h: Hostings): List<HostCard> {
    val cards = h.history.map { e ->
        val state = when {
            !e.ended && e.accepted -> CardState.ACCEPTED
            !e.ended -> CardState.OFFERED
            e.declined -> CardState.DECLINED
            e.accepted -> CardState.ENDED
            else -> CardState.WITHDRAWN
        }
        val at = when (state) {
            CardState.OFFERED -> e.offeredAt
            CardState.ACCEPTED -> e.acceptedAt ?: e.offeredAt
            else -> e.endedAt ?: e.offeredAt
        }
        HostCard(
            who = e.who, name = e.name, mine = e.mine, state = state, offeredAt = e.offeredAt, at = at,
            after = e.after, endedByThem = e.endedBy != null && sameWho(e.endedBy, e.who),
        )
    }
    // The newest of each relationship is the last offered in it.
    return cards.mapIndexed { i, c ->
        c.copy(newest = cards.drop(i + 1).none { it.mine == c.mine && sameWho(it.who, c.who) })
    }
}

/** The cards of the conversation with [id]. */
fun cardsWith(cards: List<HostCard>, id: Id): List<HostCard> = cards.filter { sameWho(it.who, id) }

/** Offers made to this person, still open, that are not yet told of. */
fun toTell(cards: List<HostCard>, told: Set<String>): List<HostCard> =
    cards.filter { it.live && it.key !in told }

/** What a live card says, or a system line says before its time. */
fun cardLine(c: HostCard): String = if (c.mine) {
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
fun offerNotice(name: String) = "$name offers to keep your messages"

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
