package network.cardinal.client

import network.cardinal.client.wire.Records

/**
 * What the phone tells its service when it wakes (`wake`) or its network
 * changes (`network-changed`), since a phone asleep runs no timers of its own
 * (`hosts.md#known-paths`). Android says these in bursts: a new network comes
 * as several callbacks, and the screen goes on many times an hour. So what is
 * noted waits a moment for the rest of its burst and is said once; nothing is
 * said more often than every [spacingMs]; and a wake is not said again within
 * [wakeEveryMs] of the last, since its checks are still fresh. A wake does all
 * that a network change does, so one noted with the other is said as a wake.
 * Times are the phone's elapsed milliseconds.
 */
class Nudges(
    private val settleMs: Long = 1_000,
    private val spacingMs: Long = 10_000,
    private val wakeEveryMs: Long = 30_000,
) {
    /** What is to be said, as its request and why. */
    data class Said(val cmd: String, val why: String)

    private var pending: Said? = null
    private var notedAt = 0L
    private var lastSent: Long? = null
    private var lastWake: Long? = null

    /** The device woke: the screen came on, Android left its idle, or the window opened. */
    fun wake(now: Long, why: String) {
        if (lastWake?.let { now - it < wakeEveryMs } == true && pending?.cmd != WAKE) return
        if (pending == null) notedAt = now
        pending = Said(WAKE, why)
    }

    /** The network changed. */
    fun networkChanged(now: Long, why: String) {
        // The first of a burst says why: what came after followed from it.
        if (pending != null) return
        notedAt = now
        pending = Said(NETWORK_CHANGED, why)
    }

    /** How long until what is noted is to be said: null if nothing is. */
    fun dueIn(now: Long): Long? {
        if (pending == null) return null
        val settled = notedAt + settleMs
        val spaced = lastSent?.let { it + spacingMs } ?: Long.MIN_VALUE
        return maxOf(0L, maxOf(settled, spaced) - now)
    }

    /** What is to be said now, if anything; it then counts as said. */
    fun take(now: Long): Said? {
        val due = dueIn(now) ?: return null
        if (due > 0) return null
        val said = pending ?: return null
        pending = null
        lastSent = now
        if (said.cmd == WAKE) lastWake = now
        return said
    }

    /** What could not be said, the service being away: it is said when the service is back. */
    fun unsaid(said: Said, now: Long) {
        lastSent = null
        if (said.cmd == WAKE) {
            lastWake = null
            wake(now, said.why)
        } else {
            networkChanged(now, said.why)
        }
    }

    companion object {
        const val WAKE = "wake"
        const val NETWORK_CHANGED = "network-changed"
    }
}

/**
 * The phone's power and network as last told to the service (`conditions`):
 * told again only when either changes, or when the service has not heard it.
 */
class Conditions {
    private var told: Pair<Boolean, Boolean>? = null

    /** Whether these are to be told: they changed, or were never told. */
    fun toTell(plugged: Boolean, metered: Boolean): Boolean = told != (plugged to metered)

    fun told(plugged: Boolean, metered: Boolean) {
        told = plugged to metered
    }

    /** The service started again, and knows nothing. */
    fun forget() {
        told = null
    }
}

/**
 * In About a person: whether their devices can be reached now, as
 * `contact-status` says, plainly. Reachable now where a session is open;
 * otherwise whether this device is looking for them, and when a path to them
 * last worked (`hosts.md#known-paths`).
 */
fun reachNowLine(s: Records.Replies.ContactStatus): String {
    val devices = s.devices
    val online = devices.filter { it.online }
    if (online.isNotEmpty()) {
        return if (online.any { it.route != Records.ContactsDevice.ROUTE_RELAY }) REACHABLE_NOW
        else "$REACHABLE_NOW, through an always-on device"
    }
    val paths = devices.mapNotNull { it.path }
    val seen = paths.mapNotNull { it.confirmedSAgo }.minOrNull()
    val looking = s.looking || paths.any { it.checking }
    val last = seen?.let { "last seen ${agoWords(it)}" }
    return when {
        looking && last != null -> "Looking for them now, $last"
        looking -> "Looking for them now"
        last != null -> last.replaceFirstChar { it.uppercase() }
        devices.isEmpty() -> "Not reached yet"
        else -> "Not reachable now"
    }
}

/** "just now", "5 minutes ago". */
fun agoWords(secs: Long): String = if (secs < 60) "just now" else "${waitWords(secs)} ago"

const val REACHABLE_NOW = "Reachable now"

/** Asked once, when there is someone who can call, and offered in Settings (D86). */
const val SLEEP_RING = "Let Cardinal Contact ring you while the phone sleeps"
const val SLEEP_RING_WHY = "Once your phone has been asleep a while, Android holds back apps like Cardinal Contact, so a " +
    "call can ring late or not at all. If you allow it, Cardinal Contact keeps running while the phone sleeps. It uses " +
    "a little more battery. You can change this in the phone's settings."
const val SLEEP_RING_ALLOW = "Allow"

/** Under Calls in Settings: whether the phone lets Cardinal run while it sleeps. */
fun sleepLine(allowed: Boolean) =
    if (allowed) "Allowed: Cardinal Contact can ring you while the phone sleeps."
    else "Not allowed: a call may not ring you while the phone sleeps."

/** What in the phone's settings keeps a call from ringing: all notifications off, or those of calls. */
enum class RingOff { EVERYTHING, CALLS, SILENT }

/**
 * From what Android says: whether notifications are allowed at all, how
 * important it holds those of calls (null before there are any), and
 * whether they have a sound. A call rings by one, and Android tells an app
 * nothing when it shows none.
 */
fun ringOffOf(allowed: Boolean, calls: Int?, sounds: Boolean): RingOff? = when {
    !allowed -> RingOff.EVERYTHING
    calls == null -> null
    calls <= 0 -> RingOff.CALLS
    calls < 3 || !sounds -> RingOff.SILENT
    else -> null
}

/** Above the chats and in Settings: that a call will not ring, and why. */
fun ringOffLine(off: RingOff) = when (off) {
    RingOff.EVERYTHING -> "This phone won't ring when someone calls you, or tell you of new messages. " +
        "Notifications are turned off for Cardinal Contact."
    RingOff.CALLS -> "This phone won't ring when someone calls you. " +
        "Notifications of calls are turned off for Cardinal Contact."
    RingOff.SILENT -> "This phone makes no sound when someone calls you. " +
        "Calls are set to silent in the phone's settings for Cardinal Contact."
}
const val RING_SETTINGS = "Open the phone's settings"

/** Under Calls in Settings, where Android does not let a call fill the screen. */
const val FULL_SCREEN_NOT_ALLOWED = "Not allowed: a call shows as a banner, not over the lock screen."
const val FULL_SCREEN_ALLOW = "Let calls fill the screen"
