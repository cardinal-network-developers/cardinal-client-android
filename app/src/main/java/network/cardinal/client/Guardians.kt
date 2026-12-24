package network.cardinal.client

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch

@Composable
private fun Dim(text: String, small: Boolean = false) {
    Text(
        text,
        style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Warning(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun DangerButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
    ) { Text(label) }
}

/** What a guardian was asked to heed, for the dialog. */
private data class Heeding(val act: Heed, val name: String, val caution: String?, val fingerprint: String?)

/**
 * Guardians, on the devices page: this person's own, a change or a recovery
 * of theirs under way, and the people they guard.
 */
@Composable
fun Guardians(app: AppModel) {
    val mine = app.mine ?: return
    val guarding = app.guarding
    var asking by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var heeding by remember { mutableStateOf<Heeding?>(null) }
    var never by remember { mutableStateOf<Pair<String, String>?>(null) }
    if (asking) AskGuardiansDialog(app) { asking = false }
    if (choosing) ChooseGuardiansDialog(app) { choosing = false }
    heeding?.let { h -> HeedDialog(app, h) { heeding = null } }
    never?.let { (name, print) -> NeverDialog(app, name, print) { never = null } }
    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Guardians", fontWeight = FontWeight.Bold)
        Dim(mine.text)
        mine.ready?.let { Dim(it) }
        OutlinedButton(onClick = { asking = true }) { Text("Ask someone to be a guardian…") }
        OutlinedButton(onClick = { choosing = true }) { Text(mine.choose) }
        for (c in mine.changing) {
            Dim(c.text)
            if (c.objected) Dim(OBJECTED) else DangerButton("It is not me") { app.objectTo(c.fingerprint) }
        }
        for (line in mine.full) Dim(line, small = true)
        if (mine.frozen) Warning(FROZEN)
        for (r in mine.recoveries) {
            if (!r.warning) {
                Dim(r.text)
                continue
            }
            Warning(r.text)
            if (r.objected) Dim(OBJECTED) else DangerButton("It is not me") { app.objectTo(r.fingerprint) }
        }
        if (guarding.empty) return@Column
        Spacer(Modifier.height(8.dp))
        Text("People you guard", fontWeight = FontWeight.Bold)
        for (name in guarding.asked) {
            Text(askedToGuard(name))
            Button(
                onClick = { app.acceptGuarding(name) },
                modifier = Modifier.semantics { contentDescription = "Accept guarding $name" },
            ) { Text("Accept") }
        }
        for (line in guarding.accepted) Dim(line)
        for (line in guarding.noLongerNeeded) Dim(line)
        for (g in guarding.people) {
            Text(g.line)
            OutlinedButton(
                onClick = { app.recoveryInvitation(g.name) },
                modifier = Modifier.semantics { contentDescription = "A recovery invitation for ${g.name}" },
            ) { Text("Recovery invitation…") }
            Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                g.accountCopy?.let { Dim(it, small = true) }
                for (h in g.recoveries) {
                    if (h.back != null) {
                        Dim(h.back)
                        continue
                    }
                    Dim(h.shows)
                    Text(h.state)
                    h.objected?.let { Warning(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        h.act?.let { act ->
                            Button(onClick = { heeding = Heeding(act, g.name, h.caution, h.fingerprint) }) {
                                Text(act.button)
                            }
                        }
                        TextButton(onClick = { never = g.name to h.fingerprint }) { Text("Never confirm this one…") }
                    }
                }
                g.warning?.let { Warning(it) }
                for (line in g.never) Dim(line, small = true)
                for (c in g.changes) {
                    Text(c.text)
                    c.objected?.let { Warning(it) }
                    if (c.canConfirm) {
                        Button(onClick = { heeding = Heeding(Heed.Change, g.name, c.caution, c.fingerprint) }) {
                            Text(Heed.Change.button)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shows the service's warning, asks for "I understand", and for a recovery
 * the five words the person reads out; then does it.
 */
@Composable
private fun HeedDialog(app: AppModel, h: Heeding, dismiss: () -> Unit) {
    var caution by remember(h) { mutableStateOf(h.caution) }
    var understood by remember(h) { mutableStateOf(false) }
    var words by remember(h) { mutableStateOf("") }
    var error by remember(h) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    // The warning comes from the service, whichever way it is asked.
    LaunchedEffect(h) { if (caution == null) caution = app.caution(h.name) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(h.act.title(h.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Warning(caution ?: "")
                Check("I understand", understood) { understood = it }
                if (h.act.asksWords) {
                    Text("The five words ${h.name} reads you from their new device")
                    OutlinedTextField(
                        value = words,
                        onValueChange = { words = it },
                        label = { Text("The five words they read you") },
                        placeholder = { Text("five words") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                error?.let { Warning(it) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = understood && (!h.act.asksWords || typedWords(words) == 5),
                onClick = {
                    scope.launch {
                        error = app.heed(h.act, h.name, understood, words, h.fingerprint)
                        if (error == null) dismiss()
                    }
                },
            ) { Text(h.act.go) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/**
 * Never to confirm a recovery of someone this person guards, on all their
 * devices: one the person says is not theirs, or a new device they lost.
 */
@Composable
private fun NeverDialog(app: AppModel, name: String, print: String, dismiss: () -> Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Never confirm this recovery") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(neverAsk(name), fontWeight = FontWeight.Bold)
                Text(neverWhy(name, print))
                error?.let { Warning(it) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        error = app.never(name, print)
                        if (error == null) dismiss()
                    }
                },
            ) { Text("Never confirm it", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/** An invitation to pass on, as text and a QR code. */
@Composable
fun InvitationDialog(shown: ShownInvitation, dismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(shown.heading) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Dim(shown.says)
                QrCode(remember(shown.code) { Qr.of(shown.code) }, Modifier.align(Alignment.CenterHorizontally))
                SelectionContainer { Text(shown.code, fontFamily = FontFamily.Monospace) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("Recovery invitation", shown.code))
                    }) { Text("Copy") }
                    OutlinedButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shown.code)
                        context.startActivity(Intent.createChooser(send, shown.heading))
                    }) { Text("Share") }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Done") } },
    )
}

/** Asking people to be guardians: each is told, and accepts on their own device. */
@Composable
private fun AskGuardiansDialog(app: AppModel, dismiss: () -> Unit) {
    var people by remember { mutableStateOf<List<String>?>(null) }
    var asked by remember { mutableStateOf(setOf<String>()) }
    var ready by remember { mutableStateOf(setOf<String>()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val now = app.guardiansNow()
        asked = now.asked.toSet()
        ready = now.ready.toSet()
        people = app.trustedContacts()
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Ask someone to be a guardian") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dim(ASK_GUARDIAN_WHY)
                val listed = people
                if (listed != null && listed.isEmpty()) Dim(NO_ONE_TO_GUARD)
                for (name in listed.orEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f))
                        // What the service says of them already.
                        val done = name in asked || name in ready
                        OutlinedButton(
                            enabled = !done,
                            onClick = {
                                scope.launch {
                                    error = app.askGuardian(name)
                                    if (error == null) asked = asked + name
                                }
                            },
                            modifier = Modifier.semantics { contentDescription = "Ask $name" },
                        ) { Text(if (name in ready) "Accepted" else if (done) "Asked" else "Ask") }
                    }
                }
                error?.let { Warning(it) }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Done") } },
    )
}

/**
 * Choosing guardians, or changing them: those who accepted, how many must
 * agree (more than half), and how long they wait. The first guardians take
 * the recovery words; a change asks none, and waits for those in office.
 */
@Composable
private fun ChooseGuardiansDialog(app: AppModel, dismiss: () -> Unit) {
    var people by remember { mutableStateOf<List<String>?>(null) }
    var change by remember { mutableStateOf<String?>(null) }
    var chosen by remember { mutableStateOf(setOf<String>()) }
    var threshold by remember { mutableStateOf(1) }
    val delays = listOf(1, 3, 7, 30)
    var days by remember { mutableStateOf(7) }
    var words by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var said by remember { mutableStateOf(GuardiansNow()) }
    LaunchedEffect(Unit) {
        val now = app.guardiansNow()
        if (now.guardians > 0) change = now.wait
        chosen = now.names.toSet()
        said = now
        people = app.trustedContacts()
    }
    val ready = said.ready
    val askedNow = said.asked
    val namesNow = said.names
    val listed = people.orEmpty()
    val n = chosen.count { it in listed }
    val least = minOf(n / 2 + 1, maxOf(n, 1))
    val most = maxOf(n, 1)
    if (threshold < least) threshold = least
    if (threshold > most) threshold = most
    val wait = change
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (wait == null) "Choose guardians" else "Change guardians") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dim(if (wait == null) CHOOSE_WHY else changeWhy(wait))
                if (people != null && listed.isEmpty()) Text(NO_ONE_TO_GUARD)
                for (p in listed) {
                    Column {
                        Check(p, p in chosen) { on -> chosen = if (on) chosen + p else chosen - p }
                        // Only someone who accepted can be named: the service says who.
                        Box(Modifier.padding(start = 36.dp)) { Dim(standing(p, ready, askedNow, namesNow), small = true) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Any ")
                    TextButton(onClick = { if (threshold > least) threshold -= 1 }) { Text("−") }
                    Text("$threshold", fontWeight = FontWeight.Bold)
                    TextButton(onClick = { if (threshold < most) threshold += 1 }) { Text("+") }
                    Text(" of them, after")
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (d in delays) {
                        FilterChip(selected = days == d, onClick = { days = d }, label = { Text(waitWords(d * 86_400L)) })
                    }
                }
                if (wait == null) {
                    OutlinedTextField(
                        value = words,
                        onValueChange = { words = it },
                        label = { Text("Your 24 recovery words") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                error?.let { Warning(it) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = n >= 1,
                onClick = {
                    error = null
                    val who = listed.filter { it in chosen }
                    app.setGuardians(who, threshold, days * 86_400L, if (wait == null) words else null) {
                        if (it == null) dismiss() else error = it
                    }
                },
            ) { Text(if (wait == null) "Choose them" else "Ask them to confirm") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/** In Add someone: whom a new device's recovery invitation is for, of those this person guards. */
@Composable
fun WhomDialog(app: AppModel, code: String, guarded: List<String>, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Whom is this for?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dim(WHOM_SAYS)
                for (name in guarded) {
                    OutlinedButton(
                        onClick = {
                            dismiss()
                            app.useInvitation(code, name)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(name) }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/** The welcome page's way back with guardians, a step a page. */
@Composable
fun RecoverySteps(app: AppModel, step: SetupStep) {
    var noAccount by remember { mutableStateOf(false) }
    when (step) {
        SetupStep.Recover -> {
            var code by remember { mutableStateOf("") }
            val scan = rememberLauncherForActivityResult(ScanContract()) { read ->
                read.contents?.let { app.startRecovery(it) }
            }
            Text("Back with your guardians' help", style = MaterialTheme.typography.headlineMedium)
            Dim(ASK_FOR_INVITATION)
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(GUARDIAN_SENT) },
                placeholder = { Text("cardinal:…") },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (code.isNotBlank()) app.startRecovery(code) }) { Text("Start") }
                OutlinedButton(
                    onClick = {
                        scan.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setPrompt("Point the camera at the invitation your guardian is showing you")
                                .setBeepEnabled(false)
                                .setOrientationLocked(false),
                        )
                    },
                ) { Text("Scan a QR code") }
            }
            TextButton(onClick = { app.startRecovery(null) }) { Text("A guardian is here with me…") }
            if (app.recoverSaid.isNotEmpty()) Dim(app.recoverSaid)
            BackHandler { app.lostDevices() }
            TextButton(onClick = { app.lostDevices() }) { Text("Back") }
        }
        is SetupStep.Reading -> {
            val now = step.now
            var another by remember { mutableStateOf("") }
            if (noAccount) {
                AlertDialog(
                    onDismissRequest = { noAccount = false },
                    title = { Text("None of your guardians has given your account back yet") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(NO_ACCOUNT_YET)
                            Text("Go on without your account?", fontWeight = FontWeight.Bold)
                        }
                    },
                    confirmButton = { TextButton(onClick = { noAccount = false }) { Text("Wait for it") } },
                    dismissButton = {
                        TextButton(onClick = {
                            noAccount = false
                            app.finishRecovery(withoutAccount = true)
                        }) { Text("Go on without my account", color = MaterialTheme.colorScheme.error) }
                    },
                )
            }
            Text("Read these words to each guardian", style = MaterialTheme.typography.headlineMedium)
            Dim(READ_HOW)
            SelectionContainer {
                Text(now.fingerprint, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Monospace)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (s in now.steps) {
                    Row {
                        Text(if (s.done) "✓" else "○", Modifier.width(24.dp))
                        if (s.done) Text(s.words) else Dim(s.words)
                    }
                }
            }
            if (now.inEffect) {
                // D212: nothing is asked of when the devices were lost; what
                // they wrote is reviewed afterwards (`review`), not cut by time.
                Button(
                    enabled = !app.finishing,
                    onClick = {
                        if (now.held) app.finishRecovery(withoutAccount = false)
                        else noAccount = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Finish") }
            }
            if (app.finishSaid.isNotEmpty()) Dim(app.finishSaid)
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Another guardian", fontWeight = FontWeight.Bold)
            Dim(ANOTHER_HOW)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = another,
                    onValueChange = { another = it },
                    modifier = Modifier.weight(1f),
                    enabled = !now.inEffect,
                    label = { Text(OTHER_GUARDIAN_SENT) },
                    placeholder = { Text("cardinal:…") },
                )
                Button(
                    enabled = !now.inEffect,
                    onClick = {
                        if (another.isNotBlank()) {
                            app.anotherGuardian(another)
                            another = ""
                        }
                    },
                ) { Text("Add") }
            }
            OutlinedButton(enabled = !now.inEffect, onClick = { app.inviteHere() }) {
                Text("Invite a guardian who is here…")
            }
        }
        is SetupStep.NewWords -> {
            Text("You are back. Write down your new words", style = MaterialTheme.typography.headlineMedium)
            Text(NEW_WORDS_SAY)
            Text(WORDS_BRING)
            step.back.words.chunked(2).forEachIndexed { row, pair ->
                Row {
                    pair.forEachIndexed { col, word ->
                        Text("${row * 2 + col + 1}. $word", Modifier.weight(1f), fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Button(onClick = { app.newWordsWritten(step.back) }, modifier = Modifier.fillMaxWidth()) {
                Text("I have written them down")
            }
        }
        SetupStep.Sheet -> {
            var at by remember { mutableStateOf("") }
            var key by remember { mutableStateOf("") }
            Text(HAVE_SHEET, style = MaterialTheme.typography.headlineMedium)
            Text(SHEET_HOW)
            Text(WORDS_BRING)
            WordsField(app)
            OutlinedTextField(at, { at = it }, Modifier.fillMaxWidth(), label = { Text("The address on your sheet") }, singleLine = true)
            OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("The key on your sheet") })
            if (app.sheetSaid.isNotEmpty()) Text(app.sheetSaid, color = MaterialTheme.colorScheme.error)
            Button(
                onClick = { app.restoreFromSheet(app.backWords, at, key) },
                enabled = app.backWords.isNotBlank() && at.isNotBlank() && key.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Restore") }
            BackHandler { app.withWords() }
            TextButton(onClick = { app.withWords() }) { Text("Back") }
        }
        is SetupStep.ProveNewWords -> {
            var typed by remember(step) { mutableStateOf(step.ask.map { "" }) }
            Text("Check your new words", style = MaterialTheme.typography.headlineMedium)
            Text(PROVE_NEW_WORDS)
            step.ask.forEachIndexed { i, n ->
                OutlinedTextField(
                    value = typed[i],
                    onValueChange = { v -> typed = typed.toMutableList().also { it[i] = v } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Word number ${n + 1}") },
                    singleLine = true,
                )
            }
            if (app.proveSaid.isNotEmpty()) Text(app.proveSaid, color = MaterialTheme.colorScheme.error)
            Button(
                onClick = { app.proveNewWords(step, typed) },
                enabled = typed.all { it.isNotBlank() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Done") }
            TextButton(onClick = { app.showNewWordsAgain(step.back) }) { Text("Show the words again") }
        }
        is SetupStep.PairAgain -> {
            Text("Pair your other devices again", style = MaterialTheme.typography.headlineMedium)
            Text(PAIR_AGAIN_HOW)
            for (p in step.back.pairAgain) {
                Column(Modifier.padding(start = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        // One the person no longer has is left off (clients.md step 5, D296).
                        TextButton(onClick = { app.noLongerHave(step.back, p) }) { Text(NO_LONGER_HAVE) }
                    }
                }
            }
            if (step.back.pairAgain.isNotEmpty()) Expander(DEVICE_KEYS) {
                for (p in step.back.pairAgain) {
                    Text(p.name)
                    Text(
                        p.key.hex,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            for (line in step.back.setAside) Dim(line, small = true)
            Button(onClick = { app.backToStart() }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
            TextButton(onClick = { app.setPairingAside() }) { Text(SET_ASIDE_STEP) }
        }
        else -> {}
    }
}
