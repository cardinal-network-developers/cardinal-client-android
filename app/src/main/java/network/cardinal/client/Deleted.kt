package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Records

/*
 * Recently deleted (D369), under Settings › Applications: what the person deleted or
 * left that this phone has not erased yet, how long it keeps each, what
 * bringing it back does, and erasing one now, which asks for the recovery
 * words. The words are the GTK window's (its `deleted.rs`).
 */

const val RECENTLY_DELETED = "Recently deleted"
const val DELETED_WHY =
    "What you delete or leave is kept here for a while, and then erased. Until then, Bring back puts it back on all your devices."
const val NOTHING_DELETED = "Nothing here now."
const val BRING_BACK = "Bring back"

/** It asks for the recovery words first. */
const val ERASE = "Erase now…"
const val ERASE_NOW = "Erase now"
const val ERASING = "Erasing…"
const val CLEAR_AWAY = "Clear away"
const val ENTER_WORDS = "Enter your recovery words."

fun daysCount(n: Long) = if (n == 1L) "1 day" else "$n days"

/** "Ben", "Ben or Cy", "Ben, Cy or Dora". */
fun orList(names: List<String>): String =
    if (names.size < 2) names.joinToString("") else names.dropLast(1).joinToString(", ") + " or " + names.last()

/** One of them, as the page shows it. */
data class DeletedThing(
    val space: Id,
    val name: String,
    /** What it is, and how long it is kept. */
    val line: String,
    /** What bringing it back does, or who can. */
    val back: String? = null,
    val mayBringBack: Boolean = false,
    val mayErase: Boolean = false,
    /** Left before there were deletions: it can be cleared away. */
    val mayClear: Boolean = false,
    /** Others had it too, and have it still. */
    val others: Boolean = false,
)

/** [reviewing]: some of the person's spaces wait for their review. */
fun deletedFrom(s: Records.DeletedSpace, reviewing: Boolean): DeletedThing {
    val waits = s.waits == true
    val earlier = s.days == null && !waits
    val kept = when {
        waits && reviewing -> "Kept until you have looked at what the device you removed did"
        waits -> "Kept while someone else may have your recovery words"
        s.days != null -> "${daysCount(s.days)} left on this device"
        else -> "Left earlier, still kept here"
    }
    val app = s.application?.trim().orEmpty()
    val who = s.who.orEmpty()
    return DeletedThing(
        Id(s.space),
        s.name.trim().ifEmpty { UNNAMED_SPACE },
        if (app.isEmpty()) "$kept." else "$app. $kept.",
        back = when {
            earlier -> null
            s.back == Records.DeletedSpace.BACK_REJOIN -> "Bring back adds you to it again."
            s.back == Records.DeletedSpace.BACK_READ -> "It ended. Bring back lets you read what you had."
            s.back == Records.DeletedSpace.BACK_ASK -> "${orList(who).ifEmpty { "Someone in it" }} can add you again."
            else -> null
        },
        mayBringBack = !earlier && s.back != Records.DeletedSpace.BACK_ASK,
        mayErase = !earlier,
        mayClear = earlier,
        others = s.back != Records.DeletedSpace.BACK_WHOLE,
    )
}

fun eraseTitle(name: String) = "Erase $name now?"

/** What erasing it now does and does not reach; [stored] is who stores for whom (`storing`). */
fun eraseSays(t: DeletedThing, stored: List<Records.Storing>): String = buildList {
    add("It can't be brought back.")
    add("Your other devices erase it when they next connect.")
    for (s in stored.filter { !it.mine && it.accepted && !it.ended && !it.declined }) {
        add(s.days?.let { "${s.name}'s device lets it go within ${daysCount(it)}." } ?: "${s.name}'s device is told to let it go.")
    }
    if (t.others) add("Others who had it still do.")
}.joinToString(" ")

/** The words as they are sent: one space between each. */
fun wordsTyped(words: String) = words.trim().split(Regex("\\s+")).joinToString(" ")

fun backLine(name: String) = "$name is back."

fun erasedLine(name: String) = "$name is erased from this device."

/** What the person erases now, what it says of it, and how it goes. */
data class Erasing(val of: DeletedThing, val says: String, val answering: Answering = Answering())

/** Settings › Applications › Recently deleted. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeletedPage(app: AppModel) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val all = app.deleted
    val says = if (all == null) "This phone cannot say what you deleted." else if (all.isEmpty()) NOTHING_DELETED else DELETED_WHY
    Text(says, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), color = quiet)
    for (t in all.orEmpty()) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 4.dp)) {
            Text(t.name, style = MaterialTheme.typography.titleMedium)
            Text(t.line, style = MaterialTheme.typography.bodySmall, color = quiet)
            t.back?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = quiet) }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                val ready = t.space !in app.deletedBusy
                val button = @Composable { words: String, danger: Boolean, does: () -> Unit ->
                    TextButton(
                        onClick = does, enabled = ready,
                        modifier = Modifier.semantics { contentDescription = "${words.trimEnd('…')} ${t.name}" },
                        colors = if (danger) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error) else ButtonDefaults.textButtonColors(),
                    ) { Text(words) }
                }
                if (t.mayClear) button(CLEAR_AWAY, false) { app.clearAway(t) }
                if (t.mayBringBack) button(BRING_BACK, false) { app.bringBack(t) }
                if (t.mayErase) button(ERASE, true) { app.askToErase(t) }
            }
        }
        HorizontalDivider()
    }
}

/**
 * Erase now…: what it does, and the recovery words. They are the dialog's
 * alone: not kept while the phone is turned, and gone with it. Wrong ones
 * are said to be, in it, and can be put right.
 */
@Composable
fun EraseDialog(app: AppModel, e: Erasing) {
    var words by remember(e.of.space) { mutableStateOf("") }
    AskingDialog(
        eraseTitle(e.of.name), e.answering, ERASE_NOW,
        ready = words.isNotBlank(),
        onYes = { app.erase(words) }, onNo = { app.stopErasing() }, destructive = true,
    ) { enabled ->
        Text(e.says)
        Text(ENTER_WORDS, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        RecoveryWords(words, { words = it }, enabled) { if (words.isNotBlank()) app.erase(words) }
    }
}

/**
 * The person's recovery words, typed where something needs them: hidden
 * until they ask to see them, by a keyboard that neither guesses nor learns
 * them, and in no picture of recent apps. Whoever shows it keeps [words]
 * with `remember`, never with `rememberSaveable`, which Android writes down.
 */
@Composable
fun RecoveryWords(words: String, onWords: (String) -> Unit, enabled: Boolean = true, onDone: () -> Unit = {}) {
    NotInRecents()
    var seen by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = words,
        onValueChange = { onWords(it.replace('\n', ' ')) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(YOUR_WORDS) },
        supportingText = wordsCounted(words)?.let { { Text(it) } },
        // Hidden, a row of dots; seen, all of them.
        singleLine = !seen,
        visualTransformation = if (seen) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { seen = !seen }) {
                Icon(if (seen) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (seen) "Hide the words" else "Show the words")
            }
        },
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}
