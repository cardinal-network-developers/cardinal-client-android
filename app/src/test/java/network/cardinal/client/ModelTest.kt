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
}
