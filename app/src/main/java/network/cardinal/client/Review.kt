package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref

/*
 * After a loss: the review (clients.md, "Recovery, step by step", step 7;
 * spaces.md, "After a loss, the person reviews each space"; D212, D243),
 * the marks on what a removed device wrote, removing a device, and whom
 * the person guards (D247, D259). The words are the GTK window's (gtk2-3)
 * where clients.md gives none.
 */

/** clients.md's step 7, the review's title. */
const val REVIEW_TITLE = "Review your spaces"

/** clients.md: covers every entry of the removed keys in a space. */
const val REVIEW_KEEP_ALL = "Keep all"

/** clients.md: leaves out an entry and what the removed key wrote after it. */
const val NOT_ME = "Not me, from this one on"

/**
 * Beside what a removed device wrote last in a place of the review: that
 * alone is left out. In a conversation it is a message; elsewhere what the
 * service says the device did, last thing first.
 */
fun lastNotMe(conversation: Boolean) = if (conversation) "This wasn't me" else "The last change wasn't me"

/** Under that, with [lines] of them in the place: what is kept there, which with more than one device's work is the others' too. */
fun restKept(lines: Int) = if (lines > 1) "Everything else is kept." else "Everything before it is kept."

/** Keep all, but what is marked not to be theirs and what came after. */
const val KEEP_THE_REST = "Keep the rest"

/** Above the spaces, where more than one waits here: all of them at once, asked once more first (D374). */
const val KEEP_EVERYTHING = "Keep everything"
const val KEEP_EVERYTHING_TITLE = "Keep everything?"

fun everythingSays(places: Int) = "Says of all $places places at once that it was you."

/** Before it is done: [marked] of them say of something that it was not them. */
fun keepEverythingAsks(places: Int, marked: Int) =
    "This says that what waits in all $places places was you. It cannot be taken back." +
        if (marked > 0) " What you marked as not you is left out." else ""

/** After it: how many were kept, and how many are left. */
fun everythingKeptLine(kept: Int, left: Int): String {
    fun places(n: Int) = if (n == 1) "1 place" else "$n places"
    return when {
        left == 0 -> "Kept what was yours in ${places(kept)}."
        kept == 0 -> "Nothing could be kept. Each one says why."
        else -> "Kept what was yours in ${places(kept)}. ${places(left)} could not be kept."
    }
}

/** Above the spaces, of each that could not be kept: why. */
fun notKeptLine(name: String, why: String) = "Not kept: $name. ${sentence(why)}"

/**
 * How many of the person's spaces wait for their review, which a window
 * shows on every device until none are left (`reviews_waiting`, D243).
 */
fun reviewsWaitingLine(n: Long?): String? = when {
    n == null || n <= 0 -> null
    n == 1L -> "1 of your spaces waits for your review."
    else -> "$n of your spaces wait for your review."
}

/** What the review is, above it. */
const val REVIEW_WHY = "A device of yours was removed. Here is each place where it wrote something last, with nothing " +
    "of yours from another device after it. That is set aside, here and for the others there, until you say it was " +
    "you; messages are shown, marked as not confirmed. Nothing is lost.\n\nKeep all says it was you, and cannot be " +
    "taken back. If the last of it wasn't you, tick that: it alone is left out, and everything before it is kept."

/** What a person's old devices noted, in the journal, and how far they had read (D258). */
const val JOURNAL_NOTE = "The people your old devices noted, and how far you had read. Until you keep them, " +
    "the people only they noted are marked so."

/** What the service says of a group's change among what a device wrote (`review`'s `latest`). */
private const val MOVED_IT = "Moved it"

/** Said where nothing waits. */
const val NOTHING_WAITS = "Nothing waits for your review."

/**
 * One space of the review as it is shown: its name, the latest of the
 * removed keys' work there (each by its id, as `review-keep`'s `not_me`
 * takes it, with what it says), whether it is here to be kept, and a
 * line in place of those where there is one.
 */
data class ReviewShown(
    val space: Id,
    val name: String,
    val latest: List<Pair<Id, String>>,
    val held: Boolean,
    val note: String?,
    /** What the removed keys changed in the group, which waits for the answer: each by its id, for `not_me`, and in words (D334). */
    val changes: List<Pair<Id, String>> = emptyList(),
    /** Its conversation: a group's by its id, a person's by `who` (D300); none where the service does not say. */
    val chat: ConversationId? = null,
)

fun reviewShown(r: Records.Review, journal: Boolean = false, now: java.util.Date = java.util.Date()): ReviewShown {
    val isJournal = journal || r.name == "Your journal"
    val note = when {
        !r.held -> "Not on this device yet: it is reviewed here when it arrives."
        isJournal -> JOURNAL_NOTE
        r.latest.isEmpty() && r.changes.isNullOrEmpty() -> "Keep all keeps what the device wrote here."
        else -> null
    }
    val changes = r.changes.orEmpty().mapNotNull { c ->
        c.id?.let { Id(it) to "${lostDevice(c.device)} ${didTo(r.name, changeFrom(c))}$WAITS_FOR_YOU" }
    }
    // A change is said once, as what it did, and not again among what was
    // written, where the service lists it as [MOVED_IT] by another id.
    val said = r.changes.orEmpty().mapNotNull { it.at }
    val latest = if (isJournal) emptyList() else r.latest.filterNot { it.text == MOVED_IT && it.time in said }.map { m ->
        val text = m.text.trim().ifEmpty { "A file" }
        Id(m.id) to (m.time?.let { "${whenSaid(it, now)}: $text" } ?: text)
    }
    val chat = when {
        r.group -> ConversationId.of(Id(r.space))
        r.who != null -> ConversationId.with(Id(r.who!!))
        else -> null
    }
    return ReviewShown(Id(r.space), r.name, latest, r.held, note, changes, chat)
}

/**
 * Whether a message is one of the person's own that awaits their review
 * (D281): written with a device of theirs since removed, not confirmed
 * yet, and not said already not to be theirs. Each offers [NOT_ME]
 * where the conversation shows it.
 */
fun awaitsReview(m: Message) = m.mine && m.unconfirmed && !m.notTheirs

/** Beside a space of the review: its conversation, where each message awaiting review offers [NOT_ME]. */
const val REVIEW_SEE_ALL = "See them in the conversation"

/**
 * What `review-keep` leaves out of a space: each message ticked in the
 * review, then each marked [NOT_ME] in its conversation ([marked]:
 * a message's id to its conversation), once each.
 */
fun notMeMarked(chat: ConversationId?, marked: Map<Id, ConversationId>, ticked: List<Id>): List<Id> =
    ticked + marked.filter { (id, c) -> chat != null && c == chat && id !in ticked }.keys.sortedBy { it.hex }

/** In the review, of a space's messages marked in its conversation and not among those shown. */
fun markedThereLine(n: Int) =
    if (n == 1) "1 more marked as not you in the conversation." else "$n more marked as not you in the conversation."

/** A group change of a removed device's, in the review: the person's, or not. */
const val KEEP_CHANGE = "Keep"
const val NOT_ME_CHANGE = "Not me"

/** The keep button's words: Keep all, or, with some marked, the rest; with [nothingElse] than those, only that it is said. */
fun keepWords(marked: Int, nothingElse: Boolean = false) = when {
    marked == 0 -> REVIEW_KEEP_ALL
    nothingElse -> "Done"
    else -> KEEP_THE_REST
}

/** `group-confirm-move`: exactly the moves shown, each with the group it moved to where the service says it. */
fun confirmAsk(group: ConversationId, moves: List<Pair<Id, Id?>>) = Asks.GroupConfirmMove(
    group = group.groupRef,
    moves = moves.map { it.first.bytes },
    to = moves.mapNotNull { it.second?.bytes }.takeIf { it.isNotEmpty() && it.size == moves.size },
)

/** `recover-kept-seen` for whom a lost device added: exactly those shown. */
fun keptMembersAsk(shown: List<KeptMember>) = Asks.RecoverKeptSeen(
    members = shown.map { Records.KeptMemberSeen(it.space.bytes, it.who.bytes) },
)

/** `review-keep` of a space, leaving out each message marked. */
fun reviewKeep(space: Id, notMe: List<Id>) = Asks.ReviewKeep(space = Ref.Id(space.bytes), notMe = notMe.map { it.bytes })

/** Said once a space is reviewed. */
fun reviewKeptLine(name: String, notMe: Int) =
    if (notMe == 0) "Kept what was yours in $name." else "Kept what was yours in $name, but for what you marked and what came after it."

/**
 * A message of a removed key, shown marked in place, never hidden
 * (`spaces.md#authors`, D212, D230): not confirmed yet, or, after the
 * review, not theirs. [who] wrote it; [recovered], whether they were
 * recovered by guardians, where that is known.
 */
fun setAsideMark(m: Message, who: String, recovered: Boolean? = null): String? = when {
    m.notTheirs -> if (m.mine) "You said this wasn't you." else "$who says they didn't write this."
    !m.unconfirmed -> null
    m.mine -> "You haven't confirmed this yet: the device it came from was removed."
    recovered == true -> "$who was recovered and hasn't confirmed this yet."
    recovered == false -> "$who lost the device this came from and hasn't confirmed it yet."
    else -> "$who hasn't confirmed this yet: the device it came from was removed."
}

/** What was set aside of a device a recovery removed: it waits for the person's review (D212). */
fun setAsideLine(n: Long, name: String) = "$n things written with $name are set aside until you say they were yours."

/**
 * Whom the person guards whose guardian keys a lost device held, on the
 * device that recovered or removed it (D247, D259): the service's words,
 * or the same from its names.
 */
fun lostHeldLine(t: Records.Replies.Guarding): String? {
    saidText(t.lostHeldWords)?.let { return sentence(it) }
    val names = t.lostHeld?.takeIf { it.isNotEmpty() } ?: return null
    return "Your lost device held what you need to guard ${andList(names)}. Tell them, so they can make you their " +
        "guardian again."
}

/** Beside each of the person's other devices. */
const val REMOVE_DEVICE = "Remove…"

/**
 * How a device goes (`spaces.md#authors`, D374): no longer used; lost, and
 * nobody else could have used it, which the service removes the same way;
 * or lost, and somebody might have. Only then is what it wrote last set
 * aside, which is what `remove-device` calls [lost].
 */
enum class Gone(val lost: Boolean) { Retired(false), Unused(false), MaybeUsed(true) }

/** The first question: each answer, with what follows under it. */
const val REMOVE_RETIRED = "I no longer use it"
const val RETIRED_SAYS = "What it wrote is kept."
const val REMOVE_LOST = "It was lost or stolen"
const val LOST_SAYS = "You are asked one thing more."

/** The second, of a lost one (D374), and what counts as no. */
const val COULD_SOMEBODY = "Could somebody else have used it?"
const val USED_MEANS = "If it was locked when it went missing, and nobody else can open it, nobody could have used it."
const val NOBODY = "No, nobody else could have used it"
const val NOBODY_SAYS = "Everything it wrote is kept, for good. If something it wrote arrives only later, you are asked " +
    "about that."
const val SOMEBODY = "Yes, or I'm not sure"
const val SOMEBODY_SAYS = "The last things it wrote, with nothing of yours from another device after them, are set " +
    "aside, here and for the people you share with, until you say it was you. Nothing is lost."

/** While the removal goes on: what the device wrote is fetched first, but of one somebody might have used, of which nothing is. */
fun removingLine(name: String) = "Removing $name…"
fun removingSays(gone: Gone) = (if (gone.lost) "" else "What it wrote is fetched first. ") + "That can take a few seconds."

/**
 * After a lost device nobody else could have used was removed: whom the
 * person guards, whose guardian keys it held all the same (D247, D374).
 * The service notes them only of one somebody might have used, so they are
 * those the person guards now, or said yes to.
 */
fun stillHeldLine(device: String, t: Records.Replies.Guarding): String? {
    val names = (t.guarding.map { it.name } + t.accepted + t.namedInChange).distinct()
    if (names.isEmpty()) return null
    return "$device held what you need to guard ${andList(names)}. If somebody ever gets into it, tell them, so they " +
        "can make you their guardian again."
}
const val REMOVE = "Remove"

fun removeDeviceTitle(name: String) = "Remove $name?"

fun removeDeviceSays(name: String) =
    "$name will no longer be one of your devices: from now on it can't read or change anything of yours."

/** The service says only the recovery words can (error 5): its words, and what to do. */
fun removeWordsSays(why: String) = "${sentence(why)} Type your 24 recovery words to remove it."

/**
 * What removing a device says, from `remove-device`'s reply: what became of
 * what it wrote, and what it added that stays, which software MUST show
 * (`identity.md`), and what of it a successor carried (D295).
 */
fun removedLines(
    r: Records.Replies.RemoveDevice,
    lost: Boolean,
    owns: (Id) -> Boolean = { false },
): List<String> {
    val name = r.name
    return listOf(
        if (lost) {
            "Removed $name. The last things it wrote, and whatever of its still arrives, are set aside, here and for " +
                "the people you share with, until you say it was you. Nothing is lost."
        } else {
            "Removed $name. Everything it wrote that has arrived is kept. If something it wrote arrives only later, " +
                "you are asked about that."
        },
    ) + removalShown(name, r, done = true, owns) + changesLeft(r, done = true)
}

private const val A_GROUP = "a group"

/** The group a change was made in, as the service names it. */
fun groupNamed(c: Records.GroupChange): String = c.name?.trim()?.ifEmpty { null } ?: A_GROUP

/**
 * What a removal of the device [name] leaves, as `remove-device` says it,
 * done or previewed (D305): the devices and members it added, which stay,
 * and what of its work a successor carried, which stays there. Of a group
 * the person [owns], they may take those out themselves.
 */
fun removalShown(name: String, r: Records.Replies.RemoveDevice, done: Boolean, owns: (Id) -> Boolean = { false }): List<String> {
    val out = mutableListOf<String>()
    r.keysAdded?.takeIf { it.isNotEmpty() }?.let { out += "$name added ${andList(it)}, which stay your devices until you remove them too." }
    // Whom only this removal keeps (D338) is said with what to do about it, and not twice.
    val kept = keptMembersFrom(r.keptMembers)
    out += kept.map(::keptMemberLine)
    for (m in r.membersAdded.orEmpty()) {
        val rest = m.members.filter { who -> kept.none { it.space == Id(m.space) && it.member == who } }
        val until = when {
            !owns(Id(m.space)) -> "they stay until its owner takes them out"
            done -> "you can take them out"
            else -> "you can take them out afterwards"
        }
        if (rest.isNotEmpty()) out += "$name added ${andList(rest)} to ${m.name}; $until."
    }
    out += carriedLines(name, r.carried.orEmpty())
    return out
}

/**
 * What becomes of the group changes a lost device made (D334), before its
 * removal or once it is [done]: those that stand, to undo, and those that
 * wait for the person's word; and where each is answered.
 */
fun changesLeft(r: Records.Replies.RemoveDevice, done: Boolean): List<String> {
    val stand = keptChangesFrom(r.keptChanges).map { k ->
        "${lostDevice(r.name)} ${didTo(k.group, k.moved.change)}. " +
            if (k.canUndo) "That stands. Undo it, if it wasn't you." else sentence(k.undo.ifEmpty { "That stands" })
    }
    val (handed, waiting) = r.waitingChanges.orEmpty().partition { !it.handedTo.isNullOrBlank() }
    val wait = waiting.map { "${lostDevice(r.name)} ${didTo(groupNamed(it), changeFrom(it))}$WAITS_FOR_YOU" }
    val undone = handed.map {
        val group = groupNamed(it)
        "${lostDevice(r.name)} ${didTo(group, changeFrom(it))}. That is undone, unless you say in $group that it was you."
    }
    val answered = stand + wait
    return answered + listOfNotNull(CHANGES_ANSWERED.takeIf { done && (answered.isNotEmpty() || !r.keptMembers.isNullOrEmpty()) }) + undone
}

/** Where what a lost device did is answered: the cards and the review there. */
const val CHANGES_ANSWERED = "You can answer this at the top of Chats."

/** Per group a successor carried work of the device [device] into: what stays there (D295). */
fun carriedLines(device: String, carried: List<Records.CarriedWork>): List<String> =
    carried.filter { it.messages.isNotEmpty() || it.other > 0 }.map { w ->
        val what = listOfNotNull(
            when (val n = w.messages.size) { 0 -> null; 1 -> "1 message"; else -> "$n messages" },
            when (val n = w.other) { 0L -> null; 1L -> "1 other thing"; else -> "$n other things" },
        )
        "What $device wrote in ${w.name} before the group moved on stays there: ${andList(what)}."
    }

/**
 * The first page that asks before removing [name]: what removing means,
 * and below it what the service's preview (`remove-device` `preview`,
 * D305) says the removal leaves, where it gave one.
 */
fun removeDeviceBody(name: String, preview: Records.Replies.RemoveDevice?, owns: (Id) -> Boolean = { false }): List<String> =
    listOf(removeDeviceSays(name)) + preview?.let { removalShown(name, it, done = false, owns) }.orEmpty()

/**
 * Under the answers of the second, what becomes of the group changes the
 * device made (D334): so only where somebody might have used it.
 */
fun ifSomebody(preview: Records.Replies.RemoveDevice?): List<String> {
    val changes = preview?.let { changesLeft(it, done = false) }.orEmpty()
    return if (changes.isEmpty()) emptyList() else listOf(IF_SOMEBODY) + changes
}

const val IF_SOMEBODY = "If somebody else might have used it:"

/**
 * How a preview's answer is taken: a refusal as the removal would be
 * (error 1: this device, an admin the person cannot remove) is said in
 * place of the dialog; the recovery words needed (error 5)
 * or any other refusal gives the dialog without a preview, the removal's
 * own reply saying it all after.
 */
fun previewTaken(e: ServiceError): String? = if (e.status == Records.STATUS_FAILED) e.message.orEmpty() else null

/** Review your spaces: each space, what was written last with [lastNotMe], and Keep all. */
@Composable
fun ReviewPage(app: AppModel, notes: SnackbarHostState) {
    Scaffold(
        topBar = { BackBar(app, REVIEW_TITLE) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item { Text(REVIEW_WHY, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
            // Each that Keep everything could not keep, and why.
            items(app.review.filter { it.space in app.notKept }) { r ->
                Text(notKeptLine(r.name, app.notKept.getValue(r.space)), Modifier.padding(horizontal = 18.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.error)
            }
            val keeps = app.review.filter { it.held }
            if (keeps.size > 1) item { KeepEverything(app, keeps) }
            if (app.review.isEmpty()) {
                item { Text(NOTHING_WAITS, Modifier.padding(18.dp), fontWeight = FontWeight.Bold) }
            }
            items(app.review, key = { it.space.toString() }) { r -> ReviewCard(app, r) }
        }
    }
}

/** All the spaces at once, each as its own button would, after one question that says it cannot be taken back (D374). */
@Composable
private fun KeepEverything(app: AppModel, keeps: List<ReviewShown>) {
    var asked by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = { asked = true }) { Text(KEEP_EVERYTHING) }
        Text(everythingSays(keeps.size), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    if (asked) {
        AlertDialog(
            onDismissRequest = { asked = false },
            title = { Text(KEEP_EVERYTHING_TITLE) },
            text = { Text(keepEverythingAsks(keeps.size, keeps.count { app.leftOut(it).isNotEmpty() })) },
            confirmButton = { TextButton(onClick = { asked = false; app.keepEverything(keeps) }) { Text(KEEP_EVERYTHING) } },
            dismissButton = { TextButton(onClick = { asked = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ReviewCard(app: AppModel, r: ReviewShown) {
    val marked = app.markedIn(r)
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(r.name, fontWeight = FontWeight.Bold)
            r.note?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            for ((id, line) in r.changes) {
                Text(line)
                Choice(KEEP_CHANGE, id !in marked) { app.markInReview(id, false) }
                Choice(NOT_ME_CHANGE, id in marked) { app.markInReview(id, true) }
            }
            for ((id, line) in r.latest) {
                Text(line)
                Check(lastNotMe(r.chat != null), id in marked) { on -> app.markInReview(id, on) }
                Text(restKept(r.latest.size), Modifier.padding(start = 36.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            val there = notMeMarked(r.chat, app.notMe, emptyList()).filter { id -> r.latest.none { it.first == id } }
            if (there.isNotEmpty()) Text(markedThereLine(there.size))
            r.chat?.let { chat -> TextButton(onClick = { app.show(Screen.Chat(chat)) }) { Text(REVIEW_SEE_ALL) } }
            if (r.held) {
                val leftOut = app.leftOut(r)
                val nothingElse = r.latest.isEmpty() && r.changes.all { it.first in marked }
                Button(onClick = { app.keepReviewed(r, leftOut) }) { Text(keepWords(leftOut.size, nothingElse)) }
            }
        }
    }
}
