package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/*
 * Back with the 24 words, the person's other devices are still theirs, the
 * lost one among them, and it goes on receiving everything until it is
 * removed (clients.md, "Recovery, step by step", step 5 on the sheet's way).
 * So they are on show at once, by name, each to remove or to keep, and a
 * line above the chats leads here until each is answered.
 */

const val YOUR_OTHER_DEVICES = "Your other devices"
const val OTHER_DEVICES_WHY = "You are back. Your other devices are still yours too, and each goes on receiving " +
    "everything: what you write, and what is sent to you. If one of them is lost, remove it here."
const val ONLY_DEVICE = "You are back, and this is your only device now."
const val IS_ONE_LOST = "Is one of your other devices lost? It goes on receiving everything until you remove it."
const val DEVICES_ARRIVING = "Your devices are listed here once your account arrives."
const val STILL_HAVE_IT = "I still have it"
const val YOU_STILL_HAVE_IT = "You still have it."

/** One of the person's other devices, and whether they said they still have it. */
data class OtherDevice(val device: Device, val kept: Boolean)

/** All but this one, each with whether it is among those [stillHad] (key starts, as `recover` gives them, D296). */
fun otherDevices(all: List<Device>, stillHad: List<Id>): List<OtherDevice> =
    all.filter { it.note != THIS_DEVICE }.map { d -> OtherDevice(d, stillHad.any { d.key.startsWith(it) }) }

/** Where it is kept, by the person's identity, that they came back on this phone and have not answered for each device. */
const val CAME_BACK = "came-back"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtherDevicesPage(app: AppModel, notes: SnackbarHostState) {
    RemovalDialogs(app)
    val others = app.otherDevices
    Scaffold(
        topBar = { BackBar(app, YOUR_OTHER_DEVICES) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item { Text(if (others.isEmpty() && app.othersAnswered) ONLY_DEVICE else OTHER_DEVICES_WHY, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
            if (others.isEmpty() && !app.othersAnswered) {
                item {
                    Text(DEVICES_ARRIVING, Modifier.padding(horizontal = 18.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(others, key = { it.device.key }) { (d, kept) ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { Icon(deviceIcon(d.name), null) },
                        headlineContent = { Text(d.name) },
                        supportingContent = { Text(if (kept) YOU_STILL_HAVE_IT else if (d.online) "Online" else "Offline") },
                    )
                    FlowRow(
                        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!kept) {
                            OutlinedButton(
                                onClick = { app.stillHave(d) },
                                modifier = Modifier.semantics { contentDescription = "I still have ${d.name}" },
                            ) { Text(STILL_HAVE_IT) }
                        }
                        TextButton(
                            onClick = { app.askRemoval(d) },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.semantics { contentDescription = "Remove ${d.name}" },
                        ) { Text(REMOVE_DEVICE) }
                    }
                }
            }
            item {
                Column(Modifier.padding(18.dp)) {
                    if (app.othersAnswered) {
                        Button(onClick = { app.show(Screen.People) }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
                    } else {
                        TextButton(onClick = { app.show(Screen.People) }) { Text("Later") }
                    }
                }
            }
        }
    }
}
