package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkTest {
    @Test
    fun nearby_is_said_where_they_are_reached() {
        val c = personFrom(
            fixture(JSONObject(
                """{"name":"Sam","id":"ab","connected":true,"nearby":true,
                "reach":{"shared":true,"said_no":false,"named":["Saint Joseph"]}}""",
            )),
        )
        assertEquals("Connected nearby, on this network", c.connection)
        assertTrue(c.reachSaid && c.reach.shared)
        assertEquals(listOf("Saint Joseph"), c.reach.named)
        assertEquals("Connected through an always-on device", c.copy(relayed = true).connection)
        assertEquals("Not connected right now", c.copy(connected = false).connection)
        val old = personFrom(fixture("""{"name":"Sam","id":"ab","connected":true}"""))
        assertEquals("Connected directly", old.connection)
        assertFalse(old.nearby || old.reachSaid || old.reach.saidNo)
        assertTrue(old.reach.named.isEmpty())
    }

    @Test
    fun always_on_devices_are_shown_only_where_the_service_says() {
        val said = personFrom(fixture("""{"name":"Sam","id":"ab","reach":{}}"""))
        val silent = personFrom(fixture("""{"name":"Sam","id":"ab"}"""))
        assertTrue(showsHosts(said, haveAlwaysOn = true))
        // Nothing to tell, and nothing told.
        assertFalse(showsHosts(said, haveAlwaysOn = false))
        // A service that says nothing is not taken to say "nothing".
        assertFalse(showsHosts(silent, haveAlwaysOn = true))
        val no = said.copy(reach = Reach(saidNo = true))
        assertTrue(showsHosts(no, haveAlwaysOn = false))
        assertFalse(tellsWhere(no.reach))
        assertTrue(tellsWhere(Reach(waiting = true)))
        assertTrue(tellsWhere(Reach(named = listOf("Attic"))))
    }

    @Test
    fun what_is_said_of_always_on_devices_for_a_person() {
        for (named in listOf("named", "waiting", "no host", "none", "taken out", "not named")) {
            val s = namedLine(named, "Sam", "Attic")!!
            for (word in listOf("host", "key", "session", "token", "identity", "router")) {
                assertFalse(s, s.lowercase().contains(word))
            }
        }
        assertEquals(
            "Attic is no longer named for Sam, and stays out until you say yes again.",
            namedLine("taken out", "Sam", "Attic"),
        )
        assertNull(namedLine("something new", "Sam"))
        assertEquals("Tell Sam where your always-on devices are", tellWhere("Sam"))
        assertFalse(SAID_NO.contains("host") || TELL_WHERE_WHY.contains("host"))
    }

    @Test
    fun the_network_is_said_as_the_service_says_it() {
        val n = networkFrom(
            fixture(JSONObject(
                """{"known":true,"router":"aa:bb:cc:dd:ee:ff","name":null,"answered":false,
                "mine":false,"ask":true,"routers":true}""",
            )),
        )
        assertTrue(n.ask)
        assertNull(n.name)
        assertEquals("aa:bb:cc:dd:ee:ff", n.router)
        assertEquals("The network this phone is on: you have not said whether it is yours.", n.line)
        assertEquals("Home is yours.", n.copy(answered = true, mine = true, name = "Home").line)
        assertEquals("The network this phone is on is not yours.", n.copy(answered = true).line)
        // A phone usually cannot read its router's address: it says so.
        val none = networkFrom(fixture("""{"known":false,"mine":false,"ask":false,"routers":true}"""))
        assertFalse(none.ask)
        assertNull(none.router)
        assertEquals("This phone cannot tell which network it is on, so it never asks a router.", none.line)
        assertEquals(Network(), networkFrom(null))
        val r = routersFrom(fixture("""{"on":false,"this_device":false,"everywhere":true,"named":[]}"""))
        assertEquals(Routers(on = false, thisDevice = false, everywhere = true), r)
        for (s in listOf(NETWORK_WHY, READ_MARKERS_OFF, ASK_ROUTERS_WHY, MY_NETWORK_WHY)) {
            for (word in listOf("host", "key", "session", "token", "identity", "marker")) {
                assertFalse(s, s.lowercase().contains(word))
            }
        }
    }

    @Test
    fun read_markers_are_shown_only_where_the_service_says() {
        assertEquals(true, readMarkersFrom(fixture("""{"on":true}""")))
        assertEquals(false, readMarkersFrom(fixture("""{"on":false}""")))
        assertNull(readMarkersFrom(fixture("""{}""")))
        assertNull(readMarkersFrom(null as Rec?))
    }
}
