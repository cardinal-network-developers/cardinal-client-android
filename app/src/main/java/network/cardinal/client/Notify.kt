package network.cardinal.client

/*
 * What the phone says of new messages, decided apart from Android so that it
 * can be tested: which conversations to notify of, with which lines, and
 * which notifications to take away. `Notices` puts it on the screen.
 */

/** One message, as a notification shows it. */
data class Said(
    val id: String,
    val mine: Boolean,
    val text: String,
    val time: Long?,
    /** Who wrote it, in a group. */
    val from: String? = null,
)

/** A message with no words says what came with it instead. */
fun saidFrom(m: Rec): Said {
    var text = m.optString("text")
    if (text.isBlank()) {
        val files = m.optList("attachments")
        val first = files?.optRec(0)
        text = when {
            first == null -> ""
            first.optString("type").startsWith("image/") -> "Photo"
            else -> first.optString("name")
        }
        if (files != null && files.length() > 1) text += " and ${files.length() - 1} more"
    }
    return Said(
        id = m.getString("id"),
        mine = m.optBoolean("mine"),
        text = text,
        time = if (m.isNull("time")) null else m.optLong("time"),
        from = if (m.isNull("from") || m.optBoolean("mine")) null else m.optString("from"),
    )
}

/**
 * One conversation, as `conversations` or `groups` lists it: [seen] changes
 * whenever something in it does, so that a conversation the same as last
 * time is not asked for its messages again.
 */
data class Talk(
    val id: String,
    val name: String,
    val group: Boolean,
    val unread: Int,
    val picture: String?,
    val seen: String,
)

fun talkFrom(c: Rec) = Talk(
    id = c.getString("id"),
    name = c.getString("name"),
    group = false,
    unread = c.optInt("unread"),
    picture = if (c.isNull("picture")) null else c.optString("picture"),
    seen = "${c.optInt("unread")}|${c.optRec("last")}",
)

fun groupTalkFrom(g: Rec) = Talk(
    id = GROUP_ID + g.getString("group"),
    name = g.getString("name"),
    group = true,
    unread = g.optInt("unread"),
    picture = null,
    seen = "${g.optInt("unread")}|${g.optRec("last")}",
)

/** The most lines one notification shows: the newest. */
const val NOTICE_LINES = 8

/**
 * The messages not yet read, as the service counts them: the last [unread]
 * from others. The service moves a read marker, so those after it are the
 * newest of theirs.
 */
fun unreadOf(messages: List<Said>, unread: Int): List<Said> =
    if (unread <= 0) emptyList() else messages.filter { !it.mine }.takeLast(unread)

/**
 * What a notification shows: from the first unread message on, with this
 * person's own after it, such as a reply sent from the notification.
 */
fun noticeLines(messages: List<Said>, unread: Int): List<Said> {
    val first = unreadOf(messages, unread).firstOrNull() ?: return emptyList()
    return messages.drop(messages.indexOf(first)).takeLast(NOTICE_LINES)
}

/** What is shown, to tell whether a notification would change. */
fun shownAs(lines: List<Said>): List<String> = lines.map { "${it.id}:${it.text}" }

sealed interface Notice {
    /** No notification for it: take away any there is. */
    data object Cancel : Notice

    /** Leave it as it is. */
    data object Leave : Notice

    /** Show these lines, with a sound and a banner where [alert]. */
    data class Show(val lines: List<Said>, val alert: Boolean) : Notice
}

/** What to do with a conversation's notification, and which messages count as told of after. */
data class Decision(val notice: Notice, val notified: Set<String>)

/**
 * Decides for one conversation. A message is told of once: [notified] holds
 * the unread ones already told of, kept across restarts. Never told of: this
 * person's own, from any of their devices; anything in the conversation open
 * on the screen; and what was there before the phone started telling
 * ([priming], or older than [primedAt]: messages that come in while a new
 * device catches up). [showing] is what the notification there now shows,
 * or null where there is none; [force] shows it again even unchanged, as
 * Android needs after a reply typed in it.
 */
fun decide(
    unread: Int,
    messages: List<Said>,
    notified: Set<String>,
    primedAt: Long,
    open: Boolean = false,
    priming: Boolean = false,
    showing: List<String>? = null,
    force: Boolean = false,
): Decision {
    val waiting = unreadOf(messages, unread)
    if (waiting.isEmpty()) return Decision(Notice.Cancel, emptySet())
    // Whatever happens now, every unread message has been told of, shown in
    // the open conversation, or was there before: none is told of again.
    val told = waiting.map { it.id }.toSet()
    if (open) return Decision(Notice.Cancel, told)
    val lines = noticeLines(messages, unread)
    val fresh = waiting.filter { it.id !in notified && (it.time ?: Long.MAX_VALUE) >= primedAt }
    val notice = when {
        priming -> Notice.Leave
        fresh.isNotEmpty() -> Notice.Show(lines, alert = true)
        showing != null && (force || showing != shownAs(lines)) -> Notice.Show(lines, alert = false)
        else -> Notice.Leave
    }
    return Decision(notice, told)
}

/** What a call that rang here and was not answered says. */
fun missedCallLine(name: String) = "Missed call from $name"

/**
 * What a ring that was not answered says, from its `call`: between two,
 * [missedCallLine]; in a group, from whoever called where the service says,
 * or else in the group, [shown] as it is shown.
 */
fun missedRingLine(call: Rec, shown: String): String {
    if (call.isNull("group") || call.optString("group").isEmpty()) return missedCallLine(shown)
    val caller = call.optRec("caller")?.takeIf { !it.optBoolean("you") }?.optString("name")?.ifEmpty { null }
    return if (caller != null) "Missed group call from $caller" else "Missed group call in $shown"
}

/** What a copy from another of the person's devices is told of as: where, and its start. */
fun clipTold(from: String, text: String): Pair<String, String> {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val first = lines.firstOrNull() ?: ""
    var preview = first.take(80)
    if (first.length > 80 || lines.size > 1) preview += "…"
    return "Copied on $from" to preview
}

/**
 * Whether a copy is to be told of: one made on another device, as the
 * service says (`clip`, from 0.1.18), and not told of already.
 */
fun clipIsNews(clip: Rec?, told: Pair<String, String>?): Pair<String, String>? {
    if (clip == null || clip.isNull("text") || !clip.has("here") || clip.optBoolean("here", true)) return null
    val now = clip.optString("from") to clip.optString("text")
    return if (now == told) null else now
}

/**
 * Whether the service says call [id] ended by being answered or declined on
 * another of this person's devices, or declined here by declining its group
 * while it rang (`group-decline`): `ended` in its `call` reply, with that
 * call's [endedId] and [how]. Then it was not missed here.
 */
fun takenElsewhere(id: String, endedId: String?, how: String?): Boolean =
    endedId == id && (how == "answered_elsewhere" || how == "declined_elsewhere" || how == "declined")

/** The channel a message is told of on: the alerting one unless the person asked for quiet. */
fun messagesChannel(quiet: Boolean) = if (quiet) Notices.QUIET else Notices.CHANNEL

/**
 * Whether a message told of turns the screen on: only one that alerts, not
 * told of quietly, with the screen off.
 */
fun wakesScreen(alert: Boolean, quiet: Boolean, interactive: Boolean) = alert && !quiet && !interactive

const val QUIET_MESSAGES = "Quiet message notifications"
const val QUIET_MESSAGES_WHY = "New messages are shown without sound, vibration or a banner, and do not turn the screen on."

/** What the lock screen says in place of a message, where the phone hides what it says. */
const val NEW_MESSAGE = "New message"
const val MISSED_CALL = "Missed call"
