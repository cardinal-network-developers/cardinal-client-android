package network.cardinal.client

import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Typed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The addresses a device offers (D316, node ab9dc8b and 1213906): local
 * networks and VPNs only, never loopback or a mobile carrier's. A code on
 * show can come with no address at all, and an invitation from a device
 * with no host and on no local network or VPN is refused, in words that
 * name no command (node 1df1d71).
 */
class AddressesTest {
    // The node's `addresses::NONE_TO_OFFER` (01146e9).
    private val noneToOffer = "this device is on no local network or VPN another device can reach it on, and " +
        "without a host an invitation is only for someone on the same local network or VPN as the device it " +
        "names. Invite from a device that is on one, make one of your devices a host, or give the address this " +
        "device is reached at."

    private fun <R : Typed> refused(ask: Args<R>, why: String): ServiceError {
        val no = Base.encode(Record().with(0, Api.FAILED).with(1, why))
        return org.junit.Assert.assertThrows(ServiceError::class.java) { ServiceLink.replyTo(ask, no) }
    }

    @Test
    fun a_code_with_no_address_says_why_there_is_none() {
        val reply = Base.encode(Record().with(0, Api.OK).with(2, emptyList<String>()).with(3, "4-amber-harbor-quiet"))
        val step = shownPairing(ServiceLink.replyTo(Asks.PairShow(device = "Pixel"), reply))
        assertEquals(emptyList<String>(), step.addrs)
        val (line, shown) = pairingAddresses(step.addrs)
        assertEquals("This device is on no local network or VPN, so it has no address to give.", line)
        assertEquals(emptyList<String>(), shown)
        // `pair-status` field 8 and `status`' pairing field 6 empty too: the same, never an address made up.
        assertEquals(line, pairingAddresses(followedPairing(step, ServiceLink.replyTo(Asks.PairStatus(), Base.encode(
            Record().with(0, Api.OK).with(3, "4-amber-harbor-quiet").with(6, "showing").with(8, emptyList<String>()),
        ))).addrs).first)
    }

    @Test
    fun the_addresses_are_listed_as_given_none_taken_for_the_first() {
        // Local networks first, then VPNs, as the service orders them; all are shown, each on its own line.
        val addrs = listOf("192.168.1.20:41641", "10.8.0.3:41641")
        assertEquals(PAIR_ADDRESSES_SAY to addrs, pairingAddresses(addrs))
        val window = File("src/main/java/network/cardinal/client/MainActivity.kt").readText()
        val shown = Regex("""fun PairingAddresses\(addrs: List<String>\?\) \{.*?\n\}""", RegexOption.DOT_MATCHES_ALL)
            .find(window)!!.value
        assertTrue(shown.contains("for (a in shown)"))
        for (first in listOf("addrs[0]", "addrs.first()", "addrs!!", "shown[0]", "shown.first()")) {
            assertFalse(first, shown.contains(first))
        }
    }

    @Test
    fun an_invitation_refused_for_no_address_is_said_as_the_service_says_it() {
        val e = refused(Asks.Invite(), noneToOffer)
        val said = invitationRefused(e.message)
        assertEquals(noneToOffer.replaceFirstChar { it.uppercase() }, said)
        assertFalse(said.contains("cardinal2"))
        assertFalse(said.contains("--"))
        assertEquals("No invitation was made.", invitationRefused(" "))
        assertEquals("Not today.", invitationRefused("not today"))
    }

    @Test
    fun the_invite_page_shows_the_refusal_in_place_of_waiting() {
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        assertTrue(model.contains("inviteRefused = invitationRefused(e.message)"))
        assertTrue(model.contains("inviteRefused = null"))
        val page = File("src/main/java/network/cardinal/client/Places.kt").readText()
        val invite = page.substringAfter("fun InvitePage(").substringBefore("\n}\n")
        assertTrue(invite.contains("val refused = app.inviteRefused"))
        // "Making your invitation…" only while one may still come.
        assertTrue(Regex("""if \(refused == null\) \{\s*CircularProgressIndicator""").containsMatchIn(invite))
        assertTrue(invite.contains("Text(\"Try again\")"))
        // The field the refusal points to, and what an empty one means since D316.
        assertTrue(invite.contains("label = { Text(INVITE_AT_LABEL) }"))
        assertTrue(invite.contains("supportingText = { Text(INVITE_AT_WHY) }"))
        assertTrue(INVITE_AT_WHY.contains("local network or VPN"))
        assertFalse(INVITE_AT_WHY.contains("this network"))
    }
}
