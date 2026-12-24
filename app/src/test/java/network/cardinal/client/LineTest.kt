package network.cardinal.client

import java.io.File
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The 2 line's app (`cardinal2`): named apart from the 0.1.x app so that
 * both install on one phone, running the 2 line's service by its names, and
 * holding what it says of the phone's conditions on a connection that stays
 * open (D291).
 */
class LineTest {
    /** A file of the app's sources; unit tests run in the app module. */
    private fun source(path: String) = File(path).readText()

    @Test
    fun the_app_is_named_apart_from_the_0_1_app() {
        val build = source("build.gradle.kts")
        assertTrue(build.contains("applicationId = \"network.cardinal.client2\""))
        // Two apps cannot hold one provider authority: these are the app id's.
        val manifest = source("src/main/AndroidManifest.xml")
        val authorities = Regex("android:authorities=\"([^\"]+)\"").findAll(manifest).map { it.groupValues[1] }.toList()
        assertEquals(listOf("\${applicationId}.documents", "\${applicationId}.files"), authorities)
        assertFalse(manifest.contains("network.cardinal.client."))
        for (f in listOf("Conversation.kt", "MainActivity.kt", "CardinalDocuments.kt")) {
            assertFalse(f, source("src/main/java/network/cardinal/client/$f").contains("\"network.cardinal.client."))
        }
        assertTrue(source("src/main/res/values/strings.xml").contains("<string name=\"app_name\">Cardinal Contact</string>"))
        // The test apps reach this app, not the 0.1.x one.
        assertTrue(source("../program/src/main/AndroidManifest.xml").contains("<package android:name=\"network.cardinal.client2\" />"))
        assertTrue(source("../program/src/main/java/network/cardinal/program/Ask.kt").contains("setPackage(\"network.cardinal.client2\")"))
        assertTrue(source("../sharer/src/main/java/network/cardinal/sharer/Share.kt").contains("ComponentName(\"network.cardinal.client2\""))
    }

    /** What two apps on one phone may not both hold, or would both answer to, a trial leaves to the app itself. */
    @Test
    fun a_trial_stands_beside_the_app_and_takes_nothing_of_it() {
        assertFalse(Trial.ON)
        assertTrue(source("build.gradle.kts").contains("applicationId.set(\"network.cardinal.patterns.trial\")"))
        val main = source("src/main/AndroidManifest.xml")
        val trial = source("src/trial/AndroidManifest.xml")
        // Each part of the app that another app can come in by is taken out, but for the window, which only its icon opens.
        val open = Regex("<(activity|activity-alias|provider|service|receiver)\\s[^>]*?android:name=\"([^\"]+)\"[^>]*?android:exported=\"true\"")
            .findAll(main).map { it.groupValues[2] }.toSet()
        assertEquals(setOf(".MainActivity", ".CardinalDocuments", ".ShareWithSomeone", ".ShareToDevices", ".ApplicationBridge"), open)
        for (part in open - ".MainActivity") assertTrue(part, Regex("android:name=\"${Regex.escape(part)}\"[^>]*tools:node=\"remove\"").containsMatchIn(trial))
        assertTrue(Regex("android:name=\"\\.MainActivity\"[^>]*tools:node=\"replace\"").containsMatchIn(trial))
        assertEquals(listOf("android.intent.action.MAIN"), Regex("<action android:name=\"([^\"]+)\"").findAll(trial).map { it.groupValues[1] }.toList())
        assertFalse(trial.contains("<data"))
        // Its service is found by nobody, and is not in the way of the app's.
        val its = source("src/trial/java/network/cardinal/client/Trial.kt")
        for (line in listOf("listen = \"127.0.0.1:47172\"", "discovery = false", "port_mapping = false", "bluetooth = \"off\"", "auto_check = false")) assertTrue(line, its.contains(line))
    }

    /**
     * The app is "Cardinal Contact" wherever a person sees its name, never
     * "Cardinal 2"; "Cardinal" alone is the network, and the shared folder
     * is named as the computer names it.
     */
    @Test
    fun the_app_is_named_cardinal_contact() {
        assertEquals("Cardinal Contact", NAME)
        val dir = File("src/main")
        val all = dir.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.toList()
        assertTrue(all.size > 20)
        for (f in all) assertFalse(f.path, f.readText().contains("Cardinal 2"))
        assertEquals("Starting Cardinal Contact", STARTING)
        assertTrue(OLD_DATA.startsWith("Cardinal Contact's data on this device"))
        assertTrue(NOT_READ.startsWith("Cardinal Contact's service on this phone"))
        assertEquals("Also while Cardinal Contact is closed", BLUETOOTH_CLOSED)
        assertTrue(SLEEP_RING.startsWith("Let Cardinal Contact ring you"))
        assertEquals("About Cardinal Contact", partTitle(SettingsPart.ABOUT))
        assertEquals("Files" to "Your Cardinal Dev folder, the same on every device you own", Place(kind = "folder").heading(""))
        // The guardians' help names this app's screens.
        assertTrue(ASK_FOR_INVITATION.contains("open Cardinal Contact and choose “Recovery invitation…” beside your name, under People you guard"))
        // Where it means the network, it stays.
        assertTrue(source("src/main/java/network/cardinal/client/AppModel.kt").contains("\"This isn't a Cardinal invitation."))
    }

    @Test
    fun the_service_is_the_2_lines_by_its_names() {
        // The node reads `CARDINAL2_*` alone, and its program is `cardinald2`.
        for (f in listOf("CardinalService.kt", "TestPrograms.kt")) {
            val s = source("src/main/java/network/cardinal/client/$f")
            val named = Regex("\"(CARDINAL2?_[A-Z_]+)\"").findAll(s).map { it.groupValues[1] }.toList()
            assertTrue(f, named.isNotEmpty())
            for (n in named) assertTrue("$f: $n", n.startsWith("CARDINAL2_"))
            assertFalse(f, s.contains("\"libcardinald.so\""))
        }
        assertTrue(source("src/main/java/network/cardinal/client/CardinalService.kt").contains("\"libcardinald2.so\""))
        assertTrue(source("../scripts/build-daemon.sh").contains("--bin cardinald2"))
        assertEquals(5, API)
    }

    /** A connection that answers `conditions`, until it is closed or told to break. */
    private class Answering : Held {
        val said = mutableListOf<ByteArray>()
        var broken = false
        var closed = false

        override fun send(message: ByteArray) {
            if (closed) throw java.io.IOException("closed")
            said += message
        }

        override fun receive(): ByteArray? {
            if (broken || closed) return null
            return Base.encode(Record().with(0, 0L).with(2, true).with(3, false).with(4, true))
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun conditions_are_said_on_one_connection_kept_open() {
        val opened = mutableListOf<Answering>()
        val link = HeldLink { Answering().also { opened += it } }
        val first = link.ask(Asks.Conditions(pluggedIn = true, metered = false))
        assertTrue(first.helps)
        link.ask(Asks.Conditions(pluggedIn = false, metered = false))
        // Both on one connection, still open: what it said stands (D291).
        assertEquals(1, opened.size)
        assertEquals(2, opened[0].said.size)
        assertFalse(opened[0].closed)
        // The service started again: the connection is closed under it, and
        // what is said next goes on a new one.
        opened[0].broken = true
        link.ask(Asks.Conditions(pluggedIn = true, metered = false))
        assertEquals(2, opened.size)
        assertTrue(opened[0].closed)
        assertFalse(opened[1].closed)
        assertEquals(1, opened[1].said.size)
        // The service away altogether: said so.
        val away = HeldLink { throw java.io.IOException("no service") }
        assertThrows(java.io.IOException::class.java) { away.ask(Asks.Conditions(pluggedIn = true)) }
        // Closing lets go of it: what was said lapses.
        link.close()
        assertTrue(opened[1].closed)
    }

    @Test
    fun the_services_no_keeps_the_connection() {
        var opened = 0
        var no = true
        val link = HeldLink {
            object : Held {
                var closed = false
                override fun send(message: ByteArray) {}
                override fun receive(): ByteArray? = if (no) {
                    Base.encode(Record().with(0, Records.STATUS_FAILED).with(1, "not now"))
                } else {
                    Base.encode(Record().with(0, 0L).with(2, false).with(3, false))
                }
                override fun close() {
                    closed = true
                }
            }.also { opened++ }
        }
        assertThrows(ServiceError::class.java) { link.ask(Asks.Conditions(metered = true)) }
        no = false
        link.ask(Asks.Conditions(metered = true))
        assertEquals(1, opened)
    }
}
