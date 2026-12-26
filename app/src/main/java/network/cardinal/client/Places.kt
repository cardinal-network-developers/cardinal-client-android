package network.cardinal.client

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.File

/*
 * Where things live (the shared design language, §3): Chats and Files at
 * the top, a conversation's Details with Connection one level down, and
 * Settings in parts, Devices among them.
 */

/** Chats, Files and Apps: a bar on a phone, a rail from 600 dp wide. */
@Composable
fun Tabs(app: AppModel, content: @Composable () -> Unit) {
    // a trial is of Apps alone
    if (Trial.ON) return content()
    // A rail from 600 dp wide, a phone on its side too (the library's own
    // choice keeps the bar wherever the window is short).
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    NavigationSuiteScaffold(
        layoutType = if (wide) {
            androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType.NavigationRail
        } else {
            androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType.NavigationBar
        },
        navigationSuiteItems = {
            item(
                selected = app.screen !is Screen.Files && app.screen !is AppsPlace,
                onClick = { app.show(Screen.People) },
                icon = {
                    Icon(if (app.screen is Screen.People) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat, null)
                },
                label = { Text(stringResource(R.string.chats)) },
            )
            item(
                selected = app.screen is Screen.Files,
                onClick = { app.show(Screen.Files) },
                icon = { Icon(if (app.screen is Screen.Files) Icons.Filled.Folder else Icons.Outlined.Folder, null) },
                label = { Text(stringResource(R.string.files)) },
            )
            item(
                selected = app.screen is AppsPlace,
                onClick = { app.show(Screen.Apps) },
                icon = { Icon(if (app.screen is AppsPlace) Icons.Filled.Apps else Icons.Outlined.Apps, null) },
                label = { Text("Apps") },
            )
        },
    ) { content() }
}

@Composable
private fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** A heading as this file's, for a page kept elsewhere. */
@Composable
fun PartHeading(text: String) = Heading(text)

@Composable
internal fun Quiet(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Something said above the chats, with its one answer. */
@Composable
private fun SaidCard(said: String, answer: String, onAnswer: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(said)
            TextButton(onClick = onAnswer) { Text(answer) }
        }
    }
}

/** That a call will not ring on this phone, and where to put it right. */
@Composable
private fun RingOffCard(app: AppModel, off: RingOff) {
    val open = openRingSettings(off)
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(ringOffLine(off))
            TextButton(onClick = open) { Text(RING_SETTINGS) }
            TextButton(onClick = { app.ringOffAside(off) }) { Text(NOT_NOW) }
        }
    }
}

@Composable
private fun openRingSettings(off: RingOff): () -> Unit {
    val context = LocalContext.current
    return { runCatching { context.startActivity(CardinalService.ringSettings(context, off)) } }
}

/** A row that goes somewhere: an icon, its words and a line under them, and a chevron. */
@Composable
fun GoRow(icon: androidx.compose.ui.graphics.vector.ImageVector?, title: String, line: String? = null, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = icon?.let { { Icon(it, null) } },
        headlineContent = { Text(title) },
        supportingContent = line?.let { { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
        trailingContent = { Icon(Icons.Filled.ChevronRight, null) },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    )
}

/** A destructive row: red words, last, after a divider; what it does is asked first. */
@Composable
private fun DangerRow(words: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(Icons.Filled.Block, null, tint = MaterialTheme.colorScheme.error) },
        headlineContent = { Text(words, color = MaterialTheme.colorScheme.error) },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    )
}

/**
 * Chats: the conversations, newest first, with New chat for everything that
 * starts one. `list` is held by the caller, for its place to outlast the page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsPage(app: AppModel, notes: SnackbarHostState, list: LazyListState, chosen: ConversationId? = null) {
    var making by rememberSaveable(key = "making") { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }
    var calling by rememberSaveable(key = "calling") { mutableStateOf(false) }
    if (making) {
        var share by remember { mutableStateOf<Boolean?>(null) }
        PickPeople(app, "New group", "Make group", named = true, one = false, app.trusted(),
            onDone = { name, who -> app.newGroup(name, who, share) }, onCancel = { making = false },
            adding = "" to true,
            askShare = if (app.haveAlwaysOn) { s -> share = s } else null, stays = true)
    }
    if (calling) {
        PickPeople(app, NEW_GROUP_CALL, "Call", named = false, one = false, app.trusted(),
            onDone = { _, who -> app.newGroupCall(who) }, onCancel = { calling = false },
            least = 2, stays = true)
    }
    // Remove from calls: the leave of a call group, from its row.
    app.leaving?.takeIf { app.screen !is Screen.About }?.let { ask ->
        app.calls.firstOrNull { it.group == ask.group }?.person?.let { g -> LeaveQuestions(app, g, ask) }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.chats)) },
                actions = {
                    IconButton(onClick = { app.show(Screen.Settings) }) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(notes) },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { starting = true }) {
                    Icon(Icons.Filled.Edit, stringResource(R.string.new_chat))
                }
                DropdownMenu(expanded = starting, onDismissRequest = { starting = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.invite_someone)) },
                        leadingIcon = { Icon(Icons.Filled.PersonAdd, null) },
                        onClick = {
                            starting = false
                            app.show(Screen.Add(invite = true))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.use_an_invitation)) },
                        leadingIcon = { Icon(Icons.Filled.QrCode, null) },
                        onClick = {
                            starting = false
                            app.show(Screen.Add(invite = false))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_group)) },
                        leadingIcon = { Icon(Icons.Filled.GroupAdd, null) },
                        onClick = {
                            starting = false
                            making = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(NEW_GROUP_CALL) },
                        leadingIcon = { Icon(Icons.Filled.Call, null) },
                        onClick = {
                            starting = false
                            calling = true
                        },
                    )
                }
            }
        },
    ) { inner ->
        val n = app.network
        val asking = n.ask && app.networkPutAside != n.line + (n.router ?: "")
        if (app.people.isEmpty() && app.calls.isEmpty() && app.waiting.isEmpty() && app.rejoin.isEmpty() && app.notSaved == null && app.recoveredFiles == null && (app.full == null || app.fullSeen) && app.wordsUnreadable == null && app.told.isEmpty() && !app.lostOne && !asking) {
            Column(
                Modifier.padding(inner).fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Chat,
                    null,
                    Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(12.dp))
                Text(stringResource(R.string.no_chats_yet), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.size(16.dp))
                Button(onClick = { app.show(Screen.Add(invite = true)) }) { Text(stringResource(R.string.invite_someone)) }
            }
            return@Scaffold
        }
        LazyColumn(state = list, contentPadding = inner) {
            item(key = "offline") { OfflineLine() }
            // After a recovery, while anyone is left to reach again (step 6).
            if (app.toReach.isNotEmpty() || app.fromGroups != null) {
                item(key = "reach your people") {
                    Surface(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                            .clickable { app.show(Screen.ReachPeople) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(gettingBackLine(app.toReach.size + app.fromGroups.orEmpty().size), Modifier.padding(14.dp))
                    }
                }
            }
            // Back with the words, until each of their other devices is answered for (step 5).
            if (app.lostOne) {
                item(key = "other devices") {
                    Surface(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                            .clickable { app.show(Screen.OtherDevices) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(IS_ONE_LOST, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            // How many spaces wait for the person's review, until none (D243): it leads to the review.
            app.reviewsWaiting?.let { line ->
                item(key = "reviews waiting") {
                    Surface(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                            .clickable { app.show(Screen.Review) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(line, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            // A call that would not ring here: said before one is missed.
            app.ringOff?.takeIf { app.ringOffAside != it.name && app.trusted().isNotEmpty() }?.let { off ->
                item(key = "ring off") { RingOffCard(app, off) }
            }
            // Once for each network the service asks of, quietly, and put aside with ✕.
            if (asking) item(key = "network") { NetworkRow(app) }
            app.notSaved?.let { said ->
                item(key = "not saved") {
                    Text(
                        said,
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            app.wordsUnreadable?.let { said ->
                item(key = "words unreadable") { SaidCard(said, WROTE_THEM_DOWN) { app.unreadableWordsWritten() } }
            }
            app.recoveredFiles?.let { said ->
                item(key = "recovered files") { SaidCard(said, SEEN) { app.recoveredFilesSeen() } }
            }
            app.full?.takeIf { !app.fullSeen }?.let { f -> item(key = "full") { FullCard(app, f) } }
            if (app.keptChanges.isNotEmpty()) item(key = "kept changes") { KeptChangesCard(app, app.keptChanges) }
            if (app.keptMembers.isNotEmpty()) item(key = "kept members") { KeptMembersCard(app, app.keptMembers) }
            items(app.newDevices, key = { "new " + it.key }) { d -> NewDeviceCard(app, d) }
            // While what this person writes waits (D146): the service's words, a warning, while it says so.
            app.writesWait?.let { said ->
                item(key = "writes wait") {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(said, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            // Keyed by all they say: two cards may begin alike (two recoveries under way, two notices).
            items(app.told.distinctBy { it.lines }, key = { "told " + it.lines.joinToString("\n") }) { w -> RequestRow(app, w) }
            items(app.waiting.distinctBy { it.lines }, key = { it.lines.joinToString("\n") }) { w -> RequestRow(app, w) }
            items(app.chats, key = { it.id }) { person -> ChatRow(app, person, person.id == chosen) }
            // Groups made for a call, under Calls: the most recent call first.
            if (app.calls.isNotEmpty()) {
                item(key = "calls") { Heading(CALLS_HEADING, Modifier.padding(horizontal = 16.dp)) }
                items(app.calls, key = { "call " + it.group }) { g -> CallRow(app, g, g.id == chosen) }
                // Room below the last row, so that New chat lies over none of its buttons.
                item(key = "calls end") { Spacer(Modifier.size(80.dp)) }
            }
            // Groups this person left and may come back to, small, at the end (D89).
            if (app.rejoin.isNotEmpty()) {
                item(key = "groups you left") {
                    Heading(GROUPS_YOU_LEFT, Modifier.padding(horizontal = 16.dp))
                }
                items(app.rejoin, key = { "left " + it.group }) { r ->
                    ListItem(
                        leadingContent = { Avatar(r.name.take(1).uppercase(), seed = r.group, group = true) },
                        headlineContent = { Text(r.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text(peopleWord(r.members), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        trailingContent = { TextButton(onClick = { app.rejoinGroup(r) }) { Text(REJOIN) } },
                    )
                }
            }
        }
    }
}

/**
 * A group made for a call, under Calls: who, when its last call ended here
 * and how, and a button that calls the group again; opening it opens the
 * group's conversation. One offered has Join and No thanks, as any offered
 * group has, and its row says a missed call was missed.
 */
@Composable
private fun CallRow(app: AppModel, g: CallGroup, chosen: Boolean = false) {
    val shown = app.callShownName(g)
    val line = callRowLine(g, shown)
    val offer = g.offer
    if (offer != null) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(shown.take(1).uppercase(), seed = g.group, group = true)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(shown, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Quiet(line)
                    }
                }
                // What the offer asks besides, such as the always-on device question.
                for (more in offer.lines.drop(1)) Text(more)
                val answers: @Composable (Modifier) -> Unit = { each ->
                    offer.answers.forEachIndexed { i, a ->
                        if (i == 0) {
                            Button(onClick = { app.answer(offer, a) }, modifier = each) { Text(a.words) }
                        } else {
                            OutlinedButton(onClick = { app.answer(offer, a) }, modifier = each) { Text(a.words) }
                        }
                    }
                }
                if (offer.answers.size > 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { answers(Modifier.fillMaxWidth()) }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { answers(Modifier) }
                }
            }
        }
        return
    }
    val person = g.person ?: return
    var menu by remember { mutableStateOf(false) }
    val unread = person.unread > 0
    ListItem(
        modifier = Modifier.clickable { app.show(Screen.Chat(g.id)) }.semantics { selected = chosen },
        colors = if (chosen) ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else ListItemDefaults.colors(),
        leadingContent = { Avatar(shown.take(1).uppercase(), seed = g.group, group = true) },
        headlineContent = {
            Text(shown, fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Text(
                line,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (g.lastCall?.how == "missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (unread) Badge(person.unread)
                if (person.open) {
                    IconButton(onClick = { app.callAgain(g) }) { Icon(Icons.Filled.Call, "Call $shown") }
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, "More for $shown")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("$REMOVE_FROM_CALLS…") }, onClick = {
                            menu = false
                            app.askLeave(person)
                        })
                    }
                }
            }
        },
    )
}

/** One conversation in Chats: picture, name, the last thing said, when, and how many unread. */
@Composable
private fun ChatRow(app: AppModel, person: Person, chosen: Boolean = false) {
    // An offer still to be answered is the row's newest news, and counts as unread.
    val offers = if (person.isGroup) emptyList() else cardsWith(app.hostCards, person.id.id)
        .filter { it.live && (it.offeredAt ?: 0) >= (person.lastTime ?: 0) }.sortedBy { it.offeredAt ?: 0 }
    val offer = offers.lastOrNull()
    val count = person.unread + offers.size
    val unread = count > 0
    val weight = if (unread) FontWeight.Bold else FontWeight.Normal
    ListItem(
        modifier = Modifier.clickable { app.show(Screen.Chat(person.id)) }.semantics { selected = chosen },
        colors = if (chosen) ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else ListItemDefaults.colors(),
        leadingContent = {
            Avatar(person.initial, picture = person.picture, seed = person.id.id, group = person.isGroup)
        },
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(listLead(person), Modifier.weight(1f, fill = false), fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // The check mark on the person's own contacts: a glyph, said to a screen reader.
                if (!person.isGroup) {
                    Text(
                        " $CONTACT_MARK",
                        Modifier.semantics { contentDescription = CONTACT_MARK_SAID },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        supportingContent = {
            // A group that ended here says so before what was last written.
            val line = offer?.let(::cardLine) ?: if (person.open) person.preview else "Ended · " + person.preview
            Column {
                // Contested, or can no longer be trusted (D276): beneath the name, as a warning.
                person.mark?.let { Text(it, maxLines = 1, color = MaterialTheme.colorScheme.error) }
                // The name they give themselves, where the person's own leads; a name another shares (D141).
                callsThemselves(person)?.let { Text(it, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                app.names[person.id.id]?.sameName?.takeIf { !person.isGroup }?.let {
                    Text(it, maxLines = 2, color = MaterialTheme.colorScheme.error)
                }
                Text(
                    line,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = weight,
                    color = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                person.lastTime?.let {
                    Text(
                        whenShort(it),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (unread) Badge(count)
            }
        },
    )
}

/** A request waiting in Chats (a group's invitation, an introduction), or in Apps: what it is, and its answers. */
@Composable
fun RequestRow(app: AppModel, w: Waiting) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (line in w.lines) Text(line)
            // The first answer is the one suggested. Long ones go one to a line.
            val answers: @Composable (Modifier) -> Unit = { each ->
                w.answers.forEachIndexed { i, a ->
                    if (i == 0) {
                        Button(onClick = { app.answer(w, a) }, modifier = each) { Text(a.words) }
                    } else {
                        OutlinedButton(onClick = { app.answer(w, a) }, modifier = each) { Text(a.words) }
                    }
                }
            }
            if (w.answers.size > 2) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { answers(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { answers(Modifier) }
            }
        }
    }
}

/** "Is this your network?", once, at the top of Chats: Yes, it's mine · No · ✕ (D76). */
@Composable
private fun NetworkRow(app: AppModel) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Router, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.size(12.dp))
                Text(NETWORK_QUESTION, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                IconButton(onClick = { app.putNetworkAside() }) { Icon(Icons.Filled.Close, "Not now") }
            }
            Quiet(NETWORK_WHY, Modifier.padding(end = 12.dp))
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = { app.answerNetwork(false) }) { Text("No") }
                TextButton(onClick = { app.answerNetwork(true) }) { Text("Yes, it's mine") }
            }
        }
    }
}

/** A button with an icon over its label, for the Details hero. */
@Composable
private fun HeroButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, description: String, onClick: () -> Unit) {
    Column(
        Modifier.widthIn(min = 72.dp).clickable(onClickLabel = description, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(icon, null, Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.size(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

/** Opens Android's notification settings for this conversation, on this phone. */
private fun openNotifications(context: android.content.Context, id: ConversationId) {
    val intent = Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, messagesChannel(Notices.quiet(context)))
        .putExtra(android.provider.Settings.EXTRA_CONVERSATION_ID, id.key)
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        runCatching {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }
}

/** The always-on devices' summary in Details: how they are reached, in a line. */
private fun connectionSummary(p: Person, h: Hostings?): String {
    // The same words as Connection itself, and every other Cardinal window, use.
    val how = p.connection
    val kept = h?.theirsOf(p.id.id)?.takeIf { it.accepted }?.let { "${p.name} keeps your messages" }
    return listOfNotNull(how, kept).joinToString(" · ")
}

/**
 * Details of a person: who they are and the calls, notifications, the name
 * and picture this person gives them, keeping in touch, and Connection a
 * level down; Refuse last.
 */
@Composable
fun DetailsPage(app: AppModel, id: ConversationId, notes: SnackbarHostState) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    if (person.isGroup) return GroupDetails(app, person, notes)
    var refusing by remember { mutableStateOf(false) }
    var typed by rememberTyped(id, key = "typed") { person.name }
    var was by rememberTyped(id, key = "was") { person.name }
    LaunchedEffect(person.name) {
        // A new name fills the field, unless the person is changing it.
        if (typed == was) typed = person.name
        was = person.name
    }
    val context = LocalContext.current
    // A video call asks for the camera first, where it is not yet allowed.
    val videoYes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes ->
        app.call(person, video = yes)
    }
    val videoCall = {
        val allowed = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (allowed) app.call(person, video = true) else videoYes.launch(android.Manifest.permission.CAMERA)
    }
    Scaffold(
        topBar = { BackBar(app, "Details") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).imePadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 1. Who they are.
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // Tapping the picture shows the names sheet (clients.md "Names").
                Box(Modifier.clickable(onClickLabel = NAMES) { app.showNames(person) }) {
                    Avatar(person.initial, 96, person.picture, seed = person.id.id)
                }
                Spacer(Modifier.size(12.dp))
                Text(listLead(person), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(presenceLine(person), color = MaterialTheme.colorScheme.onSurfaceVariant)
                // What their devices sent that this one cannot read, or their
                // identity of a kind this version cannot check (D112): the
                // service's sentence, in D132's words.
                app.unreadable?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.size(12.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    HeroButton(Icons.Filled.Call, "Call", "Call ${person.name}") { app.call(person) }
                    HeroButton(Icons.Filled.Videocam, "Video", "Video call ${person.name}", videoCall)
                    HeroButton(Icons.Filled.FolderShared, "Files", "Files shared with ${person.name}") { app.openShared(id) }
                    if (sharesApps(id)) HeroButton(Icons.Filled.Apps, "Apps", "Apps shared with ${person.name}") { app.showAppsWith(id) }
                }
            }
            // 2. Notifications for this chat, on this phone.
            GoRow(Icons.Filled.Notifications, "Notifications", "On this phone: sound, quiet or off") {
                openNotifications(context, id)
            }
            HorizontalDivider()
            // 3. Name and picture.
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Heading("Name and picture")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Name you see") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { app.rename(id.id, typed) }),
                    )
                    Button(onClick = { app.rename(id.id, typed) }, enabled = typed.isNotBlank() && typed != person.name) { Text("Rename") }
                }
                person.theirNameLine?.let { Quiet(it) }
                if (person.own) {
                    OutlinedButton(onClick = { app.clearName(id.id) }) { Text("Use their own name") }
                }
                val pickPicture = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                    if (uri != null) app.pictureFrom(id.id, uri)
                }
                // Whose the picture is, and to keep theirs as it is now (D371).
                val ownPicture = app.names[id.id]?.ownPicture
                pictureOf(person.name, person.picture != null, ownPicture)?.let { Quiet(it) }
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        // A file named in `pick-picture` stands in for the picker, for tests.
                        val stand = File(context.filesDir, "pick-picture")
                        if (stand.exists()) app.setPicture(id.id, stand.readText().trim()) else pickPicture.launch("image/*")
                    }) { Text("Set picture…") }
                    val theirs = person.picture
                    if (theirs != null && ownPicture == false) {
                        OutlinedButton(onClick = { app.setPicture(id.id, theirs) }) { Text(USE_THIS_PICTURE) }
                    } else if (theirs != null) {
                        OutlinedButton(onClick = { app.setPicture(id.id, "") }) {
                            Text(pictureAway(app.names[id.id]?.theirPicture == true))
                        }
                    }
                }
                Quiet("Only you see the name and picture you choose.")
            }
            HorizontalDivider(Modifier.padding(top = 8.dp))
            // 4. Keeping in touch.
            Heading("Keeping in touch", Modifier.padding(horizontal = 16.dp))
            app.hostings?.let { all ->
                all.theirsOf(person.id.id)?.let { h ->
                    GoRow(null, helpLine(h)) { app.show(Screen.Connection(id)) }
                }
                val mine = all.mineOf(person.id.id)
                if (mine != null) {
                    GoRow(null, helpLine(mine)) { app.show(Screen.Connection(id)) }
                } else if (person.trusted && all.devices.isEmpty()) {
                    // Greyed, with why: no device of this person's can keep anyone's messages now.
                    ListItem(
                        headlineContent = { Text(offerTitle(person.name) + "…") },
                        supportingContent = { Text(CANNOT_OFFER) },
                        modifier = Modifier.alpha(0.6f).semantics { disabled() },
                        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    )
                } else if (person.trusted) {
                    GoRow(null, offerTitle(person.name) + "…") {
                        app.offering = id
                        app.show(Screen.Connection(id))
                    }
                }
            }
            StoringRows(app, person)
            if (app.met.isNotEmpty()) Quiet(app.met, Modifier.padding(horizontal = 16.dp))
            var introducing by rememberSaveable(key = "introducing") { mutableStateOf(false) }
            GoRow(null, "Introduce ${person.name} to…") { introducing = true }
            if (introducing) {
                PickPeople(app, "Introduce ${person.name} to…", "Introduce", named = false, one = true,
                    app.trusted(setOf(person.name)),
                    onDone = { _, to -> to.firstOrNull()?.let { app.introduce(person.name, it) } },
                    onCancel = { introducing = false }, stays = true)
            }
            // They lost every device, and ask this person's help to come back (D341).
            GoRow(null, helpBackTitle(person.name) + "…") { app.show(Screen.HelpBack(id)) }
            HorizontalDivider()
            // 5. Connection, one level down.
            GoRow(Icons.Filled.Router, "Connection", connectionSummary(person, app.hostings)) {
                app.show(Screen.Connection(id))
            }
            // Introduce as: the name the person gives them to others (D143); empty, theirs.
            IntroduceAsRow(app, person)
            // The conversation's suite, beneath Connection, and a move only where the service says one is possible.
            SuiteRows(app, person, app.chatSuite, app.chatMoveTo)
            HorizontalDivider()
            // 6. Refuse, last, asked first.
            DangerRow("Refuse ${person.name}…") { refusing = true }
        }
    }
    if (refusing) {
        AlertDialog(
            onDismissRequest = { refusing = false },
            title = { Text("Refuse ${person.name}?") },
            text = {
                Text(
                    "This ends everything with ${person.name} and hides them. They are not " +
                        "told. What you already shared stays shared.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        refusing = false
                        app.refuse(id.id, person.name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Refuse") }
            },
            dismissButton = { TextButton(onClick = { refusing = false }) { Text("Cancel") } },
        )
    }
}

/**
 * Details › Connection, for the few who want to know: how this person's
 * devices reach theirs, the routing choices, the always-on devices they are
 * told of, and hosting with its details and End hosting.
 */
@Composable
fun ConnectionPage(app: AppModel, id: ConversationId, notes: SnackbarHostState) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    Scaffold(
        topBar = { BackBar(app, "Connection", person.name) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(horizontal = 18.dp).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Heading("How your devices reach them")
            Text(person.connection)
            app.reachNow?.let { Text(it) }
            app.neighbour?.let { Quiet(it) }
            Choice("Directly, if they trust you too", person.trusted) {
                if (!person.trusted) app.regard(id.id, "trust")
            }
            Choice(
                "Through always-on devices only. They do not learn where your devices are.",
                !person.trusted,
            ) {
                if (person.trusted) app.regard(id.id, "hosts-only")
            }
            SwitchRow(
                "Let others reach you through ${person.name}",
                "Off, nothing reaches you through them. You still see what they write.",
                person.introductions,
            ) { app.regard(id.id, if (it) "introductions" else "no-introductions") }
            Quiet("These choices stay on your own devices. ${person.name} is told nothing.")
            // Only where the service says what they are told, and there is something to tell.
            if (showsHosts(person, app.haveAlwaysOn)) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Heading("Your always-on devices")
                Check(tellWhere(person.name), tellsWhere(person.reach)) { app.tellWhere(id.id, person.name, it) }
                Quiet(TELL_WHERE_WHY)
                for (device in person.reach.named) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(device, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(
                            onClick = { app.takeOut(id.id, person.name, device) },
                            modifier = Modifier.semantics { contentDescription = "Take $device out" },
                        ) { Text("Take out") }
                    }
                }
                if (person.reach.saidNo) Quiet(SAID_NO)
            }
            // Hosting them, or being hosted by them (D87).
            app.hostings?.let { all ->
                val any = all.mineOf(person.id.id) != null || all.theirsOf(person.id.id) != null
                // Nothing to say unless there is a hosting, an offer being made, or a reason none can be.
                if (any || person.trusted && (all.devices.isEmpty() || app.offering == person.id)) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    HostSection(app, person)
                }
            }
        }
    }
}

/**
 * Details of a group: its members first, Add people, notifications,
 * sharing an always-on device with it, and Leave group last, asked first.
 */
@Composable
fun GroupDetails(app: AppModel, group: Person, notes: SnackbarHostState) {
    var adding by rememberSaveable(key = "adding") { mutableStateOf(false) }
    var keeping by rememberSaveable(key = "keeping") { mutableStateOf(false) }
    if (keeping) KeepDialog(app, group) { keeping = false }
    if (adding) {
        val inside = app.members.map { it.name }.toSet()
        PickPeople(app, "Add people to ${group.name}", "Add people", named = false, one = false,
            app.trusted(inside), onDone = { _, who -> app.addPeople(group.id, who) }, onCancel = { adding = false },
            adding = group.name to false, stays = true)
    }
    val context = LocalContext.current
    Scaffold(
        topBar = { BackBar(app, "Details") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(group.initial, 96, group.picture, seed = group.id.id, group = true)
                Spacer(Modifier.size(12.dp))
                Text(group.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(pluralStringResource(R.plurals.people, group.members, group.members), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading("Members")
                // What this person may do about each is what their role is in it,
                // and nothing in a group that ended for them.
                val mine = app.myRole
                for (m in app.members) {
                    Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.name.take(1).uppercase(), 40, app.pictureOf(m.you, m.picture))
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(memberLabel(m))
                            reachWords(m)?.let { Quiet(it) }
                            // A name another shares (D141), and someone contested or frozen (D276).
                            m.sameName?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                            m.untrusted?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        }
                        if (!m.you && !m.contact && group.open) {
                            TextButton(onClick = { app.askToMeet(group.id, m.shown ?: m.name, m.id) }) { Text("Ask to meet") }
                        }
                        val roles = if (m.you) emptyList() else rolesOffered(mine, m.role)
                        val out = mayTakeOut(mine, m.role, m.you)
                        val admin = mayMakeAdmin(mine, m.role, m.you)
                        val handOn = group.open && mayHandOn(mine, m, group.trust.frozen)
                        if (out || roles.isNotEmpty() || admin || handOn) MemberMenu(app, group, m, out, roles, admin, handOn)
                    }
                }
                // Beneath them, who was taken out when it moved on, and who has left.
                for (line in listOfNotNull(app.takenOutOfGroup, app.leftTheGroup)) Quiet(line)
                // Whom the owner asked to take it on, with Withdraw (D293).
                for ((who, name) in group.trust.askedTakeOn) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Quiet(notTakenOnYet(name), Modifier.weight(1f))
                        TextButton(onClick = { app.handOn(group.id, who, ask = false) }) { Text(WITHDRAW) }
                    }
                }
                // Whom this person added just as it moved on (D295): the note with OK, which puts it
                // aside on this device (D305), and Add again for each.
                if (group.trust.notAdded.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Quiet(notAddedLine(andList(group.trust.notAdded.map { it.first }), group.name), Modifier.weight(1f))
                        TextButton(onClick = { app.notAddedSeen(group.id) }) { Text(NOT_ADDED_SEEN) }
                    }
                }
                for (who in group.trust.notAdded) {
                    TextButton(onClick = { app.addAgain(group.id, who) }) { Text(addAgain(who.first)) }
                }
                // Its owner may start it fresh (D294), asked first.
                if (mine == "owner" && group.open) {
                    var fresh by remember(group.id) { mutableStateOf(false) }
                    if (fresh) {
                        AlertDialog(
                            onDismissRequest = { fresh = false },
                            title = { Text(startFreshTitle(group.name)) },
                            text = { Text(startFreshSays(group.name)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    fresh = false
                                    app.startFresh(group.id, group.name)
                                }) { Text(START_FRESH) }
                            },
                            dismissButton = { TextButton(onClick = { fresh = false }) { Text("Cancel") } },
                        )
                    }
                    TextButton(onClick = { fresh = true }) { Text(START_FRESH_ITEM) }
                }
                if (group.admin && group.open) {
                    OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add people") }
                }
            }
            HorizontalDivider(Modifier.padding(top = 8.dp))
            GoRow(Icons.Filled.Notifications, "Notifications", "On this phone: sound, quiet or off") {
                openNotifications(context, group.id)
            }
            SuiteRows(app, group, group.suite, group.moveTo)
            // To its owner and admins: introductions people ask for, made unasked or not (D167).
            if (group.admin && group.open && group.introduceUnasked != null) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SwitchRow(INTRODUCE_UNASKED, if (group.introduceUnasked == false) INTRODUCE_UNASKED_OFF else "", group.introduceUnasked == true) {
                        app.introduceUnasked(group.id, it)
                    }
                }
            }
            // The same choice as when joining, later, shown only where there is an
            // always-on device to share. The service says what is shared.
            // Shown too where it is shared or waits, so that it can be stopped.
            if (group.reach.canShare || group.reach.shared || group.reach.waiting) {
                HorizontalDivider()
                Column(Modifier.padding(horizontal = 16.dp)) {
                    // A yes that waits is still the person's yes.
                    Check(SHARE_HERE, group.reach.shared || group.reach.waiting) { app.shareHere(group.id, it) }
                    if (group.reach.waiting) Quiet(waitingLine(group.name))
                }
            }
            // A group made for a call is kept as an ordinary one by its owner and admins (D92).
            if (group.open && app.isCallGroup(group.id) && mayAddPeople(app.myRole)) {
                HorizontalDivider()
                GoRow(Icons.Filled.GroupAdd, KEEP_THIS_GROUP) { keeping = true }
            }
            if (group.open) {
                HorizontalDivider()
                DangerRow("Leave group…") { app.askLeave(group) }
            }
        }
    }
    app.leaving?.takeIf { it.group == group.group }?.let { LeaveQuestions(app, group, it) }
}

/** Keep this group: a name, pre-filled with the one it holds, and that it cannot be undone. */
@Composable
private fun KeepDialog(app: AppModel, group: Person, dismiss: () -> Unit) {
    var name by rememberTyped(key = "keep name") { app.storedName(group.id).ifEmpty { group.name } }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(KEEP_TITLE) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                Text(KEEP_SAYS)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                dismiss()
                app.keepGroup(group.id, name)
            }) { Text(KEEP_IT) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/**
 * Leave group…, asked in the order D89 gives: who looks after it, where an
 * owner would leave nobody who does; then, where this phone has been passing
 * messages between two members who name no host there, that they may not
 * reach each other, with Leave anyway; otherwise the plain question.
 */
@Composable
private fun LeaveQuestions(app: AppModel, group: Person, ask: LeaveAsk) {
    var chosen by remember(ask) { mutableStateOf(setOf<Id>()) }
    var choosing by remember(ask) { mutableStateOf(ask.chooseAdmin) }
    val warning = relayedLine(ask.relayedFor, ask.name)
    val leave = { app.leaveGroup(group.id, chosen.toList(), anyway = warning != null) }
    val cancel = { app.stopLeaving() }
    val red = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
    when {
        choosing -> AlertDialog(
            onDismissRequest = cancel,
            title = { Text(whoLooksAfter(ask.name)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(whoLooksAfterWhy(ask.name))
                    ask.holds?.let { Text(it) }
                    Spacer(Modifier.size(8.dp))
                    for (m in mayLookAfter(app.members)) {
                        Check(m.name, m.id in chosen) { on -> chosen = if (on) chosen + m.id else chosen - m.id }
                    }
                }
            },
            confirmButton = {
                // At least one: the service makes those chosen admins in the leave.
                TextButton(onClick = { if (warning != null) choosing = false else leave() }, enabled = chosen.isNotEmpty()) {
                    Text(if (warning != null) "Continue" else "Leave")
                }
            },
            dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
        )
        warning != null -> AlertDialog(
            onDismissRequest = cancel,
            title = { Text("Leave ${ask.name}?") },
            text = { Text(warning + (ask.holds?.let { " $it" } ?: "")) },
            confirmButton = { TextButton(onClick = leave, colors = red) { Text(LEAVE_ANYWAY) } },
            dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
        )
        else -> AlertDialog(
            onDismissRequest = cancel,
            title = { Text("Leave ${ask.name}?") },
            text = {
                Text(
                    "You stop getting its messages, and the others see that you left. " +
                        (if (group.admin) "You can come back from $GROUPS_YOU_LEFT, at the end of Chats." else "Only someone in it can add you again.") +
                        (ask.holds?.let { " $it" } ?: ""),
                )
            },
            confirmButton = { TextButton(onClick = leave, colors = red) { Text("Leave") } },
            dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
        )
    }
}

/** What each part of Settings is called, and the line under it. */
fun partTitle(p: SettingsPart) = when (p) {
    SettingsPart.CONVERSATIONS -> "Conversations"
    SettingsPart.NOTIFICATIONS -> "Notifications and calls"
    SettingsPart.RECOVERY -> "Recovery"
    SettingsPart.STORAGE -> "Storage"
    SettingsPart.HELPING -> "Helping others"
    SettingsPart.NETWORK -> "Network"
    SettingsPart.APPLICATIONS -> "Applications"
    SettingsPart.DELETED -> RECENTLY_DELETED
    SettingsPart.ABOUT -> "About $NAME" // glossary: ok (the app's About, not a panel)
}

fun partLine(p: SettingsPart) = when (p) {
    SettingsPart.CONVERSATIONS -> "Text size, read receipts, history"
    SettingsPart.NOTIFICATIONS -> "Quiet messages, ringing while asleep"
    SettingsPart.RECOVERY -> "Guardians, and people you guard"
    SettingsPart.STORAGE -> "Copies of your files, and what this phone keeps"
    SettingsPart.HELPING -> "Keeping messages for the people you trust"
    SettingsPart.NETWORK -> "Advanced: this network, Bluetooth"
    SettingsPart.APPLICATIONS -> "What programs may see, and what you deleted"
    SettingsPart.DELETED -> "What you can still bring back"
    SettingsPart.ABOUT -> "Version"
}

private fun partIcon(p: SettingsPart) = when (p) {
    SettingsPart.CONVERSATIONS -> Icons.Filled.TextFields
    SettingsPart.NOTIFICATIONS -> Icons.Filled.Notifications
    SettingsPart.RECOVERY -> Icons.Filled.HealthAndSafety
    SettingsPart.STORAGE -> Icons.Filled.Storage
    SettingsPart.HELPING -> Icons.Filled.VolunteerActivism
    SettingsPart.NETWORK -> Icons.Filled.Router
    SettingsPart.APPLICATIONS -> Icons.Filled.Apps
    SettingsPart.DELETED -> Icons.Filled.Delete
    SettingsPart.ABOUT -> Icons.Filled.Info
}

/** Settings: the profile, Devices, and the parts, in the order people look for them. */
@Composable
fun SettingsPage(app: AppModel, notes: SnackbarHostState) {
    var changingMe by rememberSaveable { mutableStateOf(false) }
    if (changingMe) {
        NameDialog("Your name", app.myName, "Change", { changingMe = false }) {
            changingMe = false
            if (it.isNotBlank() && it.trim() != app.myName) app.setMe(it)
        }
    }
    Scaffold(
        topBar = { BackBar(app, "Settings") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item {
                ListItem(
                    leadingContent = { Avatar(app.myName.take(1).uppercase().ifEmpty { "?" }, 72, app.myPicture) },
                    headlineContent = { Text(app.myName, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text("Your name") },
                    trailingContent = {
                        IconButton(onClick = { changingMe = true }) { Icon(Icons.Filled.Edit, "Change your name") }
                    },
                )
            }
            item { YourPicture(app) }
            item { HorizontalDivider() }
            item { GoRow(Icons.Filled.Devices, "Devices", "Your devices, and adding one") { app.showDevices(from = Screen.Settings) } }
            item { GoRow(Icons.Filled.People, PEOPLE_SEEN, "To tell who is who") { app.show(Screen.Seen) } }
            items(SettingsPart.entries - SettingsPart.DELETED, key = { it.name }) { p ->
                GoRow(partIcon(p), partTitle(p), partLine(p)) { app.show(Screen.Part(p)) }
            }
        }
    }
}

/** One part of Settings. */
@Composable
fun SettingsPartPage(app: AppModel, part: SettingsPart, notes: SnackbarHostState) {
    if (part == SettingsPart.APPLICATIONS || part == SettingsPart.DELETED) return AllowedScreen(app, Screen.Part(part), notes)
    app.shownInvitation?.takeIf { part == SettingsPart.RECOVERY }?.let { InvitationDialog(it) { app.shownInvitation = null } }
    Scaffold(
        topBar = { BackBar(app, partTitle(part)) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        if (part == SettingsPart.RECOVERY) {
            LazyColumn(contentPadding = inner) { if (app.mine != null) item { Guardians(app) } }
            return@Scaffold
        }
        Column(
            Modifier.padding(inner).padding(horizontal = 18.dp).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (part) {
                SettingsPart.CONVERSATIONS -> {
                    TextSizeChooser(app, Modifier.padding(top = 8.dp))
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    app.readMarkers?.let { on ->
                        SwitchRow(READ_MARKERS, READ_MARKERS_OFF, on) { app.setReadMarkers(it) }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    History(app)
                }
                SettingsPart.NOTIFICATIONS -> NotificationsAndCalls(app)
                SettingsPart.STORAGE -> {
                    CopiesPart(app)
                    HorizontalDivider(Modifier.padding(top = 8.dp))
                    Heading("What each conversation keeps on this phone")
                    app.usage?.let { Storage(app, it) } ?: Quiet("This phone cannot count what it keeps.")
                }
                SettingsPart.HELPING -> {
                    Quiet("Your always-on devices can keep the messages of people you trust while their devices are off. Offer it from someone's Details › Connection.")
                    HostingList(app)
                }
                SettingsPart.NETWORK -> NetworkSettings(app)
                SettingsPart.ABOUT -> {
                    val context = LocalContext.current
                    val version = remember {
                        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
                    }
                    Text("$NAME ${version.orEmpty()}", style = MaterialTheme.typography.titleMedium)
                    Text("There is no account and no server. Your conversations and files stay on your own devices.")
                }
                // Pages of their own.
                SettingsPart.RECOVERY, SettingsPart.APPLICATIONS, SettingsPart.DELETED -> {}
            }
        }
    }
}

/** Settings › Notifications and calls: quiet messages; whether a call rings while the phone sleeps (D86). */
@Composable
private fun NotificationsAndCalls(app: AppModel) {
    SwitchRow(QUIET_MESSAGES, QUIET_MESSAGES_WHY, app.quietMessages) { app.quietMessages(it) }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    Heading("Calls")
    app.ringOff?.let { off ->
        Text(ringOffLine(off), color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = openRingSettings(off), modifier = Modifier.fillMaxWidth()) { Text(RING_SETTINGS) }
    }
    Text(sleepLine(app.sleepAllowed))
    if (!app.sleepAllowed) {
        val ask = askToRunAsleep()
        OutlinedButton(onClick = ask, modifier = Modifier.fillMaxWidth()) { Text(SLEEP_RING) }
        Quiet(SLEEP_RING_WHY)
    }
    // A call fills the screen over the lock screen only where Android lets it (from Android 14).
    if (!app.fullScreenAllowed) {
        Text(FULL_SCREEN_NOT_ALLOWED)
        val context = LocalContext.current
        OutlinedButton(onClick = {
            runCatching {
                context.startActivity(
                    Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT")
                        .setData(android.net.Uri.parse("package:${context.packageName}")),
                )
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(FULL_SCREEN_ALLOW) }
    }
}

/** Settings › Network (advanced): this network, routers, Bluetooth, as the service says them. */
@Composable
private fun NetworkSettings(app: AppModel) {
    // glossary: technical (Settings › Network)
    val n = app.network
    val r = app.routers
    Heading("This network")
    // Where the phone cannot tell, it says so, and offers nothing to mark.
    Text(n.line)
    n.router?.let { Quiet("Its router: $it") }
    if (n.known) {
        SwitchRow(MY_NETWORK, MY_NETWORK_WHY, n.mine) { app.answerNetwork(it) }
    }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    Heading("Routers")
    SwitchRow(ASK_ROUTERS, ASK_ROUTERS_WHY, r.everywhere) { app.setRouters(it, thisDevice = false) }
    SwitchRow(THIS_DEVICE_ASKS, THIS_DEVICE_ASKS_WHY, r.thisDevice) { app.setRouters(it, thisDevice = true) }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    Heading("Bluetooth")
    // Two switches, three states: off; on while Cardinal is open; on
    // while it is closed too (D74). Turning either on asks for the
    // phone's permissions first, where they are not given.
    val b = app.bluetooth
    val context = LocalContext.current
    var asked by remember { mutableStateOf<String?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        val mode = asked
        asked = null
        // The radio's driver says again where it stands, now that it may.
        BluetoothBridge.running?.permissionsChanged()
        if (mode == null) return@rememberLauncherForActivityResult
        if (granted.values.all { it }) app.setBluetooth(mode) else app.say(BLUETOOTH_REFUSED)
    }
    val choose = { mode: String ->
        if (mode != "off" && !hasBluetoothPermissions(context)) {
            asked = mode
            ask.launch(bluetoothPermissions())
        } else {
            app.setBluetooth(mode)
        }
    }
    // A radio too old for Cardinal leaves the switch off, and it cannot be turned on.
    SwitchRow(BLUETOOTH, BLUETOOTH_WHY, b.nearby, enabled = !b.tooOld) { choose(bluetoothMode(it, b.closedToo)) }
    if (b.nearby) {
        SwitchRow(BLUETOOTH_CLOSED, BLUETOOTH_CLOSED_WHY, b.closedToo) { choose(bluetoothMode(true, it)) }
    }
    b.line?.let { Quiet(it) }
    // glossary: everyday
}

/** Settings › Conversations: how long history is kept on this phone (D85), and emptying it. */
@Composable
private fun History(app: AppModel) {
    Heading("History")
    Text(keepLine(app.keepOld), style = MaterialTheme.typography.bodySmall)
    var days by rememberSaveable { mutableStateOf(KEEP_DAYS_SUGGESTED) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = days,
            onValueChange = { days = it.filter(Char::isDigit).take(5) },
            modifier = Modifier.weight(1f),
            label = { Text("$KEEP_HISTORY (days)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Button(onClick = { keepDays(days)?.let(app::keepHistory) }, enabled = keepDays(days) != null) { Text("Keep") }
    }
    Quiet(KEEP_HISTORY_WHY)
    OutlinedButton(onClick = { app.keepHistory("forever") }) { Text(KEEP_ALL) }
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("$EMPTY_NOW?") },
            text = { Text(EMPTY_NOW_WHY) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = false
                        app.emptyHistory(null)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Empty") }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text("Cancel") } },
        )
    }
    OutlinedButton(onClick = { asking = true }) { Text(EMPTY_NOW) }
    app.emptied?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

/**
 * Settings › Storage: what each conversation costs on this phone, by the
 * name this person sees; the rest (the account, logs) under Technical
 * details.
 */
@Composable
fun Storage(app: AppModel, used: List<SpaceUsage>) {
    val named = used.filter { u -> app.people.any { it.name == u.name } }
    val rest = used - named.toSet()
    for (u in named) {
        Column {
            Text(u.name)
            Quiet(usageLine(u))
        }
    }
    if (named.isEmpty()) Quiet("No conversation keeps anything on this phone yet.")
    if (rest.isNotEmpty()) {
        Expander("Technical details") {
            for (u in rest) {
                Column {
                    Text(u.name)
                    Quiet(usageLine(u))
                }
            }
        }
    }
}

/** Use an invitation: paste or scan what someone sent, and Connect. */
@Composable
fun UseInvitationPage(app: AppModel, notes: SnackbarHostState) {
    // Never `rememberSaveable`, which Android writes down: whoever has it may use it.
    val code = app.invitationTyped
    LaunchedEffect(app.arrived) {
        app.arrived?.let {
            app.invitationTyped = it
            app.tookArrived()
        }
    }
    val scan = rememberLauncherForActivityResult(ScanContract()) { read ->
        read.contents?.let {
            // Kept in the field, so that after Stop it can be tried again without scanning.
            app.invitationTyped = it
            app.useInvitation(it)
        }
    }
    app.askingWhom?.let { (invitation, guarded) -> WhomDialog(app, invitation, guarded) { app.askingWhom = null } }
    val trouble = app.failed[CONNECT]
    val connecting = app.pending == CONNECT
    Scaffold(
        topBar = { BackBar(app, "Use an invitation") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "There are no usernames here. You meet by passing an invitation: paste the one you were sent, or scan its QR code.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = code,
                onValueChange = { app.invitationTyped = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Paste what they sent you") },
                isError = trouble != null,
                supportingText = trouble?.let { { Text(it, Modifier.semantics { error(it) }) } },
                enabled = !connecting,
            )
            if (app.nobodyOn) return@Column NobodyOn { app.stopLooking() }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (code.isNotBlank()) app.useInvitation(code) }, enabled = code.isNotBlank() && !connecting) {
                    if (connecting) {
                        CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Connecting" }, strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text("Connect")
                }
                OutlinedButton(
                    enabled = !connecting,
                    onClick = {
                        scan.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setPrompt("Point the camera at the QR code they are showing you")
                                .setBeepEnabled(false)
                                .setOrientationLocked(false),
                        )
                    },
                ) { Text("Scan a QR code") }
            }
        }
    }
}

/** The field for whom an invitation is meant (D110). */
const val MEANT_FOR_LABEL = "Who is it for? (optional)"

/** Under it, before a name is given. */
const val MEANT_FOR_LINE = "Only you see this. Whoever uses it is added by this name."

/** Remakes the invitation for the name typed. */
const val MEANT_FOR_SET = "Use"

/** Under it, once the invitation on show is for someone. */
fun meantForMade(name: String) = "This invitation is for $name. Only you see this."

/**
 * Why no invitation was made, in the service's words, begun with a capital
 * and ended with a full stop. Since D316 (node ab9dc8b) a device with no host
 * and on no local network or VPN names no address, so `invite` is refused,
 * and the words say what to do: invite from another device, make one an
 * always-on device, or give the address under Advanced.
 */
fun invitationRefused(said: String?): String {
    val s = said.orEmpty().trim()
    if (s.isEmpty()) return NO_INVITATION
    return s.replaceFirstChar { it.uppercase() }.let { if (it.endsWith('.')) it else "$it." }
}

const val NO_INVITATION = "No invitation was made."

/** The address field's label, under Advanced: where an invitation says to reach this device. */
const val INVITE_AT_LABEL = "Where they can reach this device"

/**
 * Under it: what an invitation names when it is left empty (D316): the
 * always-on device, else this one at its address on a local network or
 * VPN, never one only a mobile carrier gives it.
 */
const val INVITE_AT_WHY = "Left empty, your always-on device answers, or, if you have none, this one on its " +
    "local network or VPN."

/** What goes with an invitation in the share sheet. */
fun invitationMessage(name: String, code: String) =
    "$name invites you to talk on Cardinal. Open this on your phone, or paste it into Cardinal Contact's Use an invitation:\n\n$code"

/**
 * Invite someone: an invitation to pass on, by the phone's share sheet, a
 * copy or a QR code; the code itself behind Show code, and where they reach
 * this device under Advanced.
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun InvitePage(app: AppModel, notes: SnackbarHostState) {
    var hostsOnly by rememberSaveable { mutableStateOf(false) }
    var address by rememberTyped()
    var forWhom by rememberTyped { app.invitationFor.orEmpty() }
    var showingQr by rememberSaveable { mutableStateOf(false) }
    var showingCode by rememberSaveable { mutableStateOf(false) }
    val qrPlace = remember { BringIntoViewRequester() }
    val context = LocalContext.current
    LaunchedEffect(showingQr) {
        if (showingQr) qrPlace.bringIntoView()
    }
    Scaffold(
        topBar = { BackBar(app, "Invite someone") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Send an invitation the way you would send a house key: whoever uses it becomes your contact.",
            )
            Quiet(INVITATION_LASTS)
            // Whom it is for (D110), if the person says: only they see it,
            // and whoever uses it is their contact by that name.
            val meant = app.invitationFor
            OutlinedTextField(
                value = forWhom,
                onValueChange = { forWhom = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(MEANT_FOR_LABEL) },
                singleLine = true,
                supportingText = { Text(meant?.let { meantForMade(it) } ?: MEANT_FOR_LINE) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (forWhom.trim() != meant.orEmpty()) app.makeInvitation(hostsOnly, address, forWhom)
                }),
                trailingIcon = {
                    if (forWhom.trim() != meant.orEmpty()) {
                        TextButton(onClick = { app.makeInvitation(hostsOnly, address, forWhom) }) { Text(MEANT_FOR_SET) }
                    }
                },
            )
            val made = app.invitation
            // Opening Invite someone makes the invitation, as every Cardinal window does.
            LaunchedEffect(Unit) {
                if (app.invitation == null) app.makeInvitation(hostsOnly, address, forWhom)
            }
            // Refused: the service's words in place of waiting, since none is coming (D316).
            val refused = app.inviteRefused
            if (refused != null) {
                Text(
                    refused,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
                )
            }
            if (made == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (refused == null) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        Text("Making your invitation…", Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    TextButton(onClick = { app.makeInvitation(hostsOnly, address, forWhom) }) { Text("Try again") }
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, invitationMessage(app.myName.ifBlank { "Someone" }, made))
                        runCatching { context.startActivity(Intent.createChooser(send, "Send the invitation")) }
                    }) {
                        Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Share invitation")
                    }
                    OutlinedButton(onClick = {
                        val clip = context.getSystemService(ClipboardManager::class.java)
                        clip.setPrimaryClip(ClipData.newPlainText("Invitation", made))
                    }) { Text("Copy") }
                    OutlinedButton(onClick = { showingQr = !showingQr }) { Text(qrButton(showingQr)) }
                    TextButton(onClick = { showingCode = !showingCode }) { Text(if (showingCode) "Hide code" else "Show code") }
                }
                // Remade so, it is for the one the invitation on show is for.
                InvitationReachLines(app.invitationReach) {
                    app.makeInvitation(hostsOnly, address, app.invitationFor.orEmpty(), fromAfar = true)
                }
                if (showingCode) Text(made, fontFamily = FontFamily.Monospace)
                if (showingQr) QrCode(remember(made) { Qr.of(made) }, Modifier.bringIntoViewRequester(qrPlace))
            }
            Expander("Advanced") {
                Check("Reach them through always-on devices only", hostsOnly) { hostsOnly = it }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(INVITE_AT_LABEL) },
                    placeholder = { Text("203.0.113.9:7171") },
                    supportingText = { Text(INVITE_AT_WHY) },
                )
                if (made != null) {
                    OutlinedButton(onClick = { app.makeInvitation(hostsOnly, address, forWhom) }) { Text("Replace with a new invitation") }
                }
            }
        }
    }
}

/** Whether this phone has a network at all, as Android says, followed while shown. */
@Composable
fun rememberOnline(): Boolean {
    val context = LocalContext.current
    val connectivity = remember { context.getSystemService(android.net.ConnectivityManager::class.java) }
    fun now() = connectivity?.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
        ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    var online by remember { mutableStateOf(now()) }
    androidx.compose.runtime.DisposableEffect(connectivity) {
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) { online = true }
            override fun onLost(network: android.net.Network) { online = now() }
        }
        runCatching { connectivity?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { connectivity?.unregisterNetworkCallback(callback) } }
    }
    return online
}

/** A quiet line when the phone itself is offline: what is written goes once it is back. */
@Composable
fun OfflineLine() {
    if (rememberOnline()) return
    Text(
        "You're offline: messages will send when you're back.",
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * A conversation's suite (D206), and Move to a stronger suite… only where the
 * service says a move is possible (`move_to`, D290), asked first and sent
 * only on the person's Move.
 */
@Composable
private fun SuiteRows(app: AppModel, p: Person, suite: Long?, moveTo: Long?) {
    var asking by remember(p.id) { mutableStateOf(false) }
    suite?.let { Quiet(suiteLine(it), Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
    if (moveTo != null && p.open) {
        TextButton(onClick = { asking = true }, modifier = Modifier.padding(horizontal = 8.dp)) { Text(MOVE_TO_STRONGER) }
        if (asking) {
            val (title, body) = moveQuestion(p.name, p.isGroup, moveTo)
            AlertDialog(
                onDismissRequest = { asking = false },
                title = { Text(title) },
                text = { Text(body) },
                confirmButton = {
                    TextButton(onClick = {
                        asking = false
                        app.moveSuite(p, moveTo)
                    }) { Text(MOVE) }
                },
                dismissButton = { TextButton(onClick = { asking = false }) { Text("Cancel") } },
            )
        }
    }
}

/** Introduce as, in Details of a person (D143), with the same-name warning beneath where one stands. */
@Composable
private fun IntroduceAsRow(app: AppModel, person: Person) {
    val now = app.names[person.id.id]
    var typed by remember(person.id, now?.publicName) { mutableStateOf(now?.publicName.orEmpty()) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                modifier = Modifier.weight(1f),
                label = { Text(INTRODUCE_AS) },
                singleLine = true,
            )
            TextButton(onClick = { app.introduceAs(person.id.id, typed) }, enabled = typed.trim() != now?.publicName.orEmpty()) { Text("Set") }
        }
        now?.sameName?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

/** The names sheet: what the person, they and others call them. */
@Composable
fun NamesSheet(app: AppModel) {
    val (who, lines) = app.namesShown ?: return
    AlertDialog(
        onDismissRequest = { app.namesShown = null },
        title = { Text("$NAMES of $who") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (l in lines) {
                    Text(l.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(l.said)
                    if (l.oldDevices) Quiet("Noted by your old devices")
                }
            }
        },
        confirmButton = { TextButton(onClick = { app.namesShown = null }) { Text("Done") } },
    )
}
