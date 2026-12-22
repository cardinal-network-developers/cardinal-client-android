package network.cardinal.client

import network.cardinal.client.wire.Asks

/*
 * The app's readings by name of what the typed records' first piece reads
 * (`conversations`, `groups`, `contacts`, `messages`, `call`, `files`, and
 * `call-media`'s frames), kept whole as they were, for the tests: the unit
 * tests written against them run on them unchanged, and `TypedTest` holds
 * the typed readings to these, on the same bytes. They go when the named
 * tree does (app/src/main/java/network/cardinal/client/wire/README.md). What
 * they make is the app's model as it is now, its ids as bytes.
 */

private fun objects(a: Items?): List<Rec> =
    if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optRec(it) }

private fun Rec.textOrNull(key: String): String? = if (isNull(key)) null else optString(key).ifEmpty { null }

/** What a group in `groups` says of how it moved on, or ended. */
private fun movedFrom(it: Rec) = Moved(
    it.optString("by").ifEmpty { "Its owner" },
    if (it.isNull("at")) null else it.optLong("at"),
    changeFrom(it),
    it.textOrNull("device"),
)

// Model.kt
/**
 * A group offered. Where the service says the person must be asked first,
 * joining takes their answer: with it, or without it.
 */
fun offerFrom(o: Rec): Waiting {
    // As main had it, its answers now the app's typed requests.
    val group = anId(o.getString("group")).ref
    val name = o.getString("name")
    val reach = reachFrom(o.optRec("reach"))
    val lines = mutableListOf("${o.getString("from")} added you to $name.")
    val no = Answer("No thanks", network.cardinal.client.wire.Asks.GroupDecline(group = group))
    if (!reach.ask) return Waiting(lines, listOf(Answer("Join", network.cardinal.client.wire.Asks.GroupJoin(group = group)), no))
    lines += notConnected(reach.who, reach.what, name)
    return Waiting(
        lines,
        listOf(
            Answer(JOIN_SHARING, network.cardinal.client.wire.Asks.GroupJoin(group = group, reach = true)),
            Answer(JOIN_NOT_SHARING, network.cardinal.client.wire.Asks.GroupJoin(group = group, reach = false)),
            no,
        ),
    )
}

// Model.kt
/** How two people met, in the words `clients.md` gives. */
fun metLine(met: Rec?): String {
    if (met == null) return ""
    val by = if (met.isNull("by")) null else met.optString("by")
    val group = if (met.isNull("group")) null else met.optString("group")
    return when (met.optString("how")) {
        "their invitation" -> "You used their invitation"
        "your invitation" -> "They used your invitation"
        "introduced" -> if (group != null) "$by introduced you in $group" else "$by introduced you"
        else -> "They came to your front door"
    }
}

// Model.kt
fun groupFrom(g: Rec): Person {
    val last = g.optRec("last")
    val preview = when {
        last == null -> "No messages yet"
        last.optBoolean("mine") -> "You: " + last.optString("text")
        else -> last.optString("from") + ": " + last.optString("text")
    }
    return Person(
        name = g.getString("name"),
        id = ConversationId.of(anId(g.getString("group"))),
        trusted = true,
        introductions = g.optBoolean("introductions", true),
        unread = g.optInt("unread"),
        preview = preview,
        members = g.optInt("members"),
        admin = g.optBoolean("admin"),
        lastTime = last?.let { if (it.isNull("time")) null else it.getLong("time") },
        reach = reachFrom(g.optRec("reach")),
        moves = movesFrom(g),
        // The 2 line's (Told.kt, Suites.kt), as the typed reading takes them.
        trust = GroupTrust(
            frozen = g.recs("frozen").map { FrozenShown(anId(it.getString("id")), it.optString("name"), it.optBoolean("owner"), it.texts("added")) },
            refused = g.optLong("refused"),
            movedByFrozen = g.optBoolean("moved_by_frozen"),
            movedBy = if (g.optBoolean("moved_by_frozen")) g.optRec("moved")?.textOrNull("by") else null,
            carriedBy = g.textOrNull("carried_by"),
            askedTakeOn = g.texts("asked_take_on_ids").zip(g.texts("asked_take_on")).map { (id, n) -> anId(id) to n },
            notAdded = g.texts("not_added").mapIndexed { i, n -> n to g.texts("not_added_ids").getOrNull(i)?.let(::anId) },
        ),
        suite = g.longOrNull("suite"),
        moveTo = g.longOrNull("move_to"),
        introduceUnasked = if (g.has("introduce_unasked")) g.optBoolean("introduce_unasked") else null,
    )
}

// Model.kt
fun placeFrom(p: Rec?) = Place(
    kind = p?.optString("kind").orEmpty(),
    who = p?.takeIf { !it.isNull("who") }?.optString("who")?.let(::anId),
    name = p?.takeIf { !it.isNull("name") }?.optString("name"),
    group = p?.takeIf { !it.isNull("group") }?.optString("group")?.let(::anId),
)

// Model.kt
fun personFrom(c: Rec): Person {
    val last = c.optRec("last")
    val preview = when {
        last == null -> "No messages yet"
        last.optBoolean("mine") -> "You: " + last.optString("text")
        else -> last.optString("text")
    }
    return Person(
        name = c.getString("name"),
        id = ConversationId.with(anId(c.getString("id"))),
        trusted = c.optBoolean("trusted"),
        introductions = c.optBoolean("introductions"),
        unread = c.optInt("unread"),
        connected = c.optBoolean("connected"),
        relayed = c.optBoolean("relayed"),
        nearby = c.optBoolean("nearby"),
        reach = reachFrom(c.optRec("reach")),
        reachSaid = c.optRec("reach") != null,
        preview = preview,
        lastTime = last?.let { if (it.isNull("time")) null else it.getLong("time") },
        own = !c.has("own") || c.optBoolean("own", true),
        suggested = if (c.isNull("suggested")) null else c.optString("suggested"),
        picture = if (c.isNull("picture")) null else c.optString("picture"),
        untrusted = c.textOrNull("untrusted"),
        mark = untrustedMark(c.optBoolean("frozen"), c.optBoolean("contested")),
    )
}

// Model.kt
fun messageFrom(m: Rec) = Message(
    id = anId(m.getString("id")),
    mine = m.optBoolean("mine"),
    text = m.optString("text"),
    time = if (m.isNull("time")) null else m.getLong("time"),
    state = if (m.isNull("state")) null else m.getString("state"),
    replyTo = if (m.isNull("reply_to")) null else anId(m.getString("reply_to")),
    edited = m.optBoolean("edited"),
    from = if (m.isNull("from") || m.optBoolean("mine")) null else m.optString("from"),
    reactions = m.optList("reactions")?.let { list ->
        (0 until list.length()).map { i ->
            val r = list.getRec(i)
            Reactions(r.getString("text"), r.optInt("count", 1), r.optBoolean("mine"))
        }
    } ?: emptyList(),
    files = m.optList("attachments")?.let { list ->
        (0 until list.length()).map { i ->
            val a = list.getRec(i)
            Attached(
                a.getString("name"),
                if (a.isNull("size")) null else a.getLong("size"),
                i,
                anId(m.getString("id")),
                a.optString("type"),
            )
        }
    } ?: emptyList(),
    carried = m.optBoolean("carried"),
    unconfirmed = m.optBoolean("unconfirmed"),
    notTheirs = m.optBoolean("not_theirs"),
    author = m.textOrNull("author")?.let(::anId),
)

// Model.kt
fun fileFrom(f: Rec) = FileEntry(
    name = f.getString("name"),
    folder = f.optBoolean("folder"),
    size = if (f.isNull("size")) null else f.getLong("size"),
    time = if (f.isNull("time")) null else f.getLong("time"),
    category = f.optBoolean("category"),
    who = if (f.has("who") && !f.isNull("who")) anId(f.getString("who")) else null,
    group = if (f.has("group") && !f.isNull("group")) anId(f.getString("group")) else null,
    addedBy = if (f.has("added_by") && !f.isNull("added_by")) f.getString("added_by") else null,
)

// Model.kt
/** The voices of a call, by the voice a frame's `from` says, as hex. */
fun voicesFrom(call: Rec): Map<Id, CallVoice> = call.recs("voices").mapNotNull { v ->
    val voice = v.optString("voice").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
    anId(voice) to CallVoice(
        v.optString("name"),
        if (v.isNull("picture")) null else v.optString("picture").takeIf { it.isNotEmpty() },
        v.optBoolean("contact"),
        v.optBoolean("you"),
    )
}.toMap()

// Leaving.kt
fun rejoinFrom(r: Rec) = Rejoin(anId(r.optString("group")), r.optString("name"), r.optInt("members"))

// CallGroups.kt
fun lastCallFrom(r: Rec?): LastCall? = r?.let {
    LastCall(it.optString("how"), if (it.isNull("at")) null else it.optLong("at"), it.optString("name"))
}

// Succession.kt
fun movesFrom(g: Rec) = Moves(
    was = g.textOrNull("was")?.let(::anId),
    ended = g.textOrNull("ended"),
    heldBack = g.optLong("held_back"),
    notPosted = g.optLong("not_posted"),
    moved = g.optRec("moved")?.let(::movedFrom),
    didNotStand = strings(g.optList("did_not_stand")).map(::anId),
    didNotStandChanges = objects(g.optList("did_not_stand_changes")).map(::changeFrom),
    confirm = strings(g.optList("confirm")).map(::anId),
    toConfirm = objects(g.optList("to_confirm")).mapNotNull { c ->
        c.textOrNull("group")?.let { MoveToConfirm(anId(it), c.textOrNull("to")?.let(::anId), movedFrom(c)) }
    },
    fell = objects(g.optList("did_not_stand_changes")).filter { it.optBoolean("lost") && it.textOrNull("device") != null }
        .map {
            val c = changeFrom(it)
            val waits = it.optBoolean("waits")
            Fallen(
                fellLine(it.optString("device").trim(), c, g.getString("name"), waits),
                waits,
                if (!waits && c.handedTo != null) it.textOrNull("to")?.let(::anId) else null,
            )
        },
)

// Notify.kt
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
        id = anId(m.getString("id")),
        mine = m.optBoolean("mine"),
        text = text,
        time = if (m.isNull("time")) null else m.optLong("time"),
        from = if (m.isNull("from") || m.optBoolean("mine")) null else m.optString("from"),
    )
}

// Notify.kt
fun talkFrom(c: Rec) = Talk(
    id = ConversationId.with(anId(c.getString("id"))),
    name = c.getString("name"),
    unread = c.optInt("unread"),
    picture = if (c.isNull("picture")) null else c.optString("picture"),
    seen = "${c.optInt("unread")}|${c.optRec("last")}",
)

// Notify.kt
fun groupTalkFrom(g: Rec) = Talk(
    id = ConversationId.of(anId(g.getString("group"))),
    name = g.getString("name"),
    unread = g.optInt("unread"),
    picture = null,
    seen = "${g.optInt("unread")}|${g.optRec("last")}",
)

// Notify.kt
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

// CallControls.kt
/** Whether a list of formats a call names (as hex ids) has `format`. */
fun names(formats: Items?, format: String): Boolean =
    formats != null && (0 until formats.length()).any { formats.optString(it) == format }

// CallControls.kt
/**
 * Whether the other side of a call between two takes video (`call`'s
 * `they_take`), and so is sent this person's camera; from a service without
 * `they_take`, what the answer took (`taken`).
 */
fun theyTakeVideo(theyTake: Items?, taken: Items?): Boolean = names(theyTake ?: taken, VIDEO_FORMAT_ID)

/** A call's frames (`call-media`) by name, as the app wrote and read them before the typed records. */
object FramesByName {
    private fun spec(name: String) = Api.streams.getValue("call-media").first { it.name == name }
    private val audio = spec("audio")
    private val other = spec("frame")
    private val audioBytes = audio.arg("audio")!!.n
    private val audioFrom = audio.arg("from")!!.n
    private val otherBytes = other.arg("frame")!!.n
    private val otherFormat = other.arg("format")!!.n
    private val otherFrom = other.arg("from")!!.n
    private val otherSize = other.arg("size")!!.n
    private val view = spec("viewport")
    private val viewWidth = view.arg("width")!!.n
    private val viewHeight = view.arg("height")!!.n
    private val viewFrom = view.arg("from")!!.n
    private val level = spec("level")
    private val levelLevel = level.arg("level")!!.n
    private val levelFrom = level.arg("from")!!.n
    private val asked = spec("asked")
    private val askedSmall = asked.arg("small")!!.n
    private val askedLarge = asked.arg("large")!!.n
    private val key = spec("key")
    private val keyFrom = key.arg("from")!!.n
    private val keySize = key.arg("size")!!.n
    private val cam = spec("camera")
    private val camOn = cam.arg("camera")!!.n

    /**
     * A frame that came: audio, of another format, or a receiver's viewport
     * (`basics/video.md`), from whom in a group. In a group a picture has its
     * `size` (1 small, 2 large); the service says which sizes are `asked` of
     * this person's camera, and asks for a `key` picture of a size.
     */
    class Frame(
        val audio: Boolean,
        val bytes: ByteArray,
        val format: ByteArray?,
        val from: ByteArray?,
        val viewport: Pair<Int, Int>? = null,
        val size: Int = 0,
        val asked: Pair<Boolean, Boolean>? = null,
        val key: Int = 0,
    )

    fun audio(packet: ByteArray): ByteArray = Base.encode(Record().with(0, audio.n).with(audioBytes, packet))

    /** A picture's packet; in a group, of its size. */
    fun other(packet: ByteArray, format: ByteArray, size: Int = 0): ByteArray {
        val r = Record().with(0, other.n).with(otherBytes, packet).with(otherFormat, format)
        if (size > 0) r.with(otherSize, size.toLong())
        return Base.encode(r)
    }

    /** The shape of the area this window shows their video in. */
    fun viewport(width: Int, height: Int): ByteArray =
        Base.encode(Record().with(0, view.n).with(viewWidth, width.toLong()).with(viewHeight, height.toLong()))

    /** The level this window asks of a sender in a group: 0 none, 1 small, 2 large. */
    fun level(from: ByteArray, level: Int): ByteArray =
        Base.encode(Record().with(0, this.level.n).with(levelLevel, level.toLong()).with(levelFrom, from))

    /** A key picture of `size` asked of a sender. */
    fun key(from: ByteArray, size: Int): ByteArray =
        Base.encode(Record().with(0, key.n).with(keyFrom, from).with(keySize, size.toLong()))

    /**
     * Whether this person's camera is on (`basics/video.md#cameras`): said
     * when the connection opens and whenever it changes. A service from
     * before it lets it go.
     */
    fun camera(on: Boolean): ByteArray = Base.encode(Record().with(0, cam.n).with(camOn, on))

    private fun bool(v: Any?) = v == true || v == 1L

    /** A frame off the wire; null for one this client does not know. */
    fun read(message: ByteArray): Frame? {
        val r = Base.decodeRecord(message)
        return when (r[0]) {
            audio.n -> (r[audioBytes] as? ByteArray)?.let { Frame(true, it, null, r[audioFrom] as? ByteArray) }
            other.n -> (r[otherBytes] as? ByteArray)?.let {
                val size = (r[otherSize] as? Long)?.takeIf { s -> s in 1..2 }?.toInt() ?: 0
                Frame(false, it, r[otherFormat] as? ByteArray, r[otherFrom] as? ByteArray, size = size)
            }
            view.n -> {
                val w = (r[viewWidth] as? Long)?.takeIf { it in 1..65535 }
                val h = (r[viewHeight] as? Long)?.takeIf { it in 1..65535 }
                if (w != null && h != null) {
                    Frame(false, ByteArray(0), null, r[viewFrom] as? ByteArray, w.toInt() to h.toInt())
                } else {
                    null
                }
            }
            asked.n -> Frame(false, ByteArray(0), null, null, asked = bool(r[askedSmall]) to bool(r[askedLarge]))
            key.n -> (r[keySize] as? Long)?.takeIf { it in 1..2 }?.let {
                Frame(false, ByteArray(0), null, r[keyFrom] as? ByteArray, key = it.toInt())
            }
            else -> null
        }
    }
}

// AppModel.kt (main c7d55cd): messagesPage and loadChat's paging, kept whole.
/** The most messages too large to show passed over for one page. */
private const val MOST_PASSED_OVER = 20

/**
 * A page of a conversation, back from the message `before` names, or
 * from the newest. A message too large for a reply on its own (error 4,
 * saying which) is passed over, and the page before it is shown.
 */
private suspend fun messagesPageByName(id: String, before: HexId?, ask: suspend (Ask) -> Rec): Rec {
    var from = before
    var skipped = 0
    while (true) {
        try {
            return ask(request("messages", target(id), "before" to from, "limit" to MESSAGES_PAGE))
        } catch (e: ServiceError) {
            val past = e.id
            if (e.status != Api.TOO_LARGE || past == null || skipped >= MOST_PASSED_OVER) throw e
            from = HexId(past.hex)
            skipped += 1
        }
    }
}

/** What loadChat showed of a conversation, [pages] back from the newest, and whether there were earlier ones. */
suspend fun messagesBackByName(id: String, pages: Int, ask: suspend (Ask) -> Rec): Pair<List<Message>, Boolean> {
    // A page at a time back from the newest, as many as the person went back.
    var page = messagesPageByName(id, null, ask)
    var all = page.recs("messages").map(::messageFrom)
    var n = 1
    while (n < pages && page.optBoolean("more") && page.has("next")) {
        page = messagesPageByName(id, HexId(page.getString("next")), ask)
        all = page.recs("messages").map(::messageFrom) + all
        n += 1
    }
    return all.distinctBy { it.id } to page.optBoolean("more")
}

// AppModel.kt (main c7d55cd): what loadCall, camerasFrom and groupCallFrom
// read of `call`, kept whole, into what the app now reads it into.
fun callEndByName(ended: Rec?): CallEnd? =
    ended?.let { CallEnd(anId(it.optString("id")), it.optString("how"), it.optString("name", "They")) }

fun callNowByName(call: Rec): CallNow {
    val callInGroup = !call.isNull("group")
    val voices = call.recs("voices")
    val caller = call.optRec("caller")?.takeIf { !it.optBoolean("you") }
    return CallNow(
        name = call.getString("name"),
        id = anId(call.optString("id")),
        picture = if (call.isNull("picture")) null else call.optString("picture"),
        state = call.getString("state"),
        seconds = call.optLong("seconds"),
        inGroup = callInGroup,
        who = if (callInGroup) null else anId(call.optString("who")),
        group = if (callInGroup) anId(call.optString("group")) else null,
        people = if (call.isNull("people")) null else call.optInt("people"),
        voices = voicesFrom(call),
        offersVideo = names(call.optList("offered"), VIDEO_FORMAT_ID),
        theyTakeVideo = theyTakeVideo(call.optList("they_take"), call.optList("taken")),
        camerasSaid = if (callInGroup) voices.any { it.has("camera") } else call.has("camera"),
        camerasOn = if (callInGroup) {
            voices.filter { it.optBoolean("camera") }.mapNotNullTo(LinkedHashSet()) { it.optString("voice").ifEmpty { null }?.let(::anId) }
        } else {
            if (call.optBoolean("camera")) setOf(Cameras.THEM) else emptySet()
        },
        onTheCall = voices.mapNotNull { it.optString("identity").ifEmpty { null }?.let(::anId) }.toSet(),
        admins = call.recs("admins").mapNotNull { if (it.optBoolean("you")) "you" else it.optString("name").ifEmpty { null } },
        forCall = call.optBoolean("for_call"),
        callerId = caller?.optString("id")?.let(::anId),
        callerName = caller?.optString("name")?.ifEmpty { null },
        callerPicture = caller?.takeIf { !it.isNull("picture") }?.optString("picture")?.ifEmpty { null },
        joins = call.optBoolean("joins"),
        reach = reachFrom(call.optRec("reach")),
        // Notices.kt
        conversation = aChat(if (call.isNull("group")) call.optString("who") else GROUP_ID + call.optString("group")),
    )
}

// Notices.kt (main c7d55cd): missed, what its notice says.
fun missedCallByName(call: Rec, shown: String?): MissedCall {
    val conversation = aChat(if (call.isNull("group")) call.optString("who") else GROUP_ID + call.optString("group"))
    val name = call.optString("name").ifEmpty { "someone" }
    val picture = if (call.isNull("picture")) null else call.optString("picture")
    return MissedCall(conversation, missedRingLine(call, shown ?: name), picture)
}

// AppModel.kt (main c7d55cd): loadCalls, the group calls and what their members are asked for.
fun callGroupsByName(groups: Rec, made: List<Person>, them: List<Person>): List<Pair<CallGroup, String>> {
    val names = them.joinToString("\u0000") { it.id.key + "=" + it.name }.hashCode()
    val out = mutableListOf<Pair<CallGroup, String>>()
    for (g in groups.recs("groups").filter { it.optBoolean("for_call") }) {
        val id = anId(g.getString("group"))
        out += CallGroup(
            id, g.optString("name"), lastCallFrom(g.optRec("last_call")),
            person = made.firstOrNull { it.group == id }, role = g.optString("role"),
        ) to "${g.optInt("members")}/$names"
    }
    for (o in groups.recs("offers").filter { it.optBoolean("for_call") }) {
        val id = anId(o.getString("group"))
        out += CallGroup(
            id, o.optString("name"), lastCallFrom(o.optRec("last_call")),
            offer = offerFrom(o), from = o.optString("from"),
        ) to "${o.optInt("members")}/$names"
    }
    return out
}

// AppModel.kt (main c7d55cd): load's groupRoles and the offers that wait.
fun groupRolesByName(groups: Rec): Map<Id, String> = groups.recs("groups").associate { anId(it.getString("group")) to it.optString("role") }

fun offersWaitingByName(groups: Rec): List<Rec> =
    groups.recs("offers").filter { !it.optBoolean("for_call") }

// AppModel.kt (main c7d55cd): loadChat's lines of a person, trustedContacts, sharable.
fun contactLinesByName(contacts: Rec, id: String, people: List<Person>): Triple<String, Recovered?, String?> {
    val all = contacts.optList("contacts")
    val theirs = all?.let { a -> (0 until a.length()).map { a.getRec(it) } }
        ?.firstOrNull { it.optString("identity") == id }
    return Triple(
        metLine(theirs?.optRec("met")),
        recoveredLine(people.firstOrNull { it.id.key == id }?.name ?: theirs?.optString("name") ?: "", theirs),
        unreadableLine(theirs),
    )
}

fun trustedNamesByName(contacts: Rec): List<String> {
    val all = contacts.optList("contacts") ?: Items(emptyList())
    return (0 until all.length()).map { all.getRec(it) }
        .filter { it.optBoolean("trusted") && !it.optBoolean("refused") }
        .map { it.optString("name") }
}

fun sharableByName(contacts: Rec): List<Triple<String, Id, String>> {
    val all = contacts.optList("contacts") ?: return emptyList()
    return (0 until all.length()).map { all.getRec(it) }
        .filter { !it.optBoolean("refused") }
        .map { Triple(it.getString("name"), anId(it.getString("identity")), it.optString("category", "People")) } // glossary: ok (the People folder)
        .sortedWith(compareBy({ it.third }, { it.first.lowercase() }))
}

// AppModel.kt (main c7d55cd): sharedFolder, whose a folder in a category is.
fun conversationOfByName(f: Rec): ConversationId? =
    (if (f.isNull("group")) f.optString("who") else GROUP_ID + f.optString("group")).ifEmpty { null }?.let(::aChat)

// Model.kt (main c7d55cd): what joining or sharing said to tell, read-markers, a version, a deleted file.
/** What the service's answer to joining or sharing says to tell the person, or nothing. */
fun waitsFor(reply: Rec, group: String): String? =
    if (reply.optBoolean("waiting")) waitingLine(reply.optString("name").ifEmpty { group }) else null

fun readMarkersFrom(reply: Rec?): Boolean? =
    if (reply == null || !reply.has("on") || reply.isNull("on")) null else reply.optBoolean("on", true)

fun versionFrom(v: Rec) = FileVersion(
    version = v.getLong("version"),
    current = v.optBoolean("current"),
    device = v.optString("device"),
    time = if (v.isNull("time")) null else v.getLong("time"),
    size = if (v.isNull("size")) null else v.getLong("size"),
    here = if (v.isNull("here")) true else v.optBoolean("here"),
    by = v.takeIf { !it.isNull("by") }?.optString("by")?.takeIf { it.isNotEmpty() },
)

fun deletedFrom(d: Rec) = DeletedFile(
    id = anId(d.optString("id")),
    name = d.getString("name"),
    folder = d.optBoolean("folder"),
    time = if (d.isNull("time")) null else d.getLong("time"),
    by = d.takeIf { !it.isNull("by") }?.optString("by")?.takeIf { it.isNotEmpty() },
    mine = d.optBoolean("mine"),
    size = if (d.isNull("size")) null else d.getLong("size"),
)

// Model.kt (main c7d55cd): what the window reads of `status`, `bluetooth`, `pair-status`
// and `recovery-sheet`, kept whole.
fun alwaysOnFrom(sheet: Rec): List<AlwaysOn> {
    val hosts = sheet.optList("hosts") ?: return emptyList()
    return (0 until hosts.length()).map { hosts.getRec(it) }
        .map { AlwaysOn(it.optString("name"), anId(it.optString("key"))) }
}

fun notSavedLine(status: Rec): String? {
    val all = status.optLong("not_saved")
    val undone = minOf(status.optLong("not_saved_undone"), all)
    val kept = when (val n = all - undone) {
        0L -> null
        1L -> "1 change in your Cardinal Dev folder could not be saved. It is still on this device."
        else -> "$n changes in your Cardinal Dev folder could not be saved. They are still on this device."
    }
    val gone = when (undone) {
        0L -> null
        1L -> "1 deletion or choice between two versions could not be saved, and is undone: that file is as it was."
        else -> "$undone deletions or choices between two versions could not be saved, and are undone: " +
            "those files are as they were."
    }
    return listOfNotNull(kept, gone).takeIf { it.isNotEmpty() }?.joinToString(" ")
}

fun holderLines(status: Rec): List<String> {
    val holders = status.optRec("copies")?.optList("holders") ?: return emptyList()
    return (0 until holders.length()).mapNotNull { i ->
        val h = holders.getRec(i)
        if (h.optBoolean("counted")) return@mapNotNull null
        val what = when (h.optString("state")) {
            "copying" -> "still copying"
            "missing" -> "missing pieces"
            "unconfirmed" -> when (val n = h.optLong("missed")) {
                0L -> "has not answered yet"
                1L -> "has not answered its last check"
                else -> "has not answered its last $n checks"
            }
            else -> return@mapNotNull null
        }
        "${h.optString("name").ifEmpty { "A device" }}: $what"
    }
}

fun deviceFrom(d: Rec): Device {
    val note = when {
        d.optBoolean("this") -> "This device"
        d.optString("power") == "admin" || d.optString("power") == "root" -> "Manages your other devices"
        else -> "One of your devices"
    }
    return Device(
        d.optString("name", "?"), note, d.optBoolean("this") || d.optBoolean("online"), anId(d.optString("key")), unreadableLine(d),
        oldSoftware = d.optBoolean("old_software"),
    )
}

fun syncLine(status: Rec): String {
    val files = status.optRec("progress")?.optInt("files_pending") ?: 0
    return when {
        files == 1 -> "Fetching 1 file"
        files > 1 -> "Fetching $files files"
        status.optBoolean("pending_changes") -> "Saving your changes"
        else -> "Up to date"
    }
}

fun copiesLine(status: Rec): String {
    return when (val n = status.optRec("copies")?.optInt("count") ?: 0) {
        0 -> "No copies of your files have been checked yet"
        1 -> "Your files older than an hour are on one device"
        else -> "Your files older than an hour are on $n devices"
    }
}

fun networkFrom(n: Rec?): Network {
    if (n == null) return Network()
    return Network(
        known = n.optBoolean("known"),
        router = if (n.isNull("router")) null else n.optString("router"),
        name = if (n.isNull("name")) null else n.optString("name"),
        answered = n.optBoolean("answered"),
        mine = n.optBoolean("mine"),
        ask = n.optBoolean("ask"),
        routers = n.optBoolean("routers"),
    )
}

fun routersFrom(r: Rec?): Routers =
    if (r == null) Routers() else Routers(r.optBoolean("on"), r.optBoolean("this_device"), r.optBoolean("everywhere"))

fun bluetoothFrom(b: Rec?): BluetoothState {
    if (b == null) return BluetoothState()
    val text = { k: String -> if (b.isNull(k)) null else b.optString(k).ifBlank { null } }
    return BluetoothState(
        mode = b.optString("mode", "off"),
        on = b.optBoolean("on"),
        available = if (b.isNull("available")) null else b.optBoolean("available"),
        whyNot = text("why_not"),
        error = text("error"),
        tooOld = b.optBoolean("too_old"),
    )
}

fun pairingLine(p: Rec?): String? {
    if (p == null) return null
    val text = { k: String -> if (p.isNull(k)) null else p.optString(k).ifBlank { null } }
    val by = text("admin")?.let { " $it is adding it." } ?: ""
    return when (p.optString("state")) {
        "joining", "joined" -> when (text("power")) {
            "admin" -> "This device will be able to manage your other devices: add and remove them.$by"
            "device" -> "This device will join as one of your devices. It cannot add or remove others.$by"
            else -> by.trim().ifEmpty { null }
        }
        "failed" -> text("error")?.let { "Adding this device did not finish. ${sentence(it)}" }
            ?: "Adding this device did not finish."
        else -> null
    }
}

fun joinedLine(p: Rec?): String? = when (p?.takeIf { it.optString("state") == "joined" }?.optString("power")) {
    "admin" -> "This device joined. It can manage your other devices."
    "device" -> "This device joined as one of your devices."
    else -> null
}

// Model.kt, Hosting.kt, Wake.kt, Leaving.kt (main c7d55cd): what the window reads of a
// contact, its status, `hosting`, `introductions`, `group-members`, `group-leaving`,
// `space-usage`, kept whole (stillSeesFrom and introductionFrom make the app's Answer,
// now typed, as the window's do).
fun stillSeesFrom(who: String, reply: Rec): Waiting? {
    val reach = reply.optList("reach") ?: return null
    val groups = (0 until reach.length()).map { reach.getRec(it) }
    if (groups.isEmpty()) return null
    val names = groups.joinToString(", ") { it.optString("name") }
    val stop = groups.map { Answer(STOP_SHARING_THERE, Asks.GroupReach(group = anId(it.getString("group")).ref, share = false)) }
    return Waiting(
        listOf("$who is in $names and can still see your always-on device's address there."),
        listOf(stop.first().copy(then = stop.drop(1)), Answer(KEEP_SHARING, null)),
        refusing = true,
    )
}

fun introductionFrom(i: Rec): Waiting {
    val meet = i.optString("kind") == "meet"
    val from = i.getString("from")
    val name = i.getString("name")
    var line = if (meet && i.optBoolean("contact")) {
        val claim = name.trim().ifEmpty { null } ?: i.textOrNull("self_given")?.trim()?.let(::quoted) ?: "Someone"
        val called = i.textOrNull("contact_name")?.trim()
        val contact = when {
            called != null && i.has("contact_own") && !i.optBoolean("contact_own") -> "This is your contact ${quoted(called)}."
            called != null -> "This is your contact $called."
            else -> "They are your contact already."
        }
        "$from says $claim wants to reach you again. $contact"
    } else {
        introductionSays(from, meet, name, i.textOrNull("self_given"))
    }
    val note = if (i.isNull("note")) "" else i.optString("note")
    if (note.isNotBlank()) line += " “$note”"
    val id = anId(i.getString("id")).ref
    return Waiting(
        listOfNotNull(line, sameNameByName(i.recs("same_name"))),
        listOf(
            Answer(if (meet && i.optBoolean("contact")) "Meet again" else if (meet) "Meet" else "Connect", Asks.IntroductionAccept(id = id)),
            Answer("No thanks", Asks.IntroductionDecline(id = id)),
        ),
    )
}

fun memberFrom(m: Rec) = Member(
    role = m.optString("role", "member"),
    takenOut = m.optBoolean("taken_out"),
    picture = if (m.isNull("picture")) null else m.optString("picture"),
    name = m.getString("name"),
    shown = if (m.isNull("shown")) null else m.optString("shown"),
    you = m.optBoolean("you"),
    contact = m.optBoolean("contact"),
    admin = m.optString("role") in setOf("owner", "admin"),
    left = m.optBoolean("left"),
    id = anId(m.optString("id")),
    reach = m.optString("reach").ifEmpty { null },
    through = m.optString("through").ifEmpty { null },
    reachesYou = if (m.has("reaches_you")) m.optBoolean("reaches_you") else null,
    sameName = sameNameByName(m.recs("same_name")),
    untrusted = memberUntrusted(m.optBoolean("frozen"), m.optBoolean("contested"), m.textOrNull("untrusted")),
    own = if (m.has("own")) m.optBoolean("own") else null,
    suggested = m.textOrNull("suggested"),
    publicName = m.textOrNull("public_name"),
)

/** The same-name warning, read by name, as [sameNameLine] reads it typed (no whose: the members' reading knows none). */
fun sameNameByName(same: List<Rec>): String? {
    val seen = mutableSetOf<String>()
    val said = mutableListOf<String>()
    for (s in same) {
        if (!seen.add(s.optString("identity"))) continue
        val n = s.optString("name")
        said += when (s.optString("source")) {
            "self-given", "passed-on" -> quoted(n)
            "past-self-given" -> "${quoted(n)}, as they called themselves before"
            else -> n
        }
    }
    return if (said.isEmpty()) null else "Same name as ${andList(said)}"
}

fun usageFrom(u: Rec) = SpaceUsage(
    space = anId(u.optString("space")),
    name = if (u.optString("kind") == "journal") YOUR_JOURNAL else u.optString("name").ifEmpty { "A space" },
    live = u.optLong("live_bytes"),
    history = u.optLong("history_bytes"),
    log = u.optLong("log_bytes"),
)

fun hostableFrom(r: Rec) = Hostable(
    name = r.optString("name"),
    outside = r.optBoolean("outside"),
    sees = r.optString("sees"),
    services = r.texts("services"),
)

private fun Rec.longOrNull(key: String): Long? = if (isNull(key)) null else optLong(key)

fun hostedFrom(it: Rec) = Hosted(
    who = anId(it.optString("who")),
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
    endedBy = if (it.isNull("ended_by")) null else it.optString("ended_by").ifEmpty { null }?.let(::anId),
    declined = it.optBoolean("declined"),
    after = if (it.isNull("after")) null else it.optString("after").ifEmpty { null }?.let(::anId),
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

fun neighbourLine(s: Rec): String? {
    val devices = s.recs("devices")
    if (devices.none { it.has("neighbour") }) return null
    return if (devices.any { it.optBoolean("neighbour") }) NEIGHBOUR else NOT_NEIGHBOUR
}

fun reachNowLine(s: Rec): String {
    val devices = s.recs("devices")
    val online = devices.filter { it.optBoolean("online") }
    if (online.isNotEmpty()) {
        return if (online.any { it.optString("route") != "relay" }) REACHABLE_NOW
        else "$REACHABLE_NOW, through an always-on device"
    }
    val paths = devices.mapNotNull { it.optRec("path") }
    val seen = paths.filter { it.has("confirmed_s_ago") }.minOfOrNull { it.optLong("confirmed_s_ago") }
    val looking = s.optBoolean("looking") || paths.any { it.optBoolean("checking") }
    val last = seen?.let { "last seen ${agoWords(it)}" }
    return when {
        looking && last != null -> "Looking for them now, $last"
        looking -> "Looking for them now"
        last != null -> last.replaceFirstChar { it.uppercase() }
        devices.isEmpty() -> "Not reached yet"
        else -> "Not reachable now"
    }
}

fun leaveAskFrom(r: Rec, fallbackGroup: Id, fallbackName: String) = LeaveAsk(
    group = r.optString("group").ifEmpty { null }?.let(::anId) ?: fallbackGroup,
    name = r.optString("name").ifEmpty { fallbackName },
    admins = r.texts("admins"),
    chooseAdmin = r.optBoolean("choose_admin"),
    relayedFor = r.recs("relayed_for").map {
        RelayedFor(it.optString("a"), anId(it.optString("a_id")), it.optString("b"), anId(it.optString("b_id")))
    },
)

// Guardianship.kt, Succession.kt (main c7d55cd): what the window reads of `guardians`,
// `guarding`, `recover` and what follows a recovery, kept whole.
private fun Rec.msOrNull(key: String): Long? = if (has(key) && !isNull(key)) optLong(key) else null

/** What main's Guardians.kt took of `guardians` for asking and choosing them. */
fun guardiansNowByName(now: Rec) = GuardiansNow(
    strings(now.optList("asked")), strings(now.optList("ready")), strings(now.optList("names")), now.optLong("guardians"),
    now.optString("delay_text").ifEmpty { waitWords(now.optLong("delay")) },
)

private fun Rec.waitText(): String = textOrNull("delay_text") ?: waitWords(optLong("delay"))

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

fun nextWait(reply: Rec): Long? {
    val now = reply.optLong("now_ms")
    return objects(reply.optList("guarding")).flatMap { g ->
        (objects(g.optList("recoveries")) + objects(g.optList("changes")))
            .mapNotNull { it.msOrNull("confirm_from_ms") }
    }.filter { it > now }.minOrNull()?.let { it - now }
}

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

fun backFrom(v: Rec): Back = Back(
    words = v.optString("words").split(Regex("\\s+")).filter { it.isNotEmpty() },
    pairAgain = objects(v.optList("pair_again")).map {
        PairAgain(it.textOrNull("name") ?: "A device whose name is not remembered", anId(it.optString("key")))
    },
    setAside = objects(v.optList("lost_devices")).filter { it.optLong("set_aside") > 0 }.map {
        val name = it.textOrNull("name") ?: "the device ${it.optString("key")}"
        setAsideLine(it.optLong("set_aside"), name)
    },
)

fun keptChangesFrom(r: Rec): List<KeptChange> = objects(r.optList("kept_changes")).mapNotNull { c ->
    val to = c.textOrNull("to") ?: return@mapNotNull null
    KeptChange(
        to = anId(to),
        group = c.optString("name").ifEmpty { "A group" },
        moved = movedFrom(c),
        undo = c.optString("undo"),
        canUndo = c.optBoolean("can_undo") && c.isNull("undone"),
        undone = !c.isNull("undone"),
    )
}

// Guardianship.kt (main c7d55cd): a contact recovered by guardians, read by name.
fun recoveredLine(name: String, contact: Rec?, locale: java.util.Locale = java.util.Locale.getDefault()): Recovered? {
    val said = contact?.textOrNull("recovered") ?: return null
    val newGuardians = contact.optBoolean("recovered_new_guardians")
    val seen = contact.msOrNull("recovered_seen")?.takeIf { it > 0 && !newGuardians }
    val delay = if (contact.isNull("recovered_delay")) null else contact.optLong("recovered_delay")
    return recovered(name, said, newGuardians, seen, delay, locale)
}

// Notify.kt, Model.kt (main c7d55cd): `clip`, and what the program says of its data.
fun clipIsNews(clip: Rec?, told: Pair<String, String>?): Pair<String, String>? {
    if (clip == null || clip.isNull("text") || !clip.has("here") || clip.optBoolean("here", true)) return null
    val now = clip.optString("from") to clip.optString("text")
    return if (now == told) null else now
}

fun storeFrom(s: Rec): Store {
    val holds = s.optRec("holds") ?: Rec()
    return Store(
        kind = s.optString("store"),
        writtenBy = s.optString("written_by"),
        refusal = s.optString("refusal"),
        identity = holds.optBoolean("identity"),
        spaces = holds.optLong("spaces"),
        bytes = holds.optLong("bytes") + holds.optLong("unsaved_bytes"),
        local = holds.optLong("local"),
    )
}

// Model.kt, Succession.kt (main c7d55cd): the rest of the readers by name, which only
// the readers above and the tests use now.
fun target(id: String): Pair<String, Any?> =
    if (id.startsWith(GROUP_ID)) "group" to HexId(id.removePrefix(GROUP_ID)) else "who" to HexId(id)

fun reachFrom(r: Rec?): Reach {
    if (r == null) return Reach()
    fun names(key: String): List<String> =
        r.optList(key)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    return Reach(
        shared = r.optBoolean("shared"), ask = r.optBoolean("ask"), who = names("who"), what = names("what"),
        added = names("added"), waiting = r.optBoolean("waiting"), saidNo = r.optBoolean("said_no"), named = names("named"),
    )
}

fun unreadableLine(r: Rec?): String? {
    if (r == null || !r.has("unreadable") || r.isNull("unreadable")) return null
    val said = r.optRec("unreadable")?.let { if (it.isNull("says")) "" else it.optString("says") } ?: r.optString("unreadable")
    return said.trim().ifEmpty { null }
}

internal fun strings(a: Items?): List<String> =
    if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }

fun changeFrom(c: Rec) = GroupChange(
    takenOut = strings(c.optList("taken_out")),
    roles = objects(c.optList("roles")).map {
        RoleChange(it.optString("name"), it.optString("from"), it.optString("to"))
    },
    lost = c.optBoolean("lost") && c.textOrNull("device") != null,
    fresh = c.optBoolean("fresh"),
    handedTo = c.textOrNull("handed_to"),
)
