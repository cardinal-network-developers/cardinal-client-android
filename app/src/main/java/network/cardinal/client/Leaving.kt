package network.cardinal.client

import network.cardinal.client.wire.Records

/*
 * Leaving a group, and coming back (D89), in words: what leaving would leave
 * behind (`group-leaving`), how each member is reached from this phone
 * (`group-members`' reach, through and reaches_you), and the groups this
 * person left and may come back to (`groups`' rejoin). Only words and what
 * may be done; the pages draw them.
 */

/** Two members this phone has been passing messages between, by name and id. */
data class RelayedFor(val a: String, val aId: Id, val b: String, val bId: Id)

/**
 * What leaving a group would leave behind: who else looks after it,
 * whether the person must choose someone to, and whom this phone has been
 * passing messages between where neither names a host there.
 */
data class LeaveAsk(
    val group: Id,
    val name: String,
    val admins: List<String> = emptyList(),
    val chooseAdmin: Boolean = false,
    val relayedFor: List<RelayedFor> = emptyList(),
    /** A group made for a call that holds messages or files: what leaving says of them, that they go with it. */
    val holds: String? = null,
)

fun leaveAskFrom(r: Records.Replies.GroupLeaving, fallbackName: String) = LeaveAsk(
    group = Id(r.group),
    name = r.name.ifEmpty { fallbackName },
    admins = r.admins,
    chooseAdmin = r.chooseAdmin,
    relayedFor = r.relayedFor.map { RelayedFor(it.a, Id(it.aId), it.b, Id(it.bId)) },
)

/** The question an owner leaving with nobody else to look after a group is asked. */
fun whoLooksAfter(group: String) = "Who looks after $group?"

/** Said once they were made its admins as its owner left. */
fun lookAfterLine(names: List<String>) = andList(names) + if (names.size == 1) " looks after it now" else " look after it now"

/** Beneath it: why, and what choosing does. */
fun whoLooksAfterWhy(group: String) =
    "You own $group. Once you leave, nobody in it can add anyone, you included. " +
        "Whoever you choose becomes its admin."

/**
 * Whom this phone has been passing messages between, said before leaving:
 * a guess, so it says "may". Nothing where there is nobody.
 */
fun relayedLine(pairs: List<RelayedFor>, group: String): String? {
    if (pairs.isEmpty()) return null
    val between = pairs.joinToString(", and between ") { "${it.a} and ${it.b}" }
    val neither = if (pairs.size == 1) "neither has" else "none of them has"
    val they = if (pairs.size == 1) "They may not reach each other" else "Some may not reach each other"
    return "Your devices have been passing messages between $between, and $neither shared an always-on device with $group. " +
        "$they once you leave."
}

const val LEAVE_ANYWAY = "Leave anyway"

/** The members who may be chosen to look after a group: in it, and not this person. */
fun mayLookAfter(members: List<Member>) = members.filter { !it.you && !it.left && !it.takenOut }

/** How what this person writes gets to one member, in words, from this phone's own view (D89). */
fun reachWords(m: Member): String? {
    if (m.you || m.left || m.reach == null) return null
    val way = when (m.reach) {
        "contact" -> "Reached directly"
        "host" -> "Reached through their always-on device"
        "through" -> "Reached through ${m.through ?: "someone in the group"}"
        "none" -> "Not reachable: nobody in the group connects you"
        else -> return null
    }
    return if (m.reachesYou == false && m.reach != "none") "$way; they can't reach you" else way
}

/**
 * What a group's conversation says, above the entry, of the members nothing
 * connects this person with: silence would be wrong. One line each.
 */
fun noRouteLines(members: List<Member>, group: String): List<String> = members
    .filter { !it.you && !it.left && !it.takenOut }
    .mapNotNull {
        when {
            it.reach == "none" -> "You can't reach ${it.name} right now: nobody in $group connects you."
            it.reachesYou == false -> "${it.name} can't reach you right now: nobody in $group connects you."
            else -> null
        }
    }

/** A group this person left and may come back to: they own it, or were an admin. */
data class Rejoin(val group: Id, val name: String, val members: Int)

/** A group this person left that they can come back to, typed. */
fun rejoinFrom(r: Records.Rejoin) = Rejoin(Id(r.group), r.name, r.members.toInt())

const val GROUPS_YOU_LEFT = "Groups you left"
const val REJOIN = "Rejoin"
