package network.cardinal.client

import java.io.File
import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.DONE
import network.cardinal.client.wire.Desc
import network.cardinal.client.wire.NotAsDeclared
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import network.cardinal.client.wire.Typed
import network.cardinal.client.wire.Wire
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The typed way says to the service exactly what the way by name said, and
 * shows exactly what it showed: each request of the first piece encoded both
 * ways for the same intent, and replies captured from real services in a
 * drive (resources/replies, `DRIVE_CAPTURE`) read both ways, compared as the
 * app shows them. The readings by name are the app's own, kept whole in
 * ByName.kt.
 */
class TypedTest {
    private val person = "0cb462a511ad81e3"
    private val groupId = "5f9a87a001479485126e0c7c2b6dd8f2efbd5ffafb72960cdd48f021f9142df4"
    private val message = "00112233445566778899aabbccddeeff"

    /** How many requests' bytes this test compared. */
    private var compared = 0

    private fun same(what: String, old: Ask, new: Args<*>) {
        assertEquals(what, Api.encode(old).toHex(), Wire.encode(new).toHex())
        compared += 1
    }

    @org.junit.After
    fun said() = println("requests' bytes compared both ways: $compared")

    @Test
    fun every_request_of_the_piece_is_the_bytes_it_was() {
        for (id in listOf(person, GROUP_ID + groupId)) {
            same("messages $id", request("messages", target(id), "before" to null, "limit" to 200),
                Asks.Messages(who = aChat(id).whoRef, group = aChat(id).groupRef, limit = 200))
            same("messages before $id", request("messages", target(id), "before" to HexId(message), "limit" to 200),
                Asks.Messages(who = aChat(id).whoRef, group = aChat(id).groupRef, before = Ref.Id(message.hexBytes()!!), limit = 200))
            same("mark-read $id", request("mark-read", target(id)), Asks.MarkRead(who = aChat(id).whoRef, group = aChat(id).groupRef))
            same("say $id", request("say", target(id), "text" to "héllo 👍", "reply_to" to HexId(message), "attach" to listOf("/a/b.jpg", "c")),
                Asks.Say(who = aChat(id).whoRef, group = aChat(id).groupRef, text = "héllo 👍", replyTo = anId(message).ref, attach = listOf("/a/b.jpg", "c")))
            same("say plain $id", request("say", target(id), "text" to "x", "reply_to" to null, "attach" to emptyList<String>()),
                Asks.Say(who = aChat(id).whoRef, group = aChat(id).groupRef, text = "x", attach = emptyList()))
            same("call-start $id", request("call-start", target(id)).put("format_names", taking(true)),
                Asks.CallStart(who = aChat(id).whoRef, group = aChat(id).groupRef, formatNames = taking(true)))
        }
        same("say from the share sheet", request("say", "who" to HexId(person), "text" to "t", "attach" to listOf("f")),
            Asks.Say(who = anId(person).ref, text = "t", attach = listOf("f")))
        same("call-start voice", request("call-start", target(person)).put("format_names", taking(false)),
            Asks.CallStart(who = aChat(person).whoRef, formatNames = taking(false)))
        same("call-start group", request("call-start", "group" to HexId(groupId)), Asks.CallStart(group = anId(groupId).ref))
        same("call-start ring", request("call-start", "group" to HexId(groupId), "ring" to listOf(HexId(person), HexId("fc2e61cd63c29126"))),
            Asks.CallStart(group = anId(groupId).ref, ring = listOf(anId(person).ref, anId("fc2e61cd63c29126").ref)))
        for (video in listOf(true, false)) {
            same("call-answer $video", request("call-answer").put("format_names", taking(video)), Asks.CallAnswer(formatNames = taking(video)))
        }
        same("call-answer joining", request("call-answer").put("join", true).put("reach", false),
            Asks.CallAnswer(join = true, reach = false))
        same("call-answer in a group", request("call-answer"), Asks.CallAnswer())
        same("call-end", request("call-end"), Asks.CallEnd())
        same("call", request("call"), Asks.Call())
        same("call-media", request("call-media"), Asks.CallMedia())
        same("conversations", request("conversations"), Asks.Conversations())
        same("conversations after", request("conversations", "after" to 7L), Asks.Conversations(after = 7))
        same("groups after", request("groups", "after" to 3L), Asks.Groups(after = 3))
        same("contacts after", request("contacts", "after" to 3L), Asks.Contacts(after = 3))
        for (path in listOf("", "Documents", "People/Sam/a b.txt", "Groups/Choir")) {
            same("files $path", request("files", "path" to path), Asks.Files(path = path))
            same("files $path after", request("files", "path" to path, "after" to 100L), Asks.Files(path = path, after = 100))
        }
    }

    /**
     * Every request the app and its tests make names each argument it
     * gives (`Asks.Files(path = p)`), and none is set after: the records'
     * fields cannot be set (they are `val`), and an argument given by its
     * place alone, which two of a type could take each other's places in,
     * fails here.
     */
    @Test
    fun every_request_is_made_with_its_arguments_named() {
        val roots = listOf("src/main/java", "src/test/java", "app/src/main/java", "app/src/test/java").map(::File).filter { it.isDirectory }
        assertTrue("the sources are found from ${File(".").absolutePath}", roots.size >= 2)
        val made = Regex("""\bAsks\.([A-Z][A-Za-z0-9]*)\(""")
        var asks = 0
        val unnamed = mutableListOf<String>()
        for (f in roots.flatMap { r -> r.walk().filter { it.isFile && it.extension == "kt" && "/wire/" !in it.path }.toList() }) {
            val text = f.readText()
            for (m in made.findAll(text)) {
                asks += 1
                // The arguments, to the parenthesis that closes them.
                var depth = 1
                var i = m.range.last + 1
                var quoted = false
                val parts = mutableListOf(StringBuilder())
                while (i < text.length && depth > 0) {
                    val c = text[i]
                    when {
                        quoted -> if (c == '\\') i += 1 else if (c == '"') quoted = false
                        c == '"' -> quoted = true
                        c in "([{" -> depth += 1
                        c in ")]}" -> depth -= 1
                        c == ',' && depth == 1 -> parts += StringBuilder()
                    }
                    if (depth > 0 && !(c == ',' && depth == 1 && !quoted)) parts.last().append(c)
                    i += 1
                }
                for (a in parts.map { it.toString().trim() }.filter { it.isNotEmpty() }) {
                    if (!Regex("""^[a-z][A-Za-z0-9_]* = """).containsMatchIn(a)) unnamed += "${f.name}: Asks.${m.groupValues[1]}(… $a …)"
                }
            }
        }
        assertTrue("asks were found: $asks", asks > 40)
        assertEquals("arguments given by place, not by name", emptyList<String>(), unnamed)
    }

    /**
     * Text Java cannot encode whole, an unpaired surrogate, goes as its
     * encoder writes it ("?" in its place), as the way by name sent it:
     * measured and written by the one encoder, so the two cannot disagree.
     * It once threw where they did, and `say` took the app down. The
     * notification's Reply and the window send through [saying].
     */
    @Test
    fun text_with_a_lone_surrogate_is_sent_as_it_was() {
        assertEquals("15009802021b613f62", Wire.encode(Asks.Say(text = "a\uD800b")).toHex())
        for (text in listOf("a\uD800b", "\uDC00", "x\uD83D", "\uD83D\uDC4D\uD800", "\uDBFF\uDBFF", "\uD83D\uDC4D")) {
            for (id in listOf(person, GROUP_ID + groupId)) {
                // A notification's Reply: the conversation and the words.
                same("reply $text $id", request("say", target(id), "text" to text), saying(aChat(id), text))
                // The window: in reply to a message, with files.
                same(
                    "say $text $id",
                    request("say", target(id), "text" to text, "reply_to" to HexId(message), "attach" to listOf("/a/$text", "b")),
                    saying(aChat(id), text, anId(message), listOf("/a/$text", "b")),
                )
            }
            same("files $text", request("files", "path" to text), Asks.Files(path = text))
            same("a name typed $text", request("messages", "who" to text), Asks.Messages(who = Ref.Typed(text)))
        }
    }

    /**
     * A list's header claims as many items as it likes, and reading it makes
     * room for 256 at most before they come, as the reference does: the
     * review's reply of 256 KiB, `inspect-entry`'s `header` holding lists
     * 15 deep, each claiming as many items as there are bytes left, then
     * one too deep, is refused having taken little more than itself
     * (18.5 MB before), by both readers.
     */
    @Test
    fun a_header_claiming_many_items_reserves_room_for_few() {
        val l = 262144
        val m = java.io.ByteArrayOutputStream()
        fun varint(x: Long) {
            var v = x
            while (v and 0x7fL.inv() != 0L) {
                m.write(((v and 0x7f) or 0x80).toInt())
                v = v ushr 7
            }
            m.write(v.toInt())
        }
        fun head(type: Int, n: Long) = varint((n shl 3) or type.toLong())
        head(5, 2); varint(0); head(0, 0); varint(5)
        repeat(15) {
            head(5, 1); varint(5)
            // a header of three bytes, claiming what is left after it
            head(4, (l - (m.size() + 3)).toLong())
        }
        head(5, 1); varint(5); head(4, 1)
        m.write(ByteArray(l - m.size()))
        val msg = m.toByteArray()
        assertEquals(l, msg.size)
        // The JVM's count of what this thread allocated (com.sun.management),
        // by reflection: the tests compile against android.jar, which lacks it.
        val threads = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
        val allocated = Class.forName("com.sun.management.ThreadMXBean").getMethod("getThreadAllocatedBytes", Long::class.javaPrimitiveType)
        val me = Thread.currentThread().id
        fun taken(read: () -> Unit): Long {
            val before = allocated.invoke(threads, me) as Long
            assertThrows(Malformed::class.java) { read() }
            return (allocated.invoke(threads, me) as Long) - before
        }
        // Warmed once, so that loading classes is not counted.
        taken { Wire.reply(Asks.InspectEntry().request.reply, msg) }
        val typed = taken { Wire.reply(Asks.InspectEntry().request.reply, msg) }
        val byName = taken { Base.decode(msg) }
        println("the review's 256 KiB reply, refused: read typed in $typed bytes, by name in $byName")
        assertTrue("typed reading took $typed bytes", typed < 1_000_000)
        assertTrue("reading by name took $byName bytes", byName < 1_000_000)
    }

    @Test
    fun every_frame_is_the_bytes_it_was() {
        val packet = ByteArray(321) { it.toByte() }
        val from = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        assertArrayEquals(FramesByName.audio(packet), Frames.audio(packet))
        assertArrayEquals(FramesByName.audio(ByteArray(0)), Frames.audio(ByteArray(0)))
        for (size in 0..2) assertArrayEquals(FramesByName.other(packet, VIDEO_FORMAT_BYTES, size), Frames.other(packet, VIDEO_FORMAT_BYTES, size))
        assertArrayEquals(FramesByName.viewport(640, 360), Frames.viewport(640, 360))
        for (level in 0..2) assertArrayEquals(FramesByName.level(from, level), Frames.level(from, level))
        for (size in 1..2) assertArrayEquals(FramesByName.key(from, size), Frames.key(from, size))
        for (on in listOf(true, false)) assertArrayEquals(FramesByName.camera(on), Frames.camera(on))
        // And what comes is read alike.
        val came = listOf(
            Base.encode(Record().with(0, 1L).with(1, packet).with(3, from)),
            Base.encode(Record().with(0, 1L).with(1, packet)),
            Base.encode(Record().with(0, 2L).with(1, packet).with(2, VIDEO_FORMAT_BYTES).with(3, from).with(4, 2L)),
            Base.encode(Record().with(0, 2L).with(1, packet).with(2, VIDEO_FORMAT_BYTES).with(4, 3L)),
            Base.encode(Record().with(0, 3L).with(1, 640L).with(2, 360L).with(3, from)),
            Base.encode(Record().with(0, 3L).with(1, 0L).with(2, 360L)),
            Base.encode(Record().with(0, 5L).with(1, 1L).with(2, 0L)),
            Base.encode(Record().with(0, 6L).with(3, from).with(4, 1L)),
            Base.encode(Record().with(0, 6L).with(4, 9L)),
            Base.encode(Record().with(0, 4L).with(1, 1L).with(3, from)),
            Base.encode(Record().with(0, 7L).with(1, 1L)),
            Base.encode(Record().with(0, 99L).with(1, 1L)),
        )
        for (m in came) {
            assertEquals(Base.render(Base.decode(m)), shown(FramesByName.read(m)), shown(Frames.read(m)))
        }
    }

    private fun shown(f: Any?): String = when (f) {
        null -> "null"
        is Frames.Frame -> listOf(f.audio, f.bytes.toHex(), f.format?.toHex(), f.from?.toHex(), f.viewport, f.size, f.asked, f.key).toString()
        is FramesByName.Frame -> listOf(f.audio, f.bytes.toHex(), f.format?.toHex(), f.from?.toHex(), f.viewport, f.size, f.asked, f.key).toString()
        else -> f.toString()
    }

    /** The replies captured in drives: (request's name, request, reply). */
    private val captured: List<Triple<String, ByteArray, ByteArray>> by lazy {
        val dir = javaClass.getResource("/replies")!!.path
        java.io.File(dir).listFiles()!!.sorted().flatMap { f ->
            f.readLines().filter { it.isNotBlank() }.map { l ->
                val (n, q, r) = l.split('\t')
                Triple(n, q.hexBytes()!!, r.hexBytes()!!)
            }
        }
    }

    private val typed: Map<String, Desc<*>> = mapOf(
        "hello" to Asks.Hello().request.reply,
        "conversations" to Asks.Conversations().request.reply,
        "groups" to Asks.Groups().request.reply,
        "contacts" to Asks.Contacts().request.reply,
        "messages" to Asks.Messages().request.reply,
        "call" to Asks.Call().request.reply,
        "files" to Asks.Files().request.reply,
        "me" to Asks.Me().request.reply,
        "read-markers" to Asks.ReadMarkers().request.reply,
        "history" to Asks.History().request.reply,
        "deleted" to Asks.Deleted().request.reply,
        "router" to Asks.Router().request.reply,
        "status" to Asks.Status().request.reply,
        "bluetooth" to Asks.Bluetooth().request.reply,
        "pair-status" to Asks.PairStatus().request.reply,
        "recovery-sheet" to Asks.RecoverySheet().request.reply,
        "group-members" to Asks.GroupMembers().request.reply,
        "contact-status" to Asks.ContactStatus().request.reply,
        "hosting" to Asks.Hosting().request.reply,
        "introductions" to Asks.Introductions().request.reply,
        "group-leaving" to Asks.GroupLeaving().request.reply,
        "space-usage" to Asks.SpaceUsage().request.reply,
        "guardians" to Asks.Guardians().request.reply,
        "guarding" to Asks.Guarding().request.reply,
        "recover" to Asks.Recover().request.reply,
        "recover-finish" to Asks.RecoverFinish().request.reply,
        "clip" to Asks.Clip().request.reply,
    )

    /** The clock guardians' waits are told by, held still. */
    private val NOW = 1_764_000_000_000L

    /** People and groups as a reply's conversations and groups would give them: the names the call groups are keyed by. */
    private val them = listOf("Sam" to "0cb462a511ad81e3", "Bo" to "fc2e61cd63c29126").map { (name, id) ->
        Person(name = name, id = aChat(id), trusted = true, introductions = true, unread = 0, preview = "")
    }

    /**
     * What the app shows of a reply, read by name, as the app read it before:
     * its converters, and the glue main's AppModel, CardinalService and
     * Notices had, kept whole in ByName.kt.
     */
    private fun shownByName(name: String, r: Rec): List<Any?> = when (name) {
        // AppModel.load (main c7d55cd): what it took of `hello`.
        "hello" -> listOf(r.optInt("api") !in API_OLDEST..API, r.optInt("api"), r.optString("version"))
        "conversations" -> r.recs("conversations").map { c -> listOf(personFrom(c), talkFrom(c).copy(seen = "")) } + listOf(r.optBoolean("more"))
        "groups" -> {
            val made = r.recs("groups").map(::groupFrom)
            listOf(
                made,
                r.recs("rejoin").map(::rejoinFrom),
                groupRolesByName(r),
                r.recs("groups").map { groupTalkFrom(it).copy(seen = "") },
                (2..3).map { api -> offersWaitingByName(r, api).map(::offerFrom) },
                callGroupsByName(r, made, them),
            )
        }
        "contacts" -> listOf(
            r.recs("contacts").map { c -> contactLinesByName(r, c.optString("identity"), them) },
            trustedNamesByName(r),
            sharableByName(r),
        )
        "messages" -> listOf(
            r.recs("messages").map(::messageFrom), r.recs("messages").map(::saidFrom),
            r.optBoolean("more"), if (r.has("next")) r.getString("next") else null,
        )
        "files" -> listOf(
            r.recs("files").map(::fileFrom), placeFrom(r.optRec("place")), r.optBoolean("more"),
            r.recs("files").map(::conversationOfByName),
        )
        // AppModel.kt (main c7d55cd): myName, read-markers, versions, deletedIn.
        "me" -> listOf(r.optString("name"))
        "read-markers" -> listOf(readMarkersFrom(r))
        "history" -> listOf(versionsShown(r.recs("versions").map(::versionFrom)))
        "deleted" -> listOf(r.recs("files").map(::deletedFrom))
        "router" -> listOf(routersFrom(r))
        // AppModel.kt (main c7d55cd): load, lookForNewDevices, Notices.look; and Settings' Bluetooth, pairing.
        "status" -> {
            val pairing = r.optRec("pairing")
            listOf(
                r.isNull("identity"), r.optString("identity"), pairing?.optString("state"), pairing?.optString("code"), pairingLine(pairing),
                r.optRec("conditions")?.optBoolean("metered") == true, r.optString("retention"), syncLine(r), notSavedLine(r),
                networkFrom(r.optRec("network")), r.recs("devices").map(::deviceFrom), copiesLine(r), holderLines(r),
                routersFrom(r.optRec("router")), bluetoothFrom(r.optRec("bluetooth")), r.optRec("old")?.optString("keep").orEmpty(),
            )
        }
        "bluetooth" -> listOf(bluetoothFrom(r))
        "pair-status" -> listOf(r.optString("state"), joinedLine(r), (if (r.isNull("code")) "" else r.optString("code")), pairingLine(r))
        "recovery-sheet" -> listOf(alwaysOnFrom(r))
        // AppModel.kt, Notices.kt, CardinalService.kt (main c7d55cd): members and writers' pictures,
        // reach and neighbours, hosting, introductions, leaving, what each space keeps.
        "group-members" -> listOf(
            r.recs("members").map(::memberFrom),
            r.recs("members").filter { !it.isNull("picture") }.associate { it.optString("name") to it.optString("picture") },
        )
        "contact-status" -> listOf(reachNowLine(r), neighbourLine(r))
        "hosting" -> listOf(hostingsFrom(r))
        "introductions" -> listOf(r.recs("introductions").map(::introductionFrom))
        "group-leaving" -> listOf(leaveAskFrom(r, anId("the group"), "Choir"))
        "space-usage" -> listOf(r.recs("spaces").map(::usageFrom))
        // AppModel.kt and Guardians.kt (main c7d55cd): guardians, those guarded, a recovery here.
        "guardians" -> listOf(mineFrom(r, NOW), guardiansNowByName(r))
        "guarding" -> listOf(guardingFrom(r), nextWait(r))
        "recover" -> listOf(r.optBoolean("finished"), r.optBoolean("under_way"), recoveringFrom(r), backFrom(r), keptChangesFrom(r))
        "recover-finish" -> listOf(backFrom(r))
        // Notices.kt, Notify.kt (main c7d55cd): what another device copied.
        "clip" -> listOf(clipIsNews(r, null), clipIsNews(r, "Laptop" to "a link"), if (r.isNull("text")) null else r.optString("text"))
        "call" -> listOf(
            callEndByName(r.optRec("ended")),
            r.optRec("call")?.let(::callNowByName),
            r.optRec("call")?.let { missedCallByName(it, null) },
            r.optRec("call")?.let { missedCallByName(it, "Shown") },
        )
        else -> throw IllegalStateException(name)
    }

    /** What the app shows of a reply, read typed: by the app's own functions, which AppModel, CardinalService and Notices call. */
    private fun shownTyped(name: String, t: Typed): List<Any?> = when (t) {
        is Records.Replies.Hello -> listOf(awayFrom(t) == DIFFERENT_VERSION, t.api.toInt(), t.version)
        is Records.Replies.Conversations -> t.conversations.map { c -> listOf(personFrom(c), talkFrom(c).copy(seen = "")) } + listOf(t.more)
        is Records.Replies.Groups -> {
            val made = t.groups.map(::groupFrom)
            listOf(
                made,
                t.rejoin.orEmpty().map(::rejoinFrom),
                groupRolesFrom(t),
                t.groups.map { groupTalkFrom(it).copy(seen = "") },
                (2..3).map { api -> offersWaiting(t, api).map(::offerFrom) },
                callGroupsFrom(t, made, them),
            )
        }
        is Records.Replies.Contacts -> listOf(
            t.contacts.map { c -> contactLines(t, aChat(c.identity.toHex()), them) },
            trustedNames(t),
            sharableFrom(t),
        )
        is Records.Replies.Messages -> listOf(t.messages.map(::messageFrom), t.messages.map(::saidFrom), t.more, t.next?.toHex())
        is Records.Replies.Files -> listOf(t.files.map(::fileFrom), placeFrom(t.place), t.more, t.files.map(::conversationOf))
        is Records.Replies.Me -> listOf(t.name)
        is Records.Replies.ReadMarkers -> listOf(readMarkersFrom(t))
        is Records.Replies.History -> listOf(versionsShown(t.versions.map(::versionFrom)))
        is Records.Replies.Deleted -> listOf(t.files.map(::deletedFrom))
        is Records.Replies.Router -> listOf(routersFrom(t))
        is Records.Replies.Status -> listOf(
            t.identity == null, t.identity?.toHex().orEmpty(), t.pairing?.state, t.pairing?.code.orEmpty().takeIf { t.pairing != null },
            pairingLine(t.pairing), t.conditions.metered, t.retention, syncLine(t), notSavedLine(t), networkFrom(t.network),
            t.devices.map(::deviceFrom), copiesLine(t), holderLines(t), routersFrom(t.router), bluetoothFrom(t.bluetooth), t.old.keep,
        )
        is Records.Replies.Bluetooth -> listOf(bluetoothFrom(t))
        is Records.Replies.PairStatus -> listOf(t.state, joinedLine(t), t.code.orEmpty(), pairingLine(t))
        is Records.Replies.RecoverySheet -> listOf(alwaysOnFrom(t))
        is Records.Replies.GroupMembers -> listOf(t.members.map(::memberFrom), writersPictures(t))
        is Records.Replies.ContactStatus -> listOf(reachNowLine(t), neighbourLine(t))
        is Records.Replies.Hosting -> listOf(hostingsFrom(t))
        is Records.Replies.Introductions -> listOf(t.introductions.map(::introductionFrom))
        is Records.Replies.GroupLeaving -> listOf(leaveAskFrom(t, "Choir"))
        is Records.Replies.SpaceUsage -> listOf(t.spaces.map(::usageFrom))
        is Records.Replies.Guardians -> listOf(mineFrom(t, NOW), guardiansNowFrom(t))
        is Records.Replies.Guarding -> listOf(guardingFrom(t), nextWait(t))
        is Records.Replies.Recover -> listOf(t.finished == true, t.underWay, recoveringFrom(t), backFrom(t), keptChangesFrom(t.keptChanges))
        is Records.Replies.RecoverFinish -> listOf(backFrom(t))
        is Records.Replies.Clip -> listOf(clipIsNews(t, null), clipIsNews(t, "Laptop" to "a link"), t.text)
        is Records.Replies.Call -> listOf(
            callEndFrom(t.ended),
            t.call?.let(::callNowFrom),
            t.call?.let { missedCallFrom(it, null) },
            t.call?.let { missedCallFrom(it, "Shown") },
        )
        else -> throw IllegalStateException(name)
    }

    @Test
    fun every_captured_reply_shows_what_it_showed() {
        assertTrue("replies were captured", captured.size > 100)
        val counts = sortedMapOf<String, Int>()
        val later = sortedMapOf<String, Int>()
        for ((name, _, reply) in captured) {
            // Those whose answers the app does not read (devices, conflicts …) are kept for when it does.
            val desc = typed[name] ?: run { later.merge(name, 1, Int::plus); null } ?: continue
            val old = runCatching { Api.reply(Ask(name), reply) }
            val new = runCatching { Wire.reply(desc, reply) }
            if (old.isFailure || new.isFailure) {
                assertEquals("$name: both fail alike", old.exceptionOrNull()?.message, new.exceptionOrNull()?.message)
                continue
            }
            assertEquals("$name ${reply.toHex().take(60)}", shownByName(name, old.getOrThrow()), shownTyped(name, new.getOrThrow()))
            counts.merge(name, 1, Int::plus)
            seen(new.getOrThrow())
        }
        println("replies compared: $counts")
        println("replies the app does not read, or of requests not typed: $later")
        println("optional fields seen present/absent in them:")
        for ((k, v) in fields) println("  $k ${v.first}/${v.second}")
        // Fields a reply may leave out, there in replies of real services
        // (scripts/capture_states.py brings about the states that have them).
        val present = listOf(
            "conversations reply.next", "contacts reply.next", "groups reply.next", "files reply.next", "messages reply.next",
            "conversation.picture", "contact.picture", "call.picture", "voice.picture",
            "group.moved", "group.ended", "group.was", "message.reply_to", "message.read_by",
        )
        assertEquals("never present in a reply", emptyList<String>(), present.filter { (fields[it]?.first ?: 0) == 0 })
        // The cases that matter most were there: a call under way and none, a group's and a person's.
        assertTrue(captured.any { it.first == "call" && Wire.reply(Asks.Call().request.reply, it.third).call?.state == "live" })
        assertTrue(captured.any { it.first == "call" && Wire.reply(Asks.Call().request.reply, it.third).call?.state == "ringing" })
        assertTrue(captured.any { it.first == "call" && Wire.reply(Asks.Call().request.reply, it.third).call == null })
        assertTrue(captured.any { it.first == "call" && Wire.reply(Asks.Call().request.reply, it.third).call?.group != null })
    }

    /** Each optional field of every record read, present and absent: how often. */
    private val fields = sortedMapOf<String, Pair<Int, Int>>()

    private fun seen(t: Typed) {
        val v = t.wireValues()
        t.wireDesc.fields.forEachIndexed { i, f ->
            if (f.optional) {
                val k = "${t.wireDesc.name}.${f.name}"
                val (p, a) = fields[k] ?: (0 to 0)
                fields[k] = if (v[i] != null) p + 1 to a else p to a + 1
            }
            when (val x = v[i]) {
                is Typed -> seen(x)
                is List<*> -> x.forEach { if (it is Typed) seen(it) }
            }
        }
    }

    /**
     * Pages asked and put together alike: by position, an item too large
     * for a message on its own passed over, from the same replies.
     */
    @Test
    fun pages_are_asked_and_put_together_alike() {
        val one = captured.first { it.first == "conversations" && Base.decodeRecord(it.third).let { r -> (r[2] as List<*>).isNotEmpty() } }
        val item = (Base.decodeRecord(one.third)[2] as List<*>)[0] as Record
        val all = (0 until 7).map { i -> Record(java.util.TreeMap(item.fields)).with(5, "Name $i") }
        // Two to a page, the fourth (at 3) too large for a message.
        fun answer(asked: ByteArray): ByteArray {
            val after = (Base.decodeRecord(asked)[1] as Long?) ?: 0L
            if (after == 3L) return Base.encode(Record().with(0, 4L).with(1, "too large").with(2, 3L))
            // The page that would hold it stops before it.
            val n = if (after == 2L) 1 else 2
            val page = all.drop(after.toInt()).take(n)
            val r = Record().with(0, 0L).with(2, page).with(3, after + n < all.size)
            if (after + n < all.size) r.with(4, after + n)
            return Base.encode(r)
        }
        val askedOld = mutableListOf<String>()
        val old = LinkByName.paged(request("conversations")) { q ->
            val m = Api.encode(q)
            askedOld += m.toHex()
            Api.reply(q, answer(m))
        }
        val askedNew = mutableListOf<String>()
        val new = Wire.paged(Asks.Conversations(), ServiceLink.MAX_PAGES) { q ->
            val m = Wire.encode(q)
            askedNew += m.toHex()
            Wire.reply(q, answer(m))
        }
        assertEquals(askedOld, askedNew)
        assertEquals(old.recs("conversations").map(::personFrom), new.conversations.map(::personFrom))
        assertEquals(6, new.conversations.size)
    }

    /**
     * A reply that cannot be read is said so in words naming the request
     * (as the Windows window says it), a [ServiceError] the window shows,
     * typed and by name alike: never an IOException, which the window
     * takes for the service being away ("Starting Cardinal").
     */
    @Test
    fun a_reply_that_cannot_be_read_is_said_so() {
        val notOne = mapOf(
            "trailing bytes" to "0d000000",
            "invalid utf-8" to "150008010bff",
            "non-minimal varint" to "0d008000",
            "unexpected end" to "0d00",
            "length exceeds input" to "1500",
            "reserved type" to "0d0006",
        )
        for ((rule, hex) in notOne) {
            val typed = assertThrows(UnreadableReply::class.java) { ServiceLink.replyTo(Asks.CallEnd(), hex.hexBytes()!!) }
            assertEquals("The answer to call-end was not one record ($rule).", typed.message)
            val byName = assertThrows(UnreadableReply::class.java) { LinkByName.replyTo(request("call-end"), hex.hexBytes()!!) }
            assertEquals("The answer to call-end was not one record ($rule).", byName.message)
        }
        // One record, but not what a reply is: its status is not key 0, or not a number.
        for (hex in listOf("0d0100", "0d0003", "05")) {
            for (e in listOf(
                assertThrows(UnreadableReply::class.java) { ServiceLink.replyTo(Asks.CallEnd(), hex.hexBytes()!!) },
                assertThrows(UnreadableReply::class.java) { LinkByName.replyTo(request("call-end"), hex.hexBytes()!!) },
            )) {
                assertEquals("The answer to call-end could not be read: a reply's key 0 is its status.", e.message)
            }
        }
        // Not as the request's reply is declared: what it always has missing.
        val e = assertThrows(UnreadableReply::class.java) { ServiceLink.replyTo(Asks.Call(), "1500000205".hexBytes()!!) }
        assertTrue(e.message!!, e.message!!.startsWith("The answer to call could not be read: call: "))
        assertTrue(e is ServiceError && e !is java.io.IOException)
        // What it said, it said.
        assertEquals("no call", assertThrows(ServiceError::class.java) {
            ServiceLink.replyTo(Asks.CallEnd(), Base.encode(Record().with(0, 1L).with(1, "no call")))
        }.message)
    }

    @Test
    fun what_is_not_as_declared_is_refused() {
        val reply = Asks.Call().request.reply
        // A required field missing.
        val noState = Base.encode(Record().with(0, 0L).with(2, Record().with(3, ByteArray(16)).with(5, "Sam").with(12, ByteArray(8))))
        assertThrows(NotAsDeclared::class.java) { Wire.reply(reply, noState) }
        // A field of another type, and bytes of the wrong length.
        assertThrows(NotAsDeclared::class.java) {
            Wire.reply(reply, Base.encode(Record().with(0, 0L).with(2, Record().with(3, ByteArray(16)).with(5, 1L).with(10, "live").with(12, ByteArray(8)))))
        }
        assertThrows(NotAsDeclared::class.java) {
            Wire.reply(reply, Base.encode(Record().with(0, 0L).with(2, Record().with(3, ByteArray(15)).with(5, "Sam").with(10, "live").with(12, ByteArray(8)))))
        }
        // A number not declared is passed over; why on success too.
        val ok = Wire.reply(
            reply,
            Base.encode(Record().with(0, 0L).with(1, "fine").with(2, Record().with(3, ByteArray(16)).with(5, "Sam").with(10, "live").with(12, ByteArray(8)).with(99, listOf(1L, "x")))),
        )
        assertEquals("live", ok.call!!.state)
        // Not the base encoding at all is Malformed, as before.
        assertThrows(Malformed::class.java) { Wire.reply(reply, byteArrayOf(0x2d, 0, 0)) }
        // A no is the service's error, with where; with no words, its status's name.
        val no = assertThrows(ServiceError::class.java) {
            Wire.reply(reply, Base.encode(Record().with(0, 4L).with(1, "").with(2, 3L).with(3, byteArrayOf(1, 2))))
        }
        assertEquals(listOf("too large", 4L, 3L, anId("0102")), listOf(no.message, no.status, no.at, no.id))
        // What the app would send that the tables refuse is refused before it goes.
        assertThrows(IllegalArgumentException::class.java) { Wire.encode(Asks.Files(after = 1L shl 60)) }
        assertThrows(IllegalArgumentException::class.java) { Frames.level(byteArrayOf(1), 1) }
        // Written, it is the record the tables number.
        val m = Asks.Messages(who = Ref.Typed("Sam"), before = Ref.Id(ByteArray(16)), limit = 5)
        assertEquals("{0: 34, 1: \"Sam\", 3: h'${"00".repeat(16)}', 4: 5}", Base.render(Base.decode(Wire.encode(m))))
    }

    /**
     * A refusal is read as strictly as the reference reads one: its why is
     * always there, and text, and `at` and `id` are of their types, or the
     * reply is not as declared (an [UnreadableReply] through the link),
     * typed and by name alike. With no words, it is called by its status's
     * name, or, for a status this build has no name for, "failed", as the
     * crate's `Failed::words` says it.
     */
    @Test
    fun a_refusal_is_read_strictly_and_worded_as_the_crate_words_it() {
        fun error(vararg fields: Pair<Long, Any>) = Base.encode(Record().with(0, 1L).also { r -> fields.forEach { r[it.first] = it.second } })
        val mistyped = listOf(
            "error: why is always sent, and is not there" to error(),
            "error: why should be text" to error(1L to 7L),
            "error: at should be a uint" to error(1L to "x", 2L to "two"),
            "error: id should be bytes" to error(1L to "x", 3L to "ab"),
            "error: why is always sent, and is not there" to error(2L to 3L),
        )
        for ((why, msg) in mistyped) {
            assertEquals(why, assertThrows(NotAsDeclared::class.java) { Wire.reply(DONE, msg) }.message)
            for (e in listOf(
                assertThrows(UnreadableReply::class.java) { ServiceLink.replyTo(Asks.CallEnd(), msg) },
                assertThrows(UnreadableReply::class.java) { LinkByName.replyTo(request("call-end"), msg) },
            )) {
                assertEquals("The answer to call-end could not be read: $why.", e.message)
            }
        }
        // Words, as they came; none, the status's name; a later status's, "failed".
        val worded = listOf(
            Triple(1L, "no such folder", "no such folder"),
            Triple(1L, "", "failed"),
            Triple(3L, "", "unknown request"),
            Triple(5L, "", "needs words"),
            Triple(7L, "", "failed"),
            Triple(99L, "", "failed"),
            Triple(99L, "a later service's words", "a later service's words"),
        )
        for ((status, why, shown) in worded) {
            val msg = Base.encode(Record().with(0, status).with(1, why))
            for (e in listOf(
                assertThrows(ServiceError::class.java) { ServiceLink.replyTo(Asks.CallEnd(), msg) },
                assertThrows(ServiceError::class.java) { LinkByName.replyTo(request("call-end"), msg) },
            )) {
                assertEquals(listOf(shown, status), listOf(e.message, e.status))
                assertTrue(e !is UnreadableReply)
            }
        }
        // What the program says when it will not is read alike.
        assertEquals("failed", assertThrows(ServiceError::class.java) {
            Api.said("--clear", Base.encode(Record().with(0, 1L).with(1, "")))
        }.message)
        assertThrows(NotAsDeclared::class.java) { Api.said("--clear", Base.encode(Record().with(0, 1L))) }
    }

    /**
     * What the window says in place of everything, from `hello` (AppModel's
     * own [awayFrom]): an interface it does not speak, or a service older
     * than any whose replies these records read, "Update the service", as
     * Daniel decided on 2026-11-26; a service of 0.1.27 or later, nothing.
     */
    @Test
    fun a_service_older_than_the_records_is_told_to_update() {
        fun hello(api: Long, version: String) =
            Wire.reply(Asks.Hello().request.reply, Base.encode(Record().with(0, 0L).with(2, api).with(3, version)))
        assertEquals(null, awayFrom(hello(2, "0.1.27")))
        assertEquals(null, awayFrom(hello(3, "0.1.28")))
        assertEquals(null, awayFrom(hello(3, "0.2.0-rc1")))
        // Node simplify's own (D105): interface 4.
        assertEquals(null, awayFrom(hello(4, "0.1.29")))
        for (old in listOf("0.1.26", "0.1.18", "0.1.27-rc1", "v0.1.27", "0.1", "")) {
            assertEquals(old, UPDATE_THE_SERVICE, awayFrom(hello(3, old)))
        }
        assertTrue(UPDATE_THE_SERVICE.endsWith("Update the service."))
        for (api in listOf(0L, 1L, 5L, 1L shl 40)) {
            assertEquals("api $api", DIFFERENT_VERSION, awayFrom(hello(api, "0.1.27")))
            assertEquals("api $api", DIFFERENT_VERSION, awayFrom(hello(api, "0.1.26")))
        }
        // The 0.1.27 services' own hello, captured.
        val real = Wire.reply(Asks.Hello().request.reply, "1d000002100333302e312e3237".hexBytes()!!)
        assertEquals(2L to "0.1.27", real.api to real.version)
        assertEquals(null, awayFrom(real))
    }

    /**
     * The statuses, the largest message and the oldest service are the
     * export's; a version is read as the crate's `new_enough` reads it.
     */
    @Test
    fun what_every_message_shares_is_the_exports() {
        assertEquals(listOf(0L, 1L, 2L, 3L, 4L, 5L, 6L), listOf(Api.OK, Api.FAILED, Api.MALFORMED, Api.UNKNOWN, Api.TOO_LARGE, Api.NEEDS_WORDS, Api.NEEDS_FOR))
        assertEquals(262144, Wire.MAX_MESSAGE)
        assertEquals(Wire.MAX_MESSAGE, Api.MAX_MESSAGE)
        assertEquals("0.1.27", Records.MIN_SERVICE)
        val newEnough = listOf("0.1.27", "0.1.28", "0.1.28-rc1", "0.2.0", "1.0.0", "0.1.100", "18446744073709551615.0.0")
        val older = listOf(
            "0.1.26", "0.1.9", "0.0.99", "0.1.27-rc1", "0.1.27-rc.1", "0.1.27-0",
        )
        val unreadable = listOf(
            "0.1", "", "x.1.27", "v0.1.27", "0.1.27.0", "00.1.27", "0.01.27", "0.1.027", "0.1.27-", "0.1.27-rc..1",
            "0.1.27-rc_1", "0.1.27+build", " 0.1.27", "0.1.27 ", "0.1.-27", "0.1.2x", "1.0", "18446744073709551616.0.0",
        )
        for (v in newEnough) assertTrue("$v is new enough", Wire.newEnough(v))
        for (v in older + unreadable) assertFalse("$v is not new enough", Wire.newEnough(v))
    }

    @Test
    fun a_record_that_holds_itself_is_read() {
        // inspection's value: values in a value (9 `t`, 10 `v`, 5 `items`, 4 `inner`).
        val leaf = Record().with(9, "text").with(10, "leaf")
        val nested = Record().with(9, "list").with(5, listOf(leaf, Record().with(9, "box").with(4, leaf)))
        val holder = object : Desc<Typed>("holder", "2:x:@value", object : network.cardinal.client.wire.Maker() {
            override fun make(id: Int, v: Array<Any?>): Typed = v[0] as Typed
        }, 0) {}
        val got = Wire.reply(holder, Base.encode(Record().with(0, 0L).with(2, nested))) as Records.Value
        assertEquals(2, got.items!!.size)
        assertEquals("leaf", (got.items!![1].inner!!.v as network.cardinal.client.wire.Scalar.Text).text)
        assertEquals("""{items: [{t: "text", v: "leaf"}, {inner: {t: "text", v: "leaf"}, t: "box"}], t: "list"}""", got.toString())
        // One missing what it always has is refused, however deep.
        val bad = Record().with(9, "list").with(5, listOf(Record().with(10, "no t")))
        assertThrows(NotAsDeclared::class.java) { Wire.reply(holder, Base.encode(Record().with(0, 0L).with(2, bad))) }
    }
}
