package network.cardinal.client

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** What a list asked of the service holds: still coming, said why it is not, or there. */
private sealed interface Asked<out T> {
    data object Coming : Asked<Nothing>
    data class Failed(val why: String) : Asked<Nothing>
    data class Got<T>(val items: List<T>) : Asked<T>
}

private suspend fun <T> asking(work: suspend () -> List<T>): Asked<T> = try {
    Asked.Got(work())
} catch (e: ServiceError) {
    Asked.Failed(e.message ?: "Cardinal Contact could not list them")
} catch (_: java.io.IOException) {
    Asked.Failed("Cardinal Contact is not running")
}

/** A row's action that waits on the service: a spinner in it while it does, and the others held. */
@Composable
private fun Waiting(words: String, named: String, busy: Boolean, held: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = !held,
        modifier = Modifier.semantics { contentDescription = named },
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(words)
    }
}

/** What the last restore came to, said where the list is, and to a screen reader. */
@Composable
private fun Said(words: String?) {
    if (words != null) {
        Text(words, Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Line(words: String) {
    Text(words, Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * The versions of a file, newest first, each with when and who wrote it,
 * or on which device: the one there now opens; an earlier one opens as a
 * copy, or is restored. Restoring keeps what is there now as an earlier
 * version.
 */
@Composable
fun VersionsDialog(app: AppModel, at: String, name: String, chat: ConversationId?, onClose: () -> Unit) {
    var asked by remember { mutableStateOf<Asked<FileVersion>>(Asked.Coming) }
    var again by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<Long?>(null) }
    var said by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(again) { asked = asking { app.versions(at) } }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Versions of $name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                Text(
                    "Restoring an earlier version keeps the one there now among these.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Said(said)
                when (val a = asked) {
                    Asked.Coming -> Line("Looking…")
                    is Asked.Failed -> Line(a.why)
                    is Asked.Got -> LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(a.items, key = { it.version }) { v ->
                            val title = versionTitle(v)
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(title) },
                                supportingContent = { Text(versionLine(v)) },
                                trailingContent = {
                                    Row {
                                        if (v.current) {
                                            TextButton(
                                                onClick = { app.openFile(at, name) },
                                                modifier = Modifier.semantics { contentDescription = "Open $name" },
                                            ) { Text("Open") }
                                        } else {
                                            TextButton(
                                                onClick = { app.openVersion(at, name, v.version, chat) },
                                                modifier = Modifier.semantics {
                                                    contentDescription = "Open the version of $title"
                                                },
                                            ) { Text("Open") }
                                            Waiting("Restore", "Restore the version of $title",
                                                busy == v.version, busy != null) {
                                                busy = v.version
                                                scope.launch {
                                                    said = app.restoreVersion(at, v.version)
                                                    busy = null
                                                    again++
                                                }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

/**
 * What was deleted from the folder shown, the most recent first, each with
 * when, by whom and how large, and Restore. Where two of one name were
 * deleted, Restore says which by its id; and where what comes back is
 * shown under another name, beside another of its name, the note says so.
 */
@Composable
fun DeletedDialog(app: AppModel, folder: String, onClose: () -> Unit) {
    var asked by remember { mutableStateOf<Asked<DeletedFile>>(Asked.Coming) }
    var again by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<Id?>(null) }
    var said by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(again) { asked = asking { app.deletedIn(folder) } }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Recently deleted") },
        text = {
            Column {
                Text(
                    deletedHeading(folder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Said(said)
                when (val a = asked) {
                    Asked.Coming -> Line("Looking…")
                    is Asked.Failed -> Line(a.why)
                    is Asked.Got -> if (a.items.isEmpty()) {
                        Line("Nothing was deleted here")
                    } else {
                        LazyColumn(Modifier.heightIn(max = 420.dp)) {
                            items(a.items, key = { it.id }) { d ->
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    headlineContent = { Text(d.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    supportingContent = { Text(deletedLine(d)) },
                                    trailingContent = {
                                        Waiting("Restore", "Restore ${d.name}", busy == d.id, busy != null) {
                                            busy = d.id
                                            scope.launch {
                                                said = app.undelete(folder, d, a.items)
                                                busy = null
                                                again++
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}
