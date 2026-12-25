package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Records

/*
 * Recovery, step 6: Reach your people (clients.md, "Recovery, step by
 * step"; D242, D244, D256, D261). After a recovery the person's contacts'
 * devices do not know this one yet: each is listed with the device that
 * recorded them, to invite again, to ask someone already back in touch to
 * put them back in touch (`group-connect` `via`), or to refuse. The GTK
 * window's words (gtk2-4).
 */

/** Step 6's title. */
const val REACH_YOUR_PEOPLE = "Reach your people"

const val REACH_WHY = "Your contacts' devices don't know this one yet. Send each an invitation, by whatever way you " +
    "share, or ask someone already back in touch to put you back in touch. Refuse anyone you don't know: a device " +
    "of yours may have been in someone else's hands."

const val INVITE_ITEM = "Invite…"
const val ASK_SOMEONE = "Ask someone…"
const val REFUSE = "Refuse"
const val NOBODY_BACK = "Nobody is back in touch yet"
const val EVERYONE_BACK = "Everyone is back in touch."

/** One contact to reach again: who, by id, and the device that recorded them. */
data class ToReach(val id: Id, val name: String, val recordedBy: String)

/** Each contact `contacts` says is not reached since a recovery (`unreached`), not refused, with `added_by`. */
fun toReach(c: Records.Replies.Contacts): List<ToReach> = c.contacts.filter { it.unreached == true && !it.refused }.map {
    ToReach(
        Id(it.identity),
        it.name,
        it.addedBy?.trim()?.ifEmpty { null }?.let { d -> "Recorded by your $d" } ?: "Recorded by a device of yours whose name is not known",
    )
}

/** The people already back in touch, who may be asked: contacts reached, not refused. */
fun backInTouch(c: Records.Replies.Contacts): List<Pair<Id, String>> =
    c.contacts.filter { it.unreached != true && !it.refused }.map { Id(it.identity) to it.name }

/** Above the chats while anyone is left to reach; with no count where nobody can say who is. */
fun gettingBackLine(n: Int) =
    if (n == 0) "Getting back: $REACH_YOUR_PEOPLE."
    else "Getting back: $REACH_YOUR_PEOPLE (${if (n == 1) "1 person" else "$n people"} left)."

/** Where it is kept whose list of people did not come back (`restore-with-help` `started`). */
const val STARTED_AGAIN = "started-again"

const val FROM_GROUPS_WHY = "Your list of people did not come back. Here are the people in the groups that did. Send each an " +
    "invitation, by whatever way you share, or ask in the group to meet them."
const val NO_GROUPS_YET = "No groups have come back yet. They come from the people you reach again."
const val INVITE_OTHERS = "Invite someone else"
const val INVITE_OTHERS_WHY = "Anyone you remember who is not here."
const val PEOPLE_FOUND = "Done"

/** Someone in the groups that came back who is not a contact: who, as shown there, and the groups. */
data class FromGroup(val id: Id, val name: String, val groups: List<Pair<ConversationId, String>>) {
    val where get() = "In ${andList(groups.map { it.second })}"
}

/** Everyone in these groups who is still in one and is not a contact, each once, by name. */
fun peopleFromGroups(groups: List<Pair<Person, List<Member>>>): List<FromGroup> =
    groups.flatMap { (g, all) -> all.filter { !it.you && !it.contact && !it.left && !it.takenOut }.map { it to g } }
        .groupBy { it.first.id }
        .map { (id, at) -> FromGroup(id, at.first().first.name, at.map { (_, g) -> g.id to g.name }) }
        .sortedBy { it.name.lowercase() }

fun askedLine(via: String, who: String) = "Asked $via to put you back in touch with $who."

@Composable
fun ReachPeoplePage(app: AppModel, notes: SnackbarHostState) {
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    app.toReach.firstOrNull { it.id.hex == asking }?.let { r ->
        var note by rememberTyped()
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text("Back in touch with ${r.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Whom should we ask to put you back in touch with ${r.name}? They are told you know each other, and that you want to reach ${r.name} again.")
                    OutlinedTextField(note, { note = it }, label = { Text("A few words for them (optional)") })
                    for ((id, name) in app.reached) {
                        TextButton(onClick = {
                            asking = null
                            app.askToReach(r, id, name, note)
                        }) { Text("Ask $name") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
        )
    }
    Scaffold(
        topBar = { BackBar(app, REACH_YOUR_PEOPLE) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            val groups = app.fromGroups
            if (groups != null) {
                item { Text(FROM_GROUPS_WHY, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
                if (groups.isEmpty()) {
                    item { Text(NO_GROUPS_YET, Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(groups, key = { "group " + it.id.hex }) { p ->
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text(p.where, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row {
                                TextButton(onClick = { app.show(Screen.Add(invite = true)) }) { Text(INVITE_ITEM) }
                                TextButton(onClick = { app.askToMeet(p.groups.first().first, p.name, p.id) }) { Text("Ask to meet") }
                            }
                        }
                    }
                }
                item { GoRow(null, INVITE_OTHERS, INVITE_OTHERS_WHY) { app.show(Screen.Add(invite = true)) } }
                item { TextButton(onClick = { app.peopleFound() }, Modifier.padding(horizontal = 12.dp)) { Text(PEOPLE_FOUND) } }
                if (app.toReach.isEmpty()) return@LazyColumn
            }
            item { Text(REACH_WHY, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
            if (app.toReach.isEmpty()) item { Text(EVERYONE_BACK, Modifier.padding(18.dp), fontWeight = FontWeight.Bold) }
            if (app.reached.isEmpty() && app.toReach.isNotEmpty()) {
                item { Text(NOBODY_BACK, Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(app.toReach, key = { it.id.hex }) { r ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(r.name, fontWeight = FontWeight.Bold)
                        Text(r.recordedBy, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row {
                            TextButton(onClick = { app.show(Screen.Add(invite = true)) }) { Text(INVITE_ITEM) }
                            TextButton(onClick = { asking = r.id.hex }, enabled = app.reached.isNotEmpty()) { Text(ASK_SOMEONE) }
                            TextButton(onClick = { app.refuse(r.id, r.name) }) { Text(REFUSE, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
}
