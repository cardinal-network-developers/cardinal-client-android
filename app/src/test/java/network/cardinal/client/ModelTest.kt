package network.cardinal.client

import network.cardinal.client.wire.Asks

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The same words as every other client. */
class ModelTest {
    @Test
    fun anInvitationReadsBackWholeFromItsQrCode() {
        val code = "cardinal:" + "abcdefghijklmnopqrstuvwxyz234567".repeat(7)
        val qr = Qr.of(code)
        val scale = 3
        val side = qr.side * scale
        val pixels = IntArray(side * side) { i ->
            val x = i % side / scale - Qr.QUIET
            val y = i / side / scale - Qr.QUIET
            if (x in 0 until qr.width && y in 0 until qr.width && qr.isDark(x, y)) 0xff000000.toInt() else -1
        }
        val source = com.google.zxing.RGBLuminanceSource(side, side, pixels)
        val bitmap = com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))
        assertEquals(code, com.google.zxing.qrcode.QRCodeReader().decode(bitmap).text)
        assertEquals("Show QR code", qrButton(false))
        assertEquals("Hide QR code", qrButton(true))
    }

    @Test
    fun aMessageSaysWhatIsKnownOfIt() {
        assertEquals("Waiting for Ben", stateWord("waiting", "Ben"))
        assertEquals("Sent", stateWord("sent", "Ben"))
        assertEquals("Read", stateWord("read", "Ben"))
    }

    @Test
    fun aChangedMessageAndAReplySayWhatTheyAre() {
        val m = Message(anId("1"), true, "lunch?", null, "read", edited = true)
        assertEquals("Edited · Read", messageLine(m, "Ben"))
        assertEquals("Replying to you: lunch?", replyingTo(m, "Ben"))
        val long = Message(anId("2"), false, "x".repeat(70), null, null)
        assertEquals("Replying to Ben: " + "x".repeat(60) + "…", replyingTo(long, "Ben"))
        assertEquals("Replying to a message that was deleted", replyingTo(null, "Ben"))
        val r = messageFrom(
            fixture(JSONObject().put("id", "3").put("text", "hi").put("reply_to", "1").put("edited", true)
                .put("reactions", org.json.JSONArray().put(JSONObject().put("text", "👍").put("count", 2).put("mine", true)))),
        )
        assertEquals(anId("1"), r.replyTo)
        assertEquals(listOf(Reactions("👍", 2, true)), r.reactions)
    }

    @Test
    fun aPersonSaysHowTheyAreReached() {
        val off = Person("Ben", aChat("1"), true, true, 0, "")
        assertEquals("Not connected right now", off.connection)
        assertEquals("Connected directly", off.copy(connected = true).connection)
        assertEquals("Connected through an always-on device", off.copy(connected = true, relayed = true).connection)
    }

    @Test
    fun nobodyIsToldATechnicalWord() {
        val hostsOnly = Person("Ben", aChat("1"), false, true, 0, "")
        for (word in listOf("host", "key", "session", "token", "identity")) {
            assertFalse(presenceLine(hostsOnly).lowercase().contains(word))
        }
        assertEquals("Not connected", presenceLine(hostsOnly))
        assertEquals("Online", presenceLine(hostsOnly.copy(connected = true)))
    }

    @Test
    fun sizes() {
        assertEquals("12 bytes", sizeWord(12))
        assertEquals("2.4 MB", sizeWord(2_400_000))
        assertEquals("6.2 GB", sizeWord(6_203_355_136))
    }

    @Test
    fun syncSaysWhatIsGoingOn() {
        assertEquals("Up to date", syncLine(fixture(JSONObject())))
        assertEquals("Saving your changes", syncLine(fixture(JSONObject().put("pending_changes", true))))
        val fetching = fixture(JSONObject().put("progress", JSONObject().put("files_pending", 3)))
        assertEquals("Fetching 3 files", syncLine(fetching))
    }

    @Test
    fun aPersonFromTheService() {
        val c = fixture(JSONObject()
            .put("name", "ana")
            .put("id", "1")
            .put("trusted", true)
            .put("unread", 2)
            .put("last", JSONObject().put("mine", true).put("text", "hello")))
        val p = personFrom(c)
        assertEquals("A", p.initial)
        assertEquals("You: hello", p.preview)
        assertEquals(2, p.unread)
    }

    @Test
    fun aGroupFromTheService() {
        val g = groupFrom(
            fixture(JSONObject().put("group", "ab12").put("name", "Family").put("members", 3).put("admin", true)
                .put("unread", 1)
                .put("last", JSONObject().put("mine", false).put("from", "Bo").put("text", "hi").put("time", 5))),
        )
        assertEquals(aChat("g:ab12"), g.id)
        assertEquals("3 people", presenceLine(g))
        assertEquals("Bo: hi", g.preview)
        assertEquals("group" to HexId("ab12"), target(g.id.key))
        assertEquals("who" to HexId("1234"), target("1234"))
        // Someone who has left is still listed by the service, and not shown.
        val members = listOf(
            memberFrom(fixture(JSONObject().put("name", "Bo").put("contact", true).put("role", "member").put("left", true))),
            memberFrom(fixture(JSONObject().put("name", "You").put("you", true).put("role", "owner"))),
        )
        assertEquals(listOf("You"), membersShown(members).map { it.name })
        assertEquals("Left the group: Bo", leftLine(members))
        assertEquals(null, leftLine(membersShown(members)))
    }

    @Test
    fun whatWaitsSaysWhatItIs() {
        val offer = offerFrom(fixture(JSONObject().put("group", "ab").put("name", "Family").put("from", "Ana")))
        assertEquals("Ana added you to Family.", offer.line)
        assertEquals("Join", offer.yes)
        val meet = introductionFrom(
            fixture(JSONObject().put("id", "1").put("from", "Carol").put("name", "Ben").put("kind", "meet").put("note", JSONObject.NULL)),
        )
        assertEquals("Carol would like you to meet Ben.", meet.line)
        assertEquals("Meet", meet.yes)
        val done = introductionFrom(
            fixture(JSONObject().put("id", "1").put("from", "Carol").put("name", "Ben").put("kind", "introduced")),
        )
        assertEquals("Carol introduced you to Ben, who said yes.", done.line)
        assertEquals("Connect", done.yes)
        val met = fixture(JSONObject().put("how", "introduced").put("by", "Carol").put("group", "Garden"))
        assertEquals("Carol introduced you in Garden", metLine(met))
        assertEquals("You used their invitation", metLine(fixture(JSONObject().put("how", "their invitation"))))
        for (word in listOf("host", "key", "session", "token", "identity")) {
            for (s in listOf(offer.line, meet.line, done.line, metLine(met))) {
                assertFalse(s.lowercase().contains(word))
            }
        }
    }

    @Test
    fun aGroupAsksBeforeItIsShownWhereTheAlwaysOnDeviceIs() {
        val reach = fixture(JSONObject().put("shared", false).put("ask", true)
            .put("who", org.json.JSONArray().put("Bo").put("Dee"))
            .put("what", org.json.JSONArray().put("203.0.113.9:7171"))
            .put("added", org.json.JSONArray()))
        val asks = offerFrom(
            fixture(JSONObject().put("group", "ab12").put("name", "Club").put("from", "Ana").put("public", true)
                .put("reach", reach)),
        )
        // Nothing is public (D102): a `public` some service still sends is not shown.
        assertEquals(
            listOf(
                "Ana added you to Club.",
                "You have not connected with Bo, Dee. Sharing your always-on device helps the people in Club " +
                    "reach you when your other devices are off. They, and anyone added later, can see its " +
                    "address, 203.0.113.9:7171.",
            ),
            asks.lines,
        )
        assertEquals(listOf("Join and share it", "Join without sharing it", "No thanks"), asks.answers.map { it.words })
        assertEquals(
            listOf(
                Asks.GroupJoin(group = anId("ab12").ref, reach = true),
                Asks.GroupJoin(group = anId("ab12").ref, reach = false),
                Asks.GroupDecline(group = anId("ab12").ref),
            ),
            asks.answers.map { it.ask },
        )

        // Where the service does not say to ask, nothing is asked, and joining says nothing of it.
        val plain = offerFrom(
            fixture(JSONObject().put("group", "ab12").put("name", "Club").put("from", "Ana").put("public", false)
                .put("reach", JSONObject().put("ask", false).put("who", org.json.JSONArray().put("Bo")))),
        )
        assertEquals(listOf("Ana added you to Club."), plain.lines)
        assertEquals(listOf("Join", "No thanks"), plain.answers.map { it.words })
        assertEquals(Asks.GroupJoin(group = anId("ab12").ref), plain.answers[0].ask)
        // An older service says nothing of any of it.
        assertEquals(plain, offerFrom(fixture(JSONObject().put("group", "ab12").put("name", "Club").put("from", "Ana"))))

        val choir = groupFrom(
            fixture(JSONObject().put("group", "cd34").put("name", "Choir").put("members", 3).put("public", true)
                .put(
                    "reach",
                    JSONObject().put("shared", true).put("what", org.json.JSONArray().put("203.0.113.9:7171"))
                        .put("added", org.json.JSONArray().put("Cy")),
                )),
        )
        assertEquals(true, choir.reach.shared)
        val told = addedFrom(choir)!!
        assertEquals(
            listOf(
                "Cy was added to Choir, and you are not connected with them. They can see your always-on " +
                    "device's address.",
            ),
            told.lines,
        )
        // Each one is said, and one answer covers them.
        val two = addedFrom(choir.copy(reach = choir.reach.copy(added = listOf("Cy", "Dee"))))!!
        assertEquals(2, two.lines.size)
        assertEquals(true, two.lines[1].startsWith("Dee was added to Choir, and you are not connected with them."))
        assertEquals(2, two.answers.size)
        // The choice in About the group is there only with an always-on device to share.
        assertEquals(true, choir.reach.canShare)
        assertFalse(choir.reach.copy(what = emptyList()).canShare)
        assertFalse(Reach().canShare)
        assertEquals(listOf("Keep sharing it", "Stop sharing it"), told.answers.map { it.words })
        assertEquals(Asks.GroupReach(group = anId("cd34").ref, share = true), told.answers[0].ask)
        assertEquals(Asks.GroupReach(group = anId("cd34").ref, share = false), told.answers[1].ask)
        assertEquals(anId("cd34"), told.answers[1].group)
        assertEquals("Share my always-on device with this group", SHARE_HERE)
        // Nobody new, nobody to be told of; and a person is no group.
        assertEquals(null, addedFrom(choir.copy(reach = choir.reach.copy(added = emptyList()))))
        assertEquals(null, addedFrom(Person("Ben", aChat("1"), true, true, 0, "")))

        // Every group asks (D166); where everyone in it is known, nobody is named (D280's words).
        assertEquals(
            "Sharing your always-on device helps the people in Choir reach you when your other devices are " +
                "off. They, and anyone added later, can see its address, 203.0.113.9:7171.",
            notConnected(emptyList(), listOf("203.0.113.9:7171"), "Choir"),
        )
        assertEquals(
            "You have not connected with Noa, Bo. Sharing your always-on device helps the people in this group " +
                "reach you when your other devices are off. They, and anyone added later, can see its address, " +
                "203.0.113.9:7171.",
            notConnected(listOf("Noa", "Bo"), listOf("203.0.113.9:7171")),
        )
        // Nothing says a no is safer (D280).
        for (said in listOf(notConnected(listOf("Noa"), listOf("a:1"), "Choir"), newDeviceQuestion("nuc"), NEW_DEVICE_SEEN)) {
            for (word in listOf("safe", "risk", "only while", "cannot reach you")) assertFalse("$word: $said", said.contains(word))
        }
        // A yes that waits for the always-on device says so, from the group and from the answer.
        val waits = reachFrom(fixture(JSONObject().put("shared", false).put("waiting", true)))
        assertEquals(true, waits.waiting)
        assertFalse(choir.reach.waiting)
        val waitingWords = "Your always-on device cannot be reached right now. It will be shared with Choir " +
            "when it can."
        assertEquals(waitingWords, waitingLine("Choir"))
        assertEquals(waitingWords, waitsFor(fixture(JSONObject().put("shared", false).put("waiting", true)), "Choir"))
        assertEquals(
            waitingWords,
            waitsFor(fixture(JSONObject().put("name", "Choir").put("waiting", true)), "this group"),
        )
        assertEquals(null, waitsFor(fixture(JSONObject().put("shared", true).put("waiting", false)), "Choir"))

        // Refusing someone answers with the groups where they still see it: asked once, then.
        val still = stillSeesFrom(
            "Cy",
            fixture(JSONObject().put(
                "reach",
                org.json.JSONArray()
                    .put(JSONObject().put("group", "cd34").put("name", "Choir"))
                    .put(JSONObject().put("group", "ef56").put("name", "Club")),
            )),
        )!!
        assertEquals(
            listOf("Cy is in Choir, Club and can still see your always-on device's address there."),
            still.lines,
        )
        assertEquals(listOf("Stop sharing it there", "Keep sharing it"), still.answers.map { it.words })
        assertEquals(
            listOf(Asks.GroupReach(group = anId("cd34").ref, share = false), Asks.GroupReach(group = anId("ef56").ref, share = false)),
            still.answers[0].requests.map { it.ask },
        )
        // Keep sharing it sends nothing.
        assertEquals(emptyList<Answer>(), still.answers[1].requests)
        assertEquals(true, still.refusing)
        assertEquals(null, stillSeesFrom("Cy", fixture(JSONObject())))
        assertEquals(null, stillSeesFrom("Cy", fixture(JSONObject().put("reach", org.json.JSONArray()))))

        // An always-on device that is new is asked about once.
        val sheet = fixture(JSONObject().put(
            "hosts",
            org.json.JSONArray().put(JSONObject().put("name", "nuc").put("key", "k1").put("addresses", org.json.JSONArray())),
        ))
        val now = alwaysOnFrom(sheet)
        assertEquals(listOf(AlwaysOn("nuc", anId("k1"))), now)
        // Not a contact's that stores for this person: it says whose it is.
        val withBens = fixture(JSONObject().put(
            "hosts",
            org.json.JSONArray()
                .put(JSONObject().put("name", "nuc").put("key", "k1").put("addresses", org.json.JSONArray()))
                .put(JSONObject().put("name", "Ben's, which keeps your things").put("key", "k2").put("who", "b0b0")
                    .put("addresses", org.json.JSONArray())),
        ))
        assertEquals(now, alwaysOnFrom(withBens))
        assertEquals(emptyList<AlwaysOn>(), newAlwaysOn(null, now))
        assertEquals(now, newAlwaysOn(emptySet(), now))
        assertEquals(emptyList<AlwaysOn>(), newAlwaysOn(setOf(anId("k1")), now))
        assertEquals(emptyList<AlwaysOn>(), alwaysOnFrom(fixture(JSONObject())))
        assertEquals(
            "Share nuc with your groups? It helps the people in them reach you when your other devices are off.",
            newDeviceQuestion("nuc"),
        )
        // A group already shared with comes ticked, and Share leaves it be.
        val shared = Reach(shared = true)
        assertEquals(true, deviceTicked(null, shared))
        assertEquals(false, deviceTicked(null, Reach()))
        assertEquals(false, deviceTicked(false, shared))
        assertEquals(true, deviceTicked(true, Reach()))
        assertEquals(null, deviceShare(shared, true))
        assertEquals(false, deviceShare(shared, false))
        assertEquals(true, deviceShare(Reach(), true))
        assertEquals(null, deviceShare(Reach(), false))

        // Deletions and choices between two versions are undone, and said apart.
        assertEquals(
            "1 change in your Cardinal Dev folder could not be saved. It is still on this device. 2 deletions or " +
                "choices between two versions could not be saved, and are undone: those files are as they were.",
            notSavedLine(fixture(JSONObject().put("not_saved", 3).put("not_saved_undone", 2))),
        )
        assertEquals(
            "1 deletion or choice between two versions could not be saved, and is undone: that file is as it was.",
            notSavedLine(fixture(JSONObject().put("not_saved", 1).put("not_saved_undone", 1))),
        )
        // What each device that does not count as a copy is doing.
        val holders = org.json.JSONArray()
        for ((n, st) in listOf("laptop" to "passed", "nuc" to "copying", "phone" to "missing", "old" to "unconfirmed",
            "away" to "stale", "new" to "unchecked", "gone" to "failed")) {
            holders.put(JSONObject().put("name", n).put("state", st).put("counted", st == "passed").put("missed", 3))
        }
        // A holder that passed within the week counts, though its last checks went unanswered.
        holders.put(JSONObject().put("name", "quiet").put("state", "passed").put("counted", true).put("missed", 2))
        holders.put(JSONObject().put("name", "once").put("state", "unconfirmed").put("missed", 1))
        val held = holderLines(fixture(JSONObject().put("copies", JSONObject().put("holders", holders))))
        assertEquals(
            listOf("nuc: still copying", "phone: missing pieces", "old: has not answered its last 3 checks",
                "once: has not answered its last check"),
            held,
        )
        // Silence is never said to lose a copy.
        assert(held.none { "lost" in it || "fail" in it })
        assertEquals(emptyList<String>(), holderLines(fixture(JSONObject())))
        // Data that cannot be locked is said in the service's words; anything else is not.
        val lock = "Error: Cardinal cannot lock its data directory /data/x (Permission denied), which is how it " +
            "keeps two services off the same data. Some file systems do not allow it, network ones among them: " +
            "keep the data on a local disk (`CARDINAL_HOME`). Nothing was changed."
        assertEquals(true, cannotLock(lock)!!.startsWith("Cardinal cannot lock its data directory /data/x"))
        assertEquals(null, cannotLock("Error: Cardinal is already running on /data/x. Nothing was changed."))
        assertEquals(null, cannotLock(""))

        // Changes that could not be saved.
        assertEquals(null, notSavedLine(fixture(JSONObject())))
        assertEquals(null, notSavedLine(fixture(JSONObject().put("not_saved", 0))))
        assertEquals(
            "3 changes in your Cardinal Dev folder could not be saved. They are still on this device.",
            notSavedLine(fixture(JSONObject().put("not_saved", 3))),
        )
        assertEquals(
            "1 change in your Cardinal Dev folder could not be saved. It is still on this device.",
            notSavedLine(fixture(JSONObject().put("not_saved", 1))),
        )

        // Files a sudden stop cut short.
        assertEquals(null, recoveredFilesLine(null))
        assertEquals(null, recoveredFilesLine(0))
        assertEquals(
            "2 files were being saved when Cardinal Contact stopped. What it had of them is in your Cardinal Dev " +
                "folder, with “(recovered)” in the name.",
            recoveredFilesLine(2),
        )

        val said = asks.lines + told.lines + asks.answers.map { it.words } + told.answers.map { it.words } +
            still.lines + still.answers.map { it.words } +
            held + listOf(waitingWords, newDeviceQuestion("nuc"), NEW_DEVICE_SEEN, SHARE, NOT_NOW, UNREADABLE_DATA,
                ALREADY_RUNNING, notSavedLine(fixture(JSONObject().put("not_saved", 3)))!!) +
            listOf(SHARE_HERE, OLD_DATA, LATER_DATA, OTHER_DATA, START_AGAIN, START_AGAIN_ASKS, START_AGAIN_YES) +
            startAgainRemoves(Store("other", "earlier", "", true, 3, 2_400_000, 2))
        for (word in listOf("host", "key", "session", "token", "identity", "space", "object")) {
            for (s in said) assertFalse(s, s.lowercase().contains(word))
        }
    }

    @Test
    fun dataFromAnotherVersionIsRefusedInWords() {
        val earlier = storeFrom(
            rec(
                "store" to "other", "written_by" to "earlier",
                "refusal" to "The Cardinal data in /x was written by an earlier version of Cardinal.",
                "holds" to rec(
                    "identity" to true, "spaces" to 3, "objects" to 12, "bytes" to 2_400_000,
                    "unsaved" to 0, "unsaved_bytes" to 0, "local" to 0, "local_bytes" to 0,
                ),
            ),
        )
        assertEquals(true, earlier.refused)
        assertEquals(
            "Cardinal Contact's data on this device was written by an earlier version, and this version cannot read it. " +
                "Nothing was changed. Keep using the earlier version, or copy out the files you want with it and " +
                "then start again here.",
            refusedWords(earlier),
        )
        assertEquals("Start again on this device", START_AGAIN)
        assertEquals("Start again on this device?", START_AGAIN_ASKS)
        assertEquals(true, earlier.earlier)
        assertEquals(
            "This removes Cardinal Contact's data from this device: who you are on it, the people you know and your " +
                "conversations, and the files Cardinal Contact keeps here (2.4 MB). It cannot be undone.",
            startAgainRemoves(earlier),
        )
        // What it keeps for others goes too, and is said.
        assertEquals(
            "This removes Cardinal Contact's data from this device: who you are on it, and what this device keeps for " +
                "2 people (1.2 GB). It cannot be undone.",
            startAgainRemoves(Store("other", "earlier", identity = true, storedFor = 2, storedBytes = 1_200_000_000)),
        )
        // What is not there is not said.
        assertEquals(
            "This removes Cardinal Contact's data from this device: who you are on it, and the people you know and " +
                "your conversations. It cannot be undone.",
            startAgainRemoves(earlier.copy(bytes = 0)),
        )
        assertEquals(true, startAgainRemoves(earlier.copy(local = 2)).endsWith(" 2 files kept only on this device stay."))
        assertEquals(true, startAgainRemoves(earlier.copy(local = 1)).endsWith(" 1 file kept only on this device stays."))
        assertEquals(
            "This removes Cardinal Contact's data from this device. It cannot be undone.",
            startAgainRemoves(Store("other", "earlier")),
        )
        // A later version's data, and data it cannot tell the version of, have their own
        // words, and starting again is not offered. The service's sentence is never shown.
        val later = earlier.copy(writtenBy = "later", refusal = "The Cardinal data in /x was written by a later version.")
        assertEquals(
            "Cardinal Contact's data on this device was written by a later version, and this version cannot read it. " +
                "Nothing was changed. Update Cardinal Contact on this device to use it.",
            refusedWords(later),
        )
        assertEquals(
            "Cardinal Contact's data on this device was written by another version, and this version cannot read it. " +
                "Nothing was changed.",
            refusedWords(later.copy(writtenBy = "another")),
        )
        assertFalse(later.earlier)
        assertFalse(later.copy(writtenBy = "another").earlier)
        assertFalse(Store("current", "earlier").earlier)
        // A marker that is there and cannot be read: refused in its own words, and never cleared from here.
        val unreadable = storeFrom(rec("store" to "unreadable", "refusal" to "Cardinal cannot tell which version …"))
        assertEquals(true, unreadable.refused)
        assertFalse(unreadable.earlier)
        assertFalse(unreadable.copy(writtenBy = "earlier").earlier)
        assertEquals(
            "Cardinal Contact cannot tell what its data on this device is, so it has not started. Nothing was changed.",
            refusedWords(unreadable),
        )
        // A second service on the same data says so as it stops, and so does clearing under one.
        assertEquals(true, saysAlreadyRunning("Error: Cardinal is already running on /data/x. Nothing was changed."))
        assertEquals(true, saysAlreadyRunning("Cardinal is running on this data. Stop it first. Nothing was changed."))
        assertFalse(saysAlreadyRunning(""))
        assertFalse(saysAlreadyRunning("listening on 0.0.0.0:7171"))
        assertEquals("Cardinal Contact is already running.", ALREADY_RUNNING)
        assertFalse(storeFrom(rec("store" to "current")).refused)
        assertFalse(storeFrom(rec("store" to "empty", "holds" to rec())).refused)
    }

    @Test
    fun voicesAreSummedAndHeldApart() {
        val m = Mixer()
        assertEquals(null, m.take(4))
        m.add(anId("ana"), shortArrayOf(100, 100, 100, 100))
        m.add(anId("bo"), shortArrayOf(50, 50))
        val mixed = m.take(4)!!
        assertEquals(listOf<Short>(150, 150, 100, 100), mixed.toList())
        m.add(anId("ana"), shortArrayOf(32000))
        m.add(anId("bo"), shortArrayOf(32000))
        assertEquals(32767.toShort(), m.take(1)!![0])
    }

    @Test
    fun aStandingDelayGoesWithinASecond() {
        val frame = 960
        val m = Mixer()
        // A stall left a second waiting, and it stays: all but the cushion goes.
        m.add(anId(""), ShortArray(48000))
        repeat(50) {
            m.take(frame)
            m.add(anId(""), ShortArray(frame))
        }
        // The cushion is what is left as the speakers take; the frame after came since.
        assertEquals(KEEP + frame, m.held(anId("")))
    }

    @Test
    fun aMicrophoneThatGotAheadIsCaughtUpWithinASecond() {
        val frame = 960
        val b = Behind()
        // 200 ms ahead and staying there: by a second, all but a frame goes.
        var dropped = 0
        repeat(50) { dropped += b.after(10 * frame, frame) }
        assertEquals(9 * frame, dropped)
    }

    @Test
    fun aMicrophoneOnlyAFrameOrTwoAheadIsLeftAlone() {
        val frame = 960
        val b = Behind()
        var dropped = 0
        // Ahead by up to two frames now and then, never more: nothing goes.
        repeat(200) { n -> dropped += b.after(if (n % 7 == 0) 2 * frame else frame / 2, frame) }
        assertEquals(0, dropped)
    }

    @Test
    fun unevenArrivalKeepsItsCushion() {
        val frame = 960
        val m = Mixer()
        var untrimmed = 12 * frame
        m.add(anId(""), ShortArray(untrimmed))
        repeat(250) { n ->
            m.take(frame)
            untrimmed = maxOf(0, untrimmed - frame)
            // Nothing for a while, nearly dry, then a burst catches up.
            val came = when (n % 25) {
                in 0..10 -> 0
                11 -> 12 * frame
                else -> frame
            }
            m.add(anId(""), ShortArray(came))
            untrimmed += came
        }
        assertEquals(untrimmed, m.held(anId("")))
        // A cushion and a little more is no delay to speak of: none of it goes.
        val n = Mixer()
        n.add(anId(""), ShortArray(4 * frame))
        repeat(250) {
            n.take(frame)
            n.add(anId(""), ShortArray(frame))
        }
        assertEquals(4 * frame, n.held(anId("")))
    }

    @Test
    fun aFolderIsSortedWithFoldersFirstAndSearchedByName() {
        fun f(name: String, folder: Boolean, size: Long, time: Long) =
            FileEntry(name, folder, if (folder) null else size, if (folder) null else time)
        val all = listOf(
            f("b.txt", false, 10, 300),
            f("Trip", true, 0, 0),
            f("a.jpg", false, 500, 100),
            f("C.pdf", false, 50, 200),
            f("archive", true, 0, 0),
        )
        val names = { v: List<FileEntry> -> v.map { it.name } }
        assertEquals(listOf("archive", "Trip", "a.jpg", "b.txt", "C.pdf"), names(shownFiles(all, Sort.Name, "")))
        assertEquals(listOf("archive", "Trip", "b.txt", "C.pdf", "a.jpg"), names(shownFiles(all, Sort.Modified, "")))
        assertEquals(listOf("archive", "Trip", "a.jpg", "C.pdf", "b.txt"), names(shownFiles(all, Sort.Size, "")))
        assertEquals(listOf("archive", "C.pdf"), names(shownFiles(all, Sort.Name, " c")))
        assertEquals(true, all[2].picture)
        assertEquals(true, all[3].pdf)
        assertFalse(all[1].picture)
    }

    @Test
    fun aThingMovesOnlySomewhereElse() {
        assertEquals(true, canMove("plan.txt", "Trip"))
        assertEquals(true, canMove("Trip/plan.txt", ""))
        assertEquals(true, canMove("Trip/plan.txt", "People/Bo"))
        assertFalse(canMove("Trip/plan.txt", "Trip"))
        assertFalse(canMove("plan.txt", ""))
        assertFalse(canMove("Trip", "Trip"))
        assertFalse(canMove("Trip", "Trip/inner"))
        assertEquals(true, canMove("Trip", "Trips"))
    }

    @Test
    fun aGroupsFolderIsSharedWithEveryoneInItAndOpensItsConversation() {
        val groups = placeFrom(fixture("""{"kind":"category","name":"Groups"}"""))
        assertEquals("Groups" to "A folder for each group you're in", groups.heading("Groups"))
        val people = placeFrom(fixture("""{"kind":"category","name":"People"}"""))
        assertEquals("A folder for each person you know, shared with them", people.heading("People").second)
        val family = placeFrom(fixture("""{"kind":"shared","group":"ab12","name":"Family"}"""))
        assertEquals("Family" to "Shared with everyone in Family", family.heading("Groups/Family"))
        assertEquals("Shared with everyone in Family", family.heading("Groups/Family/Trip").second)
        assertEquals(aChat(GROUP_ID + "ab12"), family.conversation)
        assertEquals("everyone in Family", family.with)
        val ana = placeFrom(fixture("""{"kind":"shared","who":"01ff","name":"Ana"}"""))
        assertEquals("Shared with Ana: you both see what is here", ana.heading("People/Ana").second)
        assertEquals(aChat("01ff"), ana.conversation)
        assertEquals("Ana", ana.with)
        val folder = fileFrom(fixture("""{"name":"Family","folder":true,"group":"ab12"}"""))
        assertEquals(anId("ab12"), folder.group)
    }

    @Test
    fun whoAddedAFileAndADevicesKeyAreRead() {
        val f = fileFrom(fixture("""{"name":"p.jpg","folder":false,"size":3,"time":4,"added_by":"Bo"}"""))
        assertEquals("Bo", f.addedBy)
        assertEquals(null, fileFrom(fixture("""{"name":"q","folder":true}""")).addedBy)
        val d = deviceFrom(fixture("""{"name":"Laptop","key":"00aa11bb22cc33dd","this":true}"""))
        assertEquals(anId("00aa11bb22cc33dd"), d.key)
        assertEquals(null, d.unreadable)
    }

    @Test
    fun aDeviceThatCannotBeReadIsSaidPlainly() {
        val says = "alpha speaks a Cardinal this one (0.1.19) cannot read: it runs another release. Update the older of the two to sync."
        val d = deviceFrom(fixture("""{"name":"alpha","key":"00aa","online":false,
            "unreadable":{"reason":"version","retry_in_s":600,"says":"$says","since":1700000000,"theirs":true,"version":"0.1.18"}}"""))
        assertEquals(says, d.unreadable)
        // A contact's is the sentence itself; empty or missing, nothing is said.
        assertEquals(says, unreadableLine(fixture("""{"name":"Bo","unreadable":"$says"}""")))
        assertEquals(null, unreadableLine(fixture("""{"name":"Bo","unreadable":""}""")))
        assertEquals(null, unreadableLine(fixture("""{"name":"Bo"}""")))
        assertEquals(null, unreadableLine(null))
    }

    @Test
    fun theirOwnNameIsSaidWhereItDiffers() {
        val p = { json: String -> personFrom(fixture("""{"id":"00aa","unread":0,$json}""")) }
        val sis = p(""""name":"Sis","own":true,"suggested":"Ana","picture":"/data/p.png"""")
        assertEquals("Their name: Ana", sis.theirNameLine)
        assertEquals("/data/p.png", sis.picture)
        val theirs = p(""""name":"Ana","own":false,"suggested":"Ana"""")
        assertFalse(theirs.own)
        assertEquals("This is the name they gave themselves.", theirs.theirNameLine)
        assertEquals(null, p(""""name":"Ana","own":true,"suggested":"Ana"""").theirNameLine)
        // A service that does not say: the name is the person's own.
        val old = p(""""name":"Ana"""")
        assertEquals(true, old.own)
        assertEquals(null, old.theirNameLine)
        assertEquals(null, old.picture)
    }

    @Test
    fun a_new_device_says_the_power_it_joins_at_before_it_joins() {
        assertEquals(null, pairingLine(null as Rec?))
        assertEquals(null, pairingLine(fixture("""{"state":"showing","code":"4-anchor-harbor-quit"}""")))
        assertEquals(
            "This device will be able to manage your other devices: add and remove them. Ana's laptop is adding it.",
            pairingLine(fixture("""{"state":"joining","admin":"Ana's laptop","power":"admin"}""")),
        )
        assertEquals(
            "This device will join as one of your devices. It cannot add or remove others.",
            pairingLine(fixture("""{"state":"joining","power":"device"}""")),
        )
        assertEquals(
            "Adding this device did not finish. No device typed the code in time: show a new code.",
            pairingLine(fixture("""{"state":"failed","error":"no device typed the code in time: show a new code"}""")),
        )
        assertEquals("This device joined. It can manage your other devices.", joinedLine(fixture("""{"state":"joined","power":"admin"}""")))
        assertEquals(null, joinedLine(fixture("""{"state":"joining","power":"admin"}""")))
    }

    @Test
    fun whatHistoryCostsAndHowLongItIsKept() {
        val u = usageFrom(
            fixture("""{"space":"ab","name":"","live_bytes":1200000,"history_bytes":300000,"log_bytes":40000,
                "full":false,"retention":"on-demand","history_days":null}"""),
        )
        assertEquals("A space", u.name)
        assertEquals("Files 1.2 MB, history 300.0 kB, log 40.0 kB", usageLine(u))
        assertEquals("This phone keeps history for 30 days.", keepLine("30 days"))
        assertEquals("This phone keeps history for 1 day.", keepLine("1 day"))
        assertEquals("This phone keeps all history.", keepLine("forever"))
        assertEquals("This phone keeps no history.", keepLine("0 days"))
        assertEquals("30 days", keepDays(" 30 "))
        assertEquals(null, keepDays("thirty"))
        assertEquals("There was no history to empty on this phone.", emptiedLine(0, 0))
        assertEquals("2.0 MB of history let go on this phone.", emptiedLine(2_000_000, 3))
    }

    @Test
    fun eachVoiceOfAGroupCallIsNamedFromTheCallsVoices() {
        val call = rec(
            "voices" to listOf(
                rec("voice" to "0101010101010101", "name" to "Ana", "picture" to "/p/ana.jpg", "contact" to true),
                rec("voice" to "0202020202020202", "name" to "Bo"),
                rec("voice" to "0303030303030303", "name" to "", "you" to true),
                rec("name" to "no voice"),
            ),
        )
        val v = voicesFrom(call)
        assertEquals(setOf(anId("0101010101010101"), anId("0202020202020202"), anId("0303030303030303")), v.keys)
        assertEquals(CallVoice("Ana", "/p/ana.jpg", contact = true, you = false), v[anId("0101010101010101")])
        assertEquals("Bo", v[anId("0202020202020202")]!!.shown)
        assertEquals(null, v[anId("0202020202020202")]!!.picture)
        assertEquals("You, on another device", v[anId("0303030303030303")]!!.shown)
        assertEquals(emptyMap<String, CallVoice>(), voicesFrom(rec()))
    }

    /** A clock years ahead counts as now: its chat is not held at the top, above one written since. */
    @Test
    fun aClockAheadDoesNotHoldAChatAtTheTop() {
        fun of(name: String, time: Long?) =
            Person(name, ConversationId(anId("0101010101010101"), group = false), true, false, 0, "", lastTime = time)
        val list = listOf(of("Quiet", null), of("Bo", 900), of("Ana", 1000), of("Far", Long.MAX_VALUE), of("Cy", 10), of("Still", null))
        assertEquals(listOf("Ana", "Far", "Bo", "Cy", "Quiet", "Still"), newestFirst(list, 1000).map { it.name })
    }

    /** A chat with nothing said is as new as it is here; one that does not say since when comes last. */
    @Test
    fun aChatWithNothingSaidIsAsNewAsItIsHere() {
        fun of(name: String, time: Long?, since: Long?) =
            Person(name, ConversationId(anId("0101010101010101"), group = false), true, false, 0, "", lastTime = time, since = since)
        val list = listOf(of("Quiet", null, null), of("Bo", 500, 100), of("Joined", null, 700), of("Ana", 800, 100), of("Far", null, Long.MAX_VALUE))
        assertEquals(listOf("Far", "Ana", "Joined", "Bo", "Quiet"), newestFirst(list, 1000).map { it.name })
    }
}
