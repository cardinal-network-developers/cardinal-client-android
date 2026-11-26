package network.cardinal.client

import network.cardinal.client.wire.Records
import java.util.Calendar

/*
 * Guardians as the service has them (D77-D80), in words: this person's own
 * (`guardians`), the people they guard (`guarding`), and a recovery on a new
 * device (`recover`). Only words and what may be done; the page draws them.
 */

private fun objects(a: Items?): List<Rec> =
    if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optRec(it) }

private fun Rec.textOrNull(key: String): String? = if (isNull(key)) null else optString(key).ifEmpty { null }

private fun Rec.msOrNull(key: String): Long? = if (has(key) && !isNull(key)) optLong(key) else null

/** How long a wait is, from the service's words or its seconds. */
private fun Rec.waitText(): String = textOrNull("delay_text") ?: waitWords(optLong("delay"))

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
fun mineFrom(m: Rec, now: Long = System.currentTimeMillis()): Mine {
    val names = strings(m.optList("names"))
    val count = m.optLong("guardians")
    val wait = m.waitText()
    val text = if (count == 0L) {
        "If you lose every device and your 24 words, people you trust can give " +
            "you back who you are. Ask a few of them, and once they accept, choose them " +
            "as your guardians."
    } else {
        val who = if (names.isEmpty()) "$count guardians" else andList(names)
        val t = m.optLong("threshold")
        if (t >= count) {
            val all = if (count == 1L) "" else ", all of them,"
            "$who$all can give you back who you are, after $wait."
        } else {
            "$who: any $t of them can give you back who you are, after $wait."
        }
    }
    // A change waits for the guardians in office, as the service says it.
    val changing = objects(m.optList("changes")).map { c ->
        val until = c.msOrNull("waits_until_ms")
        val whenSaid = if (until != null && until > now) {
            "They can confirm it in about ${waitWords((until - now + 999) / 1000)}."
        } else {
            "They can confirm it now."
        }
        MyChange(
            "A change of your guardians to ${andList(strings(c.optList("names")))}, any " +
                "${c.optLong("threshold")} of them, waits for your guardians: ${c.optLong("confirmed")} of " +
                "the ${c.optLong("needed")} needed confirmed. $whenSaid Until then your guardians stay as they are.",
            c.optString("fingerprint"),
            c.optBoolean("objected"),
        )
    }
    val asked = strings(m.optList("asked"))
    val ready = strings(m.optList("ready"))
    val said = listOfNotNull(
        if (ready.isEmpty()) null else "Accepted, and can be chosen: ${andList(ready)}.",
        if (asked.isEmpty()) null else "Asked, with no answer yet: ${andList(asked)}.",
    )
    val recoveries = objects(m.optList("recoveries")).map { r ->
        val print = r.optString("fingerprint")
        if (r.optBoolean("in_effect")) {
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
                    "“$print”: ${r.optLong("endorsed")} of them agreed, ${r.optLong("confirmed")} " +
                    "confirmed. If it is not you, say so here, and tell your guardians.",
                warning = true,
                objected = r.optBoolean("objected"),
            )
        }
    }
    return Mine(
        text = text,
        count = count,
        changing = changing,
        ready = if (said.isEmpty()) null else said.joinToString(" "),
        full = strings(m.optList("copy_full")).map {
            "$it holds as much of your account as a guardian takes: their copy no longer updates."
        },
        frozen = m.optBoolean("frozen"),
        recoveries = recoveries,
    )
}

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

    val cmd: String get() = when (this) {
        Endorse -> "guarding-endorse"
        Confirm -> "guarding-confirm"
        Change -> "guarding-confirm-change"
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
private fun noLongerLine(n: Rec): String =
    n.optString("text").trim().ifEmpty { null }?.let { if (it.endsWith(".")) it else "$it." }
        ?: noLongerNeeds(n.optString("name").ifEmpty { "Someone" })

fun guardingFrom(reply: Rec): Guarding {
    val now = reply.optLong("now_ms")
    val people = objects(reply.optList("guarding")).map { g -> guardedFrom(g, now) }
    val named = strings(reply.optList("named_in_change"))
    return Guarding(
        asked = strings(reply.optList("asked")),
        accepted = strings(reply.optList("accepted")).map {
            if (it in named) {
                "You accepted guarding $it, and they named you in a change of their guardians, which " +
                    "waits for their guardians now to confirm it."
            } else {
                "You accepted guarding $it. They have not chosen you yet."
            }
        },
        people = people,
        noLongerNeeded = objects(reply.optList("no_longer_needed")).map(::noLongerLine),
    )
}

private fun guardedFrom(g: Rec, now: Long): Guarded {
    val name = g.optString("name", "?")
    val threshold = g.optLong("threshold")
    return Guarded(
        name = name,
        line = "$name: one of ${g.optLong("guardians")} guardians, any $threshold of them after ${g.waitText()}.",
        accountCopy = if (g.optBoolean("account_copy")) {
            "You hold a sealed copy of $name's account, which you cannot read, to give back if they recover."
        } else {
            null
        },
        recoveries = objects(g.optList("recoveries")).map { helping(name, threshold, it, now) },
        warning = g.textOrNull("warning"),
        never = strings(g.optList("never")).map { "You said never to confirm the recovery “$it”." },
        changes = objects(g.optList("changes")).filter { !it.optBoolean("in_effect") }
            .map { changeAsked(name, it, now) },
    )
}

private fun helping(name: String, threshold: Long, r: Rec, now: Long): Helping {
    val print = r.optString("fingerprint")
    val caution = r.textOrNull("caution")
    if (r.optBoolean("in_effect")) {
        return Helping(print, "$name is back, on their new device.", "", "", null, null, caution)
    }
    val endorsed = r.optLong("endorsed")
    val from = r.msOrNull("confirm_from_ms")
    val (state, act) = when {
        r.optBoolean("keeps_keys") ->
            "Someone asked to recover $name keeping some of their old devices. Guardians never agree " +
                "to that: someone else may be trying to take their identity." to null
        r.optBoolean("confirmed_by_me") ->
            "$name is recovering on a new device. You confirmed; ${r.optLong("confirmed")} of the " +
                "$threshold needed have." to null
        r.optBoolean("endorsed_by_me") && r.optBoolean("pending") ->
            if (from != null && from > now) {
                "$name is recovering on a new device, and enough of their guardians agreed. You can " +
                    "confirm in ${waitWords((from - now + 999) / 1000)}, after checking with $name again." to null
            } else {
                "$name is recovering on a new device, and the wait is over. Confirm it only if it is " +
                    "still them: check with them again." to Heed.Confirm
            }
        r.optBoolean("endorsed_by_me") ->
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
        objected = if (r.optBoolean("objected")) {
            "One of $name's own devices said it is not them, so the wait is twice as long."
        } else {
            null
        },
        act = act,
        caution = caution,
    )
}

private fun changeAsked(name: String, c: Rec, now: Long): ChangeAsked {
    val what = "$name asked to change their guardians: ${c.optLong("guardians")} guardians, any " +
        "${c.optLong("threshold")} of them after ${c.waitText()}."
    val from = c.msOrNull("confirm_from_ms")
    val (state, act) = when {
        c.optBoolean("confirmed_by_me") -> "You confirmed; ${c.optLong("confirmed")} have." to false
        from != null && from > now ->
            "You can confirm it in ${waitWords((from - now + 999) / 1000)}, after checking with $name " +
                "that they asked." to false
        else -> "Confirm it once $name tells you they asked for it." to true
    }
    return ChangeAsked(
        text = "$what $state",
        objected = if (c.optBoolean("objected")) {
            "One of $name's own devices objected, so the wait is twice as long."
        } else {
            null
        },
        canConfirm = act,
        caution = c.textOrNull("caution"),
        fingerprint = c.textOrNull("fingerprint"),
    )
}

/**
 * Whether [screen] shows guardians' state (Settings › Recovery, and Devices,
 * which loads it too), so a wait that ends there is shown at once.
 */
fun showsGuardians(screen: Screen): Boolean = screen == Screen.Devices || screen == Screen.Part(SettingsPart.RECOVERY)

/** How long until the next wait a guardian is shown ends, in ms, if one is still to end. */
fun nextWait(reply: Rec): Long? {
    val now = reply.optLong("now_ms")
    return objects(reply.optList("guarding")).flatMap { g ->
        (objects(g.optList("recoveries")) + objects(g.optList("changes")))
            .mapNotNull { it.msOrNull("confirm_from_ms") }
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
    status == Api.NEEDS_FOR || error?.contains("say whom", ignoreCase = true) == true

// The new device's side: the welcome page's way back.

const val LOST = "I lost my devices, and my guardians can help"

const val ASK_FOR_INVITATION = "Ask one of your guardians for a recovery invitation. They make it in " +
    "Cardinal, under People you guard, and send it to you or show it to you. Paste or type it here."

const val READ_HOW = "Out loud, face to face or by voice, so they know it is you. Each of them types " +
    "these five words before agreeing, and again before confirming, after the wait you chose."

const val LOST_HOW = "What they wrote before then is kept. Anything written with them after that is " +
    "set aside, since someone else may have them now."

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

/** When the person says they lost their devices, as offered (`recover-finish`, `lost_at`). */
val LOST_WHEN = listOf(
    "I am not sure, or more than a week ago",
    "Within the last hour",
    "Earlier today",
    "Yesterday",
    "In the last week",
)

/**
 * The moment, in ms, a choice of [LOST_WHEN] stands for: the start of the
 * day or hour, so that nothing after the loss is kept. Null for not sure.
 */
fun lostAt(choice: Int, now: Calendar = Calendar.getInstance()): Long? {
    val at = now.clone() as Calendar
    val midnight = {
        at.set(Calendar.HOUR_OF_DAY, 0)
        at.set(Calendar.MINUTE, 0)
        at.set(Calendar.SECOND, 0)
        at.set(Calendar.MILLISECOND, 0)
    }
    when (choice) {
        1 -> at.add(Calendar.HOUR_OF_DAY, -1)
        2 -> midnight()
        3 -> {
            at.add(Calendar.DAY_OF_MONTH, -1)
            midnight()
        }
        4 -> {
            at.add(Calendar.DAY_OF_MONTH, -7)
            midnight()
        }
        else -> return null
    }
    return at.timeInMillis
}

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

fun recoveringFrom(v: Rec): Recovering {
    val n = { k: String -> v.optLong(k) }
    val met = n("guardians")
    val threshold = n("threshold")
    val inEffect = v.optBoolean("in_effect")
    val asked = v.optBoolean("asked")
    val held = n("held") > 0
    val of = { k: String -> if (threshold == 0L) "${n(k)}" else "${n(k)} of the $threshold needed" }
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
        RecoveryStep(threshold > 0 && n("endorsed") >= threshold, "Agreed: ${of("endorsed")}."),
        RecoveryStep(inEffect, "Confirmed, after the wait: ${of("confirmed")}."),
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
    val lost = v.optList("lost_devices")
    return Recovering(
        fingerprint = v.optString("fingerprint"),
        steps = steps,
        inEffect = inEffect,
        held = held,
        lostDevices = lost != null && lost.length() > 0,
    )
}

/** A device the account remembers, to pair again. */
data class PairAgain(val name: String, val key: String)

/** The new words, and the devices to pair again, once a recovery is finished. */
data class Back(val words: List<String>, val pairAgain: List<PairAgain>, val setAside: List<String>)

fun backFrom(v: Rec): Back = Back(
    words = v.optString("words").split(Regex("\\s+")).filter { it.isNotEmpty() },
    pairAgain = objects(v.optList("pair_again")).map {
        PairAgain(it.textOrNull("name") ?: "A device whose name is not remembered", it.optString("key"))
    },
    setAside = objects(v.optList("lost_devices")).filter { it.optLong("set_aside") > 0 }.map {
        val name = it.textOrNull("name") ?: "the device ${it.optString("key")}"
        "${it.optLong("set_aside")} things written with $name are set aside, not kept, since they may " +
            "not be yours."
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
fun recoveredLine(name: String, contact: Rec?, locale: java.util.Locale = java.util.Locale.getDefault()): Recovered? {
    val said = contact?.textOrNull("recovered") ?: return null
    val newGuardians = contact.optBoolean("recovered_new_guardians")
    val seen = contact.msOrNull("recovered_seen")?.takeIf { it > 0 && !newGuardians }
    val delay = if (contact.isNull("recovered_delay")) null else contact.optLong("recovered_delay")
    return recovered(name, said, newGuardians, seen, delay, locale)
}

/** A contact recovered by guardians, typed: as [recoveredLine] reads it by name. */
fun recoveredLine(name: String, contact: Records.Contact, locale: java.util.Locale = java.util.Locale.getDefault()): Recovered? {
    val said = contact.recovered?.ifEmpty { null } ?: return null
    val newGuardians = contact.recoveredNewGuardians == true
    val seen = contact.recoveredSeen?.takeIf { it > 0 && !newGuardians }
    return recovered(name, said, newGuardians, seen, contact.recoveredDelay, locale)
}

private fun recovered(name: String, said: String, newGuardians: Boolean, seen: Long?, delay: Long?, locale: java.util.Locale): Recovered {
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
