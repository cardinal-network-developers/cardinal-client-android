package network.cardinal.client

import network.cardinal.client.wire.Records

/*
 * Suites and moved conversations (the 2 line, piece 7 of the port; D206,
 * D219-D225, D290): the suite a conversation is in, shown in Details; where
 * a moved conversation's parts meet; and Move to a stronger suite, offered
 * only where the service says a move is possible, sent only on the
 * person's word. The GTK window's words (gtk2-7).
 */

/** A space suite, by the number of its document in `suites/` (D206): its name, and what it holds against. */
fun suiteWords(suite: Long): Pair<String, String?> = "Suite $suite" to when (suite) {
    1L -> "Signed in a way that holds against today's computers."
    2L -> "Signed in a way that holds against quantum computers too."
    else -> null
}

/** Details' line for a conversation's suite. */
fun suiteLine(suite: Long): String = suiteWords(suite).let { (name, holds) -> if (holds == null) name else "$name. $holds" }

/** What Details' button says. */
const val MOVE_TO_STRONGER = "Move to a stronger suite…"
const val MOVE = "Move"

/** The question before a move: its heading and body. */
fun moveQuestion(name: String, group: Boolean, to: Long): Pair<String, String> {
    val suite = "suite $to"
    val holds = suiteWords(to).second?.let { " $it" }.orEmpty()
    val body = if (group) {
        "$name moves to $suite.$holds Everyone in it moves with it, as when a group moves on; what was written before " +
            "stays above a line, as it was."
    } else {
        "Your conversation with $name moves to $suite.$holds $name's devices move with it once they hear from yours, if " +
            "their app has $suite; otherwise nothing changes. What you wrote before stays above a line, as it was."
    }
    return "Move $name to $suite?" to body
}

/** What is said once a move is made; of a person's, whether it was sent, or waits to be. */
fun movedToLine(name: String, group: Boolean, to: Long, sent: Boolean?): String = when {
    group -> "$name moved to suite $to."
    sent == false -> "Moved to suite $to. It is told to $name once your devices can reach theirs."
    else -> "Moved to suite $to. $name's devices move too, on their own."
}

/**
 * Where a moved conversation's parts meet (D225): drawn above [before], the
 * first message shown of a later part, or after the last message where no
 * later part has one yet; what changed, and the earlier part's cut.
 */
data class PartDivider(val before: Id?, val title: String, val cut: String?)

/** The dividers of a conversation's parts (`messages`' `parts`, oldest first). One that never moved has none. */
fun partDividers(parts: List<Records.ConversationPart>, now: java.util.Date = java.util.Date()): List<PartDivider> =
    parts.zipWithNext().mapIndexed { i, (old, new) ->
        val moved = when {
            old.suite != null && new.suite != null && old.suite != new.suite -> "Moved from suite ${old.suite} to suite ${new.suite}"
            new.suite != null -> "Moved to suite ${new.suite}"
            else -> "Moved"
        }
        val holds = new.suite?.let { suiteWords(it).second }
        val title = if (holds != null) "$moved. $holds" else "$moved."
        val cut = old.cut?.let { "Anything that reached the conversation above after ${whenSaid(it, now)} is not shown." }
        PartDivider(parts.drop(i + 1).firstNotNullOfOrNull { it.first }?.let(::Id), title, cut)
    }

/** The rows of a conversation with its parts' dividers among them, each above the message it comes before. */
fun withParts(rows: List<Row>, dividers: List<PartDivider>): List<Row> {
    if (dividers.isEmpty()) return rows
    val out = mutableListOf<Row>()
    val placed = dividers.withIndex()
    for (r in rows) {
        if (r is Row.Said) placed.filter { it.value.before == r.m.id }.forEach { out += Row.Part(it.value, it.index) }
        out += r
    }
    // A later part with nothing shown yet: its divider after the last message.
    placed.filter { (_, d) -> d.before == null || rows.none { it is Row.Said && it.m.id == d.before } }
        .forEach { out += Row.Part(it.value, it.index) }
    return out
}
