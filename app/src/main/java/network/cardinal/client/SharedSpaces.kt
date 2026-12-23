package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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
 * Spaces of applications: a shopping list, a calendar. One that somebody
 * shares with the person is offered in Cardinal's own window (`app-offers`),
 * and Join takes it for every device of theirs and every program they let
 * see others like it (D320). Those joined (`app-taken`) and those a program
 * started here are left from Settings › Applications (`app-leave`, D321).
 * The words are the GTK window's. Only words and what may be done here, and
 * the question on leaving.
 */

/** A space of an application somebody shares with the person, and which they have not answered. */
data class SpaceOffer(
    val space: Id,
    val name: String,
    /** Who shares it, by the person's name for them. */
    val from: String,
    /** The application's title, such as "Shopping list", where the space says it. */
    val application: String? = null,
    /** The application's own sentence. */
    val sentence: String? = null,
    /** Of one handed on in place of a space the person had: how, in the service's words. */
    val handedOn: String? = null,
)

private fun said(s: String?) = s?.trim()?.ifEmpty { null }

fun spaceOfferFrom(o: Records.AppOffer) = SpaceOffer(
    space = Id(o.space), name = o.name, from = o.from,
    application = said(o.application), sentence = said(o.sentence), handedOn = said(o.handedOn),
)

/** Who shares what, with which application, and that application's own sentence. */
fun spaceOfferLines(o: SpaceOffer): List<String> {
    val how = o.handedOn?.let { it.replaceFirstChar(Char::uppercase).trimEnd('.') + "." }
    // Named as its application is, the application says nothing more.
    val application = o.application?.takeIf { !it.equals(o.name.trim(), ignoreCase = true) }
    val first = when {
        how != null && application != null -> "$how In $application."
        how != null -> how
        application != null -> "${o.from} shared ${o.name} with you, in $application."
        else -> "${o.from} shared ${o.name} with you."
    }
    return listOfNotNull(first, o.sentence)
}

/** On the card, where no app on this phone uses Cardinal yet: Join is still theirs to give. */
fun noAppHere(o: SpaceOffer) =
    "No app on this phone shows ${what(o)} yet. You can join now, and it is there once you have the app ${o.from} uses for it."

private fun what(o: SpaceOffer) = o.application?.let { "things like this ($it)" } ?: "things like this"

const val JOIN = "Join"

/**
 * The card of a space offered. Where the person has an always-on device,
 * whose addresses are [at], they are asked whether the space may see it, as
 * a group offered asks (D166). [appHere] is whether an app on this phone
 * uses Cardinal at all.
 */
fun spaceOfferCard(o: SpaceOffer, at: List<String>, appHere: Boolean): Waiting {
    val space = o.space.ref
    val no = Answer("No thanks", Asks.AppDecline(space = space))
    val lines = spaceOfferLines(o) + listOfNotNull(if (appHere) null else noAppHere(o))
    if (at.isEmpty()) return Waiting(lines, listOf(Answer(JOIN, Asks.AppJoin(space = space)), no), subject = o.name)
    return Waiting(
        lines + notConnected(emptyList(), at, o.name),
        listOf(
            Answer(JOIN_SHARING, Asks.AppJoin(space = space, reach = true)),
            Answer(JOIN_NOT_SHARING, Asks.AppJoin(space = space, reach = false)),
            no,
        ),
        subject = o.name,
    )
}

/** Of its notification: who shares what. */
fun spaceOfferNotice(o: SpaceOffer) = spaceOfferLines(o.copy(sentence = null)).first().trimEnd('.')

/** A space the person joined for their apps (`app-taken`). */
data class TakenSpace(
    val id: Id,
    val space: Id,
    val name: String,
    val application: String?,
    /** The apps on this phone it is given to, by the names they give themselves. */
    val programs: List<String>,
    val revoked: Boolean = false,
    val left: Boolean = false,
)

fun takenFrom(t: Records.AppTaken) = TakenSpace(
    id = Id(t.id), space = Id(t.space), name = t.name.ifBlank { UNNAMED_SPACE }, application = said(t.application),
    programs = t.programs, revoked = t.revoked, left = t.left == true,
)

const val TAKEN_TITLE = "Joined for your apps"
const val TAKEN_WHY =
    "What you joined when someone shared it with you. Your apps that may see others of the same kind are given it on " +
        "every device of yours, without being asked again."

/** What a space joined is, and which apps here have it. */
fun takenLine(t: TakenSpace): String {
    val given = when {
        t.revoked -> "Revoked: no app is given it"
        t.programs.isEmpty() -> "No app on this phone has it yet"
        else -> "Given to ${andList(t.programs)} on this phone"
    }
    return listOfNotNull(t.application, given).joinToString(". ") + "."
}

/** Said once it is joined, where an app on this phone has it now. */
fun joinedLine(name: String, programs: List<String>) = "You joined $name. It is in ${andList(programs)} now."

/**
 * Said once it is joined, and kept until the person has read it, where no
 * app on this phone has it: what to do next, for any app, with what [from]
 * uses for it. It is there when they open it, so that nobody starts a new,
 * empty one instead.
 */
fun joinedNoApp(name: String, from: String?) =
    "You joined $name, on all your devices. To see it, open the app ${from ?: "it was shared from"}${if (from != null) " uses for it" else ""}, " +
        "putting it on this phone first if it is not here. $name is there already, so there is nothing to start."

/**
 * The card of a space whose owner asks this person to look after it
 * (`app-taken`'s `take_on_from`), and says where the owner steps out of it
 * by that: Take it on and No thanks (`app-take-on`). Null where nobody asks.
 */
fun spaceTakeOnFrom(t: Records.AppTaken): Waiting? {
    val from = said(t.takeOnFrom) ?: return null
    if (t.left == true) return null
    val space = Id(t.space).ref
    val name = t.name.ifBlank { UNNAMED_SPACE }
    val stepsOut = if (t.ownerLeaves == true) " and step out of it" else ""
    return Waiting(
        listOf("$from wants to hand $name to you$stepsOut. You would look after it. Take it on?"),
        listOf(
            Answer(TAKE_IT_ON, Asks.AppTakeOn(space = space, yes = true)),
            Answer("No thanks", Asks.AppTakeOn(space = space, yes = false)),
        ),
        subject = name,
    )
}

/** Said once the person answered. */
fun tookOnLine(name: String, yes: Boolean) =
    if (yes) "You are taking $name on. Everyone else in it is offered the one you look after." else "You said no to taking $name on."

/** What leaving a space asks first: whether anyone else is in it, and who may look after it. */
data class LeaveSpace(
    val space: Id,
    val name: String,
    /** The others in it, whom an owner may choose from. */
    val others: List<Member> = emptyList(),
    /** Its owner leaves, and nobody else in it could add anyone. */
    val chooseAdmin: Boolean = false,
    /** Why the service asks once more (`Leave anyway`). */
    val warning: String? = null,
    val admins: List<Id> = emptyList(),
)

fun leaveSpaceFrom(space: Id, name: String, members: List<Member>): LeaveSpace {
    val others = mayLookAfter(members)
    return LeaveSpace(
        space, name, others,
        chooseAdmin = members.any { it.you && it.role == Records.Member.ROLE_OWNER } && others.isNotEmpty() && others.none { it.admin },
    )
}

/** What leaving does, for this person and for whoever else is in it. */
fun leaveSpaceSays(l: LeaveSpace): String = if (l.others.isEmpty()) {
    "Nobody else is in it. Once you leave, no app of yours shows it, on any of your devices, and you cannot get it back."
} else {
    "What is changed in it stops coming to you, and your apps no longer have it, on any of your devices. " +
        "${andList(l.others.map { it.name })} ${if (l.others.size == 1) "keeps" else "keep"} it and see${if (l.others.size == 1) "s" else ""} that you left."
}

/** Whether the service's no to leaving is a question, answered by Leave anyway (D89). */
fun asksAnyway(why: String?) = why?.trim()?.endsWith("or leave anyway.") == true

/** Leave…, of an application's space: who looks after it where its owner leaves nobody who does, then what leaving does. */
@Composable
fun LeaveSpaceQuestion(app: AppModel, l: LeaveSpace) {
    var chosen by remember(l) { mutableStateOf(emptyList<Id>()) }
    val cancel = { app.stopLeavingSpace() }
    val red = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
    AlertDialog(
        onDismissRequest = cancel,
        title = { Text(if (l.chooseAdmin) whoLooksAfter(l.name) else "Leave ${l.name}?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(l.warning ?: leaveSpaceSays(l))
                if (l.chooseAdmin) {
                    Text(whoLooksAfterWhy(l.name))
                    for (m in l.others) Check(m.name, m.id in chosen) { on -> chosen = if (on) chosen + m.id else chosen - m.id }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !l.chooseAdmin || chosen.isNotEmpty(),
                colors = red,
                onClick = { app.leaveSpace(l, l.admins + chosen) },
            ) { Text(if (l.warning != null) LEAVE_ANYWAY else "Leave") }
        },
        dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
    )
}
