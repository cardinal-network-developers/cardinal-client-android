package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records

/*
 * Programs on this phone that use the person's things through the
 * application interface (`apps.md#the-application-interface`). A program
 * asks; the service puts the question to the person through this window
 * (`app-questions`), and the person's answer goes back (`app-answer`). A
 * program is asked about once (D366, OneQuestion.kt). A service from before
 * asks for one space at a time (D105): asked to see one of the person's
 * spaces of an application, the window shows the service's picker, the
 * spaces it lists (`spaces`), and names the one picked (`space`). What each
 * program has is in Settings › Applications (Allowed.kt). Only words and
 * what may be done here, and the dialogs that draw them.
 */

/** One of the person's spaces a program asks to see, as the picker lists it; or where a copy may go, or is kept. */
data class AppSpace(val name: String, val space: Id, val group: Boolean = false)

/** A program's question, waiting for the person's answer. */
data class AppQuestion(
    val id: Long,
    /** The name the program gave itself. */
    val name: String,
    /**
     * How this device names the program: one of this app's own by the file
     * it runs; another app's by its package and the SHA-256 of its signing
     * certificate ([ApplicationBridge]).
     */
    val program: String,
    /** `applications`, `share`, `send-copy`, `leave` and others; `space` or `new-space` of a service from before D366. */
    val asks: String,
    /** The service's words, shown as they are. */
    val what: String,
    /** Of a share: the role the program suggests. */
    val role: String? = null,
    /** Of `space`: the spaces to pick one from. Of `share` and `send-copy`: the conversations and groups a copy may go to. */
    val spaces: List<AppSpace> = emptyList(),
    /** What the space is or will be called, where the question is about one. */
    val spaceName: String? = null,
    /** Of `applications`, the one question for a program (D366): what it asks for. */
    val applications: List<AskedApplication> = emptyList(),
    /** Of `leave`: what is asked. */
    val leaving: Leaving? = null,
    /** Of `share` and `send-copy`: what a copy would hold. */
    val copy: CopyAsked? = null,
)

fun appQuestionFrom(q: Records.AppQuestion) = AppQuestion(
    id = q.id,
    name = q.name.ifBlank { "A program" },
    program = q.program,
    asks = q.asks,
    what = q.what,
    role = q.role,
    spaces = q.spaces.orEmpty().map(::appSpaceFrom),
    spaceName = q.spaceName?.trim()?.ifEmpty { null },
    applications = askedFrom(q),
    leaving = if (q.asks == Records.AppQuestion.ASKS_LEAVE) leavingAsked(q) else null,
    copy = q.copy?.let(::copyAskedFrom),
)

/** A program of another app, as [ApplicationBridge] names it: its package, a space, its certificate's SHA-256. */
private val OTHER_APP = Regex("^([A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+) [0-9a-f]{64}$")

/**
 * The program, under its question: another app by what the phone calls it
 * and its package, [label] giving what the phone calls a package where it
 * can; a program of this app's own by the file it runs.
 */
fun programShown(program: String, label: (String) -> String?): String {
    val pkg = packageOf(program) ?: return program
    val called = label(pkg)?.trim()?.takeIf { it.isNotEmpty() && it != pkg }
    return if (called != null) "The app $called ($pkg)" else "The app $pkg"
}

/** The package of a program of another app; none for one of this app's own. */
fun packageOf(program: String): String? = OTHER_APP.matchEntire(program)?.groupValues?.get(1)

/**
 * The app to go back to once [program]'s question is answered: the one that
 * asked, and only where it is what brought this window up ([broughtBy], a
 * package). Nothing where more is asked still ([waiting]).
 */
fun backTo(program: String, broughtBy: String?, waiting: List<AppQuestion>): String? =
    packageOf(program)?.takeIf { it == broughtBy && waiting.isEmpty() }

/** What the phone calls an app, where this app may see it. */
fun appLabel(context: android.content.Context, pkg: String): String? = try {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
} catch (_: android.content.pm.PackageManager.NameNotFoundException) {
    null
}

/** A space the person never named, in the picker. */
const val UNNAMED_SPACE = "(unnamed)"

/** The title over a program's question. */
fun questionTitle(q: AppQuestion) = when (q.asks) {
    Records.AppQuestion.ASKS_SPACE -> "${q.name} asks to use one of your things"
    Records.AppQuestion.ASKS_NEW_SPACE -> q.spaceName?.let { "Start “$it”?" } ?: "${q.name} asks to start something new"
    else -> "${q.name} asks"
}

/** Above the picker. */
const val PICK_ONE = "Choose the one it may use:"

/** Of a share, where the person has no contacts: why there is nobody to pick, and what to do. */
const val NOBODY_TO_SHARE_WITH =
    "You have no contacts yet, so there is nobody to share it with. Invite someone, and share it once they are here."

/** Under those picked to share a space with: what they will see (D241), as the GTK window says it. */
fun shareHistoryNote(names: List<String>, space: String?): String {
    val who = if (names.isEmpty()) "Whoever you share it with" else andList(names)
    return "$who will see ${space?.let { "$it's" } ?: "its"} whole history, current and deleted."
}

const val ALLOW = "Allow"
const val DONT_ALLOW = "Don't allow"

/**
 * The person's answer. A yes to `space` names the space picked; to a share,
 * the people and the role; a no says nothing else.
 */
fun appAnswer(
    q: AppQuestion,
    yes: Boolean,
    space: Id? = null,
    people: List<Id> = emptyList(),
    role: String? = null,
) = Asks.AppAnswer(
    id = q.id,
    yes = yes,
    space = if (yes && q.asks == Records.AppQuestion.ASKS_SPACE) space?.ref else null,
    people = if (yes && q.asks == Records.AppQuestion.ASKS_SHARE) people.map { it.ref } else null,
    role = if (yes && q.asks == Records.AppQuestion.ASKS_SHARE) role else null,
)

/** Whether the yes can be given yet: a space picked, or someone to share with. */
fun canAllow(q: AppQuestion, space: Id?, people: List<Id>) = when (q.asks) {
    Records.AppQuestion.ASKS_SPACE -> space != null && q.spaces.any { it.space == space }
    Records.AppQuestion.ASKS_SHARE -> people.isNotEmpty()
    else -> true
}

/** Which program asks, under its question: the name in the question is what it calls itself. */
@Composable
fun ProgramLine(q: AppQuestion) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Text(
        programShown(q.program) { appLabel(context, it) },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * A program's question, over whatever is shown, until the person answers:
 * the service's words, and for `space` its picker. The one for a program,
 * and those that share, copy, delete or leave, have dialogs of their own.
 */
@Composable
fun AppQuestionDialog(app: AppModel, q: AppQuestion) {
    when (q.asks) {
        Records.AppQuestion.ASKS_APPLICATIONS -> return AllowDialog(app, q)
        Records.AppQuestion.ASKS_LEAVE -> return LeaveAskedDialog(app, q)
        Records.AppQuestion.ASKS_SHARE, Records.AppQuestion.ASKS_SEND_COPY -> return ShareDialog(app, q)
    }
    var picked by remember(q.id) { mutableStateOf(q.spaces.singleOrNull()?.space) }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(questionTitle(q)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(q.what)
                if (q.asks == Records.AppQuestion.ASKS_SPACE) {
                    Text(PICK_ONE, style = MaterialTheme.typography.titleSmall)
                    for (s in q.spaces) Choice(s.name, picked == s.space) { picked = s.space }
                }
                ProgramLine(q)
            }
        },
        confirmButton = {
            TextButton(
                enabled = canAllow(q, picked, emptyList()),
                onClick = { app.answerApp(appAnswer(q, true, picked)) },
            ) { Text(ALLOW) }
        },
        dismissButton = {
            TextButton(onClick = { app.answerApp(appAnswer(q, false)) }) { Text(DONT_ALLOW) }
        },
    )
}
