package network.cardinal.client

import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref

/*
 * Guardians as the service has them (D77-D80), in words: this person's own
 * (`guardians`), the people they guard (`guarding`), and a recovery on a new
 * device (`recover`). Only words and what may be done; the page draws them.
 */

/** How long a wait is, from the service's words or its seconds. */
private fun waitText(text: String, secs: Long): String = text.ifEmpty { null } ?: waitWords(secs)

/** A recovery of this person's own, under way or in effect. */
data class MyRecovery(
    val fingerprint: String,
    val text: String,
    /** Said as a warning, with "It is not me" unless [objected]. */
    val warning: Boolean,
    val objected: Boolean,
)

/** A change of this person's guardians under way, with "It is not me" unless [objected]. */
data class MyChange(val text: String, val fingerprint: String, val objected: Boolean)

/** This person's own guardians, a change of them that waits, and recoveries of theirs. */
data class Mine(
    val text: String,
    val count: Long,
    /** Each change under way, waiting for the guardians in office. */
    val changing: List<MyChange>,
    /** Who accepted and can be chosen, and who was asked and has not answered. */
    val ready: String?,
    val full: List<String>,
    val frozen: Boolean,
    val recoveries: List<MyRecovery>,
) {
    val choose: String get() = if (count == 0L) "Choose guardians…" else "Change guardians…"
}

const val FROZEN = "Your identity is frozen: it was told two things that cannot both be true, " +
    "so nothing can change it now. Start again with a new identity, and have each " +
    "of your contacts recognize it in person."

/** `now`: this device's clock, in ms, which a change's wait is told by. */
fun mineFrom(m: Records.Replies.Guardians, now: Long = System.currentTimeMillis()): Mine {
    val names = m.names
    val count = m.guardians
    val wait = waitText(m.delayText, m.delay)
    val text = if (count == 0L) {
        "If you lose every device and your 24 words, people you trust can give " +
            "you back who you are. Ask a few of them, and once they accept, choose them " +
            "as your guardians."
    } else {
        val who = if (names.isEmpty()) "$count guardians" else andList(names)
        val t = m.threshold
        if (t >= count) {
            val all = if (count == 1L) "" else ", all of them,"
            "$who$all can give you back who you are, after $wait."
        } else {
            "$who: any $t of them can give you back who you are, after $wait."
        }
    }
    // A change waits for the guardians in office, as the service says it.
    val changing = m.changes.map { c ->
        val until = c.waitsUntilMs
        val whenSaid = if (until != null && until > now) {
            "They can confirm it in about ${waitWords((until - now + 999) / 1000)}."
        } else {
            "They can confirm it now."
        }
        MyChange(
            "A change of your guardians to ${andList(c.names.orEmpty())}, any " +
                "${c.threshold} of them, waits for your guardians: ${c.confirmed} of " +
                "the ${c.needed ?: 0L} needed confirmed. $whenSaid Until then your guardians stay as they are.",
            c.fingerprint,
            c.objected,
        )
    }
    val asked = m.asked
    val ready = m.ready
    val said = listOfNotNull(
        if (ready.isEmpty()) null else "Accepted, and can be chosen: ${andList(ready)}.",
        if (asked.isEmpty()) null else "Asked, with no answer yet: ${andList(asked)}.",
    )
    val recoveries = m.recoveries.map { r ->
        val print = r.fingerprint
        if (r.inEffect) {
            MyRecovery(
                print,
                "Your guardians gave you back who you are, on the new device that showed “$print”.",
                warning = false,
                objected = false,
            )
        } else {
            MyRecovery(
                print,
                "Someone asked your guardians to recover who you are, on a new device that shows " +
                    "“$print”: ${r.endorsed} of them agreed, ${r.confirmed} " +
                    "confirmed. If it is not you, say so here, and tell your guardians.",
                warning = true,
                objected = r.objected,
            )
        }
    }
    return Mine(
        text = text,
        count = count,
        changing = changing,
        ready = if (said.isEmpty()) null else said.joinToString(" "),
        full = m.copyFull.map {
            "$it holds as much of your account as a guardian takes: their copy no longer updates."
        },
        frozen = m.frozen,
        recoveries = recoveries,
    )
}

/**
 * What asking and choosing guardians show of `guardians`: who was asked,
 * who accepted, whom this person has now, how many, and their wait.
 */
data class GuardiansNow(
    val asked: List<String> = emptyList(),
    val ready: List<String> = emptyList(),
    val names: List<String> = emptyList(),
    val guardians: Long = 0,
    val wait: String = "",
)

fun guardiansNowFrom(m: Records.Replies.Guardians) = GuardiansNow(m.asked, m.ready, m.names, m.guardians, waitText(m.delayText, m.delay))

/** Said once "It is not me" is pressed. */
const val OBJECTED = "You said it is not you, so your guardians wait twice as long."
const val OBJECTED_NOW = "Your guardians now wait twice as long. Tell them it is not you."

/** What a guardian is about to do, after the service's warning. */
enum class Heed(val button: String) {
    Endorse("Agree…"),
    Confirm("Confirm…"),
    Change("Confirm the change…"),
    ;

    /** The dialog's own button. */
    val go: String get() = button.removeSuffix("…")

    /** Whether the five words the person reads out are asked for. */
    val asksWords: Boolean get() = this != Change

    fun title(name: String) = when (this) {
        Endorse -> "Agree to $name's recovery"
        Confirm -> "Confirm $name's recovery"
        Change -> "Confirm $name's change of guardians"
    }

    fun done(name: String) = when (this) {
        Endorse -> "You agreed to $name's recovery."
        Confirm -> "You confirmed $name's recovery."
        Change -> "You confirmed $name's change of guardians."
    }

    /** What it asks of the service, for the person guarded named [who]: as they understood the warning, with the words read out or the change's fingerprint. */
    fun ask(who: String, understood: Boolean, fingerprint: String?): Args<*> = when (this) {
        Endorse -> Asks.GuardingEndorse(who = Ref.Typed(who), understood = understood, fingerprint = fingerprint)
        Confirm -> Asks.GuardingConfirm(who = Ref.Typed(who), understood = understood, fingerprint = fingerprint)
        Change -> Asks.GuardingConfirmChange(who = Ref.Typed(who), understood = understood, fingerprint = fingerprint)
    }
}

/** The words of a fingerprint as typed: letters only, any separator. */
fun typedWords(text: String): Int = text.split(Regex("[^\\p{L}]+")).count { it.isNotEmpty() }

/** A recovery of someone this person guards: where it stands, and what they may do now. */
data class Helping(
    val fingerprint: String,
    /** Set when it is in effect: nothing else is shown. */
    val back: String?,
    val shows: String,
    val state: String,
    val objected: String?,
    val act: Heed?,
    val caution: String?,
)

/** A change of guardians asked for by someone this person guards. */
data class ChangeAsked(
    val text: String,
    val objected: String?,
    val canConfirm: Boolean,
    val caution: String?,
    val fingerprint: String?,
)

/** Someone this person guards. */
data class Guarded(
    val name: String,
    val line: String,
    val accountCopy: String?,
    val recoveries: List<Helping>,
    val warning: String?,
    val never: List<String>,
    val changes: List<ChangeAsked>,
)

/** Those who asked this person to guard them, those accepted, and the people they guard. */
data class Guarding(
    val asked: List<String> = emptyList(),
    val accepted: List<String> = emptyList(),
    val people: List<Guarded> = emptyList(),
    /** Those whose guardians changed and no longer name this person: one line each, in the service's words. */
    val noLongerNeeded: List<String> = emptyList(),
) {
    val empty: Boolean get() = asked.isEmpty() && accepted.isEmpty() && people.isEmpty() && noLongerNeeded.isEmpty()
}

fun askedToGuard(name: String) = "$name asked you to be their guardian. If they lose every device and " +
    "their words, you and their other guardians can give them back who they are."

fun accepted(name: String) = "You accepted. $name can now choose you as a guardian."

/** What is said of someone whose guardians no longer name this person. */
fun noLongerNeeds(name: String) = "$name no longer needs you as a guardian."

/** The service's words for one who no longer needs this person, or the same said here. */
private fun noLongerLine(n: Records.NoLongerNeeded): String =
    n.text.trim().ifEmpty { null }?.let { if (it.endsWith(".")) it else "$it." }
        ?: noLongerNeeds(n.name.ifEmpty { "Someone" })

fun guardingFrom(reply: Records.Replies.Guarding): Guarding {
    val now = reply.nowMs
    val people = reply.guarding.map { g -> guardedFrom(g, now) }
    val named = reply.namedInChange
    return Guarding(
        asked = reply.asked,
        accepted = reply.accepted.map {
            if (it in named) {
                "You accepted guarding $it, and they named you in a change of their guardians, which " +
                    "waits for their guardians now to confirm it."
            } else {
                "You accepted guarding $it. They have not chosen you yet."
            }
        },
        people = people,
        noLongerNeeded = reply.noLongerNeeded.map(::noLongerLine),
    )
}

private fun guardedFrom(g: Records.Guarded, now: Long): Guarded {
    val name = g.name
    val threshold = g.threshold
    return Guarded(
        name = name,
        line = "$name: one of ${g.guardians} guardians, any $threshold of them after ${waitText(g.delayText, g.delay)}.",
        accountCopy = if (g.accountCopy) {
            "You hold a sealed copy of $name's account, which you cannot read, to give back if they recover."
        } else {
            null
        },
        recoveries = g.recoveries.map { helping(name, threshold, it, now) },
        warning = g.warning?.ifEmpty { null },
        never = g.never.map { "You said never to confirm the recovery “$it”." },
        changes = g.changes.filter { it.inEffect != true }.map { changeAsked(name, it, now) },
    )
}

private fun helping(name: String, threshold: Long, r: Records.Recovery, now: Long): Helping {
    val print = r.fingerprint
    val caution = r.caution?.ifEmpty { null }
    if (r.inEffect) {
        return Helping(print, "$name is back, on their new device.", "", "", null, null, caution)
    }
    val endorsed = r.endorsed
    val from = r.confirmFromMs
    val (state, act) = when {
        r.keepsKeys == true ->
            "Someone asked to recover $name keeping some of their old devices. Guardians never agree " +
                "to that: someone else may be trying to take their identity." to null
        r.confirmedByMe == true ->
            "$name is recovering on a new device. You confirmed; ${r.confirmed} of the " +
                "$threshold needed have." to null
        r.endorsedByMe == true && r.pending == true ->
            if (from != null && from > now) {
                "$name is recovering on a new device, and enough of their guardians agreed. You can " +
                    "confirm in ${waitWords((from - now + 999) / 1000)}, after checking with $name again." to null
            } else {
                "$name is recovering on a new device, and the wait is over. Confirm it only if it is " +
                    "still them: check with them again." to Heed.Confirm
            }
        r.endorsedByMe == true ->
            "$name is recovering on a new device. You agreed; $endorsed of the $threshold needed have." to null
        else ->
            "$name is recovering on a new device: $endorsed of the $threshold needed agreed. Agree only " +
                "once $name has read you, themselves, the five words their new device shows." to Heed.Endorse
    }
    return Helping(
        fingerprint = print,
        back = null,
        shows = "The new device shows “$print”.",
        state = state,
        objected = if (r.objected) {
            "One of $name's own devices said it is not them, so the wait is twice as long."
        } else {
            null
        },
        act = act,
        caution = caution,
    )
}

private fun changeAsked(name: String, c: Records.GuardianChange, now: Long): ChangeAsked {
    val what = "$name asked to change their guardians: ${c.guardians} guardians, any " +
        "${c.threshold} of them after ${waitText(c.delayText, c.delay)}."
    val from = c.confirmFromMs
    val (state, act) = when {
        c.confirmedByMe == true -> "You confirmed; ${c.confirmed} have." to false
        from != null && from > now ->
            "You can confirm it in ${waitWords((from - now + 999) / 1000)}, after checking with $name " +
                "that they asked." to false
        else -> "Confirm it once $name tells you they asked for it." to true
    }
    return ChangeAsked(
        text = "$what $state",
        objected = if (c.objected) {
            "One of $name's own devices objected, so the wait is twice as long."
        } else {
            null
        },
        canConfirm = act,
        caution = c.caution?.ifEmpty { null },
        fingerprint = c.fingerprint.ifEmpty { null },
    )
}

/**
 * Whether [screen] shows guardians' state (Settings › Recovery, and Devices,
 * which loads it too), so a wait that ends there is shown at once.
 */
fun showsGuardians(screen: Screen): Boolean = screen == Screen.Devices || screen == Screen.Part(SettingsPart.RECOVERY)

/** How long until the next wait a guardian is shown ends, in ms, if one is still to end. */
fun nextWait(reply: Records.Replies.Guarding): Long? {
    val now = reply.nowMs
    return reply.guarding.flatMap { g ->
        g.recoveries.mapNotNull { it.confirmFromMs } + g.changes.mapNotNull { it.confirmFromMs }
    }.filter { it > now }.minOrNull()?.let { it - now }
}

fun neverAsk(name: String) = "Never confirm this recovery of $name?"

fun neverWhy(name: String, print: String) = "Do this when $name tells you this one is not theirs, or " +
    "that they lost that new device and started over. All your devices keep to it, and it cannot be " +
    "undone. Its five words: “$print”."

fun recoveryInvitationSays(name: String) = "Send $name this invitation, or show it to them. On their new " +
    "device they choose “I lost my devices, and my guardians can help” and paste it. Their device then " +
    "shows five words, which they read to you themselves before you agree."

const val ASK_GUARDIAN_WHY = "Someone you trust, who would know it is really you. They are asked on their " +
    "own device; once they accept, you can choose them. Nobody is told who your other guardians are."

const val CHOOSE_WHY = "People you trust who accepted being your guardian. Nobody is told who the " +
    "others are. More than half of them must agree before anyone can take your place, and only after " +
    "a wait you choose."

fun changeWhy(wait: String) = "Choose who your guardians should be, from those who accepted. Your " +
    "guardians now confirm the change, after $wait; until then they stay your guardians. Someone " +
    "you name again accepts again first."

const val NO_ONE_TO_GUARD = "Guardians are people you trust. Invite someone first."

/** Said in Use an invitation of a recovery invitation from a new device of someone guarded. */
const val RECOVERY_TAKEN_UP = "That is the new device of someone you guard. Their recovery is under " +
    "People you guard, on Your devices."

/**
 * Whether an `accept` failed only for want of saying whom a recovery
 * invitation is for: `needs_for`, or, from a service before it, its words.
 */
fun asksWhom(error: String?, status: Long? = null) =
    status == Records.STATUS_NEEDS_FOR || error?.contains("say whom", ignoreCase = true) == true

// The new device's side: the welcome page's way back.

const val LOST = "I lost my devices, and my guardians can help"

const val ASK_FOR_INVITATION = "Ask one of your guardians for a recovery invitation. They make it in " +
    "Cardinal, under People you guard, and send it to you or show it to you. Paste or type it here."

const val READ_HOW = "Out loud, face to face or by voice, so they know it is you. Each of them types " +
    "these five words before agreeing, and again before confirming, after the wait you chose."

const val ANOTHER_HOW = "Paste another guardian's recovery invitation, or, if they are here with you, " +
    "make one for them to take up in Cardinal."

const val HERE_SAYS = "They take it up in Cardinal, under New chat › Use an invitation, or by scanning it, and choose " +
    "whom it is for. Only someone who guards you can use it; anyone else's device tells them so, and " +
    "sends nothing back."

/** Of someone in Choose guardians, as the service says. */
fun standing(name: String, ready: List<String>, asked: List<String>, now: List<String>) = when (name) {
    in ready -> "accepted"
    in asked -> "asked, no answer yet"
    in now -> "your guardian now: kept, they accept again"
    else -> "not asked yet"
}

const val WHOM_SAYS = "This is the new device of someone you guard, here with you. Choose who they " +
    "are. Their device then shows five words for them to read to you."

fun whomTakenUp(name: String) = "That is $name's new device. Their recovery is under People you guard, " +
    "on Your devices."

const val NEW_WORDS_SAY = "Your old 24 words no longer work. These are the only way back in if you " +
    "lose all your devices again. They will not be shown again."

const val PAIR_AGAIN_HOW = "The recovery kept none of your old devices, always-on ones included, since " +
    "nobody could tell which of them someone else might hold. Pair each one you still have again, as " +
    "a new device, from Your devices. Forget any that was lost."

const val NO_ACCOUNT_YET = "It comes back once a guardian who holds it and this device are in touch, so " +
    "waiting a little may be enough. Going on without it starts you with an empty account, for good: no " +
    "contacts, conversations or settings come back."

/** One step of a recovery, done or not yet. */
data class RecoveryStep(val done: Boolean, val words: String)

/** How far a recovery on this device has come, as `recover` says. */
data class Recovering(
    val fingerprint: String,
    val steps: List<RecoveryStep>,
    val inEffect: Boolean,
    val held: Boolean,
    /** Whether the recovery removes devices, so that when they were lost is asked. */
    val lostDevices: Boolean,
)

fun recoveringFrom(v: Records.Replies.Recover): Recovering {
    val met = v.guardians ?: 0L
    val threshold = v.threshold ?: 0L
    val inEffect = v.inEffect == true
    val asked = v.asked == true
    val held = (v.held ?: 0L) > 0
    val endorsed = v.endorsed ?: 0L
    val confirmed = v.confirmed ?: 0L
    val of = { n: Long -> if (threshold == 0L) "$n" else "$n of the $threshold needed" }
    val steps = listOf(
        RecoveryStep(
            met > 0,
            when (met) {
                0L -> "No guardian is in touch yet. Their device may be away; it can take a moment."
                1L -> "1 guardian is in touch."
                else -> "$met guardians are in touch."
            },
        ),
        RecoveryStep(
            asked,
            if (asked) "Asked: a guardian's device proposed your recovery."
            else "Waiting for a guardian's device to propose your recovery.",
        ),
        RecoveryStep(threshold > 0 && endorsed >= threshold, "Agreed: ${of(endorsed)}."),
        RecoveryStep(inEffect, "Confirmed, after the wait: ${of(confirmed)}."),
        RecoveryStep(
            inEffect,
            if (inEffect) "In effect: you are you again, once you finish."
            else "In effect once enough of them confirm.",
        ),
        RecoveryStep(
            held,
            if (held) "Your guardians gave back what they hold of yours, your account among it."
            else "Your account comes back once a guardian who holds it and this device are in touch.",
        ),
    )
    return Recovering(
        fingerprint = v.fingerprint.orEmpty(),
        steps = steps,
        inEffect = inEffect,
        held = held,
        lostDevices = !v.lostDevices.isNullOrEmpty(),
    )
}

/** A device the account remembers, to pair again. */
data class PairAgain(val name: String, val key: Id)

/** The new words, and the devices to pair again, once a recovery is finished. */
data class Back(val words: List<String>, val pairAgain: List<PairAgain>, val setAside: List<String>)

/** Back, from `recover` once it is finished. */
fun backFrom(v: Records.Replies.Recover): Back = back(v.words, v.pairAgain, v.lostDevices)

/** Back, from `recover-finish`. */
fun backFrom(v: Records.Replies.RecoverFinish): Back = back(v.words, v.pairAgain, v.lostDevices)

private fun back(words: String?, pairAgain: List<Records.PairAgain>?, lost: List<Records.LostDevice>?) = Back(
    words = words.orEmpty().split(Regex("\\s+")).filter { it.isNotEmpty() },
    pairAgain = pairAgain.orEmpty().map {
        PairAgain(it.name?.ifEmpty { null } ?: "A device whose name is not remembered", Id(it.key))
    },
    setAside = lost.orEmpty().filter { (it.setAside ?: 0L) > 0 }.map {
        val name = it.name?.ifEmpty { null } ?: "the device ${it.key.toHex()}"
        // D212: what they wrote waits for the person's review.
        setAsideLine(it.setAside ?: 0L, name)
    },
)

/** What is said under the name of someone their guardians recovered; a [warning] is not said quietly. */
data class Recovered(val text: String, val warning: Boolean)

/**
 * Under the name of someone their guardians recovered, in words made here
 * from the service's fields: the guardians' wait (`recovered_delay`), and
 * guardians they "had chosen by" the day this device first saw them
 * (`recovered_seen`, shown as the phone's own day, where the service's text
 * gives UTC's), or, where those guardians were new to this device when the
 * recovery came (`recovered_new_guardians`), the warning to check with them
 * another way. A service that gives no delay is said in its own words.
 */
/** A contact recovered by guardians, typed: as [recoveredLine] reads it by name. */
fun recoveredLine(name: String, contact: Records.Contact, locale: java.util.Locale = java.util.Locale.getDefault()): Recovered? {
    val said = contact.recovered?.ifEmpty { null } ?: return null
    val newGuardians = contact.recoveredNewGuardians == true
    val seen = contact.recoveredSeen?.takeIf { it > 0 && !newGuardians }
    return recovered(name, said, newGuardians, seen, contact.recoveredDelay, locale)
}

internal fun recovered(name: String, said: String, newGuardians: Boolean, seen: Long?, delay: Long?, locale: java.util.Locale): Recovered {
    val text = when {
        delay != null && newGuardians ->
            "$name was recovered by guardians, after ${waitWords(delay)}. These guardians were new to this " +
                "device when the recovery came. Check with $name another way."
        delay != null && seen != null ->
            "$name was recovered by guardians they had chosen by ${localDay(seen, locale)}, after " +
                "${waitWords(delay)}. If in doubt, check with them in person."
        newGuardians && "were new to this device" !in said ->
            "$name $said These guardians were new to this device when the recovery came. " +
                "Check with $name another way."
        seen != null -> "$name " + said.replace(utcDay(seen) + " (UTC)", localDay(seen, locale))
            .replace(utcDay(seen), localDay(seen, locale))
        else -> "$name $said"
    }
    return Recovered(text, newGuardians)
}

private fun utcDay(ms: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(ms))

private fun localDay(ms: Long, locale: java.util.Locale): String =
    java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG, locale).format(java.util.Date(ms))

/** Above the new words asked for, after a recovery: why (D199). */
const val PROVE_NEW_WORDS = "Type these words from what you wrote down. Once they match, this device forgets them: " +
    "only what you wrote down has them."

/** Said where the new words typed do not match. */
const val NEW_WORDS_DO_NOT_MATCH = "Those don't match your new words. Look at what you wrote down, or show the words again."

/** Three of the new words to ask for, by place: one from each third, so the whole sheet is looked at. */
fun wordsToAsk(n: Int, random: java.util.Random = java.util.Random()): List<Int> {
    if (n < 3) return (0 until n).toList()
    val third = n / 3
    return listOf(random.nextInt(third), third + random.nextInt(third), 2 * third + random.nextInt(n - 2 * third))
}

/** Whether the words typed are the new words at those places, as written: case and spaces aside. */
fun newWordsMatch(words: List<String>, ask: List<Int>, typed: List<String>): Boolean =
    ask.size == typed.size && ask.zip(typed).all { (i, t) -> words.getOrNull(i)?.equals(t.trim(), ignoreCase = true) == true }

/** The other way back, on the welcome page's way back (clients.md). */
const val HAVE_SHEET = "I have my recovery sheet"

const val SHEET_HOW = "Type your 24 recovery words, and one of the always-on devices your sheet lists: its address " +
    "and its key. That device gives this one back who you are."

const val SHEET_KEY_SAYS = "That isn't a key as the sheet prints it. Look at it again: it is groups of four letters and digits."

/** The letters of a key as a recovery sheet prints it: Crockford's base 32, in lower case (the node's host.rs). */
private const val SHEET_LETTERS = "0123456789abcdefghjkmnpqrstvwxyz"

/**
 * The key a sheet prints, however it was typed (dashes and spaces aside,
 * o read as 0, i and l as 1): its 32 bytes; null where it is not one. The
 * sheet adds three bytes of BLAKE3 as a check, which this app does not
 * compute: a slip shows as the host not reached, not here.
 */
fun sheetKey(text: String): ByteArray? {
    var acc = 0
    var bits = 0
    val bytes = mutableListOf<Byte>()
    for (raw in text) {
        if (raw == '-' || raw.isWhitespace()) continue
        val c = when (val l = raw.lowercaseChar()) {
            'o' -> '0'
            'i', 'l' -> '1'
            else -> l
        }
        val v = SHEET_LETTERS.indexOf(c)
        if (v < 0) return null
        acc = (acc shl 5) or v
        bits += 5
        if (bits >= 8) {
            bits -= 8
            bytes += (acc shr bits).toByte()
            acc = acc and ((1 shl bits) - 1)
        }
    }
    return if (bytes.size == 32 + 3) bytes.take(32).toByteArray() else null
}

/** Said once the sheet's way back took. */
fun restoredLine(at: String) = "You are back, from your always-on device at $at."

/** On a device the person's log removed (D268): what it is, and the way on. */
const val REMOVED_TITLE = "This device was removed"
const val REMOVED_SAYS = "It is no longer one of your devices, so it can't read or change anything of yours. Pair it " +
    "again to use it: it starts again as a new device, and keeps what it holds."
const val PAIR_IT_AGAIN = "Pair it again"

/** Step 5, beside a device to pair again, and for the step (D296). */
const val NO_LONGER_HAVE = "I no longer have it"
const val SET_ASIDE_STEP = "Set this aside"
