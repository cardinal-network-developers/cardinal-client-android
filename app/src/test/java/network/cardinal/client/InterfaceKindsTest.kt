package network.cardinal.client

import network.cardinal.client.InterfaceKinds.Seen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * The app names its cellular and VPN interfaces to the service (node
 * 747c45f, round-1219h; D316): the file `CARDINAL2_INTERFACE_KINDS` names,
 * written whole before the service starts and on every network change.
 */
class InterfaceKindsTest {
    private val service = File("src/main/java/network/cardinal/client/CardinalService.kt").readText()

    /** The node's reading (addresses.rs `parse_app_says`): each line a kind, one space, a name. */
    private val line = Regex("""(cellular|vpn) [^\s\p{Cntrl}]{1,15}""")

    private fun takenByTheService(text: String): Boolean {
        if (text.toByteArray().size > InterfaceKinds.MOST) return false
        val body = text.removeSuffix("\n")
        if (body.isEmpty()) return true
        val lines = body.split('\n')
        return lines.all { line.matches(it) } && lines.map { it.substringAfter(' ') }.toSet().size == lines.size
    }

    @Test
    fun the_emulators_mobile_data_is_named_cellular_and_its_wifi_not_at_all() {
        // android2-8: wlan0 is Wi-Fi, eth0 the emulator's carrier (MOBILE[NR], TRANSPORT_CELLULAR).
        val text = InterfaceKinds.text(listOf(Seen("wlan0", false, false), Seen("eth0", false, true)))
        assertEquals("cellular eth0\n", text)
        assertTrue(takenByTheService(text))
    }

    @Test
    fun a_vpn_is_tested_before_cellular() {
        // A VPN over mobile data carries both transports, and is a VPN.
        val text = InterfaceKinds.text(
            listOf(Seen("wlan0", false, false), Seen("tun0", true, true), Seen("rmnet_data0", false, true)),
        )
        assertEquals("vpn tun0\ncellular rmnet_data0\n", text)
        assertTrue(takenByTheService(text))
    }

    @Test
    fun each_name_once_a_vpns_where_both_are_said() {
        assertEquals("vpn tun0\n", InterfaceKinds.text(listOf(Seen("tun0", false, true), Seen("tun0", true, false))))
        assertEquals("vpn tun0\n", InterfaceKinds.text(listOf(Seen("tun0", true, false), Seen("tun0", false, true))))
        assertEquals("cellular eth0\n", InterfaceKinds.text(listOf(Seen("eth0", false, true), Seen("eth0", false, true))))
    }

    @Test
    fun nothing_to_name_is_an_empty_file() {
        assertEquals("", InterfaceKinds.text(emptyList()))
        assertEquals("", InterfaceKinds.text(listOf(Seen("wlan0", false, false), Seen(null, false, true))))
        assertTrue(takenByTheService(""))
    }

    @Test
    fun a_name_the_service_would_refuse_is_left_out_not_the_file() {
        val bad = listOf("", "a b", "tab\there", "line\n", "sixteen-letters!", "nbsp x", "ctl\u0001")
        val text = InterfaceKinds.text(bad.map { Seen(it, false, true) } + Seen("ccmni0", false, true))
        assertEquals("cellular ccmni0\n", text)
        assertTrue(takenByTheService(text))
        assertTrue(InterfaceKinds.isName("fifteen-letters"))
        assertFalse(InterfaceKinds.isName("sixteen-letters!"))
    }

    @Test
    fun never_more_than_the_service_reads() {
        val many = (0 until 2000).map { Seen("v$it", it % 2 == 0, true) }
        val text = InterfaceKinds.text(many)
        assertTrue(text.toByteArray().size <= InterfaceKinds.MOST)
        assertTrue(text.endsWith("\n"))
        assertTrue(takenByTheService(text))
    }

    @Test
    fun an_interface_android_lists_no_more_keeps_its_word() {
        // The emulator, mobile data turned off with Wi-Fi on: the carrier's network is no longer listed, but
        // eth0 keeps 10.0.2.15 and is up; said no more, the service would offer it for a local network's.
        val on = InterfaceKinds.text(listOf(Seen("eth0", false, true), Seen("wlan0", false, false)))
        assertEquals("cellular eth0\n", on)
        assertEquals(on, InterfaceKinds.next(on, listOf(Seen("wlan0", false, false))))
        // A VPN gone keeps its word too (its interface is gone with it), beside the carrier's.
        val both = InterfaceKinds.next(on, listOf(Seen("wlan0", false, false), Seen("tun0", true, false)))
        assertEquals("cellular eth0\nvpn tun0\n", both)
        assertEquals(both, InterfaceKinds.next(both, listOf(Seen("wlan0", false, false))))
        // Listed again, Android's word now is taken: a VPN's now, or neither (an Ethernet adapter on eth0).
        assertEquals("vpn eth0\nvpn tun0\n", InterfaceKinds.next(both, listOf(Seen("eth0", true, true))))
        assertEquals("vpn tun0\n", InterfaceKinds.next(both, listOf(Seen("eth0", false, false))))
        // Listed twice at once (as a carrier's and as neither), the carrier's word holds.
        assertEquals("cellular eth0\n", InterfaceKinds.next("", listOf(Seen("eth0", false, false), Seen("eth0", false, true))))
        assertEquals("cellular eth0\n", InterfaceKinds.next("", listOf(Seen("eth0", false, true), Seen("eth0", false, false))))
        // What the file said before that the service would not take is not carried on.
        assertEquals("cellular eth0\n", InterfaceKinds.next("wifi wlan0\nvpn a b\ncellular eth0\n\n", emptyList()))
        assertTrue(takenByTheService(InterfaceKinds.next("cellular eth0\ncellular eth0\n", emptyList())))
    }

    @Test
    fun the_file_is_written_whole_and_replaced_whole() {
        val dir = Files.createTempDirectory("kinds").toFile()
        try {
            val file = File(dir, InterfaceKinds.FILE)
            InterfaceKinds.write(dir, "cellular eth0\n")
            assertEquals("cellular eth0\n", file.readText())
            // A half-written file from before is no matter: written beside, then moved over.
            File(dir, "${InterfaceKinds.FILE}.new").writeText("cellu")
            InterfaceKinds.write(dir, "vpn tun0\ncellular eth0\n")
            assertEquals("vpn tun0\ncellular eth0\n", file.readText())
            InterfaceKinds.write(dir, "")
            assertEquals("", file.readText())
            assertEquals(listOf(InterfaceKinds.FILE), dir.list()!!.toList())
            // What it says already is not written again (a carrier's signal changes its capabilities often).
            assertTrue(InterfaceKinds.write(dir, "cellular eth0\n"))
            file.setLastModified(1_000_000L)
            assertFalse(InterfaceKinds.write(dir, "cellular eth0\n"))
            assertEquals(1_000_000L, file.lastModified())
            assertTrue(InterfaceKinds.write(dir, "vpn tun0\n"))
            assertEquals("vpn tun0\n", file.readText())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun the_service_is_told_where_the_file_is() {
        assertEquals("CARDINAL2_INTERFACE_KINDS", InterfaceKinds.VARIABLE)
        val program = service.substringAfter("private fun program(").substringBefore("return builder")
        assertTrue(
            program.contains(
                "builder.environment()[InterfaceKinds.VARIABLE] = File(context.filesDir, InterfaceKinds.FILE).path",
            ),
        )
    }

    @Test
    fun the_file_is_written_before_the_service_starts() {
        val start = service.substringAfter("override fun onStartCommand").substringBefore("if (!watching)")
        val said = start.indexOf("sayInterfaceKinds()")
        assertTrue(said >= 0 && said < start.indexOf("process = launch()"))
    }

    @Test
    fun every_network_is_heard_not_only_the_default() {
        // registerDefaultNetworkCallback hears only the default network: mobile data under Wi-Fi is never told.
        val watch = service.substringAfter("private fun watchKinds()").substringBefore("\n    }\n")
        assertTrue(watch.contains("removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)"))
        assertTrue(watch.contains("registerNetworkCallback("))
        for (heard in listOf("onAvailable", "onLost", "onCapabilitiesChanged", "onLinkPropertiesChanged")) {
            assertTrue(heard, Regex("""override fun $heard\([^)]*\)[^\n]*sayInterfaceKinds\(\)""").containsMatchIn(watch))
        }
        val gone = service.substringAfter("override fun onDestroy()").substringBefore("super.onDestroy()")
        assertTrue(gone.contains("kinds?.let { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(it) }"))
        // VPN first, from what ConnectivityManager says of each network.
        val say = service.substringAfter("private fun sayInterfaceKinds()").substringBefore("\n    }\n")
        assertTrue(say.contains("hasTransport(NetworkCapabilities.TRANSPORT_VPN)"))
        assertTrue(say.contains("hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)"))
        assertTrue(say.contains("InterfaceKinds.write(filesDir, InterfaceKinds.next(previous, seen))"))
    }
}
