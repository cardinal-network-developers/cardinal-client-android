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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.stringResource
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
 * spaces it lists (`spaces`), and names the one picked (`space`). Settings ›
 * Applications lists each program and what it has, and the approvals from
 * before, by the space each covers, with Revoke. Only words and what may be
 * done here, and the pages that draw them.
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
    /** `applications` or `share`; `space` or `new-space` of a service from before D366. */
    val asks: String,
    /** The service's words, shown as they are. */
    val what: String,
    /** Of a share: the role the program suggests. */
    val role: String? = null,
    /** Of `space`: the spaces to pick one from. */
    val spaces: List<AppSpace> = emptyList(),
    /** What the space is or will be called, where the question is about one. */
    val spaceName: String? = null,
    /** Of `applications`, the one question for a program (D366): what it asks for. */
    val applications: List<AskedApplication> = emptyList(),
)

fun appQuestionFrom(q: Records.AppQuestion) = AppQuestion(
    id = q.id,
    name = q.name.ifBlank { "A program" },
    program = q.program,
    asks = q.asks,
    what = q.what,
    role = q.role,
    spaces = q.spaces.orEmpty().map { AppSpace(it.name.ifBlank { UNNAMED_SPACE }, Id(it.space)) },
    spaceName = q.spaceName?.trim()?.ifEmpty { null },
    applications = askedFrom(q),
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
    Records.AppQuestion.ASKS_SHARE -> "${q.name} asks to share"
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
data class ApprovedSpace(
    val covers: String,
    val space: Id?,
    val approvals: List<Approval>,
    /** The person is in it still, and may leave it. */
    val mine: Boolean = false,
)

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
 * the service's words, and for `space` its picker, for a share the people
 * and the role.
 */
@Composable
fun AppQuestionDialog(app: AppModel, q: AppQuestion) {
    if (q.asks == Records.AppQuestion.ASKS_APPLICATIONS) return AllowDialog(app, q)
    var picked by remember(q.id) { mutableStateOf(q.spaces.singleOrNull()?.space) }
    var people by remember(q.id) { mutableStateOf(emptyList<Id>()) }
    var role by remember(q.id) { mutableStateOf(q.role ?: "reader") }
    val contacts = app.people.filter { !it.isGroup }
    val nobody = q.asks == Records.AppQuestion.ASKS_SHARE && contacts.isEmpty()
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
                    Records.AppQuestion.ASKS_SHARE -> if (nobody) {
                        Text(NOBODY_TO_SHARE_WITH)
                    } else {
                        Text("With whom:", style = MaterialTheme.typography.titleSmall)
                        for (c in contacts) {
                            val who = c.id.id
                            Check(c.name, who in people) { on -> people = if (on) people + who else people - who }
                        }
                        Text(
                            shareHistoryNote(contacts.filter { it.id.id in people }.map { it.name }, q.spaceName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("They can:", style = MaterialTheme.typography.titleSmall)
                        Choice("See it", role == "reader") { role = "reader" }
                        Choice("See and change it", role == "writer") { role = "writer" }
                    }
                }
                ProgramLine(q)
            }
        },
        confirmButton = {
            if (nobody) {
                TextButton(onClick = {
                    app.answerApp(appAnswer(q, false), stay = true)
                    app.show(Screen.Add(invite = true))
                }) { Text(stringResource(R.string.invite_someone)) }
            } else TextButton(
                enabled = canAllow(q, picked, people),
                onClick = { app.answerApp(appAnswer(q, true, picked, people, role)) },
            ) { Text(if (q.asks == Records.AppQuestion.ASKS_SHARE) SHARE else ALLOW) }
        },
        dismissButton = {
            TextButton(onClick = { app.answerApp(appAnswer(q, false)) }) { Text(if (nobody) NOT_NOW else DONT_ALLOW) }
        },
    )
}

/** Settings › Applications: every approval in the account, by the space it covers, with Revoke. */
@Composable
fun Applications(app: AppModel) {
    val all = app.approvals ?: return Text("Cardinal Contact on this phone cannot say which programs may use your things.")
    val taken = app.taken.filter { !it.left }
    val programs = app.programs
    if (all.isEmpty() && taken.isEmpty() && programs.isNullOrEmpty()) Text(NO_APPROVALS, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (programs != null) ProgramsAllowed(app, programs)
    if (taken.isNotEmpty()) TakenSpaces(app, taken)
    if (programs != null) {
        YourSpaces(app, yoursOf(programs, taken))
        if (all.isNotEmpty()) Text(OLDER_TITLE, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
    }
    for (s in leftLast(all)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(heading(s), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            // One joined has its own Leave…, above.
            if (s.mine && s.space != null && taken.none { it.space == s.space }) LeaveButton { app.askToLeaveSpace(s.space, s.covers) }
        }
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

/** Over the approvals of a space: its name, or, where the person is in it no more and it has none, that. */
fun heading(s: ApprovedSpace) =
    if (!s.mine && s.space != null && s.space.hex.startsWith(s.covers)) NOT_IN_IT else s.covers

const val NOT_IN_IT = "Something you are no longer in"

/** The approvals of what the person has left, which has no name any more, together and last. */
fun leftLast(all: List<ApprovedSpace>): List<ApprovedSpace> {
    val (left, rest) = all.partition { heading(it) == NOT_IN_IT }
    return if (left.size < 2) rest + left else rest + left[0].copy(approvals = left.flatMap { it.approvals })
}

const val LEAVE_IT = "Leave…"

@Composable
private fun LeaveButton(leave: () -> Unit) =
    TextButton(onClick = leave, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(LEAVE_IT) }

/** What the person's programs keep, each with Leave…. */
@Composable
private fun YourSpaces(app: AppModel, yours: List<Tick>) {
    if (yours.isEmpty()) return
    Text(YOURS_TITLE, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
    Text(YOURS_WHY, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    for (s in yours) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.name, Modifier.weight(1f))
            LeaveButton { app.askToLeaveSpace(s.space, s.name) }
        }
    }
    HorizontalDivider(Modifier.padding(top = 8.dp))
}

/** What the person joined for their apps, each with Revoke and Leave…, above the approvals. */
@Composable
private fun TakenSpaces(app: AppModel, taken: List<TakenSpace>) {
    Text(TAKEN_TITLE, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
    Text(TAKEN_WHY, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    for (t in taken) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.name)
                Text(takenLine(t), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LeaveButton { app.askToLeaveSpace(t.space, t.name) }
            if (!t.revoked) OutlinedButton(onClick = { app.revokeTaken(t.id) }) { Text("Revoke") }
        }
    }
    HorizontalDivider(Modifier.padding(top = 8.dp))
}
