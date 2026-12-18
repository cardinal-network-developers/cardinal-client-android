package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
const val NOT_ME = "Not me from here"

/** Keep all, but what is marked Not me from here and what came after. */
const val KEEP_THE_REST = "Keep the rest"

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
const val REVIEW_WHY = "A device of yours was removed. Here is each place it wrote in that your other devices " +
    "had not seen: until you review it, the others there see what it wrote marked as not confirmed. Keep all " +
    "keeps it. Not me from here leaves out that message and what the device wrote after it. Nothing is kept " +
    "until you say so, and what you keep cannot be taken back."

/** What a person's old devices noted, in the journal, and how far they had read (D258). */
const val JOURNAL_NOTE = "The people your old devices noted, and how far you had read. Until you keep them, " +
    "the people only they noted are marked so."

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
    /** Its conversation: a group's by its id, a person's by `who` (D300); none where the service does not say. */
    val chat: ConversationId? = null,
)

fun reviewShown(r: Records.Review, journal: Boolean = false, now: java.util.Date = java.util.Date()): ReviewShown {
    val isJournal = journal || r.name == "Your journal"
    val note = when {
        !r.held -> "Not on this device yet: it is reviewed here when it arrives."
        isJournal -> JOURNAL_NOTE
        r.latest.isEmpty() -> "Keep all keeps what the device wrote here."
        else -> null
    }
    val latest = if (isJournal) emptyList() else r.latest.map { m ->
        val text = m.text.trim().ifEmpty { "A file" }
        Id(m.id) to (m.time?.let { "${whenSaid(it, now)}: $text" } ?: text)
    }
    val chat = when {
        r.group -> ConversationId.of(Id(r.space))
        r.who != null -> ConversationId.with(Id(r.who!!))
        else -> null
    }
    return ReviewShown(Id(r.space), r.name, latest, r.held, note, chat)
}

/**
 * Whether a message is one of the person's own that awaits their review
 * (D281): written with a device of theirs since removed, not confirmed
 * yet, and not said already not to be theirs. Each offers Not me from here
 * where the conversation shows it.
 */
fun awaitsReview(m: Message) = m.mine && m.unconfirmed && !m.notTheirs

/** Beside a space of the review: its conversation, where each message awaiting review offers Not me from here. */
const val REVIEW_SEE_ALL = "See them in the conversation"

/**
 * What `review-keep` leaves out of a space: each message ticked in the
 * review, then each marked Not me from here in its conversation ([marked]:
 * a message's id to its conversation), once each.
 */
fun notMeMarked(chat: ConversationId?, marked: Map<Id, ConversationId>, ticked: List<Id>): List<Id> =
    ticked + marked.filter { (id, c) -> chat != null && c == chat && id !in ticked }.keys.sortedBy { it.hex }

/** In the review, of a space's messages marked in its conversation and not among those shown. */
fun markedThereLine(n: Int) =
    if (n == 1) "1 more marked Not me from here in the conversation." else "$n more marked Not me from here in the conversation."

/** The keep button's words: Keep all, or, with some marked, the rest. */
fun keepWords(marked: Int) = if (marked == 0) REVIEW_KEEP_ALL else KEEP_THE_REST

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
fun setAsideLine(n: Long, name: String) = "$n things written with $name wait for your review, and are shown marked until then."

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
const val REMOVE_LOST = "It was lost or stolen"
const val REMOVE_RETIRED = "I no longer use it"
const val REMOVE = "Remove"

fun removeDeviceTitle(name: String) = "Remove $name?"

fun removeDeviceSays(name: String) =
    "$name will no longer be one of your devices: from now on it can't read or change anything of yours. If it " +
        "was lost or stolen, what it wrote that your other devices had not seen waits for your review. If you no " +
        "longer use it, what it wrote is kept."

/** The service says only the recovery words can (error 5): its words, and what to do. */
fun removeWordsSays(why: String) = "${sentence(why)} Type your 24 recovery words to remove it."

/**
 * What removing a device says, from `remove-device`'s reply: what became of
 * what it wrote, and what it added that stays, which software MUST show
 * (`identity.md`), and what of it a successor carried (D295).
 */
fun removedLines(r: Records.Replies.RemoveDevice, lost: Boolean): List<String> {
    val name = r.name
    return listOf(
        if (lost) "Removed $name. What it wrote that your other devices had not seen waits for your review."
        else "Removed $name. What it wrote that reached your other devices is kept.",
    ) + removalShown(name, r)
}

/**
 * What a removal of the device [name] leaves, as `remove-device` says it,
 * done or previewed (D305): the devices and members it added, which stay,
 * and what of its work a successor carried, which stays there.
 */
fun removalShown(name: String, r: Records.Replies.RemoveDevice): List<String> {
    val out = mutableListOf<String>()
    r.keysAdded?.takeIf { it.isNotEmpty() }?.let { out += "$name added ${andList(it)}, which stay your devices until you remove them too." }
    for (m in r.membersAdded.orEmpty()) {
        out += "$name added ${andList(m.members)} to ${m.name}; they stay until its owner takes them out."
    }
    out += carriedLines(name, r.carried.orEmpty())
    return out
}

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
 * The dialog that asks before removing [name]: what removing means, and
 * below it what the service's preview (`remove-device` `preview`, D305)
 * says the removal leaves, where it gave one.
 */
fun removeDeviceBody(name: String, preview: Records.Replies.RemoveDevice?): List<String> =
    listOf(removeDeviceSays(name)) + (preview?.let { removalShown(name, it) } ?: emptyList())

/**
 * How a preview's answer is taken: a refusal as the removal would be
 * (error 1: this device, an admin the person cannot remove) is said in
 * place of the dialog; the recovery words needed (error 5)
 * or any other refusal gives the dialog without a preview, the removal's
 * own reply saying it all after.
 */
fun previewTaken(e: ServiceError): String? = if (e.status == Records.STATUS_FAILED) e.message.orEmpty() else null

/** Review your spaces: each space, its latest messages with Not me from here, and Keep all. */
@Composable
fun ReviewPage(app: AppModel, notes: SnackbarHostState) {
    Scaffold(
        topBar = { BackBar(app, REVIEW_TITLE) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item { Text(REVIEW_WHY, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
            if (app.review.isEmpty()) {
                item { Text(NOTHING_WAITS, Modifier.padding(18.dp), fontWeight = FontWeight.Bold) }
            }
            items(app.review, key = { it.space.toString() }) { r -> ReviewCard(app, r) }
        }
    }
}

@Composable
private fun ReviewCard(app: AppModel, r: ReviewShown) {
    var marked by remember(r.space, r.latest) { mutableStateOf(emptySet<Id>()) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(r.name, fontWeight = FontWeight.Bold)
            r.note?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            for ((id, line) in r.latest) {
                Text(line)
                Check(NOT_ME, id in marked) { on -> marked = if (on) marked + id else marked - id }
            }
            val there = notMeMarked(r.chat, app.notMe, emptyList()).filter { id -> r.latest.none { it.first == id } }
            if (there.isNotEmpty()) Text(markedThereLine(there.size))
            r.chat?.let { chat -> androidx.compose.material3.TextButton(onClick = { app.show(Screen.Chat(chat)) }) { Text(REVIEW_SEE_ALL) } }
            if (r.held) {
                val leftOut = notMeMarked(r.chat, app.notMe, r.latest.map { it.first }.filter { it in marked })
                Button(onClick = { app.keepReviewed(r, leftOut) }) { Text(keepWords(leftOut.size)) }
            }
        }
    }
}
