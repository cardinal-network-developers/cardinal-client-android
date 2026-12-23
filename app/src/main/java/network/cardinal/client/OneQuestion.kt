package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records

/*
 * A program is asked about once (D366): one question for every application
 * it uses, answered with everything, now and later, only what the person
 * ticks, or no; and Settings › Applications, where what each program has is
 * changed. A service from before asks for one space at a time, which
 * Apps.kt draws.
 */

/** One of the person's spaces of an application, ticked or not. */
data class Tick(val space: Id, val name: String, val on: Boolean)

private fun ticks(spaces: List<Records.AppSpace>, on: (Records.AppSpace) -> Boolean) =
    spaces.map { Tick(Id(it.space), it.name.ifBlank { UNNAMED_SPACE }, on(it)) }

/** An application a program asks for, with what the person has of it already. */
data class AskedApplication(val title: String, val sentence: String, val spaces: List<Tick>)

/**
 * The applications of a question (`applications`). Everything is ticked at
 * first; of a program that has some already, those.
 */
fun askedFrom(q: Records.AppQuestion): List<AskedApplication> {
    val all = q.applications.orEmpty()
    val hasSome = all.any { a -> a.spaces.any { it.given == true } }
    return all.map { a -> AskedApplication(a.title, a.sentence.trim(), ticks(a.spaces) { !hasSome || it.given == true }) }
}

fun allowTitle(name: String) = "Allow $name?"

/**
 * Under an application: how many of the person's things it has there;
 * nothing where they have none, or where the service's sentence says it
 * already, as it does of the only one.
 */
fun haveAlready(q: AppQuestion, a: AskedApplication): String? {
    val line = "You have ${a.spaces.size} already."
    return line.takeIf { a.spaces.isNotEmpty() && !(q.applications.size == 1 && line in q.what) }
}

const val CHOOSE_WHICH = "Choose which…"

/** What is picked from: the title, what the choice does, and each application's spaces. */
data class Choices(val title: String, val says: String, val of: List<Pair<String, List<Tick>>>)

private fun getsTicked(name: String) = "$name gets what you tick here, and may start new ones."

fun choicesAsked(q: AppQuestion) = Choices(
    "What may ${q.name} have?",
    getsTicked(q.name),
    q.applications.filter { it.spaces.isNotEmpty() }.map { it.title to it.spaces },
)

/**
 * The yes to a program's one question: to everything, or, where [spaces]
 * are given, to those alone. None ticked is sent as an empty list: left
 * out, it would be a yes to everything.
 */
fun allowAnswer(q: AppQuestion, spaces: List<Id>?) =
    Asks.AppAnswer(id = q.id, yes = true, spaces = spaces?.map { it.ref })

/** How much of an application a program has. */
enum class Allowed(val word: String) {
    ALL("All"),
    CHOSEN("Only those chosen"),
    OFF("Off"),

    /** The person said no until it asked no more. */
    REFUSED("Not allowed"),
}

/** One application of a program's, changed by its row's [id] (`approval-set`). */
data class AppAllowed(val id: Id, val title: String, val allowed: Allowed, val change: Boolean, val spaces: List<Tick>)

/** A program the person was asked about, on one device of theirs. */
data class ProgramShown(val name: String, val program: String, val on: String, val thisDevice: Boolean, val apps: List<AppAllowed>)

/** What an application's button offers. */
const val SET_ALL = "All, now and later"
const val SET_CHOSEN = "Only those chosen…"
const val SET_OFF = "Off"

/** Whether this service asks for a program once: only one that does says what was refused, even where that is nothing. */
fun asksOnce(r: Records.Replies.Approvals) = r.refused != null

/**
 * Every program the person was asked about, those on this phone first.
 * Approvals from before, for one space each, are not among them
 * ([oneAtATime]).
 */
fun programsShown(r: Records.Replies.Approvals): List<ProgramShown> {
    data class Where(val name: String, val program: String, val on: String, val here: Boolean)
    val all = r.approvals.filter { it.all != null && it.application != null }.map { a ->
        val where = when {
            a.thisDevice -> "on this phone"
            else -> a.device?.ifBlank { null }?.let { "on $it" } ?: "on another device"
        }
        val allowed = if (a.revoked) Allowed.OFF else if (a.all == true) Allowed.ALL else Allowed.CHOSEN
        Where(a.name.ifBlank { "A program" }, a.program, where, a.thisDevice) to
            AppAllowed(Id(a.id), a.title ?: a.covers, allowed, a.change, ticks(a.spaces.orEmpty()) { it.given == true })
    } + r.refused.orEmpty().map { a ->
        Where(a.name.ifBlank { "A program" }, a.program, "on this phone", true) to
            AppAllowed(Id(a.id), a.title, Allowed.REFUSED, a.change, ticks(a.spaces) { it.given == true })
    }
    return all.groupBy({ it.first }, { it.second }).map { (w, apps) ->
        ProgramShown(w.name, w.program, w.on, w.here, apps.sortedBy { it.title.lowercase() })
    }.sortedWith(compareBy({ !it.thisDevice }, { it.name.lowercase() }, { it.on }))
}

/** The approvals listed a space at a time: those that go with no application's row ([Records.Approval.under]). */
fun oneAtATime(r: Records.Replies.Approvals): List<Records.Approval> =
    r.approvals.filter { it.all == null && it.under == null }

/** What the person's programs keep that they did not join from somebody, each to leave. */
fun yoursOf(programs: List<ProgramShown>, taken: List<TakenSpace>): List<Tick> {
    val joined = taken.filter { !it.left }.map { it.space }
    return programs.flatMap { p -> p.apps.flatMap { it.spaces } }.distinctBy { it.space }.filter { it.space !in joined }
}

/** Under an application, how much of it the program has. */
fun allowedLine(a: AppAllowed): String {
    val may = if (a.change) "Can see and change" else "Can see"
    return when (a.allowed) {
        Allowed.ALL -> "$may everything of yours in it, now and later."
        Allowed.CHOSEN -> a.spaces.filter { it.on }.map { it.name }.let {
            if (it.isEmpty()) "$may only what it starts itself." else "$may ${andList(it)}, and what it starts itself."
        }
        Allowed.OFF -> "Has nothing of yours in it."
        Allowed.REFUSED -> "You said no, and it does not ask any more."
    }
}

fun choicesSet(p: ProgramShown, a: AppAllowed) = Choices(
    "What may ${p.name} have?",
    if (a.spaces.isEmpty()) "You have nothing in ${a.title} yet. ${p.name} gets only what it starts itself." else getsTicked(p.name),
    if (a.spaces.isEmpty()) emptyList() else listOf(a.title to a.spaces),
)

const val ALLOWED_TITLE = "Programs you allowed"
const val ALLOWED_WHY = "What each program may have of yours. Change it here at any time."
const val OLDER_TITLE = "Allowed one at a time"
const val YOURS_TITLE = "What your programs keep"
const val YOURS_WHY = "Things of yours that programs started or were given, and that you can leave."

/**
 * A program's one question, over whatever is shown: the service's sentence
 * as it is, each application with its own, and how much of the person's is
 * there already.
 */
@Composable
fun AllowDialog(app: AppModel, q: AppQuestion) {
    // Kept while the phone is turned, or its text made larger.
    var choosing by rememberSaveable(q.id) { mutableStateOf(false) }
    if (choosing) {
        ChooseDialog(choicesAsked(q), "Back", ALLOW, { choosing = false }) { app.answerApp(allowAnswer(q, it)) }
        return
    }
    val some = q.applications.any { it.spaces.isNotEmpty() }
    val no = @Composable { TextButton(onClick = { app.answerApp(appAnswer(q, false)) }) { Text(DONT_ALLOW) } }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(allowTitle(q.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(q.what)
                for (a in q.applications) Column {
                    Text(a.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    if (a.sentence.isNotEmpty()) Text(a.sentence)
                    haveAlready(q, a)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                ProgramLine(q)
            }
        },
        confirmButton = {
            // Three do not fit beside each other on a phone.
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { app.answerApp(allowAnswer(q, null)) }) { Text(ALLOW) }
                if (some) {
                    TextButton(onClick = { choosing = true }) { Text(CHOOSE_WHICH) }
                    no()
                }
            }
        },
        dismissButton = if (some) null else no,
    )
}

/** Which of the person's things a program has: a tick for each, under its application. */
@Composable
fun ChooseDialog(c: Choices, back: String, give: String, onBack: () -> Unit, onGive: (List<Id>) -> Unit) {
    // What the person changed of what is ticked at first, kept while the phone is turned.
    var changed by rememberSaveable { mutableStateOf(emptyList<Id>()) }
    val on = { s: Tick -> s.on != (s.space in changed) }
    AlertDialog(
        onDismissRequest = onBack,
        title = { Text(c.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(c.says, Modifier.padding(bottom = 8.dp))
                for ((title, spaces) in c.of) {
                    Text(title, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    for (s in spaces) Check(s.name, on(s)) { changed = if (s.space in changed) changed - s.space else changed + s.space }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGive(c.of.flatMap { it.second }.filter(on).map { it.space }) }) { Text(give) }
        },
        dismissButton = { TextButton(onClick = onBack) { Text(back) } },
    )
}

/** Settings › Applications: each program, and for each of its applications how much it has, to change there. */
@Composable
fun ProgramsAllowed(app: AppModel, programs: List<ProgramShown>) {
    var choosing by rememberSaveable { mutableStateOf<Id?>(null) }
    if (programs.isNotEmpty()) {
        Text(ALLOWED_TITLE, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        Text(ALLOWED_WHY, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    for (p in programs) {
        Column(Modifier.padding(top = 12.dp)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall)
            Text(p.on, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        for (a in p.apps) ApplicationRow(app, p, a) { choosing = a.id }
    }
    if (programs.isNotEmpty()) HorizontalDivider(Modifier.padding(top = 8.dp))
    programs.flatMap { p -> p.apps.map { p to it } }.firstOrNull { (_, a) -> a.id == choosing }?.let { (p, a) ->
        ChooseDialog(choicesSet(p, a), "Cancel", "Save", { choosing = null }) {
            choosing = null
            app.setAllowed(a.id, it)
        }
    }
}

@Composable
private fun ApplicationRow(app: AppModel, p: ProgramShown, a: AppAllowed, choose: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(a.title)
            Text(allowedLine(a), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // In large text its words wrap, and leave room for the line beside them.
        Box(Modifier.widthIn(max = 160.dp)) {
            TextButton(onClick = { menu = true }) {
                Text(a.allowed.word, textAlign = TextAlign.End, modifier = Modifier.semantics { contentDescription = "${a.title} for ${p.name} ${p.on}: ${a.allowed.word}" })
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val item = @Composable { words: String, does: () -> Unit ->
                    DropdownMenuItem(text = { Text(words) }, onClick = {
                        menu = false
                        does()
                    })
                }
                item(SET_ALL) { app.setAllowed(a.id, null) }
                item(SET_CHOSEN, choose)
                if (a.allowed == Allowed.ALL || a.allowed == Allowed.CHOSEN) item(SET_OFF) { app.revokeApproval(a.id) }
            }
        }
    }
}
