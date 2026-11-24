package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
)

/** What `hosting` says: the devices that can host now, or why none can, and every hosting. */
data class Hostings(
    val can: List<String>,
    val all: List<Hosted>,
    val whyNot: String?,
    /** The devices that can host now, each with what it can give. */
    val devices: List<Hostable> = emptyList(),
) {
    /** This person's hosting of [id], or their offer to them. */
    fun mineOf(id: String) = all.firstOrNull { it.mine && sameWho(it.who, id) }

    /** [id]'s hosting of this person, or their offer. */
    fun theirsOf(id: String) = all.firstOrNull { !it.mine && sameWho(it.who, id) }
}

private fun Rec.longOrNull(key: String): Long? = if (isNull(key)) null else optLong(key)

fun hostingsFrom(r: Rec) = Hostings(
    can = r.texts("can"),
    all = r.recs("hosting").filter { !it.optBoolean("ended") }.map {
        Hosted(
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
        )
    },
    whyNot = if (r.isNull("why_not")) null else r.optString("why_not").ifEmpty { null },
    devices = r.recs("devices").map(::hostableFrom),
)

/** A person's id in a conversation is the start of their identity; `hosting` gives it whole. */
fun sameWho(whole: String, id: String): Boolean =
    whole.isNotEmpty() && id.isNotEmpty() &&
        (whole.startsWith(id, ignoreCase = true) || id.startsWith(whole, ignoreCase = true))

/** What `host-offer` said the devices offered to [who] see, where this window asked it. */
fun saidTo(said: Map<String, String>, who: String): String? =
    said.entries.firstOrNull { sameWho(it.key, who) }?.value

/** Said before offering: what hosting tells the people the contact trusts. */
fun hostTells(name: String) = "$name's trusted contacts will learn where these devices are."

fun hostButton(name: String) = "Host $name"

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
            !h.mine && !h.accepted -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { app.hostAccept(h.who) }, modifier = Modifier.weight(1f)) { Text("Accept") }
                OutlinedButton(onClick = { app.hostEnd(h.who) }, modifier = Modifier.weight(1f)) { Text("Decline") }
            }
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
                            Text(if (h.mine || h.accepted) "End" else "Withdraw")
                        }
                    }
                }
            }
        }
    }
}

/**
 * In About a trusted contact: whether they host this person or offer to,
 * whether this person hosts them, and Host <name> with the devices that can.
 */
@Composable
fun HostSection(app: AppModel, person: Person) {
    val all = app.hostings ?: return
    val theirs = all.theirsOf(person.id)
    val mine = all.mineOf(person.id)
    if (!person.trusted && theirs == null && mine == null) return
    Text("Hosting", fontWeight = FontWeight.Bold)
    theirs?.let { HostedCard(app, it) }
    if (mine != null) {
        HostedCard(app, mine)
        saidTo(app.hostSaid, mine.who)?.let { Dim(it) }
        return
    }
    if (!person.trusted) return
    var choosing by remember(person.id) { mutableStateOf(false) }
    if (all.devices.isEmpty()) {
        OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text(hostButton(person.name)) }
        all.whyNot?.let { Dim(it) }
        return
    }
    if (!choosing) {
        OutlinedButton(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth()) { Text(hostButton(person.name)) }
        Dim("Your devices help others reach ${person.name}, and those reachable from outside your network keep messages for them while their devices are off.")
        return
    }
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
                choosing = false
                app.hostOffer(person.id, names.filter { it in chosen }, null, null)
            },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.weight(1f),
        ) { Text("Offer") }
        OutlinedButton(onClick = { choosing = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
    }
}

/** In Settings: whom this person hosts and who hosts them. */
@Composable
fun HostingList(app: AppModel) {
    val all = app.hostings ?: return
    Text("Hosting", fontWeight = FontWeight.Bold)
    if (all.all.isEmpty()) {
        Dim("You host nobody, and nobody hosts you. Host a trusted contact from About them.")
    }
    for (h in all.all.sortedBy { !it.mine }) HostedCard(app, h)
    if (all.devices.isEmpty()) all.whyNot?.let { Dim(it) }
}

/**
 * A hosting offer in the conversation with the host, as [HostCard] says:
 * to the person offered, Accept, Decline and More info while it is open;
 * More info stays while there is a hosting to say more of.
 */
@Composable
fun OfferCard(app: AppModel, c: HostCard) {
    val live = app.hostings?.let { if (c.mine) it.mineOf(c.who) else it.theirsOf(c.who) }
    var more by remember(c.who, c.since) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(cardLine(c), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!c.mine && c.state == CardState.OFFERED && live != null) {
                    Button(onClick = { app.hostAccept(c.who) }) { Text("Accept") }
                    OutlinedButton(onClick = { app.hostEnd(c.who) }) { Text("Decline") }
                }
                if (c.open && live != null) {
                    TextButton(onClick = { more = true }) { Text("More info") }
                }
            }
        }
    }
    if (more && live != null) {
        AlertDialog(
            onDismissRequest = { more = false },
            confirmButton = { TextButton(onClick = { more = false }) { Text("Close") } },
            title = { Text("Hosting") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    HostedCard(app, live)
                    if (c.mine) saidTo(app.hostSaid, live.who)?.let { Dim(it) }
                }
            },
        )
    }
}
