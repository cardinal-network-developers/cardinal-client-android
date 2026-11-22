package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        val permission = BluetoothState(whyNot = "Cardinal may not use Bluetooth: allow it in the app's permissions")
        assertEquals(
            "Bluetooth can't be used now. Cardinal may not use Bluetooth: allow it in the app's permissions.",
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
            "This phone's Bluetooth is too old for Cardinal to find people nearby. Wi-Fi and the internet still work.",
            old.line,
        )
        assertFalse(bluetoothFrom(fixture("""{"mode":"open","on":true,"available":true}""")).tooOld)
    }
}
