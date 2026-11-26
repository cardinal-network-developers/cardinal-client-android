package network.cardinal.client

import network.cardinal.client.wire.Records
import java.util.Date

/*
 * Groups made for a call (D92-D94, `profiles.md#a-group-made-for-a-call`):
 * what the window decides of them, apart from the screens, so that it is
 * tested. A call with more than two people is a call in a group; where no
 * group holds just the people wanted, one is made for the call. Such a group
 * is listed under Calls, by when its last call ended on this phone, and
 * shown by its members' names as this person names them.
 */

/** The interface that knows of groups made for a call and of ringing some of a group. */
const val CALL_GROUPS_API = 3

/** Where calls and conversations are started: New chat's item. */
const val NEW_GROUP_CALL = "New group call"

/** The heading in Chats that call groups are listed under. */
const val CALLS_HEADING = "Calls"

/** On the call screen, and its sheet. */
const val ADD_PEOPLE = "Add people"

/** A member who is not on the call and is this person's contact. */
const val RING = "Ring"

/** On a call group's row, its leave. */
const val REMOVE_FROM_CALLS = "Remove from calls"

/** In a call group's details. */
const val KEEP_THIS_GROUP = "Keep this group"

/** Beside a member, for the owner and admins. */
const val MAKE_ADMIN = "Make admin"

/** How the last call in a group ended on this device, as `groups` gives `last_call`. */
data class LastCall(val how: String, val at: Long?, val name: String = "")

/** How the last call in a group ended, typed. */
fun lastCallFrom(r: Records.CallEnded?): LastCall? = r?.let { LastCall(it.how, it.at, it.name) }

/**
 * A group made for a call, joined or only offered, as Calls lists it. A
 * joined one has its [person], the group as Chats has groups; an offered
 * one its [offer], with Join and No thanks.
 */
data class CallGroup(
    val group: String,
    /** The name the group holds, which its maker's software made. */
    val stored: String,
    val lastCall: LastCall?,
    val person: Person? = null,
    val offer: Waiting? = null,
    /** Who offered it, for an offer. */
    val from: String? = null,
    /** This person's role in it, for one joined. */
    val role: String = "",
) {
    val offered: Boolean get() = offer != null
    val id: String get() = GROUP_ID + group
}

/**
 * The name a call group is made with: the names those in it suggest for
 * themselves, this person's own first, joined with ", "; with more than four
 * people, the first three and "and N others". Never this person's petnames
 * for them, which are their own: those go to nobody.
 */
fun callGroupName(mine: String, theirs: List<String>): String {
    val all = listOf(mine.trim().ifEmpty { SOMEONE }) + theirs
    return if (all.size > 4) all.take(3).joinToString(", ") + " and ${all.size - 3} others" else all.joinToString(", ")
}

/** For a name nobody has suggested yet. */
const val SOMEONE = "Someone"

/**
 * The name a contact suggests for themselves, as last heard: where this
 * person gave them no name of their own, the one shown is theirs. Never the
 * petname.
 */
fun suggestedName(p: Person): String =
    if (!p.own) p.name else p.suggested?.trim()?.takeIf { it.isNotEmpty() } ?: SOMEONE

/**
 * How a call group is shown everywhere: its members, leaving this person
 * out, by what this person calls them (their petname for a contact, else
 * the group's name for them), as `group-members` names them. Up to three
 * by name; more, the first two and "and N others". Null with nobody else
 * left in it: it is then shown by the name it holds, as on the Linux client.
 */
fun callGroupShown(members: List<Member>): String? {
    val others = members.filter { !it.you && !it.left && !it.takenOut }.map { it.name }
    return when {
        others.isEmpty() -> null
        others.size <= 3 -> others.joinToString(", ")
        else -> others.take(2).joinToString(", ") + " and ${others.size - 2} others"
    }
}

/**
 * The call group whose members who have not left are exactly [wanted] (by
 * identity, as hex) and this person, among those this person is in: the
 * one called most recently where there are several. Null where there is
 * none, and one is made.
 */
fun findCallGroup(candidates: List<Pair<CallGroup, List<Member>>>, wanted: Set<String>): CallGroup? =
    candidates.filter { (g, members) ->
        !g.offered && g.person?.open != false &&
            members.any { it.you && !it.left && !it.takenOut } &&
            members.filter { !it.you && !it.left && !it.takenOut }.map { it.id.lowercase() }.toSet() ==
            wanted.map { it.lowercase() }.toSet()
    }.maxByOrNull { it.first.lastCall?.at ?: -1L }?.first

/** Calls, in order: the most recent last call first; those with no call on this device last. */
fun callsInOrder(all: List<CallGroup>): List<CallGroup> =
    all.sortedWith(compareByDescending<CallGroup> { it.lastCall?.at != null }.thenByDescending { it.lastCall?.at ?: 0L })

/** How a call ended, as a person says it: `call`'s `ended` `how`. */
fun howEnded(how: String): String = when (how) {
    "missed" -> "Missed"
    "answered_elsewhere" -> "Answered on another device"
    "declined_elsewhere" -> "Declined on another device"
    "declined" -> "Declined"
    "over" -> "Ended"
    "not_answered" -> "No answer"
    "they_declined" -> "They declined"
    "busy" -> "Busy"
    "cancelled" -> "Cancelled"
    else -> "Ended"
}

/**
 * Under a call group's row, [shown] as it is shown: how its last call ended,
 * and when; or that there has been none here. An offered one: a call
 * missed from whoever added this person, or that they were added.
 */
fun callRowLine(g: CallGroup, shown: String, now: Date = Date()): String {
    if (g.offered) {
        val from = g.from ?: SOMEONE
        return if (g.lastCall?.how == "missed") missedGroupCall(from) else "$from added you to $shown."
    }
    val last = g.lastCall ?: return NO_CALLS_HERE
    return howEnded(last.how) + (last.at?.let { " · " + whenShort(it, now) } ?: "")
}

/** A call group with no call on this phone. ("device" on the Linux client: this client says "phone".) */
const val NO_CALLS_HERE = "No calls on this phone"

/** An offered call group whose last call was missed. */
fun missedGroupCall(from: String) = "Missed group call from $from"

/** Whether this person may add people to a group, and keep a call group: its owner and admins. */
fun mayAddPeople(role: String) = role == "owner" || role == "admin"

/** Beside Add people where it is greyed: who may. */
fun whoCanAdd(admins: List<String>): String =
    if (admins.isEmpty()) "Only the people who look after this group can add people." else "Only ${andList(admins)} can add people."

/** Whether this person may make a member an admin: the owner and the admins, of a member or a reader. */
fun mayMakeAdmin(mine: String, theirs: String, themYou: Boolean) =
    !themYou && mayAddPeople(mine) && (theirs == "member" || theirs == "reader")

/** Asked before Make admin. */
fun makeAdminTitle(who: String) = "Make $who an admin?"

fun makeAdminSays(who: String, group: String) =
    "An admin can add people to $group, and so to its calls. $who stays an admin unless the group is " +
        "replaced: this cannot be taken back otherwise."

/** Said with a lower role, or taking someone out: the owner's succession. */
fun replacesLine(group: String) = "This replaces $group for everyone, and a call under way in it ends."

/**
 * The ringing screen of a call in a group, top to bottom: the heading, the
 * caller (their picture and name) where the service says who rang, or else
 * the group as it is shown; then that it is a group call, with the other
 * members, this person and the caller left out; who looks after it, owner
 * first, always, the caller too; where answering joins the group, that it
 * does; and the question about the always-on device where the service asks
 * it. Nobody is guessed, and nobody is said twice.
 */
data class Ring(
    val shown: String,
    val caller: String?,
    /** The others in the group, by this person's names for them, the caller left out. */
    val others: List<String>,
    val admins: List<String>,
    val joins: Boolean,
    val reach: Reach,
    /** The caller's picture, where they have one this person sees. */
    val callerPicture: String? = null,
) {
    /** What the screen is headed with. */
    val heading: String get() = caller ?: shown
}

const val GROUP_CALL = "Group call"

/** Answering a ring that joins a group. */
const val ANSWER_JOINS = "Answering adds you to this group."

fun ringLines(r: Ring): List<String> {
    val lines = mutableListOf(if (r.others.isEmpty()) GROUP_CALL else "$GROUP_CALL with ${andList(r.others)}")
    if (r.admins.isNotEmpty()) lines += "Looked after by ${andList(r.admins)}"
    if (r.joins) {
        lines += ANSWER_JOINS
        if (r.reach.ask) lines += notConnected(r.reach.who, r.reach.what)
    }
    return lines
}

const val ANSWER_SHARING = "Answer and share it"
const val ANSWER_NOT_SHARING = "Answer without sharing it"

/**
 * The answers on a ringing call: where the hosts question is asked, its two
 * answers (`reach` true and false) and Decline; otherwise Decline and
 * Answer, which sends neither answer.
 */
fun ringAnswers(r: Ring?): List<Pair<String, Boolean?>> =
    if (r != null && r.joins && r.reach.ask) {
        listOf(ANSWER_SHARING to true, ANSWER_NOT_SHARING to false)
    } else {
        listOf("Answer" to null)
    }

/**
 * The ring's notification: "Ana is calling" over "Group call · Bo, Cy";
 * where the service does not say who rang, the group as shown over "Group
 * call".
 */
fun ringNotice(caller: String?, shown: String): Pair<String, String> =
    if (caller != null) "$caller is calling" to "$GROUP_CALL · $shown" else shown to GROUP_CALL

/** Before a call between two becomes a group call: what will happen, in one sheet. */
fun widenTitle() = "Start a group call?"

fun widenSays(onCall: String, added: List<String>): String =
    "A group call with ${andList(listOf(onCall) + added)} is started, and this call ends. " +
        "Everyone, $onCall included, is rung and joins by answering."

const val WIDEN = "Start group call"

/** Before someone is added to a group during its call. */
fun addTitle(group: String) = "Add people to $group?"

fun addSays(added: List<String>, group: String) =
    "${andList(added)} can read what $group already holds, its messages and files. They are rung into this call."

/** The picker's title, adding to a call between two. */
const val ADD_TO_THIS_CALL = "Add people to this call"

/** The picker's title, adding to a group call. */
fun addToGroupTitle(group: String) = "Add people to $group"

const val ADD_AND_RING = "Add and ring"

/** Keep this group: asked with its name. */
const val KEEP_TITLE = "Keep this group?"
const val KEEP_SAYS = "It is listed with groups from now on, for everyone in it, and is no longer a call's. " +
    "This cannot be undone."
const val KEEP_IT = "Keep"

/** Said once it is kept. */
fun keptLine(name: String) = "$name is kept as a group."

/** Before leaving a call group that holds messages or files: that they go with it. Null where it holds neither. */
fun leavingCallGroupLine(messages: Boolean, files: Boolean): String? {
    val what = when {
        messages && files -> "Its messages and files go"
        messages -> "Its messages go"
        files -> "Its files go"
        else -> return null
    }
    return "$what with it, on all your devices."
}

/** In the call's list of people: one on the call. */
const val ON_THE_CALL = "On the call"
