package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/*
 * Adding people to a call (D92-D94). On a call between two, Add people
 * picks contacts and then says, in one sheet, what will happen: a group
 * call with them all is started, this call ends, and everyone is rung. On a
 * group call, Who is in it lists who is in the group, on the call or with Ring,
 * and Add people, for the owner and the admins, picks contacts who are not
 * in it, says that they can read what the group holds, adds them and rings
 * them alone.
 */

/** Which of the call's sheets is open. */
enum class CallSheet { NONE, PICK_FOR_TWO, WIDEN, PEOPLE, PICK_FOR_GROUP, ADD }

/** The call's sheets, over whichever call page is shown. */
@Composable
fun CallSheets(app: AppModel) {
    val close = { app.callSheet = CallSheet.NONE }
    // The list of people is asked for again with each look while it is open.
    LaunchedEffect(app.callSheet) {
        app.callPeopleOpen = app.callSheet == CallSheet.PEOPLE || app.callSheet == CallSheet.PICK_FOR_GROUP
        if (app.callPeopleOpen) app.refresh()
    }
    when (app.callSheet) {
        CallSheet.NONE -> {}
        CallSheet.PICK_FOR_TWO -> {
            PickPeople(
                app, ADD_TO_THIS_CALL, ADD_PEOPLE, named = false, one = false,
                app.trusted().filter { it.id != app.callConversation },
                onDone = { _, who ->
                    app.callPicked = who
                    app.callSheet = CallSheet.WIDEN
                },
                onCancel = { if (app.callSheet == CallSheet.PICK_FOR_TWO) close() },
            )
        }
        CallSheet.WIDEN -> AlertDialog(
            onDismissRequest = close,
            title = { Text(widenTitle()) },
            text = { Text(widenSays(app.callName.orEmpty(), app.callPicked)) },
            confirmButton = {
                TextButton(onClick = {
                    close()
                    app.widenCall(app.callPicked)
                }) { Text(WIDEN) }
            },
            dismissButton = { TextButton(onClick = close) { Text("Cancel") } },
        )
        CallSheet.PEOPLE -> PeopleOnCall(app, close)
        CallSheet.PICK_FOR_GROUP -> {
            val inside = app.callMembers.map { it.id.lowercase() }.toSet()
            PickPeople(
                app, addToGroupTitle(app.callName.orEmpty()), ADD_PEOPLE, named = false, one = false,
                app.trusted().filter { it.id.lowercase() !in inside },
                onDone = { _, who ->
                    app.callPicked = who
                    app.callSheet = CallSheet.ADD
                },
                onCancel = { if (app.callSheet == CallSheet.PICK_FOR_GROUP) close() },
            )
        }
        CallSheet.ADD -> AlertDialog(
            onDismissRequest = close,
            title = { Text(addTitle(app.callName.orEmpty())) },
            text = { Text(addSays(app.callPicked, app.callName.orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    close()
                    app.addToCall(app.callPicked)
                }) { Text(ADD_AND_RING) }
            },
            dismissButton = { TextButton(onClick = close) { Text("Cancel") } },
        )
    }
}

/**
 * Who is in the group the call is in: each on the call, or, for a contact
 * who is not, Ring; and Add people, greyed with who may where this person
 * may not.
 */
@Composable
private fun PeopleOnCall(app: AppModel, close: () -> Unit) {
    val may = mayAddPeople(app.roleIn(app.callGroup))
    AlertDialog(
        onDismissRequest = close,
        title = { Text(app.callName.orEmpty()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (m in app.callMembers) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.name.take(1).uppercase(), 36, m.picture)
                        Spacer(Modifier.size(12.dp))
                        Text(memberLabel(m), Modifier.weight(1f))
                        when {
                            m.id.lowercase() in app.onTheCall -> Text(
                                ON_THE_CALL,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // Named for whom it rings, as on the Linux client.
                            m.contact -> TextButton(
                                onClick = { app.ringMember(m) },
                                modifier = Modifier.semantics { contentDescription = "$RING ${m.name}" },
                            ) { Text(RING) }
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
                OutlinedButton(
                    onClick = { app.callSheet = CallSheet.PICK_FOR_GROUP },
                    enabled = may,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(ADD_PEOPLE) }
                if (!may) {
                    Text(
                        whoCanAdd(app.callAdmins),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } },
    )
}

/** What opens the call's people: Add people between two, People in a group; nothing from a service before call groups. */
fun openCallPeople(app: AppModel) {
    app.callSheet = if (app.callInGroup) CallSheet.PEOPLE else CallSheet.PICK_FOR_TWO
}

/** The words of that button. */
fun callPeopleWords(app: AppModel) = if (app.callInGroup) WHO_IS_IN_IT else ADD_PEOPLE

/** On a group call, the button to its people: the group words of clients.md. */
const val WHO_IS_IN_IT = "Who is in it"
