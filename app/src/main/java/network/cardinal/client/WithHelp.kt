package network.cardinal.client

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records

/*
 * Back with the 24 words (hosts.md, "Restore" and "With a contact's help";
 * D341): the welcome page's I lost my devices, and what follows I have my 24
 * words. The words are in the model while a page that asks for them is
 * shown, and nowhere else: never on disk, never in a log.
 */

/** The welcome page's way back, and its two ways on. */
const val LOST_DEVICES = "I lost my devices"
const val HAVE_WORDS = "I have my 24 words"
const val GUARDIANS_HELP = "My guardians can help"

const val YOUR_WORDS = "Your 24 recovery words"
const val GET_HELP = "Get help from someone you know"
const val GET_HELP_HOW = "Ask them to open your name in Cardinal and choose \u201cHelp you come back\u201d. Then scan " +
    "their code, or paste it here."
const val THEIR_CODE = "Their code"
const val WORDS_WANTED = 24

/** Beneath the words while they are typed: how many there are. Nothing before the first. */
fun wordsCounted(text: String): String? = when (val n = typedWords(text)) {
    0 -> null
    1 -> "1 word of $WORDS_WANTED"
    else -> "$n words of $WORDS_WANTED"
}

/** What `restore-with-help` asks: the words as the sheet's way sends them, the code, and once all are gone, that and a name. */
fun helpAsk(words: String, code: String, allGone: String? = null) = Asks.RestoreWithHelp(
    words = plainWords(words),
    code = code.trim(),
    allGone = if (allGone != null) true else null,
    name = allGone?.trim(),
)

/** How coming back with a contact's code went. */
sealed interface CameBack {
    /** The person is back: [note] in passing, or, where they started again, [card] until seen. */
    data class Yes(val note: String? = null, val card: String? = null) : CameBack {
        /** With a new account, and so no list of their people. */
        val startedAgain get() = card != null
    }

    /** Nobody who answered has the account; the person has [others] other devices. Nothing was changed. */
    data class NobodyHas(val helper: String?, val others: Long) : CameBack
}

fun cameBack(r: Records.Replies.RestoreWithHelp): CameBack {
    val who = r.name?.trim()?.ifEmpty { null }
    return when {
        r.account -> CameBack.Yes(note = YOU_ARE_BACK)
        !r.started -> CameBack.NobodyHas(who, r.others)
        r.reached -> CameBack.Yes(card = if (who == null) YOU_ARE_BACK else "You are back, and in touch with $who.")
        else -> CameBack.Yes(card = notReachedAgain(who, r.why))
    }
}

const val YOU_ARE_BACK = "You are back."

const val HELPER_NOT_REACHED = "Could not reach them. Ask them to keep the code open on their screen, then try again."
const val WORDS_WRONG = "One of the words is not right. Check each one against your sheet."

/** What only a report has use for: an address, a system's error, how a connection failed. */
private val TECHNICAL = Regex(
    """could not (reach|connect)|os error|i/o|timed out|refused \(|\d+\.\d+\.\d+\.\d+|\]:\d+|the \w+ the code names""",
    RegexOption.IGNORE_CASE,
)

private fun mistyped(why: String) = listOf("checksum", "bip-39", "mistyped").any { it in why.lowercase() }

/** Why the recovery words did not do, typed on a device that is the person's already. */
fun wordsRefused(why: String): String = if (mistyped(why)) WORDS_WRONG else sentence(why)

/** Why coming back did not go: words mistyped, the helper not reached, or what the service says of the code, which is plain. */
fun comeBackRefused(why: String): String = when {
    why.isBlank() -> "That did not work. Try again."
    mistyped(why) -> WORDS_WRONG
    TECHNICAL.containsMatchIn(why) -> HELPER_NOT_REACHED
    else -> sentence(why)
}

fun notReachedAgain(who: String?, why: String?): String {
    val because = why?.takeUnless { TECHNICAL.containsMatchIn(it) }?.trim()?.trimEnd('.')?.ifEmpty { null }?.let { ": $it" }.orEmpty()
    return "You are back, but this device could not reach ${who ?: "them"} again$because. " +
        "Ask them for an ordinary invitation."
}

const val NOBODY_HAS = "Your files and people were not found"

fun nobodyHasSays(who: String?): String {
    val (whose, name) = if (who == null) "Their" to null else "$who's" to who
    val shared = if (name == null) "what you share with them" else "what you and $name share"
    return "$whose device can bring back who you are, and $shared. Nobody who answered has your own files or your " +
        "list of people."
}

fun othersAsked(n: Long) = if (n == 1L) {
    "You had 1 other device. Does it still work?"
} else {
    "You had $n other devices. Do any of them still work?"
}

fun oneWorks(n: Long) = if (n == 1L) "It still works" else "One of them still works"
fun allGone(n: Long) = if (n == 1L) "It is gone" else "All of them are gone"
const val ADD_FROM_IT = "Add this device from that one, and everything comes with it."

/** Before the person's yes, which cannot be taken back: the title and what it does. */
fun startWithout(n: Long, who: String?): Pair<String, String> = when (n) {
    0L -> "Start again?" to "You are yourself again, with ${if (who == null) "what you share with them" else "what you and $who share"}. " +
        "Your own files and your list of people start empty."
    1L -> "Start again without it?" to "Your other device is taken off as lost, and cannot come back by itself."
    else -> "Start again without them?" to "Your other devices are taken off as lost, and cannot come back by themselves."
}

const val LATER = "Try again later"

/** While the words are on the screen, the list of recent apps keeps no picture of it, which Android writes to disk. */
@Composable
fun NotInRecents() {
    val activity = LocalContext.current as? Activity ?: return
    if (Build.VERSION.SDK_INT < 33) return
    DisposableEffect(activity) {
        activity.setRecentsScreenshotEnabled(false)
        onDispose { activity.setRecentsScreenshotEnabled(true) }
    }
}

/** The 24 words: a keyboard that neither guesses nor learns them, and how many are typed. */
@Composable
fun WordsField(app: AppModel) {
    NotInRecents()
    OutlinedTextField(
        value = app.backWords,
        onValueChange = { app.typeWords(it) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(YOUR_WORDS) },
        supportingText = wordsCounted(app.backWords)?.let { { Text(it) } },
        enabled = app.pending != COME_BACK,
        minLines = 3,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
    )
}

@Composable
private fun Trouble(app: AppModel) {
    app.failed[COME_BACK]?.let {
        Text(
            it,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun Restoring() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        Text("Bringing you back…", Modifier.weight(1f))
    }
}

/** I lost my devices, and the ways on from it that need no guardian. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordsSteps(app: AppModel, step: SetupStep) {
    val coming = app.pending == COME_BACK
    when (step) {
        SetupStep.Lost -> {
            Text(LOST_DEVICES, style = MaterialTheme.typography.headlineMedium)
            Text("There are two ways back.")
            Button(onClick = { app.withWords() }, modifier = Modifier.fillMaxWidth()) { Text(HAVE_WORDS) }
            OutlinedButton(onClick = { app.withGuardians() }, modifier = Modifier.fillMaxWidth()) { Text(GUARDIANS_HELP) }
            BackHandler { app.recoverBack() }
            TextButton(onClick = { app.recoverBack() }) { Text("Back") }
        }
        SetupStep.WithWords -> {
            LaunchedEffect(app.arrived) {
                app.arrived?.let {
                    app.typeHelpCode(it)
                    app.tookArrived()
                }
            }
            val scan = rememberLauncherForActivityResult(ScanContract()) { read ->
                read.contents?.let {
                    app.typeHelpCode(it)
                    if (typedWords(app.backWords) == WORDS_WANTED) app.comeBack()
                }
            }
            Text(HAVE_WORDS, style = MaterialTheme.typography.headlineMedium)
            Text(WORDS_BRING)
            WordsField(app)
            Text(GET_HELP, style = MaterialTheme.typography.titleMedium)
            Text(GET_HELP_HOW)
            OutlinedTextField(
                value = app.backCode,
                onValueChange = { app.typeHelpCode(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(THEIR_CODE) },
                placeholder = { Text("cardinal:…") },
                maxLines = 4,
                enabled = !coming,
            )
            Trouble(app)
            when {
                coming -> Restoring()
                else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { app.comeBack() },
                        enabled = app.backWords.isNotBlank() && app.backCode.isNotBlank(),
                    ) { Text("Come back") }
                    OutlinedButton(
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
            BackHandler { app.lostDevices() }
            if (!coming) {
                TextButton(onClick = { app.withSheet() }) { Text(HAVE_SHEET) }
            }
            TextButton(onClick = { app.lostDevices() }) { Text("Back") }
        }
        is SetupStep.NobodyHas -> NobodyHasIt(app, step.at)
        else -> {}
    }
}

/** Nobody who answered has the account: whether another device of theirs still works, and only then starting again. */
@Composable
private fun NobodyHasIt(app: AppModel, at: CameBack.NobodyHas) {
    var works by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val coming = app.pending == COME_BACK
    if (sure) {
        val (title, says) = startWithout(at.others, at.helper)
        AlertDialog(
            onDismissRequest = { sure = false },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(says)
                    OutlinedTextField(name, { name = it }, label = { Text("What should people call you?") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sure = false
                        app.comeBack(allGone = name)
                    },
                    enabled = name.isNotBlank(),
                ) { Text(START_AGAIN_YES) }
            },
            dismissButton = { TextButton(onClick = { sure = false }) { Text("Cancel") } },
        )
    }
    Text(NOBODY_HAS, style = MaterialTheme.typography.headlineMedium)
    Text(nobodyHasSays(at.helper))
    Trouble(app)
    when {
        coming -> Restoring()
        works -> {
            Text(ADD_FROM_IT)
            Button(onClick = { app.nameThisDevice() }, modifier = Modifier.fillMaxWidth()) { Text("Add this device") }
            TextButton(onClick = { works = false }) { Text("Back") }
        }
        else -> {
            if (at.others > 0) {
                Text(othersAsked(at.others))
                Button(onClick = { works = true }, modifier = Modifier.fillMaxWidth()) { Text(oneWorks(at.others)) }
                OutlinedButton(onClick = { sure = true }, modifier = Modifier.fillMaxWidth()) { Text(allGone(at.others)) }
            } else {
                Button(onClick = { sure = true }, modifier = Modifier.fillMaxWidth()) { Text(START_AGAIN_YES) }
            }
            TextButton(onClick = { app.recoverBack() }) { Text(LATER) }
        }
    }
    BackHandler { if (works) works = false else app.withWords() }
}
