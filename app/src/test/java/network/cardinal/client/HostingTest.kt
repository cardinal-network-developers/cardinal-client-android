package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Hosting a trusted contact (D87), and whether a contact is a neighbour (D86), as the window says them. */
class HostingTest {
    private val sees = "The host's devices see who leaves you envelopes, when, and how big, " +
        "and whom you reach through them; when your devices are online, the public addresses " +
        "they come from, and the local addresses they give; never what anything says."
    private val deviceSees = "It keeps no mail for you, and introduces and relays you only among " +
        "those in touch with it."

    @Test
    fun eachDeviceThatCanHostSaysWhatItGivesAndSees() {
        val h = hostingsFrom(
            fixture(
                """{"can": ["nuc", "phone"], "why_not": null, "devices": [
                  {"name": "nuc", "outside": true, "sees": "It keeps a mailbox for you.",
                   "services": ["mailbox", "rendezvous", "relay"]},
                  {"name": "phone", "outside": false, "sees": "$deviceSees", "services": ["rendezvous", "relay"]}],
                  "hosting": [{"accepted": true, "devices": ["phone"], "mine": true, "name": "Grandma",
                   "sees": "$sees", "who": "aabb",
                   "serving": [{"name": "phone", "outside": false, "sees": "$deviceSees", "services": ["rendezvous", "relay"]}]}]}""",
            ),
        )
        assertEquals(listOf("nuc", "phone"), h.devices.map { it.name })
        val (nuc, phone) = h.devices
        assertEquals("Reachable from outside", reachedLine(nuc))
        assertEquals("Gives: mailbox, introductions, relay", servicesLine(nuc))
        assertEquals("Only through its own sessions", reachedLine(phone))
        assertEquals("Gives: introductions, relay", servicesLine(phone))
        assertEquals(deviceSees, phone.sees)
        assertEquals(listOf(phone), h.mineOf(anId("aabb"))!!.serving)
        assertNull(servicesLine(phone.copy(services = emptyList())))
        // What host-offer said is found again by the whole identity.
        assertEquals(sees, saidTo(mapOf(anId("aabbccdd") to sees), anId("aabbccddeeff")))
        assertNull(saidTo(mapOf(anId("aabbccdd") to sees), anId("ffee")))
    }

    @Test
    fun hostingIsReadWithBothSidesAndTheDevicesThatCan() {
        val h = hostingsFrom(
            fixture(
                """{"can": ["nuc"], "why_not": null, "hosting": [
                  {"accepted": true, "devices": ["nuc"], "ended": false, "envelopes": 100, "mine": true,
                   "name": "Grandma", "relay_bytes": 50000000, "sees": "$sees", "waiting": 2, "who": "aabbccddeeff00112233"},
                  {"accepted": false, "devices": [], "ended": false, "envelopes": 10, "mine": false,
                   "name": "Sam", "sees": "$sees", "who": "0102030405060708ff"},
                  {"accepted": true, "devices": [], "ended": true, "mine": false, "name": "Old", "who": "99"}]}""",
            ),
        )
        assertEquals(listOf("nuc"), h.can)
        assertNull(h.whyNot)
        assertEquals(2, h.all.size)
        val mine = h.mineOf(anId("aabbccddeeff0011"))!!
        assertEquals("Grandma", mine.name)
        assertNull(h.theirsOf(anId("aabbccddeeff0011")))
        assertEquals("You host Grandma on nuc", hostedLine(mine))
        assertEquals("Up to 100 envelopes waiting, 50 MB relayed. 2 envelopes waiting now", quotaLine(mine))
        val theirs = h.theirsOf(anId("0102030405060708"))!!
        assertEquals("Sam offers to host you", hostedLine(theirs))
        assertEquals("Up to 10 envelopes waiting", quotaLine(theirs))
        assertEquals(sees, theirs.sees)
        assertEquals("Sam hosts you", hostedLine(theirs.copy(accepted = true)))
        assertEquals(
            "You offered to host Grandma on nuc. They have not answered yet.",
            hostedLine(mine.copy(accepted = false)),
        )
    }

    @Test
    fun withNoDeviceThatCanTheButtonSaysWhyNot() {
        val h = hostingsFrom(fixture("""{"can": [], "why_not": "None of your devices can be reached.", "hosting": []}"""))
        assertTrue(h.can.isEmpty())
        assertTrue(h.devices.isEmpty())
        assertEquals("None of your devices can be reached.", h.whyNot)
        assertEquals("Offer to keep Grandma's messages", offerTitle("Grandma"))
        assertEquals("Grandma's trusted contacts will learn where these devices are.", hostTells("Grandma"))
    }

    @Test
    fun aPersonsShortIdNamesTheirWholeIdentity() {
        assertTrue(sameWho(anId("aabbccddeeff0011ffee"), anId("aabbccddeeff0011")))
        assertTrue(sameWho(anId("AABB"), anId("aabbcc")))
        assertFalse(sameWho(anId("aabbccddeeff0011"), anId("aabbccddeeff0012")))
        assertFalse(sameWho(anId(""), anId("aa")))
        assertEquals(1L, megabytes(1_999_999))
        assertNull(quotaLine(Hosted(anId("w"), "n", true, true, emptyList(), null, null, null, "")))
        assertEquals("1 envelope waiting now", quotaLine(Hosted(anId("w"), "n", true, true, emptyList(), null, null, 1, "")))
    }

    @Test
    fun aContactIsSaidToBeANeighbourOrNot() {
        assertEquals(NEIGHBOUR, neighbourLine(fixture("""{"devices": [{"online": true, "neighbour": true}, {"neighbour": false}]}""")))
        assertEquals(NOT_NEIGHBOUR, neighbourLine(fixture("""{"devices": [{"online": false, "neighbour": false}]}""")))
        // A service that does not say says nothing here.
        assertNull(neighbourLine(fixture("""{"devices": [{"online": true}]}""")))
        assertNull(neighbourLine(fixture("""{"devices": []}""")))
    }
}
