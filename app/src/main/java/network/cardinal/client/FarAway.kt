package network.cardinal.client

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import network.cardinal.client.wire.Records
import java.io.IOException

/*
 * People far apart (`contact.md`, "An invitation used from far away";
 * D338, D343, D348): what an invitation says of where it works, waiting for
 * someone none of whose devices is on, and helping a contact who lost
 * every device come back. The words are clients.md's.
 */

/**
 * Where the invitation on show works, as `invite` answered: [nearby] only
 * near each other; [couldPassOn], a friend whose device could bring people
 * from anywhere, if this person says yes; [through], the friend whose does.
 * [asked]: that yes was given for this one, so where there is still no
 * [through], it could not be done just now.
 */
data class InvitationReach(
    val nearby: Boolean = false,
    val couldPassOn: String? = null,
    val through: String? = null,
    val asked: Boolean = false,
)

fun invitationReach(r: Records.Replies.Invite, asked: Boolean) = InvitationReach(
    nearby = r.nearby == true,
    couldPassOn = r.couldPassOn?.trim()?.ifEmpty { null },
    through = r.through?.trim()?.ifEmpty { null },
    asked = asked,
)

const val WORKS_NEARBY = "This works while you are near each other, or on the same network."

/** Makes the invitation again, for people far away: a yes for that one, never remembered. */
const val MAKE_IT_FAR = "Make it work from anywhere"

const val NOT_FAR_NOW = "That could not be done just now. Try again in a moment."

/** The lines under an invitation: none where this person's own device can be reached from anywhere. */
fun invitationReachLines(r: InvitationReach): List<String> = when {
    r.through != null -> listOf("This works from anywhere, through ${r.through}'s always-on device.")
    else -> listOfNotNull(
        WORKS_NEARBY.takeIf { r.nearby },
        r.couldPassOn?.let {
            "$it's always-on device can bring them to you from anywhere. Whoever you send this to can see its address."
        },
        NOT_FAR_NOW.takeIf { r.asked && (r.nearby || r.couldPassOn != null) },
    )
}

/** Where the invitation works, under it, and the one button that makes it work from anywhere. */
@Composable
fun InvitationReachLines(reach: InvitationReach, makeFar: () -> Unit) {
    val lines = invitationReachLines(reach)
    if (lines.isEmpty()) return
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (line in lines) Text(line, style = MaterialTheme.typography.bodyMedium)
        if (reach.through == null && reach.couldPassOn != null) {
            OutlinedButton(onClick = makeFar) { Text(MAKE_IT_FAR) }
        }
    }
}

/** While nobody at the other end is on. */
const val NOBODY_ON = "Nobody at the other end is on right now. Keep this open, and it goes on trying."
const val STOP = "Stop"

/** How long to wait before asking again for someone none of whose devices was on. */
const val LOOK_AGAIN_MS = 20_000L

/**
 * How many asks in a row may fail for another reason, once waiting: this
 * phone may lose its network for a while.
 */
const val FAILED_LOOKS = 5

/**
 * [ask], again and again while the service answers that nobody is on (error
 * 7), with [pause] between, as `cardinal2 accept` waits; [waits] is told
 * that it waits. Anything else that goes wrong ends it, at once before it
 * waited, and else the [FAILED_LOOKS]th time in a row. It ends too when its
 * coroutine is cancelled, which is what Stop and leaving the page do.
 */
suspend fun <T> untilSomeoneIsOn(
    waits: () -> Unit,
    pause: suspend () -> Unit = { delay(LOOK_AGAIN_MS) },
    ask: suspend () -> T,
): T {
    var waiting = false
    var failed = 0
    fun failedOnce(e: Exception) {
        failed++
        if (!waiting || failed >= FAILED_LOOKS) throw e
    }
    while (true) {
        try {
            return ask()
        } catch (e: ServiceError) {
            if (e.status == Records.STATUS_NOBODY_ON) {
                failed = 0
                waiting = true
                waits()
            } else {
                failedOnce(e)
            }
        } catch (e: IOException) {
            failedOnce(e)
        }
        pause()
    }
}

/** That it waits for someone to be on, in place of the buttons, and Stop. */
@Composable
fun NobodyOn(stop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            Text(NOBODY_ON, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
        }
        OutlinedButton(onClick = stop) { Text(STOP) }
    }
}

/** Keeps the screen on while [what] is to be read or scanned from it. */
@Composable
fun KeepScreenOn(what: Any?) {
    val view = LocalView.current
    DisposableEffect(view, what != null) {
        view.keepScreenOn = what != null
        onDispose { view.keepScreenOn = false }
    }
}

/** The code on show for someone coming back (`help-back`): [id] is what `cancel-invitation` ends it by. */
data class HelpCode(val name: String, val code: String, val id: Id, val through: String?)

fun helpCode(r: Records.Replies.HelpBack) =
    HelpCode(r.name, r.code, Id(r.id), r.through?.trim()?.ifEmpty { null })

fun helpBackTitle(name: String) = "Help $name come back"

/** Before the code: only for someone they are sure of. */
fun helpBackWarning(name: String) = "Do this only if you are sure it is $name, in person or by voice. " +
    "Whoever uses this code with $name's 24 words becomes $name here."

const val SHOW_THE_CODE = "Show the code"
const val HELP_BACK_HOW = "On their new device they choose \u201cI lost my devices\u201d, then \u201cI have my 24 words\u201d."
const val HELP_ENDS = "It ends when you close this."

/** Where the code works: from anywhere, or only near, and then who else may help. */
fun helpBackReach(h: HelpCode) = if (h.through != null) {
    "This works from anywhere, through ${h.through}."
} else {
    "$WORKS_NEARBY If ${h.name} is far away, someone else they know may be able to help."
}

/** What goes with the code where it is sent. */
fun helpBackMessage(h: HelpCode) = "To come back to Cardinal, open Cardinal Contact on your new device, choose " +
    "\u201cI lost my devices\u201d, then \u201cI have my 24 words\u201d, and paste this:\n\n${h.code}"

/**
 * Help *name* come back: the warning, then the code. A page and
 * no dialog, which a touch beside it would close, and the code with it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpBackPage(app: AppModel, id: ConversationId, notes: SnackbarHostState) {
    val name = app.people.firstOrNull { it.id == id }?.name ?: app.helpCode?.name ?: return
    val context = LocalContext.current
    val shown = app.helpCode
    val making = app.pending == HELP_BACK
    val kept = app.storing?.let { standing(it, id.id, true) }?.accepted == true
    KeepScreenOn(shown)
    Scaffold(
        topBar = { BackBar(app, helpBackTitle(name)) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            app.failed[HELP_BACK]?.let {
                Text(
                    it,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (shown == null) {
                Text(helpBackWarning(name))
                if (kept) Text(keptComesBack(name))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { app.showHelpCode(id) }, enabled = !making) { Text(SHOW_THE_CODE) }
                    TextButton(onClick = { app.back() }) { Text("Cancel") }
                }
                return@Column
            }
            Text(HELP_BACK_HOW)
            if (kept) Text(keptComesBack(name))
            QrCode(remember(shown.code) { Qr.of(shown.code) }, says = "The code as a QR code")
            Text(helpBackReach(shown))
            SelectionContainer { Text(shown.code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Code", shown.code))
                }) { Text("Copy") }
                OutlinedButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, helpBackMessage(shown))
                    runCatching { context.startActivity(Intent.createChooser(send, "Send the code")) }
                }) { Text("Share") }
                TextButton(onClick = { app.showHelpCode(id) }, enabled = !making) { Text(SHOW_NEW_CODE) }
            }
            Text(HELP_ENDS, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.size(12.dp))
        }
    }
}
