package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records

/*
 * A program is asked about once (D366): one question for every application
 * it uses, answered with everything, now and later, only what the person
 * ticks, or no. What each has is changed in Settings › Applications
 * (Allowed.kt). A service from before asks for one space at a time, which
 * Apps.kt draws.
 */

/** One of the person's spaces of an application, ticked or not. */
data class Tick(val space: Id, val name: String, val on: Boolean)

fun ticks(spaces: List<Records.AppSpace>, on: (Records.AppSpace) -> Boolean) =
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
