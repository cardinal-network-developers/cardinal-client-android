package network.cardinal.client

import network.cardinal.client.wire.Records

/*
 * Keeping copies of each other's things, how many copies there are, and a
 * device that is full (D329 to D333, D353): what the app says of each, in
 * the words of clients.md, from what the service says. It decides nothing
 * about where a copy goes. The Linux app says the same sentences.
 */

// ---- Keeping a copy for someone, and theirs of the person's things ----

/** What stands between this person and [who], one way ([mine] where this person keeps theirs): the last offer that has not ended. */
fun standing(list: Records.Replies.Storing, who: Id, mine: Boolean): Records.Storing? =
    list.storing.lastOrNull { it.mine == mine && !it.ended && sameWho(Id(it.who), who) }

/** What this device still holds for [who] after the person stopped, until its days are up: how much. */
fun leftBehind(list: Records.Replies.Storing, who: Id): Pair<Records.Storing, Long>? {
    if (standing(list, who, true) != null) return null
    val s = list.storing.lastOrNull { it.mine && sameWho(Id(it.who), who) } ?: return null
    return heldOf(s)?.takeIf { it > 0 }?.let { s to it }
}

/** How much is kept, as far as this device can tell: each device keeps a copy of its own, so the fullest, never the sum. */
fun heldOf(s: Records.Storing): Long? = s.devices.mapNotNull { it.held }.maxOrNull()

/** The devices it is kept on: this person's by name, a contact's by how many, since theirs are known here by the start of a key. */
private fun onDevices(s: Records.Storing): String = when {
    s.devices.isEmpty() -> ""
    s.mine -> " on ${andList(s.devices.map { it.name })}"
    s.devices.size == 1 -> " on one of their devices"
    else -> " on ${s.devices.size} of their devices"
}

/** ", up to 100.0 GB", and "on each" where there is more than one. */
private fun upTo(s: Records.Storing): String =
    s.bytes?.let { ", up to ${sizeWord(it)}${if (s.devices.size > 1) " on each" else ""}" }.orEmpty()

/** What stands, in a line. */
fun storingLine(s: Records.Storing): String {
    val n = s.name
    val held = heldOf(s)
    val most = s.bytes
    return when {
        s.mine && s.accepted && held != null && most != null -> "You keep a copy of $n's things, ${sizeWord(held)} of ${sizeWord(most)}."
        s.mine && s.accepted -> "You keep a copy of $n's things${onDevices(s)}${upTo(s)}."
        s.mine -> "You offered to keep a copy of $n's things${onDevices(s)}${upTo(s)}. Waiting for an answer."
        !s.accepted -> "$n offers to keep a copy of your things${onDevices(s)}${upTo(s)}."
        held == null -> "$n keeps a copy of your things."
        held == 0L -> "$n keeps a copy of your things. Nothing is there yet."
        else -> "$n keeps a copy of your things, ${sizeWord(held)} so far."
    }
}

private fun daysWord(n: Long) = if (n == 1L) "a day" else "$n days"

/** How long what is let go of stays there. */
fun storingDays(s: Records.Storing): String? = s.days?.let { d ->
    if (s.mine) "What ${s.name} deletes goes from here ${daysWord(d)} later."
    else "What you delete goes from there ${daysWord(d)} later."
}

const val KEEPING_COPIES = "Keeping copies for each other"
const val KEEPS_FOR_NOBODY = "You keep a copy for nobody, and nobody keeps one for you."

/** Under the list: which of this person's devices can keep copies for others now, or why none can, in the service's words. */
fun canKeepLine(r: Records.Replies.Storing): String =
    if (r.can.isEmpty()) r.whyNot.orEmpty() else "${andList(r.can)} can keep copies for others now."

/** The one way to offer, on a trusted contact's Details, and what is under it before anything is asked. */
fun keepCopyTitle(name: String) = "Keep a copy of $name's things"
fun keepCopyWhy(name: String) = "So that nothing is lost if $name's devices are. You cannot open it."

fun copyOffered(name: String, changing: Boolean) =
    if (changing) "Keeping a copy of $name's things, as changed." else "Offered to keep a copy of $name's things."

/** What the one stored for is told, shown to the one who offers. */
fun isTold(name: String, sees: String) = "$name is told: $sees"

const val COPY_YES = "Yes, thank you"
const val COPY_NO = "No thanks"
const val SHOW_RESTORE = "Show how to restore…"
const val DELETE_COPY_NOW = "Delete it now"
const val KEEP_UP_TO = "Keep up to"

/** In the field for a new offer, in GB: the person's to change. */
const val GIVE_A_SIZE = "Give a size, such as 100."
const val GB_FIRST = "100"

/** The size first in the field: no more than this device has [room] for, where it is one of those that would keep it. */
fun gbFirst(room: Long?): String = when {
    room == null || room >= 100_000_000_000 -> GB_FIRST
    room >= 1_000_000_000 -> (room / 1_000_000_000).toString()
    else -> gbField(maxOf(room / 100_000_000, 1) * 100_000_000)
}

/** How many GB were typed, in bytes, as the field takes them: "100", "0.5", "0,5"; nothing where it is no size. */
fun gbTyped(text: String): Long? =
    text.trim().replace(',', '.').toBigDecimalOrNull()?.movePointRight(9)?.toBigInteger()
        ?.takeIf { it.signum() > 0 && it.bitLength() < 60 }?.toLong()

/** A size for the field, which [gbTyped] reads back. */
fun gbField(bytes: Long): String = bytes.toBigDecimal().movePointLeft(9).stripTrailingZeros().toPlainString()

fun roomLine(device: String, room: Long) = "$device has room for ${sizeWord(room)}."

fun copyAccepted(name: String) = "$name keeps a copy of your things now."
fun copyDeclined(name: String) = "Declined $name's offer."

/** Said once it is stopped, and what was [deleted] here with it. */
fun copyStopped(name: String, mine: Boolean, deleted: Long?) = when {
    deleted != null -> "Deleted $name's things from this device: ${sizeWord(deleted)}."
    mine -> "You no longer keep a copy of $name's things."
    else -> "$name no longer keeps a copy of your things."
}

fun stopCopyTitle(s: Records.Storing) =
    if (s.mine) "Stop keeping a copy of ${s.name}'s things?" else "Stop ${s.name} keeping a copy of your things?"

/** What a Stop leaves. [only] is how many of the person's files would then have one copy, where that can be known ([oneCopyWithout]). */
fun stopCopySays(s: Records.Storing, only: Long?): String {
    val n = s.name
    if (!s.accepted) return "Your offer to $n ends. Nothing was kept yet."
    if (s.mine) {
        val after = s.days?.let { "after ${daysWord(it)}" } ?: "after a while"
        return "You will stop keeping a copy of $n's things. $n is told, and what is here goes $after."
    }
    val says = "$n will stop keeping a copy of your things."
    return when {
        only == null || only == 0L -> says
        only == 1L -> "$says 1 file would then have only one copy."
        else -> "$says $only files would then have only one copy."
    }
}

/** How many files would have one copy without [who]'s: known only where theirs is the only other one, of a device that keeps some or all. */
fun oneCopyWithout(c: Records.Copies?, who: Id): Long? {
    val partly = c?.partly.orEmpty()
    val theirs = { k: Records.Keeper -> k.contact?.let { sameWho(Id(it), who) } == true }
    val files = partly.filter(theirs).maxOfOrNull { it.files }?.takeIf { it > 0 } ?: return null
    val other = c!!.holders.any { !it.this_ } || partly.any { !it.this_ && !theirs(it) && it.files > 0 }
    return files.takeIf { !other }
}

/** Of someone this person stopped keeping things for, while this device still has them. */
fun leftBehindLine(name: String, bytes: Long, days: Long?): String =
    "What you kept of $name's things is still here, ${sizeWord(bytes)}." +
        days?.let { " It goes ${daysWord(it)} after you stopped." }.orEmpty()

/** Showing someone what to type on a new device (`store-sheet`, D333). */
fun bringBackTitle(name: String) = "Bring $name back"
fun bringBackHow(name: String) = "On a new device, $name chooses “$LOST_DEVICES”, then “$HAVE_WORDS”, and types this " +
    "beside the words. On a phone it goes under “$HAVE_SHEET”. Everything you keep for $name comes back."
const val BRING_BACK_WORDS = "The words are theirs alone: do not ask for them."
const val NO_ADDRESS_NOW = "None now: it is not on a network."

/** A device to show or read out: its name, its addresses, and its key as a sheet writes it. */
data class SheetDevice(val name: String, val addresses: List<String>, val key: String) {
    val text get() = "$name\nAddress: ${addresses.joinToString(", ")}\nKey: $key"

    /** To read out: four of its groups to a line, none broken. */
    val keyInRows get() = key.split("-").chunked(4).joinToString("-\n") { it.joinToString("-") }
}

fun sheetFrom(r: Records.Replies.StoreSheet) = r.devices.map { SheetDevice(it.name, it.addresses, sheetKey(it.key)) }

/** An offer to keep a copy of someone's things, as its card says it: what it offers, and what the one stored for is told. */
data class Things(val offer: String, val sees: String)

/** The cards of keeping a copy of someone's things, as `storing` gives them: each with its times and its place, as [cardsOf]'s. */
fun cardsOfStoring(r: Records.Replies.Storing): List<HostCard> = newestOfEach(
    r.storing.map { s ->
        cardFrom(
            who = Id(s.who), name = s.name, mine = s.mine, accepted = s.accepted, ended = s.ended, declined = s.declined,
            offeredAt = s.offeredAt, acceptedAt = s.acceptedAt, endedAt = s.endedAt, endedBy = s.endedBy?.let(::Id),
            after = s.after?.let(::Id), things = Things(storingLine(s), s.sees),
        )
    },
)

/** A card's line, of keeping a copy of all their things. */
fun thingsLine(c: HostCard, t: Things): String {
    val n = c.name
    return if (c.mine) {
        when (c.state) {
            CardState.OFFERED -> "You offered to keep a copy of $n's things · Waiting"
            CardState.ACCEPTED -> "✓ You keep a copy of $n's things"
            CardState.DECLINED -> "$n declined your offer to keep a copy of their things"
            CardState.WITHDRAWN -> "Your offer to $n ended"
            CardState.ENDED -> if (c.endedByThem) "You no longer keep a copy of $n's things" else "You stopped keeping a copy of $n's things"
        }
    } else {
        when (c.state) {
            CardState.OFFERED -> if (c.newest) t.offer else "$n offered to keep a copy of your things"
            CardState.ACCEPTED -> "✓ $n keeps a copy of your things"
            CardState.DECLINED -> "You declined $n's offer to keep a copy of your things"
            CardState.WITHDRAWN -> "$n's offer ended"
            CardState.ENDED -> if (c.endedByThem) "$n no longer keeps a copy of your things" else "You stopped $n keeping a copy of your things"
        }
    }
}

// ---- How many copies ----

const val HOW_MANY = "How many copies to keep"
const val WANTED = "Copies of what you write"
const val WANTED_WHY = "On all your devices together"
const val WANTED_AWAY = "Of those, with other people"
const val CHOSEN = "Cardinal chose this"
/** How many copies of each file are wanted, and how many of them with other people; whether Cardinal chose each (D333). */
data class Wanted(val copies: Long, val away: Long, val copiesChosen: Boolean, val awayChosen: Boolean)

fun wantedFrom(r: Records.Replies.Copies) = Wanted(r.copies, r.away, r.copiesChosen, r.awayChosen)

const val LET_CHOOSE = "Let Cardinal choose"
const val MOST_COPIES = 20L

/** What stands under a number: what it is of, and, where the person has given none (`copies_chosen`, `away_chosen`), that Cardinal chose it. */
fun chosenLine(byCardinal: Boolean, of: String): String? = when {
    !byCardinal -> of.ifEmpty { null }
    of.isEmpty() -> CHOSEN
    else -> "$of. $CHOSEN"
}

// ---- Whether there are enough ----

const val COPIES_OF_FILES = "Copies of your files"
const val ADD_A_DEVICE = "Add a device"
const val ASK_TO_KEEP = "Ask someone to keep a copy"
const val ASK_WRITE = "Write to them"
const val ASK_NOBODY = "There is nobody to ask yet: invite someone you know first."

/** The message put in the field for the person to send or change. */
const val ASK_MESSAGE = "Could your always-on device keep a copy of my things? You would not be able to open them. " +
    "In Cardinal, open my name and choose to keep a copy of my things."

/** [message] put before what is already in the field, which is kept. */
fun putBefore(message: String, there: String) = if (there.isBlank()) message else "$message\n$there"

/** Whether there are as many copies as the person wants: one plain sentence, what else is short or not counted, and whether there are too few. */
data class Enough(val says: String, val more: List<String> = emptyList(), val short: Boolean = false)

private fun filesWord(n: Long) = if (n == 1L) "1 file" else "$n files"
private fun have(n: Long) = if (n == 1L) "has" else "have"

const val NOT_COUNTED = "Not counted yet."

/**
 * The one sentence at the top of Storage, from the service's count. It
 * never says all is well of what was not counted, nor that anything is
 * safe: only what copies were seen.
 */
fun enoughOf(c: Records.Copies?): Enough {
    val t = c?.tally ?: return Enough(NOT_COUNTED)
    if (t.files == 0L) return Enough("You have no files to count yet.")
    val wanted = c.wanted ?: 1L
    val partly = c.partly.orEmpty()
    // Whether any other device keeps something, or may be starting to.
    val others = c.holders.any { !it.this_ } || partly.any { !it.this_ && it.files > 0 }
    val here = c.holders.any { it.this_ && it.counted } || partly.any { it.this_ && it.files > 0 }
    val away = partly.any { it.contact != null && it.files > 0 }
    val alone = here && !others
    // With no other keeper each file has one copy, however new it is.
    val one = if (alone) t.files else t.one
    val young = t.young ?: 0L
    val says = mutableListOf<String>()
    if (t.none > 0) says += "${filesWord(t.none)} ${have(t.none)} no copy on any device heard from lately."
    if (one > 0 && wanted > 1) says += "${filesWord(one)} ${have(one)} only one copy${if (alone) ", on this device" else ""}."
    // Those with more than one, or kept in parts, which is all that can be said of them.
    val some = t.fewer - (maxOf(t.one, one) + t.none)
    if (some > 0) says += "${filesWord(some)} ${have(some)} fewer copies than you asked for, ${sizeWord(t.missingBytes)}."
    if ((c.wantedAway ?: 0L) > 0) {
        if (!away) says += "None of your files has a copy away from your own devices."
        else if (t.fewerAway > 0) says += "${filesWord(t.fewerAway)} ${have(t.fewerAway)} fewer copies with other people than you asked for."
    }
    val short = says.isNotEmpty()
    if (short && alone) says += WORDS_ALONE
    val counted = maxOf(t.files - young, 0L)
    if (!short && counted > 0) {
        val all = if (young > 0) "Everything else you" else "Everything you"
        says += if (wanted <= 1) "$all wrote has a copy." else "$all wrote has $wanted copies or more."
    }
    // Too new to judge: said first where nothing else is, never as well.
    if (young > 0 && !alone) {
        val line = if (young == 1L) "1 file is new, and still being copied." else "$young files are new, and still being copied."
        says.add(if (short) says.size else 0, line)
    }
    return Enough(says.firstOrNull() ?: NOT_COUNTED, says.drop(1), short)
}

/** One device that keeps the person's files: whose it is, how much it keeps and when it was heard from, and what to say where a check of it failed. */
data class KeeperShown(val name: String, val says: String, val failed: String? = null)

/**
 * Who keeps the person's files: the devices meant to keep everything, then
 * those that keep some, contacts' among them. Of a contact's device
 * `storing` says how much it holds, which it can tell where it cannot tell
 * whole files, holding them locked.
 */
fun keepersOf(c: Records.Copies?, storing: Records.Replies.Storing?): List<KeeperShown> {
    if (c == null) return emptyList()
    val heard = { t: Long? -> t?.let { "heard from ${agoWord(maxOf(c.now - it, 0L))}" } }
    val one = { name: String, whose: String, keeps: String, last: String?, failed: Boolean ->
        KeeperShown(
            name, listOfNotNull(whose, keeps, last).joinToString(" · "),
            if (failed) "$name no longer has some of your files. Making another copy." else null,
        )
    }
    val out = c.holders.map { h ->
        val keeps = when (h.state) {
            "copying" -> "still copying"
            "missing" -> "some of your files"
            "unchecked" -> "not checked yet"
            "unconfirmed" -> "not heard from lately"
            else -> "everything"
        }
        val last = when {
            h.this_ -> null
            h.online -> "online"
            else -> heard(listOfNotNull(h.lastPass, h.lastFail).maxOrNull())
        }
        one(h.name, if (h.this_) "This device" else "Yours", keeps, last, h.state == "missing")
    }
    val all = c.tally?.files
    return out + c.partly.orEmpty().map { k ->
        val locked = k.contact?.let { who -> storing?.let { standing(it, Id(who), false) } }?.let(::heldOf)?.takeIf { it > 0 }
        val keeps = when {
            k.files == 0L -> locked?.let(::sizeWord) ?: "nothing yet"
            all != null && k.files >= all -> "everything"
            else -> filesWord(k.files)
        }
        val whose = if (k.contact != null) "Keeps a copy for you" else if (k.this_) "This device" else "Yours"
        val last = if (k.this_) null else if (k.online) "online" else heard(k.lastHeard)
        val failed = k.lastFail?.let { it > (k.lastPass ?: -1L) } == true
        one(if (k.contact != null) "${k.name}'s device" else k.name, whose, keeps, last, failed)
    }
}

/** "just now", "3 minutes ago", "2 days ago". */
private fun agoWord(ms: Long): String {
    val some = { n: Long, one: String -> "$n $one${if (n == 1L) "" else "s"} ago" }
    val min = ms / 60_000
    return when {
        min == 0L -> "just now"
        min < 60 -> some(min, "minute")
        min < 1440 -> some(min / 60, "hour")
        else -> some(min / 1440, "day")
    }
}

// ---- A device that is full (D353) ----

const val LOOK_AGAIN = "Look again"
const val OPEN_STORAGE = "Open Storage"

/** A device over the room it may use, and what stays on it: nothing removes what has no other copy. [turnOn] is the person's device that is off and might take them. */
data class Full(val says: String, val turnOn: String?)

/** What `status` (`old`) says of this device, [device] by name; [off] are the person's own devices that are off now. */
fun fullOf(old: Records.OldVersions, device: String, off: List<String>): Full? {
    val what = if (device.isBlank()) "This device is full." else "This device, ${device.trim()}, is full."
    val files = old.onlyHere?.files ?: 0L
    val size = sizeWord(old.onlyHere?.bytes ?: 0L)
    val says = when {
        files == 1L -> "$what 1 file here, $size, is not on your other devices yet, so removing it to make room would lose it. " +
            "It stays here until it is somewhere else too."
        files > 1L -> "$what $files files here, $size, are not on your other devices yet, so removing them to make room would lose them. " +
            "They stay here until they are somewhere else too."
        old.unchecked == true -> "$what No other device that keeps your files could be asked just now, so everything here stays until one can."
        else -> return null
    }
    val turnOn = when (off.size) {
        0 -> null
        1 -> "Turn on ${off[0]}, if it has room for them."
        else -> "Turn on one of your other devices, if it has room for them: ${andList(off)}."
    }
    return Full(says, turnOn)
}

/** What Look again did. */
fun lookedAgain(r: Records.Replies.FreeSpace): String {
    val stuck = (r.onlyHere?.files ?: 0L) > 0 || r.unchecked == true
    return when {
        r.bytes > 0 -> "Made room: ${sizeWord(r.bytes)}."
        stuck -> "Nothing could be removed yet."
        else -> "There is nothing to remove."
    }
}

// ---- What the words bring back ----

/** Beside the 24 words wherever they are given or asked for: what they do not bring back by themselves (D333, D341). */
const val WORDS_BRING = "The words bring back who you are. Your files come back only from another device of yours, or from " +
    "someone who keeps a copy of your things."

/** On Storage, where nothing else keeps the files. */
const val WORDS_ALONE = "If you lost this device, your 24 words would not bring them back by themselves."

// ---- A key as a recovery sheet writes it ----

private const val SHEET_LETTERS = "0123456789abcdefghjkmnpqrstvwxyz"

/** A device's key as a sheet writes it (hosts.md, "Restore"): in fours, with the first 3 bytes of its BLAKE3 hash, so that a slip is caught. */
fun sheetKey(key: ByteArray): String {
    val bits = (key + blake3(key).copyOf(3)).joinToString("") { (it.toInt() and 0xff).toString(2).padStart(8, '0') }
    return bits.chunked(5) { SHEET_LETTERS[it.toString().padEnd(5, '0').toInt(2)] }.chunked(4) { it.joinToString("") }.joinToString("-")
}

private val BLAKE3_IV = intArrayOf(
    0x6A09E667, 0xBB67AE85.toInt(), 0x3C6EF372, 0xA54FF53A.toInt(), 0x510E527F, 0x9B05688C.toInt(), 0x1F83D9AB, 0x5BE0CD19,
)
private val BLAKE3_ORDER = intArrayOf(2, 6, 3, 10, 7, 0, 4, 13, 1, 11, 12, 5, 9, 14, 15, 8)

/** BLAKE3 of at most 64 bytes, which is one block: enough for a key's check. */
fun blake3(data: ByteArray): ByteArray {
    require(data.size <= 64)
    val block = java.nio.ByteBuffer.wrap(data.copyOf(64)).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    var m = IntArray(16) { block.getInt() }
    // The chunk's start and end, and the root: 1, 2 and 8.
    val v = BLAKE3_IV + BLAKE3_IV.copyOf(4) + intArrayOf(0, 0, data.size, 11)
    fun mix(a: Int, b: Int, c: Int, d: Int, x: Int, y: Int) {
        v[a] += v[b] + x; v[d] = (v[d] xor v[a]).rotateRight(16)
        v[c] += v[d]; v[b] = (v[b] xor v[c]).rotateRight(12)
        v[a] += v[b] + y; v[d] = (v[d] xor v[a]).rotateRight(8)
        v[c] += v[d]; v[b] = (v[b] xor v[c]).rotateRight(7)
    }
    repeat(7) {
        for (i in 0..3) mix(i, i + 4, i + 8, i + 12, m[2 * i], m[2 * i + 1])
        for (i in 0..3) mix(i, 4 + (i + 1) % 4, 8 + (i + 2) % 4, 12 + (i + 3) % 4, m[8 + 2 * i], m[9 + 2 * i])
        m = IntArray(16) { m[BLAKE3_ORDER[it]] }
    }
    val out = java.nio.ByteBuffer.allocate(32).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    for (i in 0..7) out.putInt(v[i] xor v[i + 8])
    return out.array()
}
