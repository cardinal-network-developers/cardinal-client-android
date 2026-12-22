package network.cardinal.client

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * A conversation as it is drawn: a line for each day, messages in runs, and
 * cards where `hosting` places them. A run is the messages of one sender,
 * each within five minutes of the one before, with nothing between them:
 * the time and the status go once, inside the run's last bubble.
 */

/** How far apart two messages of one sender may be and still be one run. */
const val RUN_GAP_MS = 5 * 60 * 1000L

sealed interface Row {
    /** What names it in its list: an id, or a day's or a card's text. */
    val key: java.io.Serializable

    /** The day the messages under it were written. */
    data class Day(val label: String, override val key: String) : Row

    /** A message, [first] and [last] in its run. */
    data class Said(val m: Message, val first: Boolean, val last: Boolean) : Row {
        override val key: Id get() = m.id
    }

    data class Card(val c: HostCard) : Row {
        override val key get() = "card ${c.key}"
    }

    /** Where a moved conversation's parts meet (D225). */
    data class Part(val d: PartDivider, val n: Int = 0) : Row {
        // By its place among the dividers: two may say the same and come before the same message.
        override val key get() = "part $n"
    }
}

/** Whether [b] carries on [a]'s run. */
fun sameRun(a: Message, b: Message): Boolean =
    // One taken down is a line of its own, and no part of a run.
    !a.takenDown && !b.takenDown && a.mine == b.mine && a.from == b.from && a.author == b.author &&
        (a.time == null || b.time == null || b.time - a.time in 0..RUN_GAP_MS)

private fun dayOf(ms: Long): Long {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return c.get(Calendar.YEAR) * 1000L + c.get(Calendar.DAY_OF_YEAR)
}

/** The rows of a conversation, oldest first: a day line before each day's first message. */
fun timeline(items: List<ChatItem>, now: Date = Date()): List<Row> {
    val out = mutableListOf<Row>()
    var day: Long? = null
    items.forEachIndexed { i, item ->
        when (item) {
            is ChatItem.Card -> out += Row.Card(item.c)
            is ChatItem.Said -> {
                val m = item.m
                // A message not yet given a time is being sent now.
                val at = m.time ?: now.time
                val d = dayOf(at)
                if (d != day) {
                    out += Row.Day(dayLabel(at, now), "day $d")
                    day = d
                }
                val before = (items.getOrNull(i - 1) as? ChatItem.Said)?.m
                val after = (items.getOrNull(i + 1) as? ChatItem.Said)?.m
                val first = before == null || !sameRun(before, m) || dayOf(before.time ?: now.time) != d
                val last = after == null || !sameRun(m, after) || dayOf(after.time ?: now.time) != d
                out += Row.Said(m, first, last)
            }
        }
    }
    return out
}

/** A day line: Today, Yesterday, a weekday this week, else the date. */
fun dayLabel(ms: Long, now: Date = Date()): String {
    val days = daysBefore(ms, now)
    val sameYear = Calendar.getInstance().apply { timeInMillis = ms }.get(Calendar.YEAR) ==
        Calendar.getInstance().apply { time = now }.get(Calendar.YEAR)
    return when {
        days == 0 -> "Today"
        days == 1 -> "Yesterday"
        days in 2..6 -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(ms))
        sameYear -> SimpleDateFormat("d MMMM", Locale.getDefault()).format(Date(ms))
        else -> SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date(ms))
    }
}

/** Whole days between [ms] and [now], by the calendar. */
fun daysBefore(ms: Long, now: Date): Int {
    val a = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 12)
    }
    val b = Calendar.getInstance().apply {
        time = now
        set(Calendar.HOUR_OF_DAY, 12)
    }
    return Math.round((b.timeInMillis - a.timeInMillis) / 86_400_000.0).toInt()
}

/** A time said shortly: 10:42 today, Yesterday, Tue, 12 Nov, 12 Nov 2025. */
fun whenShort(ms: Long, now: Date = Date()): String {
    val days = daysBefore(ms, now)
    val sameYear = Calendar.getInstance().apply { timeInMillis = ms }.get(Calendar.YEAR) ==
        Calendar.getInstance().apply { time = now }.get(Calendar.YEAR)
    return when {
        days == 0 -> clockOf(ms)
        days == 1 -> "Yesterday"
        days in 2..6 -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(ms))
        sameYear -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(ms))
        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))
    }
}

fun clockOf(ms: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))

/** The status of one's own message, said in words: for a screen reader, or where it stays in words. */
fun statusWord(m: Message, name: String): String? = when {
    !m.mine -> null
    m.state == "waiting" -> "Waiting for $name"
    m.state == "read" -> "Read"
    m.state == null -> "Sending"
    else -> "Sent"
}

/**
 * A message as a screen reader says it, in one item: who, when, what, and
 * how it stands. "Sam, 10:42: Great! Read."
 */
fun messageSaid(m: Message, name: String, quote: String? = null): String {
    val who = if (m.mine) "You" else m.from ?: name
    val time = m.time?.let { ", " + clockOf(it) } ?: ""
    val parts = mutableListOf<String>()
    quote?.let { parts += "$it." }
    if (m.text.isNotEmpty()) parts += m.text.trimEnd().let { if (it.lastOrNull() in listOf('.', '!', '?', '…')) it else "$it." }
    for (f in m.files) parts += f.line + "."
    if (m.edited) parts += "Edited."
    for (r in m.reactions) parts += if (r.count > 1) "${r.text} ${r.count}." else "${r.text}."
    statusWord(m, name)?.let { parts += "$it." }
    return "$who$time: " + parts.joinToString(" ")
}
