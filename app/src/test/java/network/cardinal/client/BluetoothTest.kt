package network.cardinal.client

import java.io.ByteArrayInputStream
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Records.BridgeAsks
import network.cardinal.client.wire.Records.BridgeSays
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothTest {
    @Test
    fun two_switches_make_three_states() {
        assertEquals("off", bluetoothMode(nearby = false, closedToo = false))
        // The second means nothing with the first off.
        assertEquals("off", bluetoothMode(nearby = false, closedToo = true))
        assertEquals("open", bluetoothMode(nearby = true, closedToo = false))
        assertEquals("always", bluetoothMode(nearby = true, closedToo = true))
        for (mode in listOf("off", "open", "always")) {
            val b = BluetoothState(mode = mode)
            assertEquals(mode, bluetoothMode(b.nearby, b.closedToo))
        }
    }

    @Test
    fun why_it_cannot_be_used_is_said_plainly_even_while_off() {
        val b = bluetoothFrom(
            fixture(JSONObject(
                """{"mode":"off","on":false,"available":false,
                "why_not":"this computer's Bluetooth would send its fixed address, by which anyone could follow it: set `Privacy = device` under [General] in /etc/bluetooth/main.conf and restart Bluetooth (`systemctl restart bluetooth`)",
                "error":null}""",
            )),
        )
        assertFalse(b.nearby || b.closedToo || b.on)
        assertEquals(false, b.available)
        val line = b.line!!
        assertTrue(line, line.startsWith("Bluetooth can't be used now. This computer's Bluetooth"))
        assertTrue(line, line.contains("Privacy = device") && line.endsWith(")."))
    }

    @Test
    fun what_is_said_under_the_switches() {
        assertNull(bluetoothFrom(fixture("""{"mode":"off","on":false,"available":true,"why_not":null}""")).line)
        assertNull(bluetoothFrom(null).line)
        val on = bluetoothFrom(fixture("""{"mode":"open","on":true,"available":true,"why_not":null,"error":null}"""))
        assertTrue(on.nearby && !on.closedToo)
        assertTrue(on.line!!.startsWith("On now:"))
        val stopped = bluetoothFrom(
            fixture("""{"mode":"always","on":false,"available":true,"why_not":null,"error":"cannot scan: status 2"}"""),
        )
        assertTrue(stopped.closedToo)
        assertEquals("Bluetooth stopped. Cannot scan: status 2. It is tried again by itself.", stopped.line)
        // Open, with no window shown: nothing to say.
        assertNull(bluetoothFrom(fixture("""{"mode":"open","on":false,"available":true}""")).line)
        // A blank reason is no reason.
        assertNull(bluetoothFrom(fixture("""{"mode":"off","why_not":""}""")).whyNot)
        val permission = BluetoothState(whyNot = "Cardinal Contact may not use Bluetooth: allow it in the app's permissions")
        assertEquals(
            "Bluetooth can't be used now. Cardinal Contact may not use Bluetooth: allow it in the app's permissions.",
            permission.line,
        )
    }

    @Test
    fun a_radio_too_old_says_so_and_the_switch_stays_off() {
        val old = bluetoothFrom(
            fixture(JSONObject(
                """{"mode":"always","on":false,"available":false,"too_old":true,
                "why_not":"this device's Bluetooth cannot send the long (extended) advertisements Cardinal needs to find people nearby; Wi-Fi and the internet still work"}""",
            )),
        )
        assertTrue(old.tooOld)
        assertFalse(old.nearby || old.closedToo)
        assertEquals(
            "This phone's Bluetooth is too old for Cardinal Contact to find people nearby. Wi-Fi and the internet still work.",
            old.line,
        )
        assertFalse(bluetoothFrom(fixture("""{"mode":"open","on":true,"available":true}""")).tooOld)
    }

    // The bridge: the app's end of it, held to the service's own bytes
    // (`the_messages_are_these_bytes` in the node's ble/bridge.rs).

    private val addr = byteArrayOf(0xC0.toByte(), 1, 2, 3, 4, 5)

    @Test
    fun the_bridges_messages_are_the_bytes_the_service_reads() {
        assertEquals("000000051500080108", BridgeWire.framed(BridgeSays.Control(1)).toHex())
        assertEquals("000000051500200108", BridgeWire.framed(BridgeSays.State(true, null)).toHex())
        assertEquals("0000000a1d00200100021b6f6666", BridgeWire.framed(BridgeSays.State(false, "off")).toHex())
        assertEquals(
            "000000112500380132c00102030405021209080308",
            BridgeWire.framed(BridgeSays.Seen(addr, byteArrayOf(9, 8), true)).toHex(),
        )
        val connect = BridgeWire.receive(ByteArrayInputStream("000000132d00c8020132c0010203040502380380080408".hexBytes()!!))
        assertEquals(BridgeAsks.Connect(addr, 7, 128, true), connect)
    }

    @Test
    fun each_message_is_read_whole_and_nothing_after_it() {
        val all = listOf(BridgeAsks.Accepted(1), BridgeAsks.Listen(), BridgeAsks.Advertise(ByteArray(66) { it.toByte() }), BridgeAsks.Scan())
        // As a stream brings them: in pieces, and one after another.
        val bytes = all.map(BridgeWire::framed).reduce(ByteArray::plus) + byteArrayOf(42)
        val input = object : ByteArrayInputStream(bytes) {
            override fun read(b: ByteArray, off: Int, len: Int) = super.read(b, off, minOf(len, 3))
        }
        for (m in all) assertEquals(m, BridgeWire.receive(input))
        assertEquals("a channel's bytes stay its own", 42, input.read())
        assertNull("the end", BridgeWire.receive(input))
        // Cut short, it is the connection that ended.
        assertNull(BridgeWire.receive(ByteArrayInputStream(BridgeWire.framed(BridgeAsks.Scan()).copyOf(5))))
    }

    @Test
    fun what_is_not_the_services_is_refused() {
        fun framed(hex: String) = hex.hexBytes()!!.let { java.nio.ByteBuffer.allocate(4 + it.size).putInt(it.size).put(it).array() }
        val bad = mapOf(
            "a line of JSON, as before the bridge was records" to "{\"op\": \"scan\"}\n".toByteArray(),
            "longer than any message" to byteArrayOf(0, 1, 0, 0, 5),
            "a length below none" to byteArrayOf(-1, -1, -1, -1),
            "nothing at all" to framed(""),
            "not a record" to framed("0b6f6b"),
            "more after the record" to framed("0d00b80200"),
            "a message of the app's own" to BridgeWire.framed(BridgeSays.Listening(128)),
            "a kind there is not" to framed("0d00f807"),
            "accepted with no version" to framed("0d008802"),
            "an address of five bytes" to framed("2d00c802012ac00102030402380380080408"),
        )
        for ((what, b) in bad) {
            val e = assertThrows(what, Malformed::class.java) { BridgeWire.receive(ByteArrayInputStream(b)) }
            assertTrue(what, !e.message.isNullOrEmpty())
        }
        // Nor is one too large ever sent.
        assertThrows(IllegalArgumentException::class.java) {
            BridgeWire.framed(BridgeSays.Seen(addr, ByteArray(Records.MAX_BRIDGE_MESSAGE), true))
        }
    }

    @Test
    fun an_address_is_its_bytes_and_as_android_writes_it() {
        assertEquals("C0:01:02:03:04:05", BridgeWire.address(addr))
        assertTrue(addr.contentEquals(BridgeWire.address("C0:01:02:03:04:05")))
        for (no in listOf("", "C0:01:02:03:04", "C0:01:02:03:04:05:06", "C0-01-02-03-04-05")) {
            assertThrows(no, IllegalArgumentException::class.java) { BridgeWire.address(no) }
        }
    }

    @Test
    fun an_app_and_service_of_different_versions_say_so_in_settings() {
        val b = BluetoothState(mode = "open", on = true, available = true)
        assertEquals(b, b.bridged(null))
        val not = b.bridged(BLUETOOTH_DIFFERENT)
        assertFalse(not.on)
        assertEquals("Bluetooth can't be used now. $BLUETOOTH_DIFFERENT", not.line)
        // Said even while it is off, and the choice stays the person's.
        assertEquals("open", not.mode)
        assertEquals(not.line, BluetoothState(mode = "off").bridged(BLUETOOTH_DIFFERENT).line)
    }
}
