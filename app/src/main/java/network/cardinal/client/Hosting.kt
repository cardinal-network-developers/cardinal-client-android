package network.cardinal.client

// glossary: technical (Details › Connection: hosting and its details)

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/*
 * Hosting a trusted contact (D87): each of this person's devices that can
 * host gives what it can. One reachable from outside its network keeps a
 * mailbox for the contact too; one reached only through its own sessions
 * introduces and relays them among those in touch with it. As `hosting`
 * says it; offered, accepted and ended by `host-offer`, `host-accept` and
 * `host-end`.
 */

/** A device that can host, or serves a hosting: a *hostable*. */
data class Hostable(
    val name: String,
    /** Reachable from outside its network. */
    val outside: Boolean,
    val sees: String,
    /** What it gives, by the service's names: mailbox, rendezvous, relay. */
    val services: List<String>,
)

fun hostableFrom(r: Rec) = Hostable(
    name = r.optString("name"),
    outside = r.optBoolean("outside"),
    sees = r.optString("sees"),
    services = r.texts("services"),
)

/** How a device that hosts is reached, in words. */
fun reachedLine(d: Hostable) =
    if (d.outside) "Reachable from outside" else "Only through its own sessions"

/** What a device gives someone hosted, in words. */
fun servicesLine(d: Hostable): String? {
    val words = d.services.map {
        when (it) {
            "rendezvous" -> "introductions"
            else -> it
        }
    }
    return if (words.isEmpty()) null else "Gives: " + words.joinToString(", ")
}

/** One hosting, or an offer not yet answered: [mine] where this person hosts. */
data class Hosted(
    val who: String,
    val name: String,
    val mine: Boolean,
    val accepted: Boolean,
    val devices: List<String>,
    val envelopes: Long?,
    val relayBytes: Long?,
    /** Envelopes waiting, where this device is one that serves them. */
    val waiting: Long?,
    val sees: String,
    /** Each device that serves it, with what it gives. */
    val serving: List<Hostable> = emptyList(),
    /** Over: ended by either side, or declined. */
    val ended: Boolean = false,
    /** When it was offered, accepted and ended, by their authors' clocks, in milliseconds. */
    val offeredAt: Long? = null,
    val acceptedAt: Long? = null,
    val endedAt: Long? = null,
    /** Whose word ended it: the identity of either person. */
    val endedBy: String? = null,
    /** Ended by the person offered saying no before any yes. */
    val declined: Boolean = false,
    /** The message of the conversation it comes just after; null where it comes before every one. */
    val after: String? = null,
)

/** What `hosting` says: the devices that can host now, or why none can, and every hosting. */
data class Hostings(
    val can: List<String>,
    /** The hostings and offers that stand now: none ended. */
    val all: List<Hosted>,
    val whyNot: String?,
    /** The devices that can host now, each with what it can give. */
    val devices: List<Hostable> = emptyList(),
    /** Every offer, ended and declined ones too, in the order offered: the cards. */
    val history: List<Hosted> = all,
) {
    /** This person's hosting of [id], or their offer to them. */
    fun mineOf(id: String) = all.firstOrNull { it.mine && sameWho(it.who, id) }

    /** [id]'s hosting of this person, or their offer. */
    fun theirsOf(id: String) = all.firstOrNull { !it.mine && sameWho(it.who, id) }
}

private fun Rec.longOrNull(key: String): Long? = if (isNull(key)) null else optLong(key)

fun hostedFrom(it: Rec) = Hosted(
    who = it.optString("who"),
    name = it.optString("name"),
    mine = it.optBoolean("mine"),
    accepted = it.optBoolean("accepted"),
    devices = it.texts("devices"),
    envelopes = it.longOrNull("envelopes"),
    relayBytes = it.longOrNull("relay_bytes"),
    waiting = it.longOrNull("waiting"),
    sees = it.optString("sees"),
    serving = it.recs("serving").map(::hostableFrom),
    ended = it.optBoolean("ended"),
    offeredAt = it.longOrNull("offered_at"),
    acceptedAt = it.longOrNull("accepted_at"),
    endedAt = it.longOrNull("ended_at"),
    endedBy = if (it.isNull("ended_by")) null else it.optString("ended_by").ifEmpty { null },
    declined = it.optBoolean("declined"),
    after = if (it.isNull("after")) null else it.optString("after").ifEmpty { null },
)

fun hostingsFrom(r: Rec): Hostings {
    val history = r.recs("hosting").map(::hostedFrom)
    return Hostings(
        can = r.texts("can"),
        all = history.filter { !it.ended },
        whyNot = if (r.isNull("why_not")) null else r.optString("why_not").ifEmpty { null },
        devices = r.recs("devices").map(::hostableFrom),
        history = history,
    )
}

/** A person's id in a conversation is the start of their identity; `hosting` gives it whole. */
fun sameWho(whole: String, id: String): Boolean =
    whole.isNotEmpty() && id.isNotEmpty() &&
        (whole.startsWith(id, ignoreCase = true) || id.startsWith(whole, ignoreCase = true))

/** What `host-offer` said the devices offered to [who] see, where this window asked it. */
fun saidTo(said: Map<String, String>, who: String): String? =
    said.entries.firstOrNull { sameWho(it.key, who) }?.value

/** Said before offering: what hosting tells the people the contact trusts. */
fun hostTells(name: String) = "$name's trusted contacts will learn where these devices are."

/** What a hosting is, in a line. */
fun hostedLine(h: Hosted): String {
    val on = if (h.devices.isEmpty()) "" else " on ${h.devices.joinToString(", ")}"
    return when {
        h.mine && h.accepted -> "You host ${h.name}$on"
        h.mine -> "You offered to host ${h.name}$on. They have not answered yet."
        h.accepted -> "${h.name} hosts you"
        else -> "${h.name} offers to host you"
    }
}

/** Megabytes, as `host-offer` takes them. */
fun megabytes(bytes: Long): Long = bytes / 1_000_000

/** The quota, and what waits now where this device can say. */
fun quotaLine(h: Hosted): String? {
    val parts = listOfNotNull(
        h.envelopes?.let { "up to $it envelope${if (it == 1L) "" else "s"} waiting" },
        h.relayBytes?.let { "${megabytes(it)} MB relayed" },
    )
    val quota = if (parts.isEmpty()) null else parts.joinToString(", ").replaceFirstChar { it.uppercase() }
    val waiting = h.waiting?.let { "$it envelope${if (it == 1L) "" else "s"} waiting now" }
    return listOfNotNull(quota, waiting).joinToString(". ").ifEmpty { null }
}

/** Whether they are a neighbour (D86), as `contact-status` says of their devices. */
fun neighbourLine(s: Rec): String? {
    val devices = s.recs("devices")
    if (devices.none { it.has("neighbour") }) return null
    return if (devices.any { it.optBoolean("neighbour") }) NEIGHBOUR else NOT_NEIGHBOUR
}

const val NEIGHBOUR = "A neighbour: your devices keep in touch with theirs."
const val NOT_NEIGHBOUR = "Not a neighbour: your devices do not keep in touch with theirs."

@Composable
private fun Dim(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** What one device gives and sees: how it is reached, its services, and its `sees`. */
@Composable
private fun HostableLines(d: Hostable) {
    Dim(reachedLine(d))
    servicesLine(d)?.let { Dim(it) }
    if (d.sees.isNotEmpty()) Dim(d.sees)
}

/**
 * A hosting with what can be done about it: End on either side, Accept or
 * Decline an offer made to this person, and the quota changed by the host.
 */
@Composable
fun HostedCard(app: AppModel, h: Hosted) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(hostedLine(h))
        quotaLine(h)?.let { Dim(it) }
        if (!h.mine) Dim(h.sees)
        for (d in h.serving) {
            Text(d.name, style = MaterialTheme.typography.bodyMedium)
            HostableLines(d)
        }
        when {
            // An offer to this person is answered on its card, in the conversation.
            !h.mine && !h.accepted -> Dim(ANSWER_ON_CARD)
            else -> {
                var editing by remember(h.who) { mutableStateOf(false) }
                if (h.mine && editing) {
                    var envelopes by remember(h.who) { mutableStateOf(h.envelopes?.toString() ?: "") }
                    var relay by remember(h.who) { mutableStateOf(h.relayBytes?.let { megabytes(it).toString() } ?: "") }
                    OutlinedTextField(
                        value = envelopes, onValueChange = { envelopes = it.filter(Char::isDigit) },
                        label = { Text("Envelopes waiting at most") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = relay, onValueChange = { relay = it.filter(Char::isDigit) },
                        label = { Text("Relayed at most (MB)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            editing = false
                            app.hostOffer(h.who, h.devices, envelopes.toLongOrNull(), relay.toLongOrNull())
                        }, modifier = Modifier.weight(1f)) { Text("Save") }
                        OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (h.mine) {
                            OutlinedButton(onClick = { editing = true }, modifier = Modifier.weight(1f)) { Text("Change limits") }
                        }
                        OutlinedButton(onClick = { app.hostEnd(h.who) }, modifier = Modifier.weight(1f)) {
                            Text(if (h.accepted) "End hosting" else "Take back the offer")
                        }
                    }
                }
            }
        }
    }
}

/**
 * In Connection: whether they host this person or offer to, whether this
 * person hosts them, and, opened from Details' "Offer to keep <name>'s
 * messages…" ([AppModel.offering]), the devices that can, to offer. Where no
 * device can, the service's reason.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HostSection(app: AppModel, person: Person) {
    val all = app.hostings ?: return
    val theirs = all.theirsOf(person.id)
    val mine = all.mineOf(person.id)
    if (!person.trusted && theirs == null && mine == null) return
    val offering = app.offering == person.id
    if (theirs == null && mine == null && all.devices.isNotEmpty() && !offering) return
    Text("Hosting", fontWeight = FontWeight.Bold)
    theirs?.let { HostedCard(app, it) }
    if (mine != null) {
        HostedCard(app, mine)
        saidTo(app.hostSaid, mine.who)?.let { Dim(it) }
        return
    }
    if (!person.trusted) return
    if (all.devices.isEmpty()) {
        all.whyNot?.let { Dim(it) }
        return
    }
    if (!offering) return
    val place = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    LaunchedEffect(person.id) { place.bringIntoView() }
    Text(offerTitle(person.name), Modifier.bringIntoViewRequester(place), style = MaterialTheme.typography.titleMedium)
    val names = all.devices.map { it.name }
    var chosen by remember(person.id, names) { mutableStateOf(names.toSet()) }
    for (d in all.devices) {
        Check(d.name, d.name in chosen) { chosen = if (it) chosen + d.name else chosen - d.name }
        HostableLines(d)
    }
    Text(hostTells(person.name))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                app.offering = null
                app.hostOffer(person.id, names.filter { it in chosen }, null, null)
            },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.weight(1f),
        ) { Text("Offer") }
        OutlinedButton(onClick = { app.offering = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
    }
}

/** The one way to offer: Details' row, and the title over the devices it opens in Connection. */
fun offerTitle(name: String) = "Offer to keep $name's messages"

/** Said under that row, greyed, where no device of this person's can keep anyone's messages now. */
const val CANNOT_OFFER = "None of your devices can do this now. Leave one plugged in at home, on a network that isn't metered."

// glossary: everyday
/** Said where an offer to this person is shown away from its card. */
const val ANSWER_ON_CARD = "Answer it on its card in your conversation."

/**
 * More info about an offer or a hosting, from its card: what it gives in a
 * sentence, the devices by name, what they can see, and the ids and limits
 * only under Technical details. No actions: they are on the card.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HostingInfo(app: AppModel, c: HostCard, h: Hosted, close: () -> Unit) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = close) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(infoTitle(c), style = MaterialTheme.typography.titleLarge)
            Text(infoGives(c))
            val devices = h.serving.map { it.name }.ifEmpty { h.devices }
            if (devices.isNotEmpty()) {
                Text(if (c.mine) "Your devices that keep them" else "${c.name}'s devices that keep them", fontWeight = FontWeight.Bold)
                // By name where the service gives one; another person's device has only an id, never shown here.
                val named = devices.filterNot(::looksLikeId)
                for (d in named) Text(d)
                val unnamed = devices.size - named.size
                if (unnamed > 0) Text(if (unnamed == 1) "One always-on device" else "$unnamed always-on devices")
            }
            Expander(if (c.mine) "What you can see" else "What ${c.name} can see") {
                Text(saidTo(app.hostSaid, h.who)?.takeIf { c.mine } ?: h.sees)
            }
            // glossary: technical
            Expander("Technical details") {
                Dim("Hosting: " + hostedLine(h))
                quotaLine(h)?.let { Dim(it) }
                for (d in h.serving) {
                    Text(d.name, style = MaterialTheme.typography.bodyMedium)
                    HostableLines(d)
                }
                Dim("Their identity: " + h.who)
            }
            // glossary: everyday
            TextButton(onClick = close, modifier = Modifier.align(androidx.compose.ui.Alignment.End)) { Text("Close") }
        }
    }
}

/** A heading that opens what is under it. */
@Composable
fun Expander(title: String, content: @Composable () -> Unit) {
    var open by remember(title) { mutableStateOf(false) }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(open, role = androidx.compose.ui.semantics.Role.Button) { open = it },
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Icon(
                if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                if (open) "Hide" else "Show",
            )
        }
        if (open) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

/** A device the service names only by the start of its key. */
fun looksLikeId(name: String) = name.length in 6..16 && name.all { it in '0'..'9' || it in 'a'..'f' }

fun infoTitle(c: HostCard) = when {
    c.mine -> "Keeping ${c.name}'s messages"
    c.state == CardState.OFFERED -> "${c.name} offers to keep your messages"
    else -> "${c.name} keeps your messages"
}

/** In one plain sentence, what hosting gives. */
fun infoGives(c: HostCard) = if (c.mine) {
    "Your always-on devices keep ${c.name}'s messages while their devices are off, and help others reach them."
} else {
    "${c.name}'s always-on devices keep your messages while your phone is off, and pass them on when it is back."
}

/** A hosting in a line, as Settings › Helping others lists it. */
fun helpLine(h: Hosted) = when {
    h.mine && h.accepted -> "You keep ${h.name}'s messages"
    h.mine -> "You offered to keep ${h.name}'s messages"
    h.accepted -> "${h.name} keeps your messages"
    else -> "${h.name} offers to keep your messages"
}

/**
 * Settings › Helping others: whom this person helps and who helps them, a
 * line each, each opening that person's Connection, where the hosting is.
 */
@Composable
fun HostingList(app: AppModel) {
    val all = app.hostings ?: return
    if (all.all.isEmpty()) {
        Dim("You keep nobody's messages, and nobody keeps yours. Offer it from someone's Details › Connection.")
    }
    for (h in all.all.sortedBy { !it.mine }) {
        val id = app.people.firstOrNull { !it.isGroup && sameWho(h.who, it.id) }?.id ?: h.who
        androidx.compose.material3.ListItem(
            headlineContent = { Text(helpLine(h)) },
            supportingContent = (h.serving.map { it.name }.ifEmpty { h.devices }).filterNot(::looksLikeId).takeIf { it.isNotEmpty() }?.let { d ->
                { Text(d.joinToString(", ")) }
            },
            trailingContent = { Icon(Icons.Filled.ChevronRight, null) },
            modifier = Modifier.clickable { app.show(Screen.Connection(id)) },
        )
    }
    if (all.devices.isEmpty()) all.whyNot?.let { Dim(it) }
}
