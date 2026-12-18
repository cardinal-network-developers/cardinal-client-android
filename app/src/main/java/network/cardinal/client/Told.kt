package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import network.cardinal.client.wire.Typed

/*
 * What a window MUST tell (the 2 line, piece 2 of the port): trust, reading,
 * and what was refused. clients.md's words where it gives them; where it
 * gives none, plain words in the same voice, as the GTK window says them
 * (gtk2-2), with none of experience.md's never-words (key, epoch, identity,
 * session) but in a sentence the spec or the service gives whole. What the
 * service says in words is shown as it says it, as a sentence.
 */

/** What the service said, trimmed, or nothing where it said nothing. */
fun saidText(s: String?): String? = s?.trim()?.takeIf { it.isNotEmpty() }

/** clients.md: someone who can no longer be trusted, beside their name. */
fun noLongerTrusted(name: String) = "$name can no longer be trusted"

/** clients.md's answer, to a group's owner, for a member who can no longer be trusted. */
const val TAKE_THEM_OUT = "Take them out"

/** A card told until seen: its one answer. */
const val SEEN = "OK"

/**
 * A member of a group this device knows to be frozen (`groups`' `frozen`):
 * the start of their identity, what this person calls them, whether they
 * own the group, and whom their additions brought in.
 */
data class FrozenShown(val id: Id, val name: String, val owner: Boolean, val added: List<String> = emptyList())

fun frozenFrom(f: Records.FrozenMember) = FrozenShown(Id(f.id), f.name, f.owner, f.added)

/**
 * What a group says of one of its frozen members (clients.md): that they
 * can no longer be trusted; where they own it, that nobody can take them
 * out and any member can start again; beneath, whom they added.
 */
fun frozenLines(f: FrozenShown): List<String> {
    val first = if (f.owner) {
        "${noLongerTrusted(f.name)}. Nobody can take them out. Any of you can start again in a new group."
    } else {
        "${noLongerTrusted(f.name)}."
    }
    return listOfNotNull(first, f.added.takeIf { it.isNotEmpty() }?.let { "They added ${andList(it)}." })
}

/** Take them out is offered to the group's owner, for a frozen member who does not own it (`group-remove`). */
fun offersTakeThemOut(myRole: String?, f: FrozenShown) = myRole == "owner" && !f.owner

/** clients.md: people the person refused in a group, counted, never named (D179). */
fun refusedLine(n: Long, group: String): String? = when {
    n <= 0 -> null
    n == 1L -> "1 person you refused is in $group."
    else -> "$n people you refused are in $group."
}

/** clients.md: on each message and file a group carried that the person's devices could not check. */
fun carriedLine(by: String?): String = "Put here by ${saidText(by) ?: "someone"}; your devices could not check it"

/** clients.md: a group moved here by an owner who can no longer be trusted. */
fun movedByFrozenLine(group: String, by: String?) =
    "${saidText(by) ?: "Its owner"} moved $group here, and can no longer be trusted."

/** What a group held before the person came was put there by someone on a state their devices could not check. */
fun carriedByLine(group: String, by: String?): String? =
    saidText(by)?.let { "What $group held before you came was put here by $it; your devices could not check it." }

/**
 * Beneath a person's name in the list: that they can no longer be trusted
 * (clients.md), or are contested (identity.md: "MUST display the identity
 * as contested"); else nothing.
 */
fun untrustedMark(frozen: Boolean, contested: Boolean): String? = when {
    frozen -> "Can no longer be trusted"
    contested -> "Contested"
    else -> null
}

/** D199, in D275's words: the device this person met a contact through was removed. */
fun metDeviceRemovedLine(name: String) = "$name's devices say the one you met was removed. Meet $name again to talk."

/** While this person's own identity is contested or frozen: what they write and offer waits, as the service says it. */
fun writesWaitLine(said: String?): String? = saidText(said)?.let(::sentence)

/**
 * How this device keeps its secrets at rest (`status`' `secrets`, D147),
 * which a window tells its person; and whether it is a warning (a disk not
 * known to be encrypted).
 */
fun secretsLine(s: Records.Secrets?): Pair<String, Boolean>? {
    s ?: return null
    // The service says "the app" of a key given on its standard input: this
    // app's, from the Android Keystore (DeviceKey).
    saidText(s.keyIn)?.let { return "This device's secrets are kept safe by ${if (it == "the app") APP_KEEPS else it}." to false }
    val why = when {
        saidText(s.whyWords) != null -> ": ${saidText(s.whyWords)}"
        s.why == "chosen" -> ", as you chose"
        s.why == "starts at boot" -> ", since it starts before anyone signs in"
        else -> ""
    }
    val first = "Cardinal Contact keeps this device's secrets in files only your account can read$why."
    val (disk, warn) = when (s.disk) {
        "encrypted" -> "The disk they are on is encrypted." to false
        "not encrypted" -> "The disk they are on is not encrypted: encrypting it protects them." to true
        else -> "Whether the disk they are on is encrypted is not known: encrypting it protects them." to true
    }
    return "$first $disk" to warn
}

/** What keeps the key this app gives its service (DeviceKey). */
const val APP_KEEPS = "the Android Keystore"

/** Event 4, `renamed` (clients.md: Saved as). */
fun renamedLine(name: String) = "Saved as $name."

/** Event 6, `space key refused`, which a window MUST tell. */
fun spaceKeyRefusedLine(name: String) =
    "One of $name's devices listed something this app refused, so what that device writes in some of your " +
        "conversations is not accepted here."

/** Event 7, `moved at once`, which a window MUST tell (D219). */
fun movedAtOnceLine(name: String) =
    "You and $name both moved your conversation at once, in ways that don't fit together. Nothing changed: " +
        "either of you may move it again."

/**
 * What `watch` tells as it happens, past a change, in words: a card above
 * the chats until the person's OK (events 5 to 7, which must not be
 * missed), or a passing note (event 4). Each names the person as the list
 * calls them, else as the event does. Nothing for the rest.
 */
data class Told(val line: String, val card: Boolean)

fun toldOf(e: Typed, called: (Id) -> String?): Told? = when (e) {
    is Records.Watch.Renamed -> Told(listOfNotNull(renamedLine(e.name), sameNameSaid(e.sameName)).joinToString(" "), card = false)
    is Records.Watch.InvitationRefused -> saidText(e.text)?.let { Told(sentence(it), card = true) }
    is Records.Watch.SpaceKeyRefused -> Told(spaceKeyRefusedLine(called(Id(e.identity)) ?: e.name), card = true)
    is Records.Watch.MovedAtOnce -> Told(movedAtOnceLine(called(Id(e.identity)) ?: e.name), card = true)
    else -> null
}

/** A told card above the chats: its line, and OK, which sends nothing. */
fun toldCard(line: String) = Waiting(listOf(line), listOf(Answer(SEEN, null)))

/** clients.md's answer to a group handed on: joining the one in its place. */
const val STAY_IN_IT = "Stay in it"

/**
 * A group offered in place of one the person is in, handed on or moved by
 * an owner who can no longer be trusted (`offer`'s `handed_on`): the
 * service's words as its line, Stay in it and No thanks. Null for any
 * other offer.
 */
fun handedOnFrom(o: Records.Offer): Waiting? {
    val said = saidText(o.handedOn) ?: return null
    val group = Ref.Id(o.group)
    return Waiting(
        listOf(sentence(said)),
        listOf(Answer(STAY_IN_IT, Asks.GroupJoin(group = group)), Answer("No thanks", Asks.GroupDecline(group = group))),
    )
}

/**
 * Someone this person refused was added to a group since they last said
 * they had seen it: a window MUST tell (D179), until `group-refused-seen`.
 */
fun refusedAddedFrom(g: Records.Group): Waiting? {
    // `refused_added` is when one was last added, by this device's clock, until seen.
    if (g.refusedAdded == null || g.ended != null) return null
    val line = refusedLine(maxOf(g.refused ?: 0L, 1L), g.name) ?: return null
    return Waiting(listOf(line), listOf(Answer(SEEN, Asks.GroupRefusedSeen(group = Ref.Id(g.group)))))
}

/** What a group says beneath its name of trust: frozen members, refused, moved by someone frozen, carried. */
data class GroupTrust(
    val frozen: List<FrozenShown> = emptyList(),
    val refused: Long = 0,
    val movedByFrozen: Boolean = false,
    val movedBy: String? = null,
    val carriedBy: String? = null,
    /** Members the owner asked to take the group on, by id, as they are called (D293). */
    val askedTakeOn: List<Pair<Id, String>> = emptyList(),
    /** Who added people just as it moved on, whom it left out (D295): each by name and id. */
    val notAdded: List<Pair<String, Id?>> = emptyList(),
)

fun groupTrustFrom(g: Records.Group) = GroupTrust(
    frozen = g.frozen.orEmpty().map(::frozenFrom),
    refused = g.refused ?: 0,
    movedByFrozen = g.movedByFrozen == true,
    movedBy = if (g.movedByFrozen == true) g.moved?.by?.ifEmpty { null } else null,
    carriedBy = g.carriedBy?.ifEmpty { null },
    askedTakeOn = g.askedTakeOnIds.orEmpty().zip(g.askedTakeOn.orEmpty()).map { (id, n) -> Id(id) to n },
    notAdded = g.notAdded.orEmpty().mapIndexed { i, n -> n to g.notAddedIds?.getOrNull(i)?.let(::Id) },
)

/** The group's lines of trust, in order, standing while it is open; frozen members' are drawn with their button. */
fun groupTrustLines(group: String, t: GroupTrust, open: Boolean): List<String> = if (!open) emptyList() else listOfNotNull(
    if (t.movedByFrozen) movedByFrozenLine(group, t.movedBy) else null,
    carriedByLine(group, t.carriedBy),
    refusedLine(t.refused, group),
)

/** What a person is said to be in their conversation: the service's own words of them (`untrusted`), as a sentence. */
fun untrustedLine(said: String?): String? = saidText(said)?.let(::sentence)

/** D199's sentence for the person in a conversation, where `contacts` says the device met through was removed. */
fun metRemovedFrom(contacts: Records.Replies.Contacts, id: ConversationId, people: List<Person>): String? {
    if (id.group) return null
    val theirs = contacts.contacts.firstOrNull { it.identity.contentEquals(id.id.bytes) } ?: return null
    if (theirs.metDeviceRemoved != true) return null
    return metDeviceRemovedLine(people.firstOrNull { it.id == id }?.name ?: theirs.name)
}

/** The answer to a space someone cannot read (`refresh`): sent only on the person's word (D145). */
const val LET_IN_AGAIN = "Let everyone in again"

/** What the person may do where they are locked out themselves (D145). */
const val LOCKED_OUT_YOURSELF = "If you write there, you can let everyone in again from here on, yourself too. " +
    "What you could not read stays so."

/**
 * A space this device cannot read what is new in (`status`' `spaces`:
 * `locked_out`, `locked_out_since`, `name`), which a window MUST tell its
 * person, with since when (D144).
 */
fun lockedOutLine(space: String, since: Long?, now: java.util.Date = java.util.Date()): String {
    val at = since?.let { " since ${whenSaid(it, now)}" }.orEmpty()
    return "You can't read what is new in $space$at: when someone last changed who can read it, you were left " +
        "out. The others in it are told, and any of them can let you in again."
}

/** The spaces this device is locked out of, a card each with Let everyone in again (`refresh` of it). */
fun lockedOutCards(spaces: List<Records.Space>, now: java.util.Date = java.util.Date()): List<Waiting> =
    spaces.filter { it.lockedOut != null }.map { s ->
        val name = saidText(s.name) ?: "a space"
        Waiting(
            listOf(lockedOutLine(name, s.lockedOutSince, now), LOCKED_OUT_YOURSELF),
            listOf(Answer(LET_IN_AGAIN, Asks.Refresh(space = Ref.Id(s.id)))),
            subject = name,
        )
    }

/**
 * A member who says they cannot read a space (`locked-out`'s `notices`):
 * who and where, since when, who last changed who can read it, whether it
 * changed since, what a new one would do of someone contested or frozen,
 * and why the person may not answer it; Let everyone in again only where
 * `may_rotate`.
 */
fun lockedOutNoticeCard(n: Records.LockedOutNotice, now: java.util.Date = java.util.Date()): Waiting {
    val since = n.saidAt?.let { ", since ${whenSaid(it, now)}" }.orEmpty()
    val lines = mutableListOf("${n.name} can't read what is new in ${n.spaceName}$since.")
    saidText(n.startedByName)?.let { by ->
        val at = n.startedAt?.let { ", ${whenSaid(it, now)}" }.orEmpty()
        lines += "$by last changed who can read it$at."
    }
    if (!n.current) lines += "It has been changed again since."
    if (n.frozen) {
        lines += "${noLongerTrusted(n.name)}, so letting everyone in again would leave them out as well."
    } else if (n.contested) {
        lines += "${n.name} is contested: two people hold their recovery words. Letting everyone in again would " +
            "leave them out as well."
    }
    if (!n.mayRotate) saidText(n.whyNot)?.let { lines += sentence(it) }
    val answers = if (n.mayRotate) listOf(Answer(LET_IN_AGAIN, Asks.Refresh(space = Ref.Id(n.space)))) else emptyList()
    return Waiting(lines, answers, subject = n.spaceName)
}

/** Said once everyone was let in again (`refresh`'s reply): whom it left out. */
fun letInLine(space: String, leftOut: List<String>) =
    if (leftOut.isEmpty()) "Everyone in $space can read it again." else "Everyone in $space can read it again, but ${andList(leftOut)}."

/**
 * Spaces this person owns with members who can no longer be trusted
 * (`status`' `succeed_without`): to take them out, which alone stops what
 * someone holding their devices could still write there.
 */
fun succeedWithoutLine(space: String, who: List<String>): String? = if (who.isEmpty()) null else
    "${andList(who)} can no longer be trusted, in $space, which you own. Take them out: until then, whoever holds " +
        "their devices can still write there."

fun succeedWithoutCards(spaces: List<Records.Space>): List<Waiting> = spaces.mapNotNull { s ->
    succeedWithoutLine(saidText(s.name) ?: "a space", s.succeedWithout.orEmpty())?.let { Waiting(listOf(it), emptyList()) }
}

/**
 * The note on every add (D241, D254): part of the step that adds, in calm
 * words, never a question of its own. [names] are those ticked so far;
 * [space] what they are added to. A new group says it of anyone added
 * later too.
 */
fun historyNote(names: List<String>, space: String, new: Boolean): String {
    val who = if (names.isEmpty()) "Whoever you add" else andList(names)
    return if (new) "$who, and anyone added later, will see $space's whole history: its messages and files, current and deleted."
    else "$who will see $space's whole history: its messages and files, current and deleted."
}

/** Beneath Share my always-on device with this group, as a group is made (D280's words). */
fun shareWithNewGroup(group: String) =
    "Sharing your always-on device helps the people in $group reach you when your other devices are off. They, and " +
        "anyone added later, can see its address."

/** People named by id where the list knows them, never by a name another may share (D141, D283). */
fun peopleRefs(people: List<Person>, names: List<String>): List<Ref> = names.map { n ->
    people.firstOrNull { !it.isGroup && it.name == n }?.id?.id?.ref ?: Ref.Typed(n)
}

/** identity.md's words, on every device of the person's, while a recovery of them is under way (D292, D298). */
const val RECOVERY_ALERT = "A recovery of you is under way. If this isn't you, object."

/** The answer: `guardians-object`. */
const val OBJECT = "Object"

/**
 * Only an admin or root key may object (identity.md): on a device that is
 * not one, an alert says so in place of Object.
 */
const val ONLY_ADMINS_OBJECT = "Only a device that manages your other devices can object. Object from one of them."

/** The answers and closing line of an alert: Object, until objected, and only on an admin device. */
private fun objecting(lines: MutableList<String>, fingerprint: String, objected: Boolean, admin: Boolean): List<Answer> {
    if (objected) lines += OBJECTED else if (!admin) lines += ONLY_ADMINS_OBJECT
    return if (objected || !admin) emptyList() else listOf(Answer(OBJECT, Asks.GuardiansObject(fingerprint = fingerprint)))
}

/**
 * Each recovery of this person under way that enough guardians endorsed
 * and that is not in effect (`guardians`' `pending`): a card above the
 * chats, with Object until the person has objected, on an admin device
 * ([admin]).
 */
fun recoveryAlerts(g: Records.Replies.Guardians, admin: Boolean = true): List<Waiting> =
    g.recoveries.filter { it.pending == true && !it.inEffect }.map { r ->
        val lines = mutableListOf(
            RECOVERY_ALERT,
            "Someone asked your guardians to recover who you are, on a new device that shows “${r.fingerprint}”: " +
                "${r.endorsed} of them agreed, ${r.confirmed} confirmed.",
        )
        Waiting(lines, objecting(lines, r.fingerprint, r.objected, admin))
    }

/** clients.md, a change of your guardians made on another of your devices (D305): which device asked. */
fun changeAlertLine(device: String) = "Your $device asked to change your guardians. If this isn't you, object."

/**
 * Each change of this person's guardians that another of their devices
 * made (`device`, D305) and that is not in effect: a card above the
 * chats, saying which device asked and the guardians page's sentence for
 * it, with Object until objected, on an admin device ([admin]). The
 * device that made it is told nothing here: its guardians page shows it.
 */
fun changeAlerts(g: Records.Replies.Guardians, admin: Boolean, now: Long = System.currentTimeMillis()): List<Waiting> =
    g.changes.filter { it.inEffect != true && !it.device.isNullOrBlank() }.map { c ->
        val lines = mutableListOf(changeAlertLine(c.device!!.trim()), changeSentence(c, now))
        Waiting(lines, objecting(lines, c.fingerprint, c.objected, admin))
    }

/** To the owner, beside a member: handing the group on (D293). */
const val HAND_ON_ITEM = "Hand the group on…"
const val WITHDRAW_ASK_ITEM = "Withdraw the ask"
const val ASK = "Ask"
const val WITHDRAW = "Withdraw"
const val TAKE_IT_ON = "Take it on"

fun handOnTitle(group: String, who: String) = "Hand $group on to $who?"

fun handOnSays(group: String, who: String) =
    "$who is asked whether to take $group on. If they say yes, they own it and look after it, and you stay in it as an " +
        "admin. Everyone in $group can see that you asked."

/** Beneath the members, while a member has not answered (D293). */
fun notTakenOnYet(who: String) = "$who hasn't taken it on yet."

/** Whether Hand the group on is offered: by its owner, for a member still in it, not them, not known frozen. */
fun mayHandOn(myRole: String?, m: Member, frozen: List<FrozenShown>) =
    myRole == "owner" && !m.you && !m.left && !m.takenOut && frozen.none { it.id == m.id }

/** To the member asked (`take_on`, the owner's name): spaces.md's words, Take it on and No thanks (D293). */
fun takeOnFrom(g: Records.Group): Waiting? {
    val owner = saidText(g.takeOn) ?: return null
    if (g.ended != null) return null
    val group = Ref.Id(g.group)
    return Waiting(
        listOf("$owner wants to hand ${g.name} to you. You would look after it. Take it on?"),
        listOf(Answer(TAKE_IT_ON, Asks.GroupTakeOn(group = group, yes = true)), Answer("No thanks", Asks.GroupTakeOn(group = group, yes = false))),
    )
}

/** About the group, to its owner: a fresh start of it (D294), asked first. */
const val START_FRESH_ITEM = "Start fresh…"
const val START_FRESH = "Start fresh"

fun startFreshTitle(group: String) = "Start $group fresh?"

fun startFreshSays(group: String) =
    "Everyone in $group goes on in a fresh start of it, with the same roles and what is there now. Messages and files " +
        "that were deleted are left behind, and can't be brought back there. Whoever you add afterwards sees only what " +
        "is there from then on."

fun startedFreshLine(group: String) = "Started $group fresh. What was deleted was left behind."

/** To whoever added them, beneath the members: people added just as the group moved on (D295). */
fun notAddedLine(who: String, group: String) =
    "You added $who to $group just as it moved on, so they aren't in it now. Add them again, or leave them out."

fun addAgain(who: String) = "Add $who again"

/** Beside that note: puts it aside on this device (`group-not-added-seen`, D305). */
const val NOT_ADDED_SEEN = "OK"

fun notAddedSeenAsk(id: ConversationId) = Asks.GroupNotAddedSeen(group = id.groupRef)

/** Whom a request to introduce names, as this person calls them: their own name plain, one the other gives themselves quoted (D141). */
private fun requestNamed(r: Records.IntroductionRequest) = if (r.own) r.name else "“${r.name}”"

/**
 * A request waiting for this person to introduce someone (`introductions`'
 * `requests`, D284, D286): who asks, whom they mean in their own words, and
 * whom it names by this person's name for them; with no group, to be put
 * back in touch (D244). How it stands comes from the service: introduced,
 * it waits for the other's answer; refused, they said no; else Introduce
 * them (the request's own yes) where it names a contact, and No thanks.
 */
fun requestFrom(r: Records.IntroductionRequest): Waiting {
    val meant = r.askedFor.trim().ifEmpty { "someone" }
    val lines = mutableListOf(
        r.group?.let { g -> "${r.from} asks to meet $meant, in $g." } ?: "${r.from} asks you to put them back in touch with $meant.",
    )
    val id = Ref.Id(r.id)
    val no = Answer("No thanks", Asks.IntroductionDecline(id = id))
    return when {
        r.refused == true -> Waiting(lines + "${requestNamed(r)} said no.", listOf(no))
        r.introduced == true -> Waiting(
            lines + "You asked ${requestNamed(r)} whether to meet ${r.from}. This waits for their answer.",
            emptyList(),
        )
        else -> {
            lines += if (r.contact) "That is your contact ${requestNamed(r)}."
            else "That is ${requestNamed(r)}, who is not your contact, so you cannot introduce them."
            saidText(r.note)?.let { lines += "“$it”" }
            val yes = if (r.contact) listOf(Answer("Introduce them", Asks.IntroductionAccept(id = id))) else emptyList()
            Waiting(lines, yes + no)
        }
    }
}

/** Said on rejoining a group (D278, D280): whether the always-on device is shared there, as it was left. */
fun rejoinedLine(name: String, shared: Boolean?, waiting: Boolean?): String {
    val back = "You are back in $name."
    return when {
        waiting == true -> "$back ${waitingLine(name)}"
        shared == true -> "$back Your always-on device is still shared with $name."
        shared == false -> "$back Your always-on device is not shared with $name."
        else -> back
    }
}

/** In Details of a group, for its owner and admins (D167, `introduce_unasked`). */
const val INTRODUCE_UNASKED = "Introduce people who ask to meet"
const val INTRODUCE_UNASKED_OFF = "Off, you decide each time."
