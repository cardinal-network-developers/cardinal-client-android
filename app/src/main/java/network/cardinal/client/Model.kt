package network.cardinal.client

import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import network.cardinal.client.wire.Typed
import network.cardinal.client.wire.Wire
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** What the id of a group's conversation starts with, to tell it from a person's. */
const val GROUP_ID = "g:"

/** One person this person talks to, or a group. */
data class Person(
    val name: String,
    val id: String,
    val trusted: Boolean,
    val introductions: Boolean,
    val unread: Int,
    val preview: String,
    val connected: Boolean = false,
    val relayed: Boolean = false,
    /**
     * Found on the local network: a session with one of their devices
     * there, not a tag seen alone (`hosts.md#local-discovery`, D74).
     */
    val nearby: Boolean = false,
    /** A group's id, for a group. */
    val group: String? = null,
    val members: Int = 0,
    /** This person may change who is in it. */
    val admin: Boolean = false,
    /** When the last message was written, to put the most recent first. */
    val lastTime: Long? = null,
    /** Anyone can read a group that is public, not only the people in it. */
    val public: Boolean = false,
    /**
     * What a group's people are told of this person's always-on device;
     * for a person, what they are told of this person's always-on devices (D75).
     */
    val reach: Reach = Reach(),
    /**
     * For a person: the service said what they are told of this person's
     * always-on devices (`reach`), so that it can be shown. A service that
     * says nothing is not taken to say "nothing".
     */
    val reachSaid: Boolean = false,
    /** Whether [name] is this person's own for them, not the name they gave themselves. */
    val own: Boolean = true,
    /** The name they gave themselves, as last heard. */
    val suggested: String? = null,
    /** The picture this person sees for them: a file on this phone. */
    val picture: String? = null,
    /** For a group: what the service says of how it moved on, or ended here. */
    val moves: Moves = Moves(),
) {
    val isGroup: Boolean get() = group != null

    /** Whether this person can still write here: not in a group that ended for them, kept only to read. */
    val open: Boolean get() = moves.open

    /** Under what this person calls them: the name they gave themselves, where it is another. */
    val theirNameLine: String?
        get() = when {
            !own -> "This is the name they gave themselves."
            suggested.isNullOrBlank() || suggested.trim() == name -> null
            else -> "Their name: ${suggested.trim()}"
        }
    val initial: String get() = name.firstOrNull()?.uppercase() ?: "?"
    // glossary: technical (Details › Connection)
    /** How this device is in touch with them right now. */
    val connection: String
        get() = when {
            !connected -> "Not connected right now"
            relayed -> "Connected through an always-on device"
            nearby -> "Connected nearby, on this network"
            else -> "Connected directly"
        }
    // glossary: everyday
}

data class Message(
    val id: String,
    val mine: Boolean,
    val text: String,
    val time: Long?,
    val state: String?,
    val replyTo: String? = null,
    val edited: Boolean = false,
    val reactions: List<Reactions> = emptyList(),
    val files: List<Attached> = emptyList(),
    /** Who wrote it, in a group. */
    val from: String? = null,
)

/** Above the oldest message shown, where there are earlier ones. */
const val EARLIER_MESSAGES = "Earlier messages"

/** How many are in a group, as a person says it. */
fun peopleWord(n: Int) = if (n == 1) "1 person" else "$n people"

/** A request's field for a conversation: `who` for a person, `group` for a group. */
fun target(id: String): Pair<String, Any?> =
    if (id.startsWith(GROUP_ID)) "group" to Id(id.removePrefix(GROUP_ID)) else "who" to Id(id)

/**
 * An id the app holds as hex, as a ref: its bytes, which name that id alone;
 * what is not hex goes as typed, as [Id] has always sent it.
 */
fun refOf(hex: String): Ref = hex.hexBytes()?.let { Ref.Id(it) } ?: Ref.Typed(hex)

/** A conversation's `who`: a person's id; null for a group's. */
fun whoOf(id: String): Ref? = if (id.startsWith(GROUP_ID)) null else refOf(id)

/** A conversation's `group`: a group's id; null for a person's. */
fun groupOf(id: String): Ref? = if (id.startsWith(GROUP_ID)) refOf(id.removePrefix(GROUP_ID)) else null

/** The most messages a page of a conversation holds. */
const val MESSAGES_PAGE = 200

/**
 * A conversation's messages as the window shows them, a page of
 * [MESSAGES_PAGE] at a time back from the newest, as many pages as the
 * person went back ([pages]), oldest first; and whether there are earlier
 * ones. Each page is asked for itself (`limit`), so [ask] pages no further:
 * a message too large for a message on its own (error 4, saying which) is
 * passed over by the pager, which asks the page before it.
 */
suspend fun messagesBack(
    conversation: String,
    pages: Int,
    ask: suspend (Asks.Messages) -> Records.Replies.Messages,
): Pair<List<Message>, Boolean> {
    fun asking(before: ByteArray?) = Asks.Messages(
        who = whoOf(conversation),
        group = groupOf(conversation),
        before = before?.let { Ref.Id(it) },
        limit = MESSAGES_PAGE.toLong(),
    )
    var page = ask(asking(null))
    var all = page.messages.map(::messageFrom)
    var n = 1
    while (n < pages && page.more && page.next != null) {
        page = ask(asking(page.next))
        all = page.messages.map(::messageFrom) + all
        n += 1
    }
    return all.distinctBy { it.id } to page.more
}

/**
 * What is said in a conversation, as the window sends it and a
 * notification's Reply does: in reply to a message where given, with
 * the files attached where given (none sends no list).
 */
fun saying(conversation: String, text: String, replyTo: String? = null, attach: List<String>? = null) = Asks.Say(
    who = whoOf(conversation),
    group = groupOf(conversation),
    text = text,
    replyTo = replyTo?.let(::refOf),
    attach = attach,
)

/**
 * What the people in a group are told of where this person's always-on
 * device is, as the service says it. The service says when to ask, who would
 * see what, and of whom the person is to be told; the window only asks, and
 * sends the answer.
 */
data class Reach(
    /** Its address is shared with the group now. */
    val shared: Boolean = false,
    /** The person has to be asked before joining. */
    val ask: Boolean = false,
    /** The people in the group this person has not connected with. */
    val who: List<String> = emptyList(),
    /** The addresses they would see. */
    val what: List<String> = emptyList(),
    /** People added who can see it now, of whom this device has not yet told its person. */
    val added: List<String> = emptyList(),
    /** Anyone at all can read the group, whoever is in it. */
    val public: Boolean = false,
    /** The person said yes, and this device keeps that until the always-on device can be reached. */
    val waiting: Boolean = false,
    /**
     * The person said no here, so their always-on devices do not name
     * themselves until they say yes again (D75).
     */
    val saidNo: Boolean = false,
    /** For a person: the always-on devices of this person's named to them now, by name. */
    val named: List<String> = emptyList(),
) {
    /**
     * Whether there is an always-on device to share with the group, and so
     * a choice to offer in About it.
     */
    val canShare: Boolean get() = what.isNotEmpty()
}

fun reachFrom(r: Rec?): Reach {
    if (r == null) return Reach()
    fun names(key: String): List<String> =
        r.optList(key)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    return Reach(
        r.optBoolean("shared"), r.optBoolean("ask"), names("who"), names("what"), names("added"),
        r.optBoolean("public"), r.optBoolean("waiting"), r.optBoolean("said_no"), names("named"),
    )
}

/** A group's reach, typed: as [reachFrom] reads it by name. */
fun reachFrom(r: Records.GroupReach) = Reach(
    r.shared, r.ask, r.who, r.what, r.added, r.public_, r.waiting, r.saidNo, r.named.orEmpty(),
)

/** What a person is told of this person's always-on devices, typed (D75). */
fun reachFrom(r: Records.ContactReach) = Reach(shared = r.shared, waiting = r.waiting, saidNo = r.saidNo, named = r.named)

/** What a group that anyone can read says of itself. */
fun publicLine(group: String) = "Anyone can read what is written in $group, not only the people in it."

/** What a person is asked before joining a group with people in it they have not connected with. */
fun notConnected(who: List<String>, what: List<String>) =
    // A group anyone can read asks even where the person has connected with
    // everyone in it: then there is nobody to name.
    if (who.isEmpty()) {
        "If you share your always-on device with this group, the people in it and anyone added later " +
            "can see its address, ${what.joinToString(", ")}."
    } else {
        "You have not connected with ${who.joinToString(", ")}. If you share your always-on device with " +
            "this group, they and anyone added later can see its address, ${what.joinToString(", ")}."
    }

const val JOIN_SHARING = "Join and share it"
const val JOIN_NOT_SHARING = "Join without sharing it"

/**
 * What a person is told of someone added to a group who can see the address,
 * and of whom they have not been told. Nothing waits for their answer.
 */
fun wasAddedLine(name: String, group: String) =
    "$name was added to $group, and you are not connected with them. They can see your always-on " +
        "device's address."

/** What is said of a yes that waits for the always-on device. */
fun waitingLine(group: String) =
    "Your always-on device cannot be reached right now. It will be shared with $group when it can."

/** What the service's answer to joining or sharing says to tell the person, or nothing. */
fun waitsFor(reply: Typed, group: String): String? = when (reply) {
    is Records.Replies.GroupJoin -> if (reply.waiting == true) waitingLine(reply.name.orEmpty().ifEmpty { group }) else null
    is Records.Replies.GroupReach -> if (reply.waiting == true) waitingLine(group) else null
    else -> null
}

/**
 * The bytes of an id the app holds as hex. One that is not hex is the
 * app's own mistake, said as the service would say it, as the way by name
 * said it.
 */
fun bytesOf(hex: String): ByteArray = hex.hexBytes() ?: throw ServiceError("$hex is not an id", Api.MALFORMED)

const val STOP_SHARING_THERE = "Stop sharing it there"

/** What is asked about an always-on device that is new. */
fun newDeviceQuestion(device: String) = "Share $device with your groups?"

/**
 * Whether a group is ticked for a new always-on device: as the person ticked
 * it, where they did; else as the service says it is shared. A host names
 * itself, unasked, where every other member is a contact (D75), so such a
 * group comes ticked.
 */
fun deviceTicked(choice: Boolean?, reach: Reach) = choice ?: (reach.shared || reach.waiting)

/**
 * What Share changes for a group: shares it where it is ticked and not
 * shared, stops where it is shared and not ticked, and leaves the rest (null).
 */
fun deviceShare(reach: Reach, ticked: Boolean): Boolean? =
    if (ticked != (reach.shared || reach.waiting)) ticked else null
const val NEW_DEVICE_SEEN = "People in a group can see its address."
const val SHARE = "Share"
const val NOT_NOW = "Not now"

/** One always-on device, as the service lists them (`recovery-sheet`): its name, and its static key in hex. */
data class AlwaysOn(val name: String, val key: String)

/** The always-on devices on the recovery sheet (`recovery-sheet`'s `hosts`), by name and key. */
fun alwaysOnFrom(sheet: Records.Replies.RecoverySheet): List<AlwaysOn> = sheet.hosts.map { AlwaysOn(it.name, it.key.toHex()) }

/**
 * The always-on devices that are new to this window: those there now that
 * it has not seen. Nothing where nothing was ever noted: a window opened for
 * the first time cannot tell which is new, and asks about none.
 */
fun newAlwaysOn(seen: Set<String>?, now: List<AlwaysOn>): List<AlwaysOn> =
    if (seen == null) emptyList() else now.filter { it.key !in seen }

/**
 * What is said of changes in the folder that could not be saved, or nothing
 * where every change was. Of them, deletions and choices between two
 * versions are undone, not kept (`not_saved_undone`), and are said apart.
 */
fun notSavedLine(status: Records.Replies.Status): String? {
    val all = status.notSaved
    val undone = minOf(status.notSavedUndone, all)
    val kept = when (val n = all - undone) {
        0L -> null
        1L -> "1 change in your Cardinal folder could not be saved. It is still on this device."
        else -> "$n changes in your Cardinal folder could not be saved. They are still on this device."
    }
    val gone = when (undone) {
        0L -> null
        1L -> "1 deletion or choice between two versions could not be saved, and is undone: that file is as it was."
        else -> "$undone deletions or choices between two versions could not be saved, and are undone: " +
            "those files are as they were."
    }
    return listOfNotNull(kept, gone).takeIf { it.isNotEmpty() }?.joinToString(" ")
}

/**
 * What is said of each device meant to keep a copy of everything that does
 * not count as one now: one that has never passed a check is still copying,
 * one that passed and now does not is missing pieces, and one that has not
 * answered (`unconfirmed`) is only that: silence loses nothing, so it is
 * never said to have lost its copy. How many checks went unanswered is the
 * service's `missed`. One that passed within the week counts, unanswered
 * checks or not, and is not listed.
 */
fun holderLines(status: Records.Replies.Status): List<String> {
    val holders = status.copies?.holders ?: return emptyList()
    return holders.mapNotNull { h ->
        if (h.counted) return@mapNotNull null
        val what = when (h.state) {
            "copying" -> "still copying"
            "missing" -> "missing pieces"
            "unconfirmed" -> when (val n = h.missed) {
                0L -> "has not answered yet"
                1L -> "has not answered its last check"
                else -> "has not answered its last $n checks"
            }
            else -> return@mapNotNull null
        }
        "${h.name.ifEmpty { "A device" }}: $what"
    }
}

/**
 * Why the data directory could not be locked, in the service's own words,
 * where its program stopped for that; nothing otherwise. The words say what
 * to do.
 */
fun cannotLock(said: String): String? =
    said.takeIf { "Cardinal cannot lock its data directory" in it }
        ?.removePrefix("Error:")?.trim()

/** What is said beneath a group's members of those who have left it, or nothing if nobody has. */
fun leftLine(all: List<Member>): String? =
    all.filter { it.left && !it.takenOut }.takeIf { it.isNotEmpty() }?.let { left -> "Left the group: " + left.joinToString(", ") { it.name } }

const val KEEP_SHARING = "Keep sharing it"
const val STOP_SHARING = "Stop sharing it"

/** The same choice later, in About the group. */
const val SHARE_HERE = "Share my always-on device with this group"

/**
 * One answer to something that waits: its words, and the request that says
 * it to the service, made whole, with any that follow it. An answer that
 * changes nothing has no request.
 */
data class Answer(
    val words: String,
    val ask: Args<*>?,
    val then: List<Answer> = emptyList(),
) {
    /** Every request this answer sends, in order. */
    val requests: List<Answer> get() = (if (ask == null) emptyList() else listOf(this)) + then

    /** The group it answers about, as the app keys one (its id in hex), where it is about one. */
    val group: String? get() = when (ask) {
        is Asks.GroupJoin -> ask.group
        is Asks.GroupDecline -> ask.group
        is Asks.GroupReach -> ask.group
        else -> null
    }?.let { r -> if (r is Ref.Id) r.bytes.toHex() else (r as Ref.Typed).text }
}

/**
 * Something waiting for this person's answer, above everything until they
 * give it: a group someone added them to, someone new in a group who can see
 * where their always-on device is, or an introduction. The first answer is
 * the one suggested.
 */
data class Waiting(val lines: List<String>, val answers: List<Answer>, val refusing: Boolean = false) {
    val line: String get() = lines.first()
    val yes: String get() = answers.first().words
}

/** A group offered, typed: as [offerFrom] reads it by name. */
fun offerFrom(o: Records.Offer): Waiting {
    val group = Ref.Id(o.group)
    val reach = reachFrom(o.reach)
    val lines = mutableListOf("${o.from} added you to ${o.name}.")
    if (o.public_) lines += publicLine(o.name)
    val no = Answer("No thanks", Asks.GroupDecline(group = group))
    if (!reach.ask) return Waiting(lines, listOf(Answer("Join", Asks.GroupJoin(group = group)), no))
    lines += notConnected(reach.who, reach.what)
    return Waiting(
        lines,
        listOf(
            Answer(JOIN_SHARING, Asks.GroupJoin(group = group, reach = true)),
            Answer(JOIN_NOT_SHARING, Asks.GroupJoin(group = group, reach = false)),
            no,
        ),
    )
}

/**
 * What is asked as part of refusing someone who is in groups where this
 * person's always-on device is shared, from the service's answer to the
 * refusal: once, then, and not again. Nothing where there is no such group.
 */
fun stillSeesFrom(who: String, reply: Rec): Waiting? {
    val reach = reply.optList("reach") ?: return null
    val groups = (0 until reach.length()).map { reach.getRec(it) }
    if (groups.isEmpty()) return null
    val names = groups.joinToString(", ") { it.optString("name") }
    val stop = groups.map { Answer(STOP_SHARING_THERE, Asks.GroupReach(group = refOf(it.getString("group")), share = false)) }
    return Waiting(
        listOf("$who is in $names and can still see your always-on device's address there."),
        listOf(stop.first().copy(then = stop.drop(1)), Answer(KEEP_SHARING, null)),
        refusing = true,
    )
}

/**
 * Those added to a group who can see the address and of whom the person has
 * not been told. Each is said, and one answer covers them: either is their
 * having been told.
 */
fun addedFrom(g: Person): Waiting? {
    if (g.group == null || g.reach.added.isEmpty()) return null
    val group = refOf(g.group)
    return Waiting(
        g.reach.added.map { wasAddedLine(it, g.name) },
        listOf(
            Answer(KEEP_SHARING, Asks.GroupReach(group = group, share = true)),
            Answer(STOP_SHARING, Asks.GroupReach(group = group, share = false)),
        ),
    )
}

/**
 * What the service's program says of the data it would start on: whether
 * another version wrote it, and what is there, counted and not read.
 */
data class Store(
    val kind: String,
    val writtenBy: String = "",
    val refusal: String = "",
    val identity: Boolean = false,
    val spaces: Long = 0,
    val bytes: Long = 0,
    val local: Long = 0,
) {
    /** Another version wrote it, or it cannot be read at all, and this one will not start on it. */
    val refused: Boolean get() = kind == "other" || kind == "unreadable"

    /**
     * An earlier version wrote it: the one case where starting again is
     * offered. A later version's is used by updating, and what cannot be
     * told is left alone.
     */
    val earlier: Boolean get() = kind == "other" && writtenBy == "earlier"
}

/** What `cardinald --store` said ([Api.said]): its `store`, `written_by`, `refusal`, and what it `holds`. */
fun storeFrom(s: Rec): Store {
    val holds = s.optRec("holds") ?: Rec()
    return Store(
        kind = s.optString("store"),
        writtenBy = s.optString("written_by"),
        refusal = s.optString("refusal"),
        identity = holds.optBoolean("identity"),
        spaces = holds.optLong("spaces"),
        bytes = holds.optLong("bytes") + holds.optLong("unsaved_bytes"),
        local = holds.optLong("local"),
    )
}

/** What is said of data an earlier version of Cardinal wrote. */
const val OLD_DATA = "Cardinal's data on this device was written by an earlier version, and this version " +
    "cannot read it. Nothing was changed. Keep using the earlier version, or copy out the files you want " +
    "with it and then start again here."

/** And of data a later version wrote. */
const val LATER_DATA = "Cardinal's data on this device was written by a later version, and this version " +
    "cannot read it. Nothing was changed. Update Cardinal on this device to use it."

/** And where it cannot be told which. */
const val OTHER_DATA = "Cardinal's data on this device was written by another version, and this version " +
    "cannot read it. Nothing was changed."

/** And of data whose marker is there and cannot be read. */
const val UNREADABLE_DATA = "Cardinal cannot tell what its data on this device is, so it has not started. " +
    "Nothing was changed."

/** What is said where a service already holds the data this one would start on. */
const val ALREADY_RUNNING = "Cardinal is already running."

/**
 * Said in place of everything where the service on the phone is older than
 * any this app's records read (before 0.1.27): plainly, what to do. The
 * app brings its own service, so this is one left running from before an
 * update.
 */
const val UPDATE_THE_SERVICE = "Cardinal's service on this phone is older than this app. Update the service."

/** Said in place of everything where the service speaks an interface this app does not. */
const val DIFFERENT_VERSION = "Cardinal on this phone is a different version."

/**
 * What the window says in place of everything for the service that said
 * [hello], or null where it works with it: the interface this app was
 * written for, or the one before it (API_OLDEST to API); and a service of
 * 0.1.27 or later, whose replies these records read (`Wire.newEnough`).
 */
fun awayFrom(hello: Records.Replies.Hello): String? = when {
    hello.api !in API_OLDEST.toLong()..API.toLong() -> DIFFERENT_VERSION
    !Wire.newEnough(hello.version) -> UPDATE_THE_SERVICE
    else -> null
}

/**
 * Whether what the service's program said, on stopping or on being asked to
 * clear, is that another holds its data. It says so in its own sentence,
 * which names a directory and is never shown.
 */
fun saysAlreadyRunning(said: String): Boolean =
    "Cardinal is already running on" in said || "Cardinal is running on this data" in said

const val START_AGAIN = "Start again on this device"
const val START_AGAIN_ASKS = "Start again on this device?"
const val START_AGAIN_YES = "Start again"

/**
 * What is said of data this version will not start on, by which version
 * wrote it. The service's own sentence is never shown: it names commands a
 * phone does not have.
 */
fun refusedWords(store: Store) = when {
    store.kind == "unreadable" -> UNREADABLE_DATA
    store.writtenBy == "earlier" -> OLD_DATA
    store.writtenBy == "later" -> LATER_DATA
    else -> OTHER_DATA
}

/**
 * What starting again removes, said before it is done, from what the
 * service's program counted there. Files kept on this device only are the
 * person's own and exist nowhere else, so they stay.
 */
fun startAgainRemoves(store: Store): String {
    val gone = listOfNotNull(
        "who you are on it".takeIf { store.identity },
        "the people you know and your conversations".takeIf { store.spaces > 0 },
        "the files Cardinal keeps here (${sizeWord(store.bytes)})".takeIf { store.bytes > 0 },
    )
    // The last of several is joined with "and".
    val listed = gone.mapIndexed { i, part -> if (gone.size > 1 && i == gone.lastIndex) "and $part" else part }
    val what = if (gone.isEmpty()) "" else ": " + listed.joinToString(", ")
    val says = "This removes Cardinal's data from this device$what. It cannot be undone."
    return when (store.local) {
        0L -> says
        1L -> "$says 1 file kept only on this device stays."
        else -> "$says ${store.local} files kept only on this device stay."
    }
}

fun introductionFrom(i: Rec): Waiting {
    val meet = i.optString("kind") == "meet"
    val from = i.getString("from")
    val name = i.getString("name")
    var line = if (meet) "$from would like you to meet $name." else "$from introduced you to $name, who said yes."
    val note = if (i.isNull("note")) "" else i.optString("note")
    if (note.isNotBlank()) line += " “$note”"
    val id = refOf(i.getString("id"))
    return Waiting(
        listOf(line),
        listOf(
            Answer(if (meet) "Meet" else "Connect", Asks.IntroductionAccept(id = id)),
            Answer("No thanks", Asks.IntroductionDecline(id = id)),
        ),
    )
}

/** One member of a group, as this person sees them. */
data class Member(
    val name: String,
    val shown: String?,
    val you: Boolean,
    val contact: Boolean,
    val admin: Boolean,
    /** They have left: the service goes on listing them, and says so. */
    val left: Boolean = false,
    /** The picture this person sees for them, for a contact who has one. */
    val picture: String? = null,
    /** Their role, as the service names it: owner, admin, member, reader, or `taken out`. */
    val role: String = "member",
    /** Taken out of the group when it moved on: still listed, by the name the others saw. */
    val takenOut: Boolean = false,
    /** Their id, as the service gives it. */
    val id: String = "",
    /** How what this person writes gets to them (D89): contact, host, through, none; null where not said. */
    val reach: String? = null,
    /** The member it goes through, for `through`. */
    val through: String? = null,
    /** Whether anything could carry what they write here; null where not said. */
    val reachesYou: Boolean? = null,
)

fun memberFrom(m: Rec) = Member(
    role = m.optString("role", "member"),
    takenOut = m.optBoolean("taken_out"),
    picture = if (m.isNull("picture")) null else m.optString("picture"),
    name = m.getString("name"),
    shown = if (m.isNull("shown")) null else m.optString("shown"),
    you = m.optBoolean("you"),
    contact = m.optBoolean("contact"),
    admin = m.optString("role") in setOf("owner", "admin"),
    left = m.optBoolean("left"),
    id = m.optString("id"),
    reach = m.optString("reach").ifEmpty { null },
    through = m.optString("through").ifEmpty { null },
    reachesYou = if (m.has("reaches_you")) m.optBoolean("reaches_you") else null,
)

/**
 * The members of a group to show. The service goes on listing someone who
 * has left, and says so of them: they are not in it, so they are not shown.
 */
fun membersShown(all: List<Member>) = all.filter { !it.left }

/** How two people met, typed: as [metLine] reads it by name. */
fun metLine(met: Records.Met?): String = when (met?.how) {
    null -> ""
    "their invitation" -> "You used their invitation"
    "your invitation" -> "They used your invitation"
    "introduced" -> if (met.group != null) "${met.by} introduced you in ${met.group}" else "${met.by} introduced you"
    else -> "They came to your front door"
}

/** A group, typed: as [groupFrom] reads it by name. */
fun groupFrom(g: Records.Group): Person {
    val last = g.last
    val preview = when {
        last == null -> "No messages yet"
        last.mine -> "You: " + last.text
        else -> last.from.orEmpty() + ": " + last.text
    }
    val id = g.group.toHex()
    return Person(
        name = g.name,
        id = GROUP_ID + id,
        trusted = true,
        introductions = g.introductions,
        unread = g.unread.toInt(),
        preview = preview,
        group = id,
        members = g.members.toInt(),
        admin = g.admin,
        lastTime = last?.time,
        public = g.public_,
        reach = reachFrom(g.reach),
        moves = movesFrom(g),
    )
}

/** A file that came with a message. */
data class Attached(
    val name: String,
    val size: Long?,
    val index: Int,
    val messageId: String,
    /** Its media type, such as `image/jpeg`. */
    val kind: String = "",
) {
    val line: String get() = if (size != null) "$name · ${sizeWord(size)}" else name
    val picture: Boolean get() = kind.startsWith("image/")
}

/** One reaction to a message, with how many gave it. */
data class Reactions(val text: String, val count: Int, val mine: Boolean)

/** The reactions a window offers. */
val REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")

/** What a reply says of the message it answers. */
fun replyingTo(original: Message?, name: String): String {
    if (original == null) return "Replying to a message that was deleted"
    val who = if (original.mine) "you" else name
    val text = if (original.text.length > 60) original.text.take(60) + "…" else original.text
    return "Replying to $who: $text"
}

data class FileEntry(
    val name: String,
    val folder: Boolean,
    val size: Long?,
    val time: Long?,
    /** A folder of people, such as People. */
    val category: Boolean = false,
    /** Whose folder this is, for one shared with someone. */
    val who: String? = null,
    /** The group's id, for a group's folder. */
    val group: String? = null,
    /** Who added it, where it was someone other than this person. */
    val addedBy: String? = null,
) {
    val picture: Boolean get() = !folder && isPicture(name)
    val pdf: Boolean get() = !folder && name.substringAfterLast('.', "").lowercase() == "pdf"
}

/** Whether a file's name says it is a picture the phone can draw. */
fun isPicture(name: String) = name.substringAfterLast('.', "").lowercase() in
    setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")

/** What a folder is sorted by. Folders come first whatever it is. */
enum class Sort(val word: String) { Name("Name"), Modified("Modified"), Size("Size") }

/**
 * What of a folder is shown: whose names hold [search], ignoring case,
 * folders first, then in the order chosen (newest and largest first), by
 * name where that is the same.
 */
fun shownFiles(entries: List<FileEntry>, sort: Sort, search: String): List<FileEntry> {
    val s = search.trim()
    val byName = compareBy<FileEntry>({ it.name.lowercase() }, { it.name })
    val order = when (sort) {
        Sort.Name -> byName
        Sort.Modified -> compareByDescending<FileEntry> { it.time ?: Long.MIN_VALUE }.then(byName)
        Sort.Size -> compareByDescending<FileEntry> { it.size ?: Long.MIN_VALUE }.then(byName)
    }
    return entries.filter { s.isEmpty() || it.name.contains(s, ignoreCase = true) }
        .sortedWith(compareByDescending<FileEntry> { it.folder }.then(order))
}

/** Whether something can be moved into a folder: not into itself, and not where it is. */
fun canMove(from: String, toFolder: String): Boolean {
    val parent = from.substringBeforeLast('/', "")
    return from.isNotEmpty() && toFolder != parent && toFolder != from && !toFolder.startsWith("$from/")
}

/** The one folder's category of groups' folders (D88). */
const val GROUPS = "Groups"

/** What a folder of the Cardinal folder is, as the service says. */
data class Place(val kind: String = "", val who: String? = null, val name: String? = null, val group: String? = null) {
    val shared: Boolean get() = kind == "shared"
    val category: Boolean get() = kind == "category"

    /** The conversation of those it is shared with: the person's, or the group's. */
    val conversation: String? get() = group?.let { GROUP_ID + it } ?: who

    /** Who it goes for too, when something here is deleted: the person, or everyone in the group. */
    val with: String? get() = when {
        !shared -> null
        group != null -> "everyone in $name"
        else -> name
    }

    /** The page's title, and the line under it. */
    fun heading(path: String): Pair<String, String> {
        val last = path.substringAfterLast('/').takeIf { it.isNotEmpty() }
        return when {
            last == null -> "Files" to "Your Cardinal folder, the same on every device you own"
            category && path == GROUPS -> last to "A folder for each group you're in"
            category -> last to "A folder for each person you know, shared with them"
            shared && group != null -> last to "Shared with everyone in ${name ?: last}"
            shared -> last to "Shared with ${name ?: last}: you both see what is here"
            else -> last to path
        }
    }
}

/** A path in a folder. */
fun joined(folder: String, name: String) = if (folder.isEmpty()) name else "$folder/$name"

data class Device(
    val name: String,
    val note: String,
    val online: Boolean,
    val key: String = "",
    /** The service's sentence where this device speaks a Cardinal this one cannot read; it clears once they sync. */
    val unreadable: String? = null,
)

/**
 * The service's sentence for a device it cannot read, most often one on
 * another release: a device's or a contact's device's `unreadable` record
 * (its `says`), or a contact's `unreadable` text. Null where all is well.
 */
fun unreadableLine(r: Rec?): String? {
    if (r == null || !r.has("unreadable") || r.isNull("unreadable")) return null
    val said = r.optRec("unreadable")?.let { if (it.isNull("says")) "" else it.optString("says") } ?: r.optString("unreadable")
    return said.trim().ifEmpty { null }
}

/** A conversation with a person, typed: as [personFrom] reads it by name. */
fun personFrom(c: Records.Conversation): Person {
    val last = c.last
    val preview = when {
        last == null -> "No messages yet"
        last.mine -> "You: " + last.text
        else -> last.text
    }
    return Person(
        name = c.name,
        id = c.id.toHex(),
        trusted = c.trusted,
        introductions = c.introductions,
        unread = c.unread.toInt(),
        connected = c.connected,
        relayed = c.relayed,
        nearby = c.nearby,
        reach = reachFrom(c.reach),
        reachSaid = true,
        preview = preview,
        lastTime = last?.time,
        own = c.own,
        suggested = c.suggested,
        picture = c.picture,
    )
}

/** A message, typed: as [messageFrom] reads it by name. */
fun messageFrom(m: Records.Message): Message {
    val id = m.id.toHex()
    return Message(
        id = id,
        mine = m.mine,
        text = m.text,
        time = m.time,
        state = m.state,
        replyTo = m.replyTo?.toHex(),
        edited = m.edited,
        from = if (m.mine) null else m.from,
        reactions = m.reactions.map { Reactions(it.text, it.count.toInt(), it.mine) },
        files = m.attachments.mapIndexed { i, a -> Attached(a.name, a.size, i, id, a.type) },
    )
}

/** An entry of a folder, typed: as [fileFrom] reads it by name. */
fun fileFrom(f: Records.File) = FileEntry(
    name = f.name,
    folder = f.folder,
    size = f.size,
    time = f.time,
    category = f.category == true,
    who = f.who?.toHex(),
    group = f.group?.toHex(),
    addedBy = f.addedBy,
)

/** What a folder is, typed: as [placeFrom] reads it by name. */
fun placeFrom(p: Records.Place) = Place(kind = p.kind, who = p.who?.toHex(), name = p.name, group = p.group?.toHex())

/** What a contact says of their devices it cannot read, typed: as [unreadableLine] reads it by name. */
fun unreadableLine(c: Records.Contact): String? = c.unreadable?.trim()?.ifEmpty { null }

fun deviceFrom(d: Records.Device): Device {
    val note = when {
        d.this_ -> "This device"
        d.power == Records.Device.POWER_ADMIN || d.power == Records.Device.POWER_ROOT -> "Manages your other devices"
        else -> "One of your devices"
    }
    return Device(d.name, note, d.this_ || d.online, d.key.toHex(), d.unreadable?.says?.trim()?.ifEmpty { null })
}

/** What a message's state is called. The same words on every client. */
/** The squares of a QR code, row by row, without the border scanners need around it. */
class Qr(val width: Int, private val dark: BooleanArray) {
    fun isDark(x: Int, y: Int) = dark[y * width + x]

    /** The squares across the whole picture, border included. */
    val side: Int get() = width + 2 * QUIET

    companion object {
        /** The light border around the code, in squares. */
        const val QUIET = 4

        /** An invitation as a QR code. It holds the text exactly (contact.md#invitations). */
        fun of(text: String): Qr {
            val hints = mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
            val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
            return Qr(m.width, BooleanArray(m.width * m.height) { m.get(it % m.width, it / m.width) })
        }
    }
}

fun qrButton(showing: Boolean) = if (showing) "Hide QR code" else "Show QR code"

const val INVITATION_LASTS = "It works once, and stops working after 30 days."

fun stateWord(state: String, name: String): String = when (state) {
    "waiting" -> "Waiting for $name"
    "read" -> "Read"
    else -> "Sent"
}

fun messageLine(m: Message, name: String, now: Date = Date()): String {
    val time = m.time?.let { whenSaid(it, now) }
    val edited = if (m.edited) "Edited" else null
    val state = m.state?.let { stateWord(it, name) }
    return listOfNotNull(time, edited, state).joinToString(" · ")
}

/** When something happened, as a person says it. */
fun whenSaid(ms: Long, now: Date = Date()): String {
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance().apply { time = now }
    val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))
    val sameYear = then.get(Calendar.YEAR) == today.get(Calendar.YEAR)
    val days = today.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && days == 0 -> clock
        sameYear && days == 1 -> "Yesterday $clock"
        sameYear && days in 2..6 ->
            SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(ms)) + " " + clock
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ms)) + " " + clock
    }
}

fun sizeWord(bytes: Long): String {
    if (bytes < 1000) return "$bytes bytes"
    var v = bytes / 1000.0
    val units = listOf("kB", "MB", "GB", "TB")
    var unit = 0
    while (v >= 1000 && unit < units.size - 1) {
        v /= 1000
        unit += 1
    }
    return String.format(Locale.US, "%.1f %s", v, units[unit])
}

fun callLine(state: String, seconds: Long): String = when (state) {
    "calling" -> "Ringing"
    "ringing" -> "Is calling you"
    else -> String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}

fun callsOff(name: String): String =
    "You reach $name through always-on devices only, so calls are off. You can change that in About $name."

fun syncLine(status: Records.Replies.Status): String {
    val files = status.progress.filesPending
    return when {
        files == 1L -> "Fetching 1 file"
        files > 1 -> "Fetching $files files"
        status.pendingChanges -> "Saving your changes"
        else -> "Up to date"
    }
}

fun copiesLine(status: Records.Replies.Status): String {
    return when (val n = status.copies?.count ?: 0L) {
        0L -> "No copies of your files have been checked yet"
        1L -> "Your files older than an hour are on one device"
        else -> "Your files older than an hour are on $n devices"
    }
}

/** A wait in words: "3 days", "5 hours", "20 minutes". */
fun waitWords(secs: Long): String {
    val (n, unit) = when {
        secs < 60 -> maxOf(secs, 1) to "second"
        secs < 3600 -> (secs + 59) / 60 to "minute"
        secs % 86_400 == 0L -> secs / 86_400 to "day"
        secs < 172_800 -> (secs + 3599) / 3600 to "hour"
        else -> (secs + 86_399) / 86_400 to "day"
    }
    return "$n $unit${if (n == 1L) "" else "s"}"
}

/** "Bo, Cy and Di". */
fun andList(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
}

internal fun strings(a: Items?): List<String> =
    if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }

/** In About a person: whether they are told where this person's always-on devices are (D75). */
fun tellWhere(name: String) = "Tell $name where your always-on devices are"

/** Under it. */
const val TELL_WHERE_WHY = "Then their devices can find yours through them when you are not connected directly."

/** Under it, where the person said no. */
const val SAID_NO = "You said no. Your always-on devices stay out until you tick this again."

/**
 * Whether About a person shows what they are told of this person's
 * always-on devices: only where the service says (`reach`), and there is
 * something to tell or something told.
 */
fun showsHosts(p: Person, haveAlwaysOn: Boolean): Boolean {
    val r = p.reach
    return !p.isGroup && p.reachSaid &&
        (haveAlwaysOn || r.shared || r.waiting || r.saidNo || r.named.isNotEmpty())
}

/** Whether the person's yes to telling them stands, as the service says it. */
fun tellsWhere(r: Reach) = (r.shared || r.waiting || r.named.isNotEmpty()) && !r.saidNo

/**
 * What is said of the person's answer about their always-on devices for
 * someone, by what the service answers (`named`), or nothing where it says
 * nothing known.
 */
fun namedLine(named: String, who: String, device: String? = null): String? {
    val it = device ?: "That always-on device"
    return when (named) {
        "named" -> "$who can now find your devices through your always-on devices."
        "waiting" -> "Your always-on device cannot be reached right now. $who is told where it is as soon as it can be."
        "no host" -> "You have no always-on device to tell them of."
        "none" -> "$who is no longer told where your always-on devices are. They stay out until you say yes again."
        "taken out" -> "$it is no longer named for $who, and stays out until you say yes again."
        "not named" -> "$it was not named for $who. It stays out until you say yes again."
        else -> null
    }
}

/**
 * The network this phone is on, as the service says it (`network`, D76).
 * The service says when to ask; the window only asks.
 */
data class Network(
    /** The phone can tell which network it is on. */
    val known: Boolean = false,
    /** Its router's hardware address. */
    val router: String? = null,
    /** What the person calls it. */
    val name: String? = null,
    val answered: Boolean = false,
    val mine: Boolean = false,
    /** Ask "Is this your network?", quietly. */
    val ask: Boolean = false,
    /** This phone asks routers at all. */
    val routers: Boolean = false,
) {
    /** What settings say of the network this phone is on. */
    val line: String
        get() {
            // glossary: technical (Settings › Network)
            if (!known) return "This phone cannot tell which network it is on, so it never asks a router."
            val which = name?.trim()?.takeIf { it.isNotEmpty() } ?: "The network this phone is on"
            return when {
                mine -> "$which is yours."
                answered -> "$which is not yours."
                else -> "$which: you have not said whether it is yours."
            }
            // glossary: everyday
        }
}

fun networkFrom(n: Records.Network): Network = Network(
    known = n.known,
    router = n.router,
    name = n.name,
    answered = n.answered == true,
    mine = n.mine,
    ask = n.ask,
    routers = n.routers,
)

/**
 * Whether this person's devices ask routers, as the service says it
 * (`router`): the account's switch for all of them, and this phone's.
 */
data class Routers(
    /** This phone asks: both switches on. */
    val on: Boolean = false,
    val thisDevice: Boolean = false,
    val everywhere: Boolean = false,
)

/** Whether this person's devices ask routers, from `status`'s `router`. */
fun routersFrom(r: Records.Router) = Routers(r.on, r.thisDevice, r.everywhere)

/** What `router` answers of asking routers, typed: as [routersFrom] reads it by name. */
fun routersFrom(r: Records.Replies.Router) = Routers(r.on, r.thisDevice, r.everywhere)

/**
 * Whether others see what this person has read, from `read-markers`
 * (`{on}`); null where the service cannot say, and nothing is shown.
 */
fun readMarkersFrom(reply: Records.Replies.ReadMarkers?): Boolean? = reply?.on

/** The quiet question, and what it is for. */
const val NETWORK_QUESTION = "Is this your network?"
const val NETWORK_WHY = "If it is, your devices can make it easier for the people you trust to reach " +
    "you here. Say no at someone else's."

// glossary: technical (Settings › Network)
/** The words of network settings. */
const val MY_NETWORK = "This is my network"
const val MY_NETWORK_WHY = "Your answer holds on all your devices. A network is known by its router, " +
    "so a network that is not yours stays not yours wherever you take this device."
const val ASK_ROUTERS = "Ask routers on my networks"
const val ASK_ROUTERS_WHY = "On your own networks only, and on all your devices: your devices ask the " +
    "router to let the people you trust reach them, and tell those people the address it gives."
const val THIS_DEVICE_ASKS = "This device asks too"
const val THIS_DEVICE_ASKS_WHY = "Off, this device never asks a router, wherever it is."
// glossary: everyday

/** The words of the read-marker setting (`profiles.md`, "Read markers are the person's to give"). */
const val READ_MARKERS = "Let others see when I've read their messages"
const val READ_MARKERS_OFF = "When this is off, others won't see what you've read. You still see " +
    "what they've read, where they let you."

/**
 * Bluetooth on this phone, as the service says it (`bluetooth`,
 * `carriers/ble.md`, D74). Two switches and three states: off; on while
 * Cardinal is open (`open`); on while it is closed too (`always`).
 */
data class BluetoothState(
    /** `off`, `open` (while a window is) or `always`. */
    val mode: String = "off",
    val on: Boolean = false,
    /** Whether the radio can be used; null where the service has not asked it. */
    val available: Boolean? = null,
    /** Why it cannot be used, where it cannot, in the service's words. */
    val whyNot: String? = null,
    /** What stopped it last, where something did. */
    val error: String? = null,
    /**
     * Whether the phone's Bluetooth is too old for Cardinal (`too_old`): it
     * cannot send the extended advertisements Cardinal needs. The switches
     * then stay off and cannot be turned on.
     */
    val tooOld: Boolean = false,
) {
    /** The first switch: on while Cardinal is open, or always; never on a radio too old. */
    val nearby: Boolean get() = mode != "off" && !tooOld

    /** The second: also while Cardinal is closed. */
    val closedToo: Boolean get() = mode == "always" && !tooOld

    /** What to say under the switches, plainly; null where there is nothing to say. */
    val line: String?
        get() = when {
            tooOld -> BLUETOOTH_TOO_OLD
            whyNot != null -> "Bluetooth can't be used now. ${sentence(whyNot)}"
            !nearby -> null
            error != null -> "Bluetooth stopped. ${sentence(error)} It is tried again by itself."
            on -> "On now: your devices and the people you trust are found when they are in range."
            else -> null
        }
}

/** A message from the service as a sentence of its own. */
internal fun sentence(s: String): String =
    s.trim().replaceFirstChar { it.uppercaseChar() }.let { if (it.endsWith(".")) it else "$it." }

/** The mode the two switches make: the second means nothing with the first off. */
fun bluetoothMode(nearby: Boolean, closedToo: Boolean): String = when {
    !nearby -> "off"
    closedToo -> "always"
    else -> "open"
}

/** Bluetooth on this phone, from `status`'s `bluetooth`. */
fun bluetoothFrom(b: Records.Bluetooth) = bluetoothState(b.mode, b.on, b.available, b.whyNot, b.error, b.tooOld)

/** Bluetooth on this phone, from `bluetooth`'s answer. */
fun bluetoothFrom(b: Records.Replies.Bluetooth) = bluetoothState(b.mode, b.on, b.available, b.whyNot, b.error, b.tooOld)

private fun bluetoothState(mode: String, on: Boolean, available: Boolean?, whyNot: String?, error: String?, tooOld: Boolean?) = BluetoothState(
    mode = mode,
    on = on,
    available = available,
    whyNot = whyNot?.ifBlank { null },
    error = error?.ifBlank { null },
    tooOld = tooOld == true,
)

/**
 * What a new device says of its pairing, from `pair-status` or `status`'s
 * `pairing`: the power the device that typed its code chose for it
 * (`power`), before it joins; or why the pairing stopped. Nothing while the
 * code waits to be typed.
 */
fun pairingLine(p: Records.Pairing?): String? = p?.let { pairingLine(it.state, it.power, it.admin, it.error) }

/** The same, from `pair-status`. */
fun pairingLine(p: Records.Replies.PairStatus): String? = pairingLine(p.state, p.power, p.admin, p.error)

private fun pairingLine(state: String, power: String?, admin: String?, error: String?): String? {
    val by = admin?.ifBlank { null }?.let { " $it is adding it." } ?: ""
    return when (state) {
        Records.Replies.PairStatus.STATE_JOINING, Records.Replies.PairStatus.STATE_JOINED -> when (power?.ifBlank { null }) {
            "admin" -> "This device will be able to manage your other devices: add and remove them.$by"
            "device" -> "This device will join as one of your devices. It cannot add or remove others.$by"
            else -> by.trim().ifEmpty { null }
        }
        Records.Replies.PairStatus.STATE_FAILED -> error?.ifBlank { null }?.let { "Adding this device did not finish: ${sentence(it)}" }
            ?: "Adding this device did not finish."
        else -> null
    }
}

/** Once a new device has joined (`pair-status` `joined`), what it joined as. */
fun joinedLine(p: Records.Replies.PairStatus): String? = when (p.power.takeIf { p.state == Records.Replies.PairStatus.STATE_JOINED }) {
    "admin" -> "This device joined. It can manage your other devices."
    "device" -> "This device joined as one of your devices."
    else -> null
}

const val ADD_AS_ADMIN = "Let it manage your other devices"
const val ADD_AS_ADMIN_WHY = "Then it can add and remove your devices, as this one can. Leave it off for a " +
    "device other people use too."

const val BLUETOOTH = "Bluetooth: find people nearby with no network"
const val BLUETOOTH_WHY = "Your own devices, and the people you trust, are found when they are in range, " +
    "with no network at all. On while Cardinal is open."
const val BLUETOOTH_CLOSED = "Also while Cardinal is closed"
const val BLUETOOTH_CLOSED_WHY = "Keeps looking in the background, as far as the phone lets it. Costs some battery."
const val BLUETOOTH_TOO_OLD = "This phone's Bluetooth is too old for Cardinal to find people nearby. " +
    "Wi-Fi and the internet still work."
const val BLUETOOTH_REFUSED = "Without the phone's permission, Cardinal cannot use Bluetooth."

/**
 * What one space costs on this phone (`space-usage`, D85): the bytes of
 * files current state refers to, of history only older versions and
 * deleted files refer to, and of its log, for what this phone holds.
 */
data class SpaceUsage(val space: String, val name: String, val live: Long, val history: Long, val log: Long)

fun usageFrom(u: Rec) = SpaceUsage(
    space = u.optString("space"),
    name = u.optString("name").ifEmpty { "A space" },
    live = u.optLong("live_bytes"),
    history = u.optLong("history_bytes"),
    log = u.optLong("log_bytes"),
)

/** "Files 1.2 MB, history 300.0 kB, log 40.0 kB". */
fun usageLine(u: SpaceUsage) = "Files ${sizeWord(u.live)}, history ${sizeWord(u.history)}, log ${sizeWord(u.log)}"

/**
 * How long this phone keeps history, from what the service says of old
 * versions (`status`'s `old.keep`: "30 days", "forever" or "0 days").
 */
fun keepLine(keep: String): String {
    val k = keep.trim().lowercase()
    return when {
        k.isEmpty() -> "This phone keeps history as Cardinal's default says."
        k == "forever" -> "This phone keeps all history."
        k.trimEnd('s').removeSuffix("day").trim() == "0" -> "This phone keeps no history."
        else -> "This phone keeps history for $k."
    }
}

/**
 * The days typed for keeping history, as the service takes them
 * (`keep-old`), or nothing where they are not a number of days.
 */
fun keepDays(typed: String): String? = typed.trim().toLongOrNull()?.takeIf { it >= 0 }?.let { "$it days" }

/**
 * This app's suggestion only (D85): 30 days of history. The service holds
 * one period for every space on this phone, so conversations, which this
 * app would keep in full, keep it as long as files do; all history is one
 * tap away.
 */
const val KEEP_DAYS_SUGGESTED = "30"
const val KEEP_HISTORY = "Keep history for"
const val KEEP_HISTORY_WHY = "Older versions of files and deleted files are let go after this many days, on this phone. " +
    "What is current is never let go."
const val KEEP_ALL = "Keep all history"
const val EMPTY_NOW = "Empty now on this phone"
const val EMPTY_NOW_WHY = "Lets every older version and deleted file go from this phone at once. Your other devices " +
    "keep theirs; empty them from each."

/** Said once history is emptied (`history-empty`). */
fun emptiedLine(bytes: Long, objects: Long) =
    if (objects == 0L) "There was no history to empty on this phone." else "${sizeWord(bytes)} of history let go on this phone."

/**
 * Whose a voice on a group call is, as the `call` reply's `voices` names it:
 * the name this person gives them (a contact's, or the group's), their
 * picture, and whether it is another device of this person's own.
 */
data class CallVoice(val name: String, val picture: String?, val contact: Boolean, val you: Boolean) {
    /** What a face says under it. */
    val shown: String get() = name.ifEmpty { if (you) "You, on another device" else "" }
}

/** The voices of a call, typed: as [voicesFrom] reads them by name. */
fun voicesFrom(call: Records.Call): Map<String, CallVoice> = call.voices.orEmpty().associate { v ->
    v.voice.toHex() to CallVoice(v.name, v.picture?.takeIf { it.isNotEmpty() }, v.contact, v.you)
}

/** How the last call ended, as `call` says it: its id, how, and the other side's name. */
data class CallEnd(val id: String, val how: String, val name: String)

fun callEndFrom(e: Records.CallEnded?): CallEnd? = e?.let { CallEnd(it.id.toHex(), it.how, it.name) }

/**
 * The call under way, as the window takes it from `call`, read once:
 * AppModel's call (loadCall, its cameras, a group call's ring), the ring's
 * notice and the missed call's take all of it from here, and nothing else
 * of the reply.
 */
data class CallNow(
    val name: String,
    val id: String,
    val picture: String?,
    val state: String,
    val seconds: Long,
    val inGroup: Boolean,
    /** Between two, who; in a group, null. */
    val who: String?,
    val group: String?,
    val people: Int?,
    val voices: Map<String, CallVoice>,
    /** Between two, whether the ring offers video. */
    val offersVideo: Boolean,
    /** Between two, whether the other side takes video. */
    val theyTakeVideo: Boolean,
    /** Whether the service says whose cameras are on (one before them does not); and whose are, in its order. */
    val camerasSaid: Boolean,
    val camerasOn: Set<String>,
    /** In a group: who is on the call, by identity. */
    val onTheCall: Set<String>,
    /** Who looks after the group, this person among them as "you". */
    val admins: List<String>,
    val forCall: Boolean,
    /** Who rang, never this person: their id, name and picture, where the service says. */
    val callerId: String?,
    val callerName: String?,
    val callerPicture: String?,
    val joins: Boolean,
    val reach: Reach,
    /** The conversation the call is of, as the app keys one. */
    val conversation: String,
)

fun callNowFrom(c: Records.Call): CallNow {
    val inGroup = c.group != null
    val voices = c.voices.orEmpty()
    val caller = c.caller?.takeIf { !it.you }
    return CallNow(
        name = c.name,
        id = c.id.toHex(),
        picture = c.picture,
        state = c.state,
        seconds = c.seconds ?: 0L,
        inGroup = inGroup,
        who = if (inGroup) null else c.who.toHex(),
        group = c.group?.toHex(),
        people = c.people?.toInt(),
        voices = voicesFrom(c),
        offersVideo = names(c.offered, VIDEO_FORMAT_BYTES),
        theyTakeVideo = theyTakeVideo(c),
        camerasSaid = if (inGroup) voices.isNotEmpty() else c.camera != null,
        camerasOn = if (inGroup) {
            voices.filter { it.camera }.mapTo(LinkedHashSet()) { it.voice.toHex() }
        } else {
            if (c.camera == true) setOf(Cameras.THEM) else emptySet()
        },
        onTheCall = voices.map { it.identity.toHex() }.toSet(),
        admins = c.admins.orEmpty().mapNotNull { if (it.you) "you" else it.name.ifEmpty { null } },
        forCall = c.forCall == true,
        callerId = caller?.id?.toHex(),
        callerName = caller?.name?.ifEmpty { null },
        callerPicture = caller?.picture?.ifEmpty { null },
        joins = c.joins == true,
        reach = c.reach?.let(::reachFrom) ?: Reach(),
        conversation = c.group?.let { GROUP_ID + it.toHex() } ?: c.who.toHex(),
    )
}

/** What a missed call's notice says: in which conversation, headed how, and whose picture. */
data class MissedCall(val conversation: String, val title: String, val picture: String?)

/** A call that rang and was not answered, as its notice says it: [shown] is what the ring was headed by. */
fun missedCallFrom(call: Records.Call, shown: String?): MissedCall {
    val name = call.name.ifEmpty { "someone" }
    return MissedCall(callNowFrom(call).conversation, missedRingLine(call, shown ?: name), call.picture)
}

/** The group calls under Calls, from `groups`: each, and what its members are asked again for (how many, and the names). */
fun callGroupsFrom(groups: Records.Replies.Groups, made: List<Person>, them: List<Person>): List<Pair<CallGroup, String>> {
    val names = them.joinToString("\u0000") { it.id + "=" + it.name }.hashCode()
    val out = mutableListOf<Pair<CallGroup, String>>()
    for (g in groups.groups.filter { it.forCall == true }) {
        val id = g.group.toHex()
        out += CallGroup(
            id, g.name, lastCallFrom(g.lastCall),
            person = made.firstOrNull { it.group == id }, role = g.role.orEmpty(),
        ) to "${g.members.toInt()}/$names"
    }
    for (o in groups.offers.filter { it.forCall == true }) {
        val id = o.group.toHex()
        out += CallGroup(
            id, o.name, lastCallFrom(o.lastCall),
            offer = offerFrom(o), from = o.from,
        ) to "${o.members.toInt()}/$names"
    }
    return out
}

/** This person's role in each group, by its id, from `groups`. */
fun groupRolesFrom(groups: Records.Replies.Groups): Map<String, String> = groups.groups.associate { it.group.toHex() to it.role.orEmpty() }

/** The groups offered that wait above everything: from a service with groups made for a call, not those. */
fun offersWaiting(groups: Records.Replies.Groups, api: Int): List<Records.Offer> =
    groups.offers.filter { api < CALL_GROUPS_API || it.forCall != true }

/** What a conversation with a person shows of them from `contacts`: how they met, recovered, and unreadable. */
fun contactLines(contacts: Records.Replies.Contacts, id: String, people: List<Person>): Triple<String, Recovered?, String?> {
    val mine = id.hexBytes()
    val theirs = contacts.contacts.firstOrNull { mine != null && it.identity.contentEquals(mine) }
    return Triple(
        metLine(theirs?.met),
        theirs?.let { recoveredLine(people.firstOrNull { p -> p.id == id }?.name ?: it.name, it) },
        theirs?.let(::unreadableLine),
    )
}

/** Trusted contacts this person could ask to be a guardian, by name. */
fun trustedNames(contacts: Records.Replies.Contacts): List<String> = contacts.contacts.filter { it.trusted && !it.refused }.map { it.name }

/** The people a file can be shared with: name, id and category, in order. */
fun sharableFrom(contacts: Records.Replies.Contacts): List<Triple<String, String, String>> = contacts.contacts
    .filter { !it.refused }
    .map { Triple(it.name, it.identity.toHex(), it.category) }
    .sortedWith(compareBy({ it.third }, { it.first.lowercase() }))

/** The conversation a folder in Files is shared with, as the app keys one: a group's, or a person's (none for one of neither). */
fun conversationOf(f: Records.File): String = f.group?.let { GROUP_ID + it.toHex() } ?: f.who?.toHex().orEmpty()

/** One earlier or current version of a file, as `history` lists it. */
data class FileVersion(
    val version: Long,
    val current: Boolean = false,
    /** The device that wrote it. */
    val device: String = "",
    val time: Long? = null,
    val size: Long? = null,
    /** Whether its content is on this device. */
    val here: Boolean = true,
    /** Who wrote it, where that was someone else: this person's name for them, or the group's. */
    val by: String? = null,
)

fun versionFrom(v: Records.Version) = FileVersion(
    // A version is always numbered (the tables leave it optional for older services' sake).
    version = v.version ?: throw NoSuchElementException("no version"),
    current = v.current == true,
    device = v.device,
    time = v.time,
    size = v.size,
    here = v.here ?: true,
    by = v.by?.takeIf { it.isNotEmpty() },
)

/** A name, unless it is only the start of an id: a name nobody gave is never shown. */
fun givenName(name: String): String? {
    val idLike = name.length >= 8 && name.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    return name.takeIf { it.isNotBlank() && !idLike }
}

/** A version's title: when it was written, and Now for the one there now. */
fun versionTitle(v: FileVersion, now: Date = Date()): String {
    val at = v.time?.let { whenSaid(it, now) }.orEmpty()
    return when {
        v.current && at.isEmpty() -> "Now"
        v.current -> "$at · Now"
        at.isEmpty() -> "Version ${v.version}"
        else -> at
    }
}

/**
 * Under it: who wrote it, where that was someone else, or else on which of
 * the person's devices, and how large. Someone, or a device, known only by
 * an id is never shown by it.
 */
fun versionLine(v: FileVersion): String {
    val by = when {
        v.by != null -> givenName(v.by)?.let { "By $it" } ?: "By someone else"
        else -> givenName(v.device)?.let { "From $it" } ?: "From one of your devices"
    }
    return listOfNotNull(by, v.size?.let(::sizeWord)).joinToString(" · ")
}

/** The versions as shown: the newest first. */
fun versionsShown(v: List<FileVersion>) = v.sortedByDescending { it.version }

/** Whether Versions… is offered: a file, in the person's own files or a folder shared with someone or a group. */
fun offersVersions(f: FileEntry, place: Place) = !f.folder && !f.category && !place.category

/** A part of a path in the cache made of an id or a name: its letters, digits and dashes, and `_` for anything else. */
private fun safePart(s: String) = s.map { if (it.isLetterOrDigit() && it.code < 128 || it == '-') it else '_' }.joinToString("")

/**
 * Where an earlier version of a file is kept to be opened, without bringing
 * it back: under its own name, in the cache, in the folder of the
 * conversation of those it is shared with (`chat`), or else with the
 * person's own files opened, one folder for each version of each file.
 */
fun versionFile(cache: File, chat: String?, path: String, version: Long, name: String): File {
    // The path's hash names its folder: a path can be longer than a name may be.
    var h = -0x340d631b7bdddcdbL
    for (b in path.toByteArray(Charsets.UTF_8)) {
        h = (h xor (b.toLong() and 0xff)) * 0x100000001b3L
    }
    val folder = if (chat != null) File(File(cache, "conversations"), safePart(chat)) else File(cache, "open")
    return File(File(folder, "version-%016x-%d".format(h, version)), File(name).name)
}

/** Something deleted from a folder, as `deleted` lists it. */
data class DeletedFile(
    val id: String,
    val name: String,
    val folder: Boolean = false,
    /** When it was deleted. */
    val time: Long? = null,
    /** The device it was deleted on, where it was this person, and else who deleted it. */
    val by: String? = null,
    val mine: Boolean = false,
    val size: Long? = null,
)

fun deletedFrom(d: Records.DeletedFile) = DeletedFile(
    id = d.id.toHex(),
    name = d.name,
    folder = d.folder,
    time = d.time,
    by = d.by?.takeIf { it.isNotEmpty() },
    mine = d.mine == true,
    size = d.size,
)

/** Under its name in Recently deleted: when, by whom, and how large. An id is never shown. */
fun deletedLine(d: DeletedFile, now: Date = Date()): String {
    val at = d.time?.let { whenSaid(it, now) }?.takeIf { it.isNotEmpty() }
    val named = d.by?.let(::givenName)
    val by = when {
        d.mine && named != null -> "by you, on $named"
        d.mine -> "by you"
        named != null -> "by $named"
        else -> "by someone else"
    }
    val first = if (at != null) "Deleted $at $by" else "Deleted $by"
    val second = if (d.folder) "Folder" else d.size?.let(::sizeWord)
    return listOfNotNull(first, second).joinToString(" · ")
}

/** Whether `undelete` must be told which of `name` to bring back: more than one of that name was deleted there. */
fun undeleteNeedsId(listed: List<DeletedFile>, name: String) = listed.count { it.name == name } > 1

/** What bringing back something deleted says: where it is now, where that is not the name it had. */
fun undeletedNote(name: String, nowAt: String): String {
    val shown = nowAt.substringAfterLast('/')
    return if (shown.isEmpty() || shown == name) "Restored $name" else "Restored as $shown"
}

/** Recently deleted's line under its title. */
fun deletedHeading(folder: String): String =
    folder.substringAfterLast('/').takeIf { it.isNotEmpty() }?.let { "What was deleted from $it" }
        ?: "What was deleted from your files"
