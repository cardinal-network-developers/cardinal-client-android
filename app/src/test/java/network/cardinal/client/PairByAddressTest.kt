package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pairing by address, under a collapsed Advanced (the author, 2026-12-19,
 * on another subnet with no local discovery): where a code shows, this
 * device's addresses from `pair-show` field 2 `addrs`, each on its own
 * line; where a code is typed, an optional address sent as `pair-type`
 * field 2 `at`, none where it is left empty. The service's refusal for no
 * address is shown as said.
 */
class PairByAddressTest {
    private fun sent(ask: Asks.PairType) = Base.render(Base.decode(Wire.encode(ask)))

    @Test
    fun an_address_typed_under_advanced_goes_in_field_2_as_typed() {
        assertEquals(
            "{0: 16, 1: \"4-amber-harbor-quiet\", 2: \"10.0.2.2:41641\"}",
            sent(pairTypeAsk(" 4-amber-harbor-quiet ", false, " 10.0.2.2:41641\n")),
        )
        assertEquals(
            "{0: 16, 1: \"4-amber-harbor-quiet\", 2: \"[fd00::5]:41641\", 3: 1}",
            sent(pairTypeAsk("4-amber-harbor-quiet", true, "[fd00::5]:41641")),
        )
    }

    @Test
    fun no_address_sends_none_as_before() {
        assertEquals("{0: 16, 1: \"4-amber-harbor-quiet\"}", sent(pairTypeAsk("4-amber-harbor-quiet", false, "")))
        assertEquals("{0: 16, 1: \"4-amber-harbor-quiet\"}", sent(pairTypeAsk("4-amber-harbor-quiet", false, "  ")))
        assertNull(pairTypeAsk("4-amber-harbor-quiet", true, "").at)
    }

    @Test
    fun the_refusal_with_no_address_is_said_as_the_service_says_it() {
        // node 75be23c (6bb0e37), pair.rs: no address given, and this device does not look on the local
        // network. It names no command since 6bb0e37; the command line adds its own `--at` hint.
        val said = "this device does not look for others on the local network: give it the address shown " +
            "with the code on the other device"
        val no = Base.encode(Record().with(0, Api.FAILED).with(1, said))
        val e = org.junit.Assert.assertThrows(ServiceError::class.java) {
            ServiceLink.replyTo(pairTypeAsk("4-amber-harbor-quiet", false, ""), no)
        }
        assertEquals(
            "This device does not look for others on the local network: give it the address shown with the " +
                "code on the other device.",
            pairingTrouble(e.message),
        )
        // A malformed address is the service's to refuse, in its words too.
        assertEquals("Nowhere is not an address (ip:port).", pairingTrouble("nowhere is not an address (ip:port)"))
    }

    @Test
    fun the_addresses_shown_with_a_code_are_the_services() {
        // Since D316 a local network's and a VPN's; never loopback or a carrier's (100.64/10).
        val addrs = listOf("192.168.1.20:41641", "10.8.0.3:41641")
        val reply = Base.encode(Record().with(0, Api.OK).with(2, addrs).with(3, "4-amber-harbor-quiet"))
        val step = shownPairing(ServiceLink.replyTo(Asks.PairShow(device = "Pixel"), reply))
        assertEquals("4-amber-harbor-quiet", step.code)
        assertEquals(addrs, step.addrs)
        assertEquals(PAIR_ADDRESSES_SAY to addrs, pairingAddresses(step.addrs))
        assertEquals(
            "If the other device cannot find this one, give it one of these addresses.",
            PAIR_ADDRESSES_SAY,
        )
    }

    @Test
    fun none_given_says_there_are_none() {
        val reply = Base.encode(Record().with(0, Api.OK).with(2, emptyList<String>()).with(3, "4-amber-harbor-quiet"))
        val step = shownPairing(ServiceLink.replyTo(Asks.PairShow(), reply))
        assertEquals(PAIR_NO_ADDRESSES to emptyList<String>(), pairingAddresses(step.addrs))
        assertEquals("This device is on no local network or VPN, so it has no address to give.", PAIR_NO_ADDRESSES)
        // A code made before this window opened (shown again from `status`): none were given here.
        assertEquals(PAIR_ADDRESSES_UNKNOWN to emptyList<String>(), pairingAddresses(SetupStep.Pairing("4-a-b-c").addrs))
    }

    @Test
    fun both_sit_under_a_collapsed_advanced() {
        val window = File("src/main/java/network/cardinal/client/MainActivity.kt").readText()
        // The code on show: its addresses under Advanced, only while there is a code (not once it failed).
        assertTrue(window.contains("val shows = step.code.isNotEmpty() && !step.failed"))
        assertTrue(window.contains("if (shows) PairingAddresses(step.addrs)"))
        assertTrue(Regex("""fun PairingAddresses\(addrs: List<String>\?\) \{[^}]*Expander\(ADVANCED\)""").containsMatchIn(window))
        // Add a device: the address field under Advanced, sent with the code.
        assertTrue(Regex("""Expander\(ADVANCED\) \{\s*OutlinedTextField\(\s*value = at,""").containsMatchIn(window))
        assertTrue(window.contains("app.addDevice(code, admin, at)"))
        // Advanced starts closed.
        val expander = File("src/main/java/network/cardinal/client/Hosting.kt").readText()
        assertTrue(expander.contains("var open by remember(title) { mutableStateOf(false) }"))
    }
}
