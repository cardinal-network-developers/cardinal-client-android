package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The same words as every other client. */
class ModelTest {
    @Test
    fun aMessageSaysWhatIsKnownOfIt() {
        assertEquals("Waiting for Ben", stateWord("waiting", "Ben"))
        assertEquals("Sent", stateWord("sent", "Ben"))
        assertEquals("Read", stateWord("read", "Ben"))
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
