package network.cardinal.client

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Records

/*
 * Keeping copies of each other's things, how many copies there are, and a
 * device that is full (D329 to D333, D353): the lines in Details, the page
 * they lead to, and what is at the top of Settings › Storage. The words are
 * Storing.kt's.
 */

@Composable
private fun Trouble(app: AppModel, vararg what: String) {
    what.firstNotNullOfOrNull { app.failed[it] }?.let {
        Text(sentence(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
    }
}

/** In Details › Keeping in touch: what each keeps of the other's, and the offer to keep a copy, greyed with why where no device can. */
@Composable
fun StoringRows(app: AppModel, person: Person) {
    val list = app.storing ?: return
    val open = { app.show(Screen.Keeping(person.id)) }
    for (mine in listOf(false, true)) standing(list, person.id.id, mine)?.let { GoRow(null, storingLine(it), onClick = open) }
    leftBehind(list, person.id.id)?.let { (s, n) -> GoRow(null, leftBehindLine(person.name, n, s.days), onClick = open) }
    if (standing(list, person.id.id, true) != null || !person.trusted) return
    if (list.can.isEmpty()) {
        ListItem(
            headlineContent = { Text(keepCopyTitle(person.name) + "…") },
            supportingContent = { Text(list.whyNot.orEmpty()) },
            modifier = Modifier.alpha(0.6f).semantics { disabled() },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    } else {
        GoRow(null, keepCopyTitle(person.name) + "…", keepCopyWhy(person.name)) { app.show(Screen.Keeping(person.id, offering = true)) }
    }
}

/**
 * Keeping copies of each other's things, with one person: what stands each
 * way and what can be done about it, what is left here after a Stop, and an
 * offer to keep a copy, which says what each side is told before it is made.
 */
@Composable
fun KeepingPage(app: AppModel, id: ConversationId, notes: SnackbarHostState) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    Scaffold(
        topBar = { BackBar(app, "Keeping copies", person.name) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).imePadding().padding(horizontal = 18.dp).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val list = app.storing ?: return@Column
            val theirs = standing(list, id.id, false)
            val mine = standing(list, id.id, true)
            theirs?.let { Agreement(app, person, it) }
            if (theirs != null) HorizontalDivider()
            var changing by rememberSaveable { mutableStateOf(false) }
            // The form for an offer only where it was asked for: not after a Stop, nor beside what they keep.
            var offering by rememberSaveable(app.screen) { mutableStateOf((app.screen as? Screen.Keeping)?.offering == true) }
            if (mine != null) offering = false
            when {
                mine != null && changing -> OfferForm(app, person, list, mine) { changing = false }
                mine != null -> Agreement(app, person, mine, change = { changing = true })
                else -> {
                    leftBehind(list, id.id)?.let { (s, n) ->
                        Text(leftBehindLine(person.name, n, s.days))
                        OutlinedButton(
                            onClick = { app.storeEnd(id.id, person.name, mine = true, delete = true) },
                            enabled = app.pending == null,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) { Text(DELETE_COPY_NOW) }
                        Trouble(app, "store-end ${id.id}")
                        HorizontalDivider()
                    }
                    if (person.trusted && list.can.isNotEmpty() && offering) OfferForm(app, person, list, null) { app.back() }
                    else if (person.trusted && list.can.isNotEmpty()) OutlinedButton(onClick = { offering = true }) { Text(keepCopyTitle(person.name) + "…") }
                    else if (person.trusted) Dim(list.whyNot.orEmpty())
                }
            }
        }
    }
    app.sheetOnShow?.let { (name, devices) -> SheetDialog(name, devices) { app.sheetOnShow = null } }
}

@Composable
private fun Dim(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** What stands one way, what this person is told of it, and what can be done about it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Agreement(app: AppModel, person: Person, s: Records.Storing, change: () -> Unit = {}) {
    val who = person.id.id
    var stopping by remember { mutableStateOf(false) }
    Text(storingLine(s), style = MaterialTheme.typography.titleMedium)
    if (s.accepted) storingDays(s)?.let { Dim(it) }
    Dim(if (s.mine) s.keeps else s.sees)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!s.mine && !s.accepted) {
            CopyAnswer(app, who, s.name)
        } else {
            if (s.mine) {
                OutlinedButton(onClick = change, enabled = app.pending == null) { Text("Change…") }
                if (s.accepted) OutlinedButton(onClick = { app.showSheet(who, s.name) }, enabled = app.pending == null) { Text(SHOW_RESTORE) }
            }
            OutlinedButton(
                onClick = { stopping = true },
                enabled = app.pending == null,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Stop…") }
        }
    }
    Trouble(app, "store-accept $who", "store-decline $who", "store-end $who", "store-sheet $who")
    if (stopping) StopDialog(app, who, s) { stopping = false }
}

/** Yes, thank you and No thanks, to an offer to keep a copy of this person's things. */
@Composable
fun CopyAnswer(app: AppModel, who: Id, name: String) {
    Button(onClick = { app.storeAccept(who, name) }, enabled = app.pending == null) { Text(COPY_YES) }
    OutlinedButton(onClick = { app.storeDecline(who, name) }, enabled = app.pending == null) { Text(COPY_NO) }
}

/** Before a Stop: what it leaves, and, for the one who keeps a copy, whether it goes from this device at once. */
@Composable
private fun StopDialog(app: AppModel, who: Id, s: Records.Storing, close: () -> Unit) {
    var now by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stopCopyTitle(s)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stopCopySays(s, if (s.mine) null else oneCopyWithout(app.counted, who)))
                if (s.mine && (heldOf(s) ?: 0L) > 0) Check(DELETE_COPY_NOW, now) { now = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    close()
                    app.storeEnd(who, s.name, s.mine, now)
                },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Stop") }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cancel") } },
    )
}

/** An offer to keep a copy of someone's things, or a change of what [stands]: what the one who keeps is told, how much, on which devices, and what the other is told. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfferForm(app: AppModel, person: Person, list: Records.Replies.Storing, stands: Records.Storing?, close: () -> Unit) {
    val who = person.id.id
    // Those that keep it already stay: adding is all a change does.
    val has = stands?.devices.orEmpty().map { it.name }
    val devices = has + list.can.filter { it !in has }
    var much by rememberSaveable { mutableStateOf(stands?.bytes?.let(::gbField) ?: gbFirst(app.counted?.tally?.room?.takeIf { app.thisDevice in list.can })) }
    var chosen by rememberSaveable { mutableStateOf(if (stands == null) list.can else emptyList()) }
    Text(keepCopyTitle(person.name), style = MaterialTheme.typography.titleMedium)
    list.keeps?.let { Text(it) }
    OutlinedTextField(
        value = much,
        onValueChange = { much = it },
        label = { Text(KEEP_UP_TO) },
        suffix = { Text("GB") },
        singleLine = true,
        isError = gbTyped(much) == null,
        supportingText = if (gbTyped(much) == null) ({ Text(GIVE_A_SIZE) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
    Column {
        for (d in devices) {
            if (d in has) Text("On $d", Modifier.padding(vertical = 8.dp))
            else Check("On $d", d in chosen) { on -> chosen = if (on) chosen + d else chosen - d }
            app.counted?.tally?.room?.takeIf { d == app.thisDevice }?.let { Dim(roomLine(d, it)) }
        }
    }
    list.sees?.let { Dim(isTold(person.name, it)) }
    Trouble(app, "store-offer $who")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
            onClick = { gbTyped(much)?.let { app.storeOffer(who, person.name, chosen, it, stands != null, close) } },
            enabled = app.pending == null && gbTyped(much) != null && (stands != null || chosen.isNotEmpty()),
        ) { Text(if (stands != null) "Save" else "Offer") }
        OutlinedButton(onClick = close) { Text("Cancel") }
    }
}

/** What to type on a new device of someone this person keeps a copy for, to read out or show them. */
@Composable
private fun SheetDialog(name: String, devices: List<SheetDevice>, close: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = close,
        title = { Text(bringBackTitle(name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(bringBackHow(name))
                Text(BRING_BACK_WORDS)
                for (d in devices) {
                    Text(d.name, Modifier.padding(top = 8.dp), fontWeight = FontWeight.Bold)
                    Dim("Address")
                    if (d.addresses.isEmpty()) Text(NO_ADDRESS_NOW)
                    SelectionContainer {
                        Column { for (a in d.addresses) Text(a, fontFamily = FontFamily.Monospace) }
                    }
                    Dim("Key")
                    SelectionContainer { Text(d.keyInRows, fontFamily = FontFamily.Monospace) }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Done") } },
        dismissButton = {
            TextButton(onClick = {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText(bringBackTitle(name), devices.joinToString("\n\n") { it.text }))
            }) { Text("Copy") }
        },
    )
}

/** Above the chats, once: this device is full, and what stays on it (D353). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullCard(app: AppModel, full: Full) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(full.says)
            FlowRow {
                TextButton(onClick = {
                    app.fullSeen = true
                    app.show(Screen.Part(SettingsPart.STORAGE))
                }) { Text(OPEN_STORAGE) }
                TextButton(onClick = { app.fullSeen = true }) { Text(SEEN) }
            }
        }
    }
}

/** The two ways to another copy: a device of this person's, or someone they ask themselves. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreCopies(app: AppModel) {
    var asking by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { app.showDevices(from = Screen.Part(SettingsPart.STORAGE)) }) { Text(ADD_A_DEVICE) }
        OutlinedButton(onClick = { asking = true }) { Text("$ASK_TO_KEEP…") }
    }
    if (!asking) return
    val people = app.whoCouldKeep()
    if (people.isEmpty()) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(ASK_TO_KEEP) },
            text = { Text(ASK_NOBODY) },
            confirmButton = { TextButton(onClick = { app.show(Screen.Add(invite = true)) }) { Text("Invite someone") } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text("Cancel") } },
        )
    } else {
        PickPeople(app, ASK_TO_KEEP, ASK_WRITE, named = false, one = true, people,
            onDone = { _, who -> people.firstOrNull { it.name == who.firstOrNull() }?.let(app::askToKeep) },
            onCancel = { asking = false })
    }
}

@Composable
private fun Part(text: String) {
    HorizontalDivider(Modifier.padding(top = 8.dp))
    PartHeading(text)
}

/** The top of Settings › Storage: a full device first, whether there are enough copies and who keeps them, how many are wanted, and who keeps whose things. */
@Composable
fun CopiesPart(app: AppModel) {
    val full = app.full
    full?.let { f ->
        Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(f.says)
                f.turnOn?.let { Text(it) }
                MoreCopies(app)
                OutlinedButton(onClick = { app.lookAgain() }, enabled = app.pending == null) { Text(LOOK_AGAIN) }
                Trouble(app, LOOK_AGAIN)
                app.copySaid?.let { Dim(it) }
            }
        }
    }
    // Room was made: said where the card was.
    if (full == null) app.copySaid?.let { Dim(it) }
    PartHeading(COPIES_OF_FILES)
    val enough = enoughOf(app.counted)
    Text(enough.says, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
    for (m in enough.more) Dim(m)
    // Said once where the device is full: the same two ways are there.
    if (enough.short && full == null) MoreCopies(app)
    for (k in keepersOf(app.counted, app.storing)) {
        Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(deviceIcon(k.name), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column {
                Text(k.name)
                Dim(k.says)
                k.failed?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    app.wanted?.let { w ->
        Part(HOW_MANY)
        CountRow(WANTED, chosenLine(w.copiesChosen, WANTED_WHY), w.copies, 1, MOST_COPIES) { app.wantCopies(it, minOf(w.away, it)) }
        CountRow(WANTED_AWAY, chosenLine(w.awayChosen, ""), w.away, 0, w.copies) { app.wantCopies(w.copies, it) }
        if (!w.copiesChosen || !w.awayChosen) TextButton(onClick = { app.letCardinalChoose() }) { Text(LET_CHOOSE) }
        Trouble(app, HOW_MANY)
    }
    app.storing?.let { list ->
        Part(KEEPING_COPIES)
        val all = list.storing.filter { !it.ended }
        if (all.isEmpty()) Dim(KEEPS_FOR_NOBODY)
        for (s in all) {
            val id = app.people.firstOrNull { !it.isGroup && sameWho(Id(s.who), it.id.id) }?.id ?: continue
            GoRow(null, storingLine(s)) { app.show(Screen.Keeping(id, from = Screen.Part(SettingsPart.STORAGE))) }
        }
        canKeepLine(list).ifEmpty { null }?.let { Dim(it) }
    }
}

/** A number with a button to either side of it. */
@Composable
private fun CountRow(words: String, why: String?, n: Long, least: Long, most: Long, onChange: (Long) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(words)
            why?.let { Dim(it) }
        }
        OutlinedIconButton(onClick = { onChange(n - 1) }, enabled = n > least) { Icon(Icons.Filled.Remove, "$words: one fewer") }
        Text(
            "$n",
            Modifier.widthIn(min = 40.dp).semantics {
                contentDescription = "$words: $n"
                liveRegion = LiveRegionMode.Polite
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        OutlinedIconButton(onClick = { onChange(n + 1) }, enabled = n < most) { Icon(Icons.Filled.Add, "$words: one more") }
    }
}
