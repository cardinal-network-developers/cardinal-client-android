package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the phone tells its service of waking, its network and its power (D86). */
class WakeTest {
    @Test
    fun aBurstOfNetworkCallbacksIsSaidOnceSettled() {
        val n = Nudges(settleMs = 1_000, spacingMs = 10_000, wakeEveryMs = 30_000)
        assertNull(n.dueIn(0))
        n.networkChanged(0, "a network came")
        n.networkChanged(200, "the network changed")
        assertEquals(1_000L, n.dueIn(0))
        assertNull(n.take(500))
        assertEquals(Nudges.Said("network-changed", "a network came"), n.take(1_000))
        assertNull(n.take(1_001))
        assertNull(n.dueIn(1_001))
    }

    @Test
    fun nothingIsSaidMoreOftenThanTheSpacing() {
        val n = Nudges(settleMs = 1_000, spacingMs = 10_000, wakeEveryMs = 30_000)
        n.networkChanged(0, "a network came")
        n.take(1_000)
        n.networkChanged(2_000, "a network went")
        // Settled at 3 s, but the last was said at 1 s: it waits until 11 s, and is said then.
        assertEquals(9_000L, n.dueIn(2_000))
        assertNull(n.take(5_000))
        assertEquals("network-changed", n.take(11_000)?.cmd)
    }

    @Test
    fun aWakeTakesInANetworkChangeAndIsNotSaidAgainSoon() {
        val n = Nudges(settleMs = 1_000, spacingMs = 10_000, wakeEveryMs = 30_000)
        n.networkChanged(0, "a network came")
        n.wake(100, "the screen came on")
        n.networkChanged(200, "the network changed")
        assertEquals(Nudges.Said("wake", "the screen came on"), n.take(1_000))
        // The screen on and off again a few times: nothing more is said.
        n.wake(15_000, "the screen came on")
        assertNull(n.dueIn(15_000))
        // A network change still is.
        n.networkChanged(16_000, "a network went")
        assertEquals("network-changed", n.take(17_000)?.cmd)
        // Long enough after, the screen coming on wakes it again.
        n.wake(31_000, "the screen came on")
        assertEquals("wake", n.take(32_000)?.cmd)
    }

    @Test
    fun whatTheServiceDidNotHearIsSaidWhenItIsBack() {
        val n = Nudges(settleMs = 1_000, spacingMs = 10_000, wakeEveryMs = 30_000)
        n.wake(0, "the app opened")
        val said = n.take(1_000)!!
        n.unsaid(said, 2_000)
        // Still a wake, though one was "said" a moment ago.
        assertEquals("wake", n.take(11_000)?.cmd)
    }

    @Test
    fun conditionsAreToldOnlyWhenTheyChange() {
        val c = Conditions()
        assertTrue(c.toTell(plugged = false, metered = true))
        c.told(false, true)
        assertFalse(c.toTell(plugged = false, metered = true))
        assertTrue(c.toTell(plugged = true, metered = true))
        c.told(true, false)
        assertFalse(c.toTell(plugged = true, metered = false))
        c.forget()
        assertTrue(c.toTell(plugged = true, metered = false))
    }

    @Test
    fun aContactIsReachableNowWhereASessionIsOpen() {
        val direct = fixture(
            """{"looking": false, "devices": [{"online": true, "route": "direct", "path": {"addr": "1.2.3.4:5", "confirmed_s_ago": 0}},
               {"online": false}]}""",
        )
        assertEquals("Reachable now", reachNowLine(direct))
        val relayed = fixture("""{"devices": [{"online": true, "route": "relay"}]}""")
        assertEquals("Reachable now, through an always-on device", reachNowLine(relayed))
    }

    @Test
    fun otherwiseWhenTheyWereLastSeenAndWhetherTheyAreLookedFor() {
        val seen = fixture(
            """{"looking": false, "devices": [{"online": false, "path": {"addr": "1.2.3.4:5", "confirmed_s_ago": 1500, "checking": false}},
               {"online": false, "path": {"addr": "1.2.3.4:6", "confirmed_s_ago": 7300}}]}""",
        )
        assertEquals("Last seen 25 minutes ago", reachNowLine(seen))
        val checking = fixture(
            """{"looking": false, "devices": [{"online": false, "path": {"addr": "1.2.3.4:5", "confirmed_s_ago": 30, "checking": true}}]}""",
        )
        assertEquals("Looking for them now, last seen just now", reachNowLine(checking))
        val looking = fixture("""{"looking": true, "devices": [{"online": false}]}""")
        assertEquals("Looking for them now", reachNowLine(looking))
        assertEquals("Not reachable now", reachNowLine(fixture("""{"devices": [{"online": false, "path": {"addr": "1.2.3.4:5"}}]}""")))
        assertEquals("Not reached yet", reachNowLine(fixture("""{"devices": []}""")))
    }

    @Test
    fun theBatteryLineSaysPlainlyWhetherCallsRingAsleep() {
        assertEquals("Allowed: Cardinal Contact can ring you while the phone sleeps.", sleepLine(true))
        assertEquals("Not allowed: a call may not ring you while the phone sleeps.", sleepLine(false))
        assertEquals("Let Cardinal Contact ring you while the phone sleeps", SLEEP_RING)
    }

    @Test
    fun whatKeepsACallFromRingingIsSaid() {
        assertEquals(null, ringOffOf(allowed = true, calls = 4, sounds = true))
        assertEquals("before the first start there is nothing to say", null, ringOffOf(true, null, true))
        assertEquals(RingOff.EVERYTHING, ringOffOf(false, 4, true))
        assertEquals(RingOff.CALLS, ringOffOf(true, 0, true))
        assertEquals("set to silent", RingOff.SILENT, ringOffOf(true, 2, true))
        assertEquals("with no sound chosen", RingOff.SILENT, ringOffOf(true, 4, false))
        assertEquals(
            "This phone won't ring when someone calls you, or tell you of new messages. " +
                "Notifications are turned off for Cardinal Contact.",
            ringOffLine(RingOff.EVERYTHING),
        )
    }

    @Test
    fun aCallsButtonShowsWhatIsSoNowUnderAWordThatStays() {
        assertEquals(listOf("Mute", "Camera", "Speaker"), CallSwitch.entries.map { it.word })
        assertEquals("crossed out while muted", "Filled.MicOff", CallSwitch.MUTE.icon(true).name)
        assertEquals("Filled.Mic", CallSwitch.MUTE.icon(false).name)
        assertEquals("crossed out while off", "Filled.VideocamOff", CallSwitch.CAMERA.icon(false).name)
        assertEquals("Filled.Videocam", CallSwitch.CAMERA.icon(true).name)
    }
}
