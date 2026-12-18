package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records

/*
 * Programs on this phone that use the person's things through the
 * application interface (`apps.md#the-application-interface`). A program
 * asks; the service puts the question to the person through this window
 * (`app-questions`), and the person's answer goes back (`app-answer`). An
 * approval covers one space (D105): asked to see one of the person's spaces
 * of an application, the window shows the service's picker, the spaces it
 * lists (`spaces`), and names the one picked (`space`). Settings ›
 * Applications lists every approval in the account, by the space it covers,
 * with Revoke. Only words and what may be done here, and the pages that
 * draw them.
 */

/** One of the person's spaces a program asks to see, as the picker lists it. */
data class AppSpace(val name: String, val space: Id)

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
    /** `space`, `new-space` or `share`. */
    val asks: String,
    /** The service's words, shown as they are. */
    val what: String,
    /** Of a share: the role the program suggests. */
    val role: String? = null,
    /** Of `space`: the spaces to pick one from. */
    val spaces: List<AppSpace> = emptyList(),
)

fun appQuestionFrom(q: Records.AppQuestion) = AppQuestion(
    id = q.id,
    name = q.name.ifBlank { "A program" },
    program = q.program,
    asks = q.asks,
    what = q.what,
    role = q.role,
    spaces = q.spaces.orEmpty().map { AppSpace(it.name.ifBlank { UNNAMED_SPACE }, Id(it.space)) },
)

/** A program of another app, as [ApplicationBridge] names it: its package, a space, its certificate's SHA-256. */
private val OTHER_APP = Regex("^([A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+) [0-9a-f]{64}$")

/**
 * The program, under its question: another app by what the phone calls it
 * and its package, [label] giving what the phone calls a package where it
 * can; a program of this app's own by the file it runs.
 */
fun programShown(program: String, label: (String) -> String?): String {
    val pkg = OTHER_APP.matchEntire(program)?.groupValues?.get(1) ?: return program
    val called = label(pkg)?.trim()?.takeIf { it.isNotEmpty() && it != pkg }
    return if (called != null) "The app $called ($pkg)" else "The app $pkg"
}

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
    Records.AppQuestion.ASKS_NEW_SPACE -> "${q.name} asks to start something new"
    Records.AppQuestion.ASKS_SHARE -> "${q.name} asks to share"
    else -> "${q.name} asks"
}

/** Above the picker. */
const val PICK_ONE = "Choose the one it may use:"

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

/** An approval of the person's, made on one of their devices. */
data class Approval(
    val id: Id,
    /** The name the program gave itself. */
    val name: String,
    /** How the device it is on names the program. */
    val program: String,
    /** The person's name for the space it covers, or that it covers nothing. */
    val covers: String,
    /** The space it covers, where one held has that id. */
    val space: Id?,
    val change: Boolean,
    /** The device it was made on, by name; none where the service cannot say. */
    val device: String?,
    val thisDevice: Boolean,
    val revoked: Boolean,
)

fun approvalFrom(a: Records.Approval) = Approval(
    id = Id(a.id),
    name = a.name.ifBlank { "A program" },
    program = a.program,
    covers = a.covers,
    space = a.space?.let(::Id),
    change = a.change,
    device = a.device?.ifBlank { null },
    thisDevice = a.thisDevice,
    revoked = a.revoked,
)

/** The approvals of one space: what Settings › Applications shows under the space's name. */
data class ApprovedSpace(val covers: String, val space: Id?, val approvals: List<Approval>)

/**
 * Approvals by the space they cover, the spaces by name; those that cover
 * nothing (made before an approval was for one space) together, last. In
 * each, those in force first, then the revoked.
 */
fun approvalsBySpace(all: List<Approval>): List<ApprovedSpace> {
    val (some, none) = all.partition { it.space != null }
    val spaces = some.groupBy { it.space }.map { (space, list) ->
        ApprovedSpace(list.first().covers, space, list.sortedWith(compareBy({ it.revoked }, { it.name })))
    }.sortedBy { it.covers.lowercase() }
    val nothing = none.groupBy { it.covers }.map { (covers, list) ->
        ApprovedSpace(covers, null, list.sortedWith(compareBy({ it.revoked }, { it.name })))
    }
    return spaces + nothing
}

/** Under a program in Settings › Applications: what it may do, where, and whether it was revoked. */
fun approvalLine(a: Approval): String {
    val may = if (a.change) "Can see and change it" else "Can see it"
    val where = when {
        a.thisDevice -> "on this phone"
        a.device != null -> "on ${a.device}"
        else -> null
    }
    return listOfNotNull(if (a.revoked) "Revoked" else may, where).joinToString(" · ")
}

/** Settings › Applications with nothing to show. */
const val NO_APPROVALS = "No program may use your things. A program on this phone that asks is asked about here first."

/**
 * A program's question, over whatever is shown, until the person answers:
 * the service's words, and for `space` its picker, for a share the people
 * and the role.
 */
@Composable
fun AppQuestionDialog(app: AppModel, q: AppQuestion) {
    var picked by remember(q.id) { mutableStateOf(q.spaces.singleOrNull()?.space) }
    var people by remember(q.id) { mutableStateOf(emptyList<Id>()) }
    var role by remember(q.id) { mutableStateOf(q.role ?: "reader") }
    val contacts = app.people.filter { !it.isGroup }
    val context = androidx.compose.ui.platform.LocalContext.current
    AlertDialog(
        onDismissRequest = {},
        title = { Text(questionTitle(q)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(q.what)
                when (q.asks) {
                    Records.AppQuestion.ASKS_SPACE -> {
                        Text(PICK_ONE, style = MaterialTheme.typography.titleSmall)
                        for (s in q.spaces) Choice(s.name, picked == s.space) { picked = s.space }
                    }
                    Records.AppQuestion.ASKS_SHARE -> {
                        Text("With whom:", style = MaterialTheme.typography.titleSmall)
                        for (c in contacts) {
                            val who = c.id.id
                            Check(c.name, who in people) { on -> people = if (on) people + who else people - who }
                        }
                        Text("They can:", style = MaterialTheme.typography.titleSmall)
                        Choice("See it", role == "reader") { role = "reader" }
                        Choice("See and change it", role == "writer") { role = "writer" }
                    }
                }
                Text(
                    programShown(q.program) { appLabel(context, it) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canAllow(q, picked, people),
                onClick = { app.answerApp(appAnswer(q, true, picked, people, role)) },
            ) { Text(if (q.asks == Records.AppQuestion.ASKS_SHARE) SHARE else ALLOW) }
        },
        dismissButton = {
            TextButton(onClick = { app.answerApp(appAnswer(q, false)) }) { Text(DONT_ALLOW) }
        },
    )
}

/** Settings › Applications: every approval in the account, by the space it covers, with Revoke. */
@Composable
fun Applications(app: AppModel) {
    val all = app.approvals ?: return Text("Cardinal Contact on this phone cannot say which programs may use your things.")
    if (all.isEmpty()) {
        Text(NO_APPROVALS, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    for (s in all) {
        Text(s.covers, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        for (a in s.approvals) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(a.name)
                    Text(
                        approvalLine(a),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!a.revoked) {
                    OutlinedButton(onClick = { app.revokeApproval(a.id) }) { Text("Revoke") }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}
