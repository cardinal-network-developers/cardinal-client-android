package network.cardinal.client

import androidx.compose.foundation.layout.Arrangement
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
 * Hosting a trusted contact (D87): this person's devices that can be
 * reached from outside their network keep a mailbox for the contact and a
 * way to reach their devices. As `hosting` says it; offered, accepted and
 * ended by `host-offer`, `host-accept` and `host-end`.
 */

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
)

/** What `hosting` says: the devices that can host now, or why none can, and every hosting. */
data class Hostings(val can: List<String>, val all: List<Hosted>, val whyNot: String?) {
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
        )
    },
    whyNot = if (r.isNull("why_not")) null else r.optString("why_not").ifEmpty { null },
)

/** A person's id in a conversation is the start of their identity; `hosting` gives it whole. */
fun sameWho(whole: String, id: String): Boolean =
    whole.isNotEmpty() && id.isNotEmpty() &&
        (whole.startsWith(id, ignoreCase = true) || id.startsWith(whole, ignoreCase = true))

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
        return
    }
    if (!person.trusted) return
    var choosing by remember(person.id) { mutableStateOf(false) }
    if (all.can.isEmpty()) {
        OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text(hostButton(person.name)) }
        all.whyNot?.let { Dim(it) }
        return
    }
    if (!choosing) {
        OutlinedButton(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth()) { Text(hostButton(person.name)) }
        Dim("Your devices that can be reached from outside your network keep messages for ${person.name} while their devices are off, and help others reach them.")
        return
    }
    var chosen by remember(person.id, all.can) { mutableStateOf(all.can.toSet()) }
    for (device in all.can) {
        Check(device, device in chosen) { chosen = if (it) chosen + device else chosen - device }
    }
    Text(hostTells(person.name))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                choosing = false
                app.hostOffer(person.id, all.can.filter { it in chosen }, null, null)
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
    if (all.can.isEmpty()) all.whyNot?.let { Dim(it) }
}
