package network.cardinal.client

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
        val m = Message("1", true, "lunch?", null, "read", edited = true)
        assertEquals("Edited · Read", messageLine(m, "Ben"))
        assertEquals("Replying to you: lunch?", replyingTo(m, "Ben"))
        val long = Message("2", false, "x".repeat(70), null, null)
        assertEquals("Replying to Ben: " + "x".repeat(60) + "…", replyingTo(long, "Ben"))
        assertEquals("Replying to a message that was deleted", replyingTo(null, "Ben"))
        val r = messageFrom(
            JSONObject().put("id", "3").put("text", "hi").put("reply_to", "1").put("edited", true)
                .put("reactions", org.json.JSONArray().put(JSONObject().put("text", "👍").put("count", 2).put("mine", true))),
        )
        assertEquals("1", r.replyTo)
        assertEquals(listOf(Reactions("👍", 2, true)), r.reactions)
    }

    @Test
    fun aPersonSaysHowTheyAreReached() {
        val off = Person("Ben", "1", true, true, 0, "")
        assertEquals("Not connected right now", off.connection)
        assertEquals("Connected directly", off.copy(connected = true).connection)
        assertEquals("Connected through an always-on device", off.copy(connected = true, relayed = true).connection)
    }

    @Test
    fun nobodyIsToldATechnicalWord() {
        val hostsOnly = Person("Ben", "1", false, true, 0, "")
        for (word in listOf("host", "key", "session", "token", "identity")) {
            assertFalse(hostsOnly.standing.lowercase().contains(word))
        }
        assertEquals("Through always-on devices only", hostsOnly.standing)
    }

    @Test
    fun sizes() {
        assertEquals("12 bytes", sizeWord(12))
        assertEquals("2.4 MB", sizeWord(2_400_000))
        assertEquals("6.2 GB", sizeWord(6_203_355_136))
    }

    @Test
    fun syncSaysWhatIsGoingOn() {
        assertEquals("Up to date", syncLine(JSONObject()))
        assertEquals("Saving your changes", syncLine(JSONObject().put("pending_changes", true)))
        val fetching = JSONObject().put("progress", JSONObject().put("files_pending", 3))
        assertEquals("Fetching 3 files", syncLine(fetching))
    }

    @Test
    fun aPersonFromTheService() {
        val c = JSONObject()
            .put("name", "ana")
            .put("id", "1")
            .put("trusted", true)
            .put("unread", 2)
            .put("last", JSONObject().put("mine", true).put("text", "hello"))
        val p = personFrom(c)
        assertEquals("A", p.initial)
        assertEquals("You: hello", p.preview)
        assertEquals(2, p.unread)
    }

    @Test
    fun aGroupFromTheService() {
        val g = groupFrom(
            JSONObject().put("group", "ab12").put("name", "Family").put("members", 3).put("admin", true)
                .put("unread", 1)
                .put("last", JSONObject().put("mine", false).put("from", "Bo").put("text", "hi").put("time", 5)),
        )
        assertEquals("g:ab12", g.id)
        assertEquals("3 people", g.standing)
        assertEquals("Bo: hi", g.preview)
        assertEquals("group" to "ab12", target(g.id))
        assertEquals("who" to "1234", target("1234"))
        // Someone who has left is still listed by the service, and not shown.
        val members = listOf(
            memberFrom(JSONObject().put("name", "Bo").put("contact", true).put("role", "member").put("left", true)),
            memberFrom(JSONObject().put("name", "You").put("you", true).put("role", "owner")),
        )
        assertEquals(listOf("You"), membersShown(members).map { it.name })
        assertEquals("Left the group: Bo", leftLine(members))
        assertEquals(null, leftLine(membersShown(members)))
    }

    @Test
    fun whatWaitsSaysWhatItIs() {
        val offer = offerFrom(JSONObject().put("group", "ab").put("name", "Family").put("from", "Ana"))
        assertEquals("Ana added you to Family.", offer.line)
        assertEquals("Join", offer.yes)
        val meet = introductionFrom(
            JSONObject().put("id", "1").put("from", "Carol").put("name", "Ben").put("kind", "meet").put("note", JSONObject.NULL),
        )
        assertEquals("Carol would like you to meet Ben.", meet.line)
        assertEquals("Meet", meet.yes)
        val done = introductionFrom(
            JSONObject().put("id", "1").put("from", "Carol").put("name", "Ben").put("kind", "introduced"),
        )
        assertEquals("Carol introduced you to Ben, who said yes.", done.line)
        assertEquals("Connect", done.yes)
        val met = JSONObject().put("how", "introduced").put("by", "Carol").put("group", "Garden")
        assertEquals("Carol introduced you in Garden", metLine(met))
        assertEquals("You used their invitation", metLine(JSONObject().put("how", "their invitation")))
        for (word in listOf("host", "key", "session", "token", "identity")) {
            for (s in listOf(offer.line, meet.line, done.line, metLine(met))) {
                assertFalse(s.lowercase().contains(word))
            }
        }
    }

    @Test
    fun aGroupAsksBeforeItIsShownWhereTheAlwaysOnDeviceIs() {
        val reach = JSONObject().put("shared", false).put("ask", true)
            .put("who", org.json.JSONArray().put("Bo").put("Dee"))
            .put("what", org.json.JSONArray().put("203.0.113.9:7171"))
            .put("added", org.json.JSONArray())
        val asks = offerFrom(
            JSONObject().put("group", "ab12").put("name", "Club").put("from", "Ana").put("public", true)
                .put("reach", reach),
        )
        assertEquals(
            listOf(
                "Ana added you to Club.",
                "Anyone can read what is written in Club, not only the people in it.",
                "You have not connected with Bo, Dee. If you share your always-on device with this group, " +
                    "they can see its address, 203.0.113.9:7171.",
            ),
            asks.lines,
        )
        assertEquals(listOf("Join and share it", "Join without sharing it", "No thanks"), asks.answers.map { it.words })
        assertEquals(listOf("group-join", "group-join", "group-decline"), asks.answers.map { it.cmd })
        assertEquals(listOf("group" to "ab12", "reach" to true), asks.answers[0].fields)
        assertEquals(listOf("group" to "ab12", "reach" to false), asks.answers[1].fields)

        // Where the service does not say to ask, nothing is asked, and joining says nothing of it.
        val plain = offerFrom(
            JSONObject().put("group", "ab12").put("name", "Club").put("from", "Ana").put("public", false)
                .put("reach", JSONObject().put("ask", false).put("who", org.json.JSONArray().put("Bo"))),
        )
        assertEquals(listOf("Ana added you to Club."), plain.lines)
        assertEquals(listOf("Join", "No thanks"), plain.answers.map { it.words })
        assertEquals(listOf("group" to "ab12"), plain.answers[0].fields)
        // An older service says nothing of any of it.
        assertEquals(plain, offerFrom(JSONObject().put("group", "ab12").put("name", "Club").put("from", "Ana")))

        val choir = groupFrom(
            JSONObject().put("group", "cd34").put("name", "Choir").put("members", 3).put("public", true)
                .put(
                    "reach",
                    JSONObject().put("shared", true).put("what", org.json.JSONArray().put("203.0.113.9:7171"))
                        .put("added", org.json.JSONArray().put("Cy")),
                ),
        )
        assertEquals(true, choir.reach.shared)
        assertEquals(true, choir.public)
        val told = addedFrom(choir)!!
        assertEquals(
            listOf("Cy is in Choir, and you are not connected with them. They can see your always-on device's address."),
            told.lines,
        )
        // Each one is said, and one answer covers them.
        val two = addedFrom(choir.copy(reach = choir.reach.copy(added = listOf("Cy", "Dee"))))!!
        assertEquals(2, two.lines.size)
        assertEquals(true, two.lines[1].startsWith("Dee is in Choir, and you are not connected with them."))
        assertEquals(2, two.answers.size)
        // The choice in About the group is there only with an always-on device to share.
        assertEquals(true, choir.reach.canShare)
        assertFalse(choir.reach.copy(what = emptyList()).canShare)
        assertFalse(Reach().canShare)
        assertEquals(listOf("Keep sharing it", "Stop sharing it"), told.answers.map { it.words })
        assertEquals(listOf("group" to "cd34", "share" to true), told.answers[0].fields)
        assertEquals(listOf("group" to "cd34", "share" to false), told.answers[1].fields)
        assertEquals("group-reach", told.answers[1].cmd)
        assertEquals("Share my always-on device with this group", SHARE_HERE)
        // Nobody new, nobody to be told of; and a person is no group.
        assertEquals(null, addedFrom(choir.copy(reach = choir.reach.copy(added = emptyList()))))
        assertEquals(null, addedFrom(Person("Ben", "1", true, true, 0, "")))

        val said = asks.lines + told.lines + asks.answers.map { it.words } + told.answers.map { it.words } +
            listOf(SHARE_HERE, OLD_DATA, LATER_DATA, OTHER_DATA, START_AGAIN, START_AGAIN_ASKS, START_AGAIN_YES) +
            startAgainRemoves(Store("other", "earlier", "", true, 3, 2_400_000, 2))
        for (word in listOf("host", "key", "session", "token", "identity", "space", "object")) {
            for (s in said) assertFalse(s, s.lowercase().contains(word))
        }
    }

    @Test
    fun dataFromAnotherVersionIsRefusedInWords() {
        val earlier = storeFrom(
            JSONObject().put("store", "other").put("written_by", "earlier")
                .put("refusal", "The Cardinal data in /x was written by an earlier version of Cardinal.")
                .put(
                    "holds",
                    JSONObject().put("identity", true).put("spaces", 3).put("objects", 12).put("bytes", 2_400_000)
                        .put("unsaved", 0).put("unsaved_bytes", 0).put("local", 0).put("local_bytes", 0),
                ),
        )
        assertEquals(true, earlier.refused)
        assertEquals(
            "Cardinal's data on this device was written by an earlier version, and this version cannot read it. " +
                "Nothing was changed. Keep using the earlier version, or copy out the files you want with it and " +
                "then start again here.",
            refusedWords(earlier),
        )
        assertEquals("Start again on this device", START_AGAIN)
        assertEquals("Start again on this device?", START_AGAIN_ASKS)
        assertEquals(true, earlier.earlier)
        assertEquals(
            "This removes Cardinal's data from this device: who you are on it, the people you know and your " +
                "conversations, and the files Cardinal keeps here (2.4 MB). It cannot be undone.",
            startAgainRemoves(earlier),
        )
        // What is not there is not said.
        assertEquals(
            "This removes Cardinal's data from this device: who you are on it, and the people you know and " +
                "your conversations. It cannot be undone.",
            startAgainRemoves(earlier.copy(bytes = 0)),
        )
        assertEquals(true, startAgainRemoves(earlier.copy(local = 2)).endsWith(" 2 files kept only on this device stay."))
        assertEquals(true, startAgainRemoves(earlier.copy(local = 1)).endsWith(" 1 file kept only on this device stays."))
        assertEquals(
            "This removes Cardinal's data from this device. It cannot be undone.",
            startAgainRemoves(Store("other", "earlier")),
        )
        // A later version's data, and data it cannot tell the version of, have their own
        // words, and starting again is not offered. The service's sentence is never shown.
        val later = earlier.copy(writtenBy = "later", refusal = "The Cardinal data in /x was written by a later version.")
        assertEquals(
            "Cardinal's data on this device was written by a later version, and this version cannot read it. " +
                "Nothing was changed. Update Cardinal on this device to use it.",
            refusedWords(later),
        )
        assertEquals(
            "Cardinal's data on this device was written by another version, and this version cannot read it. " +
                "Nothing was changed.",
            refusedWords(later.copy(writtenBy = "another")),
        )
        assertFalse(later.earlier)
        assertFalse(later.copy(writtenBy = "another").earlier)
        assertFalse(Store("current", "earlier").earlier)
        assertFalse(storeFrom(JSONObject().put("store", "current")).refused)
        assertFalse(storeFrom(JSONObject().put("store", "empty").put("holds", JSONObject())).refused)
    }

    @Test
    fun voicesAreSummedAndHeldApart() {
        val m = Mixer()
        assertEquals(null, m.take(4))
        m.add("ana", shortArrayOf(100, 100, 100, 100))
        m.add("bo", shortArrayOf(50, 50))
        val mixed = m.take(4)!!
        assertEquals(listOf<Short>(150, 150, 100, 100), mixed.toList())
        m.add("ana", shortArrayOf(32000))
        m.add("bo", shortArrayOf(32000))
        assertEquals(32767.toShort(), m.take(1)!![0])
    }
}
