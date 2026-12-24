package network.cardinal.client

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records

/*
 * Deleting or leaving something (D367), sharing it, and sending a copy of it
 * (D368): the questions a program brings, which stay until the service is
 * done and say why where it could not; and the card a copy is drawn as in a
 * conversation (`basics/copies.md`). Leave… in Settings › Applications asks
 * the same question. The words are the GTK window's (its `asking.rs`).
 */

/** Something of the person's, by their name for it. */
private fun named(name: String?) = name?.trim()?.ifEmpty { null } ?: "it"

/** How a question's answer goes: under way, as [doing] says, or what went wrong. */
data class Answering(val doing: String? = null, val why: String? = null)

// Deleting and leaving (D367).

/**
 * Under "Delete Bread?", said here alone: that it [ended] for the person, who
 * has it to read, and for how many days it can be brought back, as the
 * service counts them (D369). One that does not say has nothing said of it.
 */
fun deleteSays(ended: Boolean, days: Long?) = listOfNotNull(
    if (ended) "It ended for you, and this deletes what you kept to read." else null,
    days?.let { "You can bring it back for ${daysCount(it)}." },
).joinToString(" ")

/** Under "Leave Bread?": for how many days the person can come back by themselves, or who ([ask]) would have to add them. */
fun leaveSays(days: Long?, ask: List<String>?) = "The others keep it." + when {
    ask != null -> " To come back, ${orList(ask).ifEmpty { "one of them" }} would have to add you again."
    days != null -> " You can come back for ${daysCount(days)}."
    else -> ""
}

/** Over the others in it, where the person owns it and no admin stays. */
const val WHO_LOOKS_AFTER_IT = "Who looks after it?"

/** Something the person is asked whether to delete or leave, by a program or from Settings. */
data class Leaving(
    val name: String,
    /** Nobody else is in it: it is deleted, not left. */
    val alone: Boolean,
    /** It ended for the person, who has it to read. */
    val ended: Boolean = false,
    /** For how many days it can be brought back. */
    val days: Long? = null,
    /** Who would have to add the person again, where they could not come back by themselves. */
    val ask: List<String>? = null,
    /** Who may look after it, where somebody must be chosen. */
    val choose: List<Someone> = emptyList(),
    /** Whom the person's devices have been passing messages between. */
    val relayed: List<RelayedFor> = emptyList(),
) {
    val yes get() = if (alone) "Delete" else "Leave"
    val doing get() = if (alone) "Deleting…" else "Leaving…"
    val title get() = "$yes ${named(name)}?"
    val says get() = if (alone) deleteSays(ended, days) else leaveSays(days, ask)

    /** Who may lose touch with whom here once the person has left. */
    val mayLoseTouch get() = relayed.map { "${it.a} and ${it.b} may lose touch with each other here." }

    /**
     * The question again, with what the service said has to be answered
     * first; null where it said no for another reason, or the same again.
     */
    fun again(e: ServiceError): Leaving? {
        if (e.chooseAdmins.isEmpty() && e.relayedFor.isEmpty()) return null
        // Someone else is in it, whatever it was when it was asked.
        return copy(
            alone = false,
            ended = false,
            choose = e.chooseAdmins.ifEmpty { choose },
            relayed = e.relayedFor.ifEmpty { relayed },
        ).takeIf { it != this }
    }
}

/** Somebody by their id, since a name may be another's too. */
data class Someone(val id: Id, val name: String)

fun relayedForFrom(r: Records.RelayedFor) = RelayedFor(r.a, Id(r.aId), r.b, Id(r.bId))

fun someoneFrom(s: Records.Someone) = Someone(Id(s.id), s.name)

/** As a program asks. */
fun leavingAsked(q: Records.AppQuestion) = Leaving(
    name = q.spaceName.orEmpty(),
    alone = q.leaving?.alone == true,
    ended = q.leaving?.ended == true,
    days = q.leaving?.days,
    ask = q.leaving?.ask,
    choose = q.chooseAdmins.orEmpty().map(::someoneFrom),
    relayed = q.relayedFor.orEmpty().map(::relayedForFrom),
)

/**
 * From Settings, by who is in it, and what the service says leaving does
 * ([does]). Whom the person's devices passed messages between it says when it
 * is left.
 */
fun leavingOf(name: String, members: List<Member>, does: Records.Leaving): Leaving {
    val others = mayLookAfter(members)
    val mine = members.any { it.you && it.role == Records.Member.ROLE_OWNER }
    return Leaving(
        name, does.alone, does.ended, does.days, does.ask,
        choose = if (mine && !does.alone && others.none { it.admin }) others.map { Someone(it.id, it.name) } else emptyList(),
    )
}

/** What the person is asked from Settings, about [space], and how it goes. */
data class LeavingSpace(val space: Id, val of: Leaving, val answering: Answering = Answering())

/** The yes to leaving: whoever is to look after it, and whether the person was told who may lose touch. */
fun leaveAnswer(q: AppQuestion, l: Leaving, admins: List<Id>) = Asks.AppAnswer(
    id = q.id,
    yes = true,
    admins = admins.map { it.ref }.ifEmpty { null },
    anyway = if (l.relayed.isEmpty()) null else true,
)

/** Said once it is done, from Settings. */
fun leftLine(l: Leaving, admins: List<String>) =
    if (admins.isNotEmpty()) lookAfterLine(admins)
    else "You ${if (l.alone) "deleted" else "left"} ${named(l.name)}. It is under $RECENTLY_DELETED."

// The person's own name for something a program keeps (D370).

const val RENAME = "Rename"
const val YOUR_NAME_FOR_IT = "Your name for it"

/**
 * Where others are in it. The second half is said before the person
 * confirms: a name meant for oneself would reach whoever is added later.
 */
const val RENAME_SAYS = "The others keep their own name for it. If you share it with someone new, they get this name."

/** The most characters of a name (`app-rename`). */
const val LONGEST_NAME = 120

/** What is typed as a name, as it may be: on one line, and no longer than it may be. */
fun nameTyped(s: String): String {
    val line = s.replace(Regex("\\s*[\\r\\n]+\\s*"), " ")
    return if (line.codePointCount(0, line.length) <= LONGEST_NAME) line else line.substring(0, line.offsetByCodePoints(0, LONGEST_NAME))
}

/** What the person renames, from Settings, and how it goes. */
data class Renaming(val space: Id, val name: String, val others: Boolean, val answering: Answering = Answering())

// Sharing, and sending a copy (D368).

const val SHARE_IT = "Share it"
const val SHARE_IT_SAYS = "Everyone in it sees every change from now on."
const val SEND_A_COPY = "Send a copy"
const val SEND_A_COPY_SAYS = "Theirs to keep. What anyone changes later stays their own."
const val SHARE_WITH = "Share with:"

/** Over the conversations and groups a copy may go to. */
const val SEND_TO = "Send to:"
const val NOBODY_TO_SEND_TO =
    "You have no contacts yet, so there is nobody to send it to. Invite someone, and send it once they are here."
const val SEND = "Send"
const val SENDING = "Sending…"
const val SHARING = "Sharing…"

/** What those it is shared with may do. */
val SHARE_ROLES = listOf("reader" to "They can see it", "writer" to "They can see and change it")

/** What a copy would hold, as a program's question says. */
data class CopyAsked(val called: String, val holds: String?, val size: Long)

fun copyAskedFrom(c: Records.CopyAsked) = CopyAsked(c.called, c.holds, c.size)

/** What is shared, or what a copy is sent of: the one thing, or all of it. */
fun shareTitle(q: AppQuestion): String = if (q.asks == Records.AppQuestion.ASKS_SEND_COPY) {
    "$SEND_A_COPY of ${named(q.copy?.called?.ifBlank { null } ?: q.spaceName)}"
} else {
    "Share ${named(q.spaceName ?: q.copy?.called)}"
}

/** Files of this size and more take a while, and room, so their size is said. */
private const val LARGE = 10_000_000L

/** What a copy holds, in the program's words, and its size where it is large; null where there is neither. */
fun holdsLine(holds: String?, size: Long): String? =
    listOfNotNull(holds?.trim()?.ifEmpty { null }, if (size >= LARGE) sizeWord(size) else null).joinToString(" · ").ifEmpty { null }

/** A conversation or a group a copy may go to. */
fun placeToSend(s: AppSpace) = if (s.group) "${s.name} (group)" else s.name

/** The yes that sends a copy to one conversation or group; to a `share`, one that says so, and shares nothing. */
fun copyAnswer(q: AppQuestion, to: Id) = Asks.AppAnswer(
    id = q.id,
    yes = true,
    space = to.ref,
    copy = if (q.asks == Records.AppQuestion.ASKS_SHARE) true else null,
)

// A copy in a conversation (D368).

const val KEEP_COPY = "Keep it"
const val KEEP_COPY_IN = "Keep it in…"
const val A_NEW_ONE = "A new one"
const val FETCHING = "Fetching…"
const val DAMAGED_COPY = "This copy is damaged and can't be kept."

/** A copy that came, or was sent, with a message. */
data class CopySent(
    val called: String,
    val holds: String?,
    /** One thing, which goes with the reader's others; not all of a space. */
    val thing: Boolean,
    val size: Long,
    val application: Id,
    /** Where it is kept, once it is. */
    val kept: AppSpace? = null,
    /** Of one thing: the reader's places it could go. */
    val places: List<AppSpace> = emptyList(),
) {
    val title get() = "A copy of ${named(called)}"

    /** Whether a message's text says no more than the card does, which then stands in its place. */
    fun says(text: String) = text.trim() == (if (holds != null) "A copy of $called, $holds" else "A copy of $called").trim()
}

fun copySentFrom(c: Records.MessageCopy) = CopySent(
    c.called, c.holds, c.thing, c.size, Id(c.application), c.kept?.let(::appSpaceFrom), c.spaces.orEmpty().map(::appSpaceFrom),
)

fun appSpaceFrom(s: Records.AppSpace) = AppSpace(s.name.ifBlank { UNNAMED_SPACE }, Id(s.space), s.group == true)

/** What the person can do with a copy, on its card. */
sealed interface CopyOffer {
    /** Nothing: it is their own. */
    data object Nothing : CopyOffer

    /** It is kept, in this one of theirs. */
    data class In(val at: AppSpace) : CopyOffer

    /** Keep it: a whole one, or one thing with nowhere to go yet. */
    data object Keep : CopyOffer

    /** One thing, which goes with the person's others. */
    data class AddTo(val at: AppSpace) : CopyOffer

    /** One thing, and several places it could go. */
    data class Which(val of: List<AppSpace>) : CopyOffer
}

fun copyOffer(c: CopySent, mine: Boolean): CopyOffer = when {
    mine -> CopyOffer.Nothing
    c.kept != null -> CopyOffer.In(c.kept)
    !c.thing || c.places.isEmpty() -> CopyOffer.Keep
    c.places.size == 1 -> CopyOffer.AddTo(c.places[0])
    else -> CopyOffer.Which(c.places)
}

/** How keeping a copy goes, from the press until it is kept. */
sealed interface Keeping {
    /** The line on its card. */
    val line: String

    data object Fetching : Keeping {
        override val line = FETCHING
    }

    /** It can be tried again. */
    data class Failed(override val line: String) : Keeping

    data object Damaged : Keeping {
        override val line = DAMAGED_COPY
    }
}

/** Why it was not kept, in words for a person: [from] sent it. */
fun notKept(why: String, from: String): Keeping = when {
    why.startsWith("this copy is malformed") || why.startsWith("it cannot be kept") -> Keeping.Damaged
    why.startsWith("not all of it is here") -> Keeping.Failed("Not all of it is here yet. Try again when $from is online.")
    else -> Keeping.Failed(sentence(why))
}

/**
 * Under a copy that is kept, where no app here opens such things: what the
 * person needs, once, and not as a fault.
 */
fun opensWith(from: String) = "It opens in the app $from uses for it, once you have that app here."

/** The programs on this phone that have what is the person's in each application, which open a copy that is kept. */
fun programsOf(approvals: List<Records.Approval>): Map<Id, List<String>> =
    approvals.filter { it.thisDevice && !it.revoked && it.application != null }
        .groupBy({ Id(it.application!!) }, { it.program }).mapValues { (_, all) -> all.distinct() }

/** What a copy's card says beside its message, for a screen reader; null where the message says it all. */
fun copyCardSaid(c: CopySent, keeping: Keeping?, opens: Boolean, from: String): String? = when {
    c.kept != null -> "In ${c.kept.name}." + if (opens) "" else " " + opensWith(from)
    else -> keeping?.line
}

/** Opens an app of this phone as its icon would; whether it is there. */
fun openApp(context: Context, pkg: String): Boolean {
    // An app that has not used Cardinal since the phone started is hidden from it, and is opened all the same.
    val open = context.packageManager.getLaunchIntentForPackage(pkg)
        ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(open)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

const val APP_GONE = "That app is not on this phone any more."

// Drawn.

/**
 * A question's dialog: what there is to read and choose, which scrolls where
 * it must; under it, always in sight, what goes on or went wrong; and its
 * two answers. It is not dismissed by a tap beside it.
 */
@Composable
fun AskingDialog(
    title: String,
    answering: Answering,
    yes: String,
    ready: Boolean,
    onYes: () -> Unit,
    onNo: () -> Unit,
    no: String = "Cancel",
    destructive: Boolean = false,
    body: @Composable (enabled: Boolean) -> Unit,
) {
    val busy = answering.doing != null
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) { body(!busy) }
                answering.doing?.let {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(it)
                    }
                }
                answering.why?.let { Text(it, color = colors.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = ready && !busy,
                onClick = onYes,
                colors = if (destructive) ButtonDefaults.textButtonColors(contentColor = colors.error) else ButtonDefaults.textButtonColors(),
            ) { Text(yes) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onNo) { Text(no) } },
    )
}

/**
 * Whether to delete or leave something, the one question however it is
 * reached: by a program, which [asker] names, or from Settings.
 */
@Composable
fun LeaveDialog(
    l: Leaving,
    answering: Answering,
    asker: @Composable () -> Unit,
    onNo: () -> Unit,
    onYes: (admins: List<Id>) -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(emptyList<Id>()) }
    val only = l.choose.singleOrNull()?.id
    val chosen = l.choose.map { it.id }.filter { it in picked || it == only }
    AskingDialog(
        l.title, answering, l.yes,
        ready = l.choose.isEmpty() || chosen.isNotEmpty(),
        onYes = { onYes(chosen) }, onNo = onNo, destructive = true,
    ) { enabled ->
        Text(l.says)
        if (l.choose.isNotEmpty()) {
            Text(WHO_LOOKS_AFTER_IT, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            for (s in l.choose) Check(s.name, s.id in chosen, enabled && only == null) { on ->
                picked = if (on) picked + s.id else picked - s.id
            }
        }
        for (line in l.mayLoseTouch) Text(line, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
        asker()
    }
}

/** Leave…, from Settings › Applications. */
@Composable
fun LeaveSpaceQuestion(app: AppModel, l: LeavingSpace) =
    LeaveDialog(l.of, l.answering, {}, { app.stopLeavingSpace() }) { app.leaveSpace(it) }

/** Rename…, from Settings › Applications. */
@Composable
fun RenameDialog(app: AppModel, r: Renaming) {
    // Whole, so that a new one is typed over it.
    var name by rememberSaveable(r.space, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(nameTyped(r.name).let { TextFieldValue(it, TextRange(0, it.length)) })
    }
    val ready = name.text.isNotBlank()
    val rename = { app.rename(name.text.trim()) }
    AskingDialog("$RENAME ${named(r.name)}", r.answering, RENAME, ready, onYes = rename, onNo = { app.stopRenaming() }) { enabled ->
        // Within the dialog: from outside it, the field may not be there yet.
        val here = remember { FocusRequester() }
        LaunchedEffect(r.space) { here.requestFocus() }
        OutlinedTextField(
            name,
            { name = it.copy(text = nameTyped(it.text)) },
            Modifier.fillMaxWidth().focusRequester(here),
            enabled = enabled,
            label = { Text(YOUR_NAME_FOR_IT) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ready) rename() }),
        )
        if (r.others) Text(RENAME_SAYS)
    }
}

/** A program asks to delete or leave something. */
@Composable
fun LeaveAskedDialog(app: AppModel, q: AppQuestion) {
    val l = app.leavingAsked(q) ?: return
    LeaveDialog(l, app.answersGoing[q.id] ?: Answering(), { AskedBy(q) }, { app.answerApp(appAnswer(q, false)) }) {
        app.answerHere(q, leaveAnswer(q, l, it), l.doing)
    }
}

/** Which program asks, last and small: what the phone calls it, and its package. */
@Composable
private fun AskedBy(q: AppQuestion) {
    val context = LocalContext.current
    Text(
        askedBy(q) { appLabel(context, it) },
        Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

fun askedBy(q: AppQuestion, label: (String) -> String?): String =
    if (packageOf(q.program) == null) "Asked by ${q.name}" else "Asked by ${programShown(q.program, label).replaceFirstChar { it.lowercaseChar() }}"

/** One of two ways, with what it means under it. */
@Composable
private fun Way(title: String, says: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, enabled, Role.RadioButton, onClick).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(says)
        }
    }
}

/**
 * Whether to share something or to send a copy of it, then with whom: a
 * program's `share`, or `send-copy`, which is the second alone.
 */
@Composable
fun ShareDialog(app: AppModel, q: AppQuestion) {
    val mayShare = q.asks == Records.AppQuestion.ASKS_SHARE
    val mayCopy = q.copy != null
    val contacts = app.people.filter { !it.isGroup }
    val nobody = contacts.isEmpty()
    // Kept while the phone is turned, or its text made larger.
    var copying by rememberSaveable(q.id) { mutableStateOf(!mayShare || (mayCopy && nobody && q.spaces.isNotEmpty())) }
    var people by rememberSaveable(q.id) { mutableStateOf(emptyList<Id>()) }
    var role by rememberSaveable(q.id) { mutableStateOf(q.role ?: "reader") }
    var to by rememberSaveable(q.id) { mutableStateOf<Id?>(null) }
    val answering = app.answersGoing[q.id] ?: Answering()
    val no = { app.answerApp(appAnswer(q, false)) }
    // With nobody at all there is one thing to do first.
    if (nobody && q.spaces.isEmpty()) {
        AskingDialog(
            shareTitle(q), answering, stringResource(R.string.invite_someone), ready = true,
            onYes = {
                app.answerApp(appAnswer(q, false), stay = true)
                app.show(Screen.Add(invite = true))
            },
            onNo = no, no = NOT_NOW,
        ) {
            Text(if (mayShare) NOBODY_TO_SHARE_WITH else NOBODY_TO_SEND_TO)
            AskedBy(q)
        }
        return
    }
    val known = contacts.filter { it.id.id in people }
    val going = q.spaces.firstOrNull { it.space == to }
    AskingDialog(
        shareTitle(q), answering, if (copying) SEND else SHARE,
        ready = if (copying) going != null else known.isNotEmpty(),
        onYes = {
            if (copying) {
                going?.let { app.answerHere(q, copyAnswer(q, it.space), SENDING) }
            } else {
                app.answerHere(q, appAnswer(q, true, people = known.map { it.id.id }, role = role), SHARING)
            }
        },
        onNo = no,
    ) { enabled ->
        q.copy?.let { c -> holdsLine(c.holds, c.size)?.let { Text(it) } }
        if (mayShare && mayCopy) {
            Column {
                Way(SHARE_IT, SHARE_IT_SAYS, !copying, enabled) { copying = false }
                Way(SEND_A_COPY, SEND_A_COPY_SAYS, copying, enabled) { copying = true }
            }
        } else if (mayCopy) {
            Text(SEND_A_COPY_SAYS)
        }
        val heading = @Composable { words: String ->
            Text(words, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        when {
            copying && q.spaces.isEmpty() -> Text(NOBODY_TO_SEND_TO)
            copying -> Column {
                heading(SEND_TO)
                for (s in q.spaces) Choice(placeToSend(s), s.space == to, enabled) { to = s.space }
            }
            nobody -> Text(NOBODY_TO_SHARE_WITH)
            else -> Column {
                heading(SHARE_WITH)
                for (c in contacts) {
                    val who = c.id.id
                    Check(c.name, who in people, enabled) { on -> people = if (on) people + who else people - who }
                }
                Text(
                    shareHistoryNote(known.map { it.name }, q.spaceName),
                    Modifier.padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for ((r, words) in SHARE_ROLES) Choice(words, role == r, enabled) { role = r }
            }
        }
        AskedBy(q)
    }
}

/**
 * The card of a copy in its bubble: what it is of, what it holds, and what
 * can be done with it. [from] sent it; [fg] is the bubble's.
 */
@Composable
fun CopyCard(app: AppModel, id: ConversationId, m: Message, c: CopySent, from: String, fg: Color) {
    val context = LocalContext.current
    val keeping = app.keeping[m.id]
    val programs = app.openers[c.application]
    val dim = fg.copy(alpha = 0.78f)
    val small = chat(MaterialTheme.typography.bodySmall)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(if (c.thing) Icons.Filled.Description else Icons.AutoMirrored.Filled.ListAlt, null, tint = fg)
            Column {
                Text(c.title, color = fg, style = chat(MaterialTheme.typography.bodyLarge), fontWeight = FontWeight.Medium)
                holdsLine(c.holds, c.size)?.let { Text(it, color = dim, style = small) }
            }
        }
        val button = @Composable { words: String, does: () -> Unit ->
            FilledTonalButton(onClick = does, Modifier.semantics { contentDescription = words }) {
                Text(words, textAlign = TextAlign.Center)
            }
        }
        val offer = copyOffer(c, m.mine)
        val keep = { into: Id?, new: Boolean -> app.keepCopy(id, m.id, into, new, from) }
        when {
            offer is CopyOffer.Nothing -> {}
            offer is CopyOffer.In -> {
                val words = "In ${offer.at.name}"
                val pkg = programs?.firstNotNullOfOrNull(::packageOf)
                if (pkg != null) button(words) { if (!openApp(context, pkg)) app.say(APP_GONE) } else Text(words, color = fg)
                if (programs == null) Text(opensWith(from), color = dim, style = small)
            }
            keeping is Keeping.Fetching -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
                Text(keeping.line, color = dim, style = small)
            }
            keeping is Keeping.Damaged -> Text(keeping.line, color = dim, style = small)
            else -> {
                when (offer) {
                    is CopyOffer.AddTo -> button("Add to ${offer.at.name}") { keep(offer.at.space, false) }
                    is CopyOffer.Which -> {
                        var choosing by remember { mutableStateOf(false) }
                        Box {
                            button(KEEP_COPY_IN) { choosing = true }
                            DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                                for (s in offer.of) DropdownMenuItem(text = { Text(s.name) }, onClick = {
                                    choosing = false
                                    keep(s.space, false)
                                })
                                HorizontalDivider()
                                DropdownMenuItem(text = { Text(A_NEW_ONE) }, onClick = {
                                    choosing = false
                                    keep(null, true)
                                })
                            }
                        }
                    }
                    else -> button(KEEP_COPY) { keep(null, false) }
                }
                keeping?.let { Text(it.line, color = dim, style = small) }
            }
        }
    }
}
