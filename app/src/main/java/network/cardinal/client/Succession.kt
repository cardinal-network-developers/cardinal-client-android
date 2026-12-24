package network.cardinal.client

import network.cardinal.client.wire.Records

/*
 * Groups that move on, in words: nobody is taken out of a group in place;
 * its owner moves it on, to one that carries on without them, and everyone
 * else's devices follow by themselves. What the service says of a group
 * that did (`groups`: was, ended, held_back, not_posted, moved,
 * did_not_stand, did_not_stand_changes), and what may be done about a
 * member. Only words and what may be done; the pages draw them.
 */

/** Someone's role changed when a group moved on, as the service names roles. */
data class RoleChange(val name: String, val from: String, val to: String)

/** What a group's moving on changed: who was taken out, and whose role changed. */
data class GroupChange(
    val takenOut: List<String> = emptyList(),
    val roles: List<RoleChange> = emptyList(),
    /** Made by a device since removed as lost, or by a recovery: it fell with it (D282). */
    val lost: Boolean = false,
    /** A fresh start (D294): what was deleted was left behind (D305). */
    val fresh: Boolean = false,
    /** Handed on: to whom, by name (D334). */
    val handedTo: String? = null,
) {
    val isEmpty: Boolean get() = takenOut.isEmpty() && roles.isEmpty() && handedTo == null
}

/**
 * Who moved a group here, when by their clock, and what that changed; where
 * it was another of this person's own devices, which (`device`).
 */
data class Moved(val by: String, val at: Long?, val change: GroupChange, val device: String? = null)

/**
 * A hand-on another of this person's devices made that awaits their word
 * (`to_confirm`; no other move needs it since D334): the earlier group it left (`group`), the one it moved to
 * (`to`), and who moved it, by which device, and what it changed.
 */
data class MoveToConfirm(val left: Id, val to: Id?, val moved: Moved)

/**
 * A change a lost device of this person's made that does not stand (D260,
 * D334), said by the device: [waits], until their review keeps it; else it
 * was undone, and where it handed the group on to [handedTo] (the group
 * [to]), their yes makes it stand again.
 */
data class Fallen(val line: String, val waits: Boolean = false, val handedTo: Id? = null)

/** What the service says of a group that moved on, or ended here. */
data class Moves(
    /** The id the group had before it moved on, as the service says it. */
    val was: Id? = null,
    /** Why it ended here, in the service's words, where it did. It is kept, to read. */
    val ended: String? = null,
    /** What this person wrote on this device that the group it moved on to did not carry, to send again (D106). */
    val heldBack: Long = 0,
    /** What was not carried and cannot be sent again ([notPostedLine]). */
    val notPosted: Long = 0,
    /** Whether this person may write here, where the service says it. */
    val writes: Boolean = false,
    /** How it moved here, until the person has seen it (`group-moved-seen`) or a week has gone. */
    val moved: Moved? = null,
    /** Successors this person's devices made that another took the place of, by id. */
    val didNotStand: List<Id> = emptyList(),
    /** What each of those would have changed, where the service says it. */
    val didNotStandChanges: List<GroupChange> = emptyList(),
    /**
     * Where another of this person's devices handed the group on and nothing
     * of theirs keeps that yet, the earlier groups each such move left
     * (`confirm`): the person's Yes keeps it (`group-confirm-move`).
     */
    val confirm: List<Id> = emptyList(),
    /** Each of those moves, to be shown before the Yes, which names exactly these (`moves`, `to`). */
    val toConfirm: List<MoveToConfirm> = emptyList(),
    /**
     * Of those that did not stand, what a lost device of this person's did
     * (D252, D260, D334): it waits for their review, or was undone.
     */
    val fell: List<Fallen> = emptyList(),
) {
    /** Whether this person can still write here: not in a group that ended for them. */
    val open: Boolean get() = ended == null
}


/** What a group's moving on changed, typed: as [changeFrom] reads it by name. */
fun changeFrom(c: Records.GroupChange) = GroupChange(
    takenOut = c.takenOut,
    roles = c.roles.map { RoleChange(it.name, it.from, it.to) },
    lost = c.lost == true && !c.device.isNullOrBlank(),
    fresh = c.fresh == true,
    handedTo = c.handedTo?.trim()?.ifEmpty { null },
)

private fun movedFrom(c: Records.GroupChange) = Moved(
    c.by.orEmpty().ifEmpty { "Its owner" },
    c.at,
    changeFrom(c),
    c.device?.ifEmpty { null },
)

/** How a group moved on, or ended, typed: as [movesFrom] reads it by name. */
fun movesFrom(g: Records.Group) = Moves(
    was = g.was?.let(::Id),
    ended = g.ended?.ifEmpty { null },
    heldBack = g.heldBack,
    notPosted = g.notPosted,
    writes = g.role != null && g.role != "reader",
    moved = g.moved?.let(::movedFrom),
    didNotStand = g.didNotStand.map(::Id),
    didNotStandChanges = g.didNotStandChanges.map(::changeFrom),
    confirm = g.confirm.orEmpty().map(::Id),
    toConfirm = g.toConfirm.orEmpty().mapNotNull { c ->
        c.group?.let { MoveToConfirm(Id(it), c.to?.let(::Id), movedFrom(c)) }
    },
    // The service says which a lost device made (`lost`, D282), and which device.
    fell = g.didNotStandChanges.filter { it.lost == true && !it.device.isNullOrBlank() }.map { fallenFrom(it, g.name) },
)

private fun fallenFrom(c: Records.GroupChange, group: String): Fallen {
    val change = changeFrom(c)
    val waits = c.waits == true
    return Fallen(
        fellLine(c.device!!.trim(), change, group, waits),
        waits,
        if (!waits && change.handedTo != null) c.to?.let(::Id) else null,
    )
}

/** One of this person's devices as it is called to them: "Ana's phone" is "phone" to Ana. */
private fun ownDevice(name: String) = Regex("^\\S+'s (.+)$").find(name.trim())?.groupValues?.get(1) ?: name.trim()

/** "Your lost phone", or where its name is not known. */
fun lostDevice(name: String?) = name?.trim()?.ifEmpty { null }?.let { "Your lost ${ownDevice(it)}" } ?: "A device you lost"

/** What a device did to a group in moving it on: "removed Cy from Garden club", "handed Garden club to Bo". */
fun didTo(group: String, c: GroupChange): String {
    if (c.handedTo != null) return "handed $group to ${c.handedTo}"
    if (c.fresh) return "started $group fresh"
    val them = { n: String -> if (n == "You") "you" else n }
    val out = c.takenOut.takeIf { it.isNotEmpty() }?.let { listOf("removed ${andList(it.map(them))} from $group") }.orEmpty()
    val roles = c.roles.map { "made ${them(it.name)} ${aRole(it.to)}" }
    return when {
        out.isEmpty() && roles.isEmpty() -> "moved $group on"
        out.isEmpty() -> andList(roles) + " in $group"
        else -> andList(out + roles)
    }
}

/**
 * A change a lost device made that does not stand, said by the device
 * (D260): it waits for the person's review, or was undone with the
 * device's removal; one that handed the group on asks whether it was them.
 */
fun fellLine(device: String, c: GroupChange, group: String, waits: Boolean = false): String {
    val did = "${lostDevice(device)} ${didTo(group, c)}"
    return when {
        waits -> did + WAITS_FOR_YOU
        c.handedTo != null -> "$did. That was undone. Was it you?"
        else -> "$did. That was undone."
    }
}

/** Ends what a lost device did that waits for the review. */
const val WAITS_FOR_YOU = ", and the group waits for you to say so."

/** Beside a change that waits: to the review. */
const val TO_THE_REVIEW = "Review"

/** "1 thing" or "3 things". */
fun things(n: Long) = if (n == 1L) "1 thing" else "$n things"

/** "a reader", "an admin". */
fun aRole(role: String) = when (role) {
    "admin" -> "an admin"
    "owner" -> "the owner"
    else -> "a " + roleName(role).lowercase()
}

/** What a change did, as clauses: "Bo was taken out of it", "you are now a reader". */
private fun clauses(c: GroupChange): List<String> {
    val out = c.takenOut.takeIf { it.isNotEmpty() }?.let {
        val who = andList(it.map { n -> if (n == "You") "you" else n })
        val was = if (it.size == 1 && it[0] != "You") "was" else "were"
        listOf("$who $was taken out of it")
    }.orEmpty()
    val roles = c.roles.map { r ->
        if (r.name == "You") "you are now ${aRole(r.to)}" else "${r.name} is now ${aRole(r.to)}"
    }
    return out + roles
}

/** What a change that did not stand would have done: "taking Bo out", "making Cy a reader". */
private fun doings(c: GroupChange): List<String> =
    c.takenOut.map { "taking $it out" } + c.roles.map { "making ${it.name} ${aRole(it.to)}" }

/**
 * A quiet note in a group that moved on and carries on here: who moved it,
 * and what that changed, as the service says it, until the person has seen
 * it. Its owner moved it on, and needs no note of that.
 */
fun movedLine(group: String, m: Moves): String? {
    val moved = m.moved ?: return null
    if (!m.open) return null
    if (m.toConfirm.isNotEmpty()) return confirmMovesLine(group, m.toConfirm)
    if (m.confirm.isNotEmpty()) return confirmMoveLine(group, moved)
    if (moved.by == "You") return null
    if (moved.change.handedTo != null) return "${moved.by} handed $group to ${moved.change.handedTo}. It carries on here with what it had."
    if (moved.change.fresh) return freshLine(if (moved.by == "Its owner") "Its owner" else moved.by, group)
    val what = clauses(moved.change).takeIf { it.isNotEmpty() }?.let { andList(it) }
        ?: "its owner took someone out of it, or changed what someone may do there"
    val by = if (moved.by == "Its owner") "Its owner" else moved.by
    return "$by moved $group on: $what. It carries on here with what it had."
}

/** To a member a fresh start followed (D294, D305): what was left behind. */
fun freshLine(by: String, group: String) =
    "$by started $group fresh. Messages and files that were deleted were left behind, and can't be brought back here."

/**
 * What another of this person's devices did in handing a group on, asked of
 * them: "Your phone handed Garden club to Bo. Was this you?". Their Yes
 * keeps it.
 */
fun confirmMoveLine(group: String, moved: Moved): String = moveDone(group, moved) + " $WAS_IT_YOU"

/**
 * Every hand-on awaiting the person's word, each said as [confirmMoveLine]
 * says one, oldest first, with one answer for all of them.
 */
fun confirmMovesLine(group: String, moves: List<MoveToConfirm>): String =
    moves.asReversed().joinToString(" ") { moveDone(group, it.moved) } + " $WAS_IT_YOU"

/**
 * The moves the Yes keeps (`group-confirm-move`'s `moves`, and `to` where
 * the service says it): exactly those [movedLine] shows, by the earlier
 * groups they left. Where a service lists none of them but asks, the
 * earlier groups it lists.
 */
fun movesShown(m: Moves): List<Pair<Id, Id?>> = m.toConfirm.map { it.left to it.to }.ifEmpty { m.confirm.map { it to null } }

private fun moveDone(group: String, moved: Moved): String =
    "${moved.device?.let { "Your ${ownDevice(it)}" } ?: "Another of your devices"} ${didTo(group, moved.change)}."

const val WAS_IT_YOU = "Was this you?"
const val YES = "Yes"
const val NO = "No"

/** After No: what to do about a device that did what the person did not. */
fun notYouTitle(device: String?) = "Then someone else may have ${device?.let { "your ${ownDevice(it)}" } ?: "one of your devices"}"

const val NOT_YOU_SAYS = "Remove it from your devices: say it was lost or stolen, and that somebody else could have " +
    "used it. What it did here is undone with that."
const val TO_YOUR_DEVICES = "Your devices"

/** Clears [movedLine]: the person has seen it. */
const val MOVED_SEEN = "OK"

/** Why a group ended here, and that it stays to read. */
fun endedLine(group: String, m: Moves): String? {
    val why = m.ended?.trim()?.trimEnd('.') ?: return null
    // A group moved on to one this app cannot read (D112): the service's
    // own words, in D132's ("This app can't follow Garden club: it uses a
    // format this app doesn't read"); it stays as it was, to read.
    if (cannotFollow(why)) return "$why. What was written here stays, to read, and nothing new can be written here."
    return "$group has ended: $why. What was written here until then stays, to read. Nothing new can be written here."
}

/**
 * Whether why a group ended is that it moved on to one this app cannot
 * read (D112): the 2 line's service says "This app can't follow" and its
 * name (D132).
 */
fun cannotFollow(why: String) = why.trim().startsWith("This app can't follow ")

/**
 * What this person wrote here on this device that the group it moved on to
 * did not carry (D106): nothing is posted again on its own, and they may
 * send it again ("2 things you wrote were not carried into Garden club").
 */
fun heldBackLine(group: String, m: Moves): String? {
    val n = m.heldBack
    if (n <= 0 || !m.open) return null
    val was = if (n == 1L) "was" else "were"
    return "${things(n)} you wrote $was not carried into $group when it moved on."
}

/** Sends again what was not carried ([heldBackLine]), as new messages written now (`group-post-again`). */
const val POST_AGAIN = "Send again"

/**
 * What was not carried and cannot be sent again: this person's role there no
 * longer lets them, or it changed what the group does not have and is not theirs.
 */
fun notPostedLine(group: String, m: Moves): String? {
    val n = m.notPosted
    if (n <= 0 || !m.open) return null
    val was = if (n == 1L) "was" else "were"
    val them = if (n == 1L) "it" else "them"
    val why = when {
        !m.writes -> "your role in it no longer lets you send $them again"
        n == 1L -> "can't be sent again: it changed something of somebody else's that isn't there"
        else -> "can't be sent again: they changed things of somebody else's that aren't there"
    }
    return "${things(n)} you wrote $was not carried into $group when it moved on, and $why."
}

/**
 * Changes this person made to who is in the group that did not take, since
 * another was made at the same time and stands instead: what each was for,
 * where the service says it.
 */
fun didNotStandLine(group: String, m: Moves): String? {
    // What fell with a lost device is said by the device ([Moves.fell]).
    val n = maxOf(m.didNotStand.size, m.didNotStandChanges.size) - m.fell.size
    if (n == 0) return null
    val what = if (n == 1) "A change you made" else "$n changes you made"
    val it = if (n == 1) "it" else "them"
    val doing = m.didNotStandChanges.filter { !it.lost }.flatMap(::doings).takeIf { d -> d.isNotEmpty() }
        ?.let { d -> ", " + andList(d) + "," }.orEmpty()
    return "$what to who is in $group$doing did not take: another change was made at the same time, and that one " +
        "stands. Look at who is in it now, and make $it again if you still want to."
}

/** The lines under a group's name, in order, beside [heldBackLine] and its Send again. */
fun quietLines(group: String, m: Moves): List<String> = listOfNotNull(
    endedLine(group, m),
    movedLine(group, m),
    didNotStandLine(group, m),
    notPostedLine(group, m),
) + m.fell.map { it.line }

/**
 * The id under which a conversation is listed now, where `id` is a group's
 * old one that it moved on from and is no longer listed; nothing where it
 * is listed as it is, or is gone. Each successor names only the one before
 * it: one that moved on twice while the app was away is not found.
 */
fun movedTo(list: List<Person>, id: ConversationId): ConversationId? {
    if (!id.group || list.any { it.id == id }) return null
    return list.firstOrNull { it.moves.was == id.id }?.id
}

/** Whether the group `id` was listed [before] and is not [now], under its own id or the one it moved on to. */
fun groupGone(before: List<Person>, now: List<Person>, id: ConversationId): Boolean =
    id.group && before.any { it.id == id } && now.none { it.id == id } && movedTo(now, id) == null

/** The roles in a group, as the service names them, with what each is called and what it may do. */
val ROLES = listOf(
    Triple("reader", "Reader", "Can read, and cannot write"),
    Triple("member", "Member", "Can read and write"),
    Triple("admin", "Admin", "Can also add people and rename the group"),
)

/** What a role is called, from the service's name for it. */
fun roleName(role: String) = when (role) {
    "owner" -> "Owner"
    "admin" -> "Admin"
    "reader" -> "Reader"
    else -> "Member"
}

private fun rank(role: String) = when (role) {
    "owner" -> 3
    "admin" -> 2
    "reader" -> 0
    else -> 1
}

/**
 * The roles this person may give a member, from this person's role and
 * theirs: the owner any, an admin only a higher one than they have; the
 * owner's own, nobody. Empty: there is nothing to change.
 */
fun rolesOffered(mine: String, theirs: String): List<String> {
    if (theirs == "owner" || theirs == "taken out") return emptyList()
    val offered = when (mine) {
        "owner" -> ROLES.map { it.first }
        "admin" -> ROLES.map { it.first }.filter { rank(it) > rank(theirs) }
        else -> emptyList()
    }
    // Only another role than theirs is a change.
    return if (offered.all { it == theirs }) emptyList() else offered
}

/** Whether this person may take someone out of a group: its owner alone, and not themselves, nor the owner. */
fun mayTakeOut(mine: String, theirs: String, themYou: Boolean) =
    mine == "owner" && theirs != "owner" && theirs != "taken out" && !themYou

const val CHANGE_ROLE_ITEM = "Change role…"
const val TAKE_OUT_ITEM = "Take out of the group…"

/** Above taking someone out of a group. */
fun takeOutTitle(who: String, group: String) = "Take $who out of $group?"

/** What taking someone out of a group does, said before it is done. */
fun takeOutSays(who: String, group: String) =
    "$group carries on without $who, for everyone else. $who keeps what they already have from it, and will " +
        "not see anything new. They are told the group ended for them."

/** The answer that takes them out. */
const val TAKE_OUT = "Take out"

/** Said once they are out. */
fun takenOutLine(who: String, group: String) = "$who is out of $group. It carries on without them."

/** Above changing someone's role in a group. */
fun roleTitle(who: String, group: String) = "$who's role in $group"

/** What is asked, above the roles. */
fun roleAsks(who: String, group: String) = "What may $who do in $group?"

/** Under the roles: what a lower one does. */
const val LOWER_ROLE_SAYS = "A lower role moves the group on, as taking someone out does: everyone's devices " +
    "follow by themselves, and the group carries on as it was."

/** The answer that changes it. */
const val CHANGE_ROLE = "Change"

/** Said once a role is changed. */
fun roleChangedLine(who: String, role: String, group: String) = "$who is now ${aRole(role)} in $group."

/** In place of the field, for a reader. */
fun readerLine(group: String) = "You can read $group, and not write in it."

/** A member's name with their role, as listed in About the group. */
fun memberLabel(m: Member) = when (m.role) {
    "owner" -> "${memberLead(m)} · Owner"
    "admin" -> "${memberLead(m)} · Admin"
    "reader" -> "${memberLead(m)} · Reader"
    else -> memberLead(m)
}

/**
 * Beneath a group's members: who was taken out of it when it moved on, by
 * the name the others saw; nothing where nobody was.
 */
fun takenOutMembersLine(all: List<Member>): String? =
    all.filter { it.takenOut && !it.you }.takeIf { it.isNotEmpty() }
        ?.let { out -> "Taken out of the group: " + out.joinToString(", ") { it.name } }

/** This person's own role in a group, from its members; nothing where it ended for them. */
fun roleIn(all: List<Member>, m: Moves): String =
    if (!m.open) "" else all.firstOrNull { it.you && !it.takenOut }?.role.orEmpty()

/**
 * A group change a device this person has since lost made, which stands
 * (D84, D334), as `recover` lists it in
 * `kept_changes`: the group it moved to (`to`), what it did, and what undo
 * does, in the service's words (`undo`). A group handed on cannot be undone
 * here (`can_undo`); one undone already says so (`undone`).
 */
data class KeptChange(
    val to: Id,
    val group: String,
    val moved: Moved,
    val undo: String,
    val canUndo: Boolean,
    val undone: Boolean,
)

fun keptChangesFrom(changes: List<Records.KeptChange>?): List<KeptChange> = changes.orEmpty().map { c ->
    KeptChange(
        to = Id(c.to),
        group = c.name.ifEmpty { "A group" },
        moved = Moved(
            c.by.ifEmpty { "Its owner" },
            c.at,
            GroupChange(
                takenOut = c.takenOut,
                roles = c.roles.map { RoleChange(it.name, it.from, it.to) },
                handedTo = c.handedTo?.trim()?.ifEmpty { null },
            ),
            c.device?.ifEmpty { null },
        ),
        undo = c.undo,
        canUndo = c.canUndo && c.undone == null,
        undone = c.undone != null,
    )
}

/** Above the kept changes. */
const val KEPT_CHANGES_HEADING = "What a device you lost changed in your groups. Undo any of it that wasn't you."

/** What a kept change did, and when by the clock of the device that made it: "Your lost laptop removed Bo from Family." */
fun keptChangeLine(k: KeptChange, now: java.util.Date = java.util.Date()): String {
    val did = "${lostDevice(k.moved.device)} ${didTo(k.group, k.moved.change)}."
    return k.moved.at?.let { "$did ${whenSaid(it, now)}." } ?: did
}

/** Under one undone. */
const val KEPT_UNDONE = "Undone."

/** The answers. */
const val KEPT_UNDO = "Undo"
const val KEPT_SEEN = "OK"

/**
 * Someone a lost device added to a space, who stays so that it goes on for
 * everyone (D338), as `recover` and `remove-device` list them in
 * `kept_members`: [mine] where this person may take them out, else whom to
 * ask, [owner], where anyone can.
 */
data class KeptMember(
    val space: Id,
    val who: Id,
    val group: String,
    val member: String,
    val role: String,
    val mine: Boolean,
    val owner: String?,
    val device: String?,
)

fun keptMembersFrom(members: List<Records.KeptMember>?): List<KeptMember> = members.orEmpty().map { m ->
    KeptMember(
        Id(m.space), Id(m.who), m.name.ifEmpty { "a group" }, m.member.ifEmpty { "someone" }, m.role, m.mine,
        m.owner?.trim()?.ifEmpty { null }, m.device,
    )
}

/** Whom a lost device added, and what may be done about it: "Your lost phone added Cy to Family. Take them out, if this wasn't you." */
fun keptMemberLine(m: KeptMember): String {
    val role = if (m.role == "admin" || m.role == "owner") ", as ${aRole(m.role)}" else ""
    val what = when {
        m.mine -> "Take them out, if this wasn't you."
        m.owner != null -> "If this wasn't you, ask ${m.owner} to take them out."
        else -> "Nobody can take them out."
    }
    return "${lostDevice(m.device)} added ${m.member} to ${m.group}$role. $what"
}

