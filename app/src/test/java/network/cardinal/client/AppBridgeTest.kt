package network.cardinal.client

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A program of another app (ApplicationBridge.kt): how this app names it
 * to the service, what it says on the service's bridge and reads back, and
 * how the person's question shows it.
 */
class AppBridgeTest {
    private val certificate = ByteArray(700) { (it * 7).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(certificate).toHex()

    @Test
    fun a_program_is_named_by_its_package_and_certificate() {
        val name = AppBridge.programName(listOf("org.example.calendar")) { listOf(certificate) }
        assertEquals("org.example.calendar $sha", name)
        // The certificate's SHA-256, small hex: 64 characters, and the same each time.
        assertTrue(Regex("^org\\.example\\.calendar [0-9a-f]{64}$").matches(name))
        assertEquals(name, AppBridge.programName(listOf("org.example.calendar")) { listOf(certificate.copyOf()) })
        // Another certificate is another program.
        val other = AppBridge.programName(listOf("org.example.calendar")) { listOf(ByteArray(700)) }
        assertTrue(other != name)
    }

    @Test
    fun a_program_that_cannot_be_named_is_refused() {
        assertThrows(SecurityException::class.java) { AppBridge.programName(emptyList()) { listOf(certificate) } }
        // Apps sharing a user: one name could not tell them apart.
        val shared = assertThrows(SecurityException::class.java) {
            AppBridge.programName(listOf("org.example.b", "org.example.a")) { listOf(certificate) }
        }
        assertTrue(shared.message!!.contains("org.example.a, org.example.b"))
        // Signed by none, or by more than one at once.
        assertThrows(SecurityException::class.java) { AppBridge.programName(listOf("org.example.a")) { emptyList() } }
        assertThrows(SecurityException::class.java) {
            AppBridge.programName(listOf("org.example.a")) { listOf(certificate, ByteArray(3)) }
        }
    }

    @Test
    fun the_bridge_is_given_one_record_and_answers_one() {
        val name = "org.example.calendar $sha"
        val said = AppBridge.bridgeMessage(name)
        val r = Base.decodeRecord(said)
        assertEquals(setOf(1L), r.fields.keys)
        assertEquals(name, r[1L])
        // Canonical, as the service takes nothing else: record of one field, key 1, text.
        assertEquals(0x0d, said[0].toInt())
        assertEquals(1, said[1].toInt())
        // `{0: 0}` is a yes; `{0: 1, 1: why}` a no, said to the program with why.
        AppBridge.bridgeAnswer(Base.encode(Record().with(0L, 0L)))
        val no = assertThrows(IllegalStateException::class.java) {
            AppBridge.bridgeAnswer(Base.encode(Record().with(0L, 1L).with(1L, "not a connected socket")))
        }
        assertTrue(no.message!!.endsWith("not a connected socket"))
        assertThrows(Malformed::class.java) { AppBridge.bridgeAnswer(Base.encode(Record().with(1L, "?"))) }
        assertThrows(Malformed::class.java) { AppBridge.bridgeAnswer(byteArrayOf(0x0d)) }
    }

    @Test
    fun the_question_shows_another_app_by_its_name_and_package() {
        val program = "org.example.calendar $sha"
        assertEquals("The app Calendar (org.example.calendar)", programShown(program) { "Calendar" })
        // Where the phone does not say what it calls it, its package.
        assertEquals("The app org.example.calendar", programShown(program) { null })
        assertEquals("The app org.example.calendar", programShown(program) { "org.example.calendar" })
        // A program of this app's own, by the file it runs.
        val own = "/data/app/~~x/network.cardinal.client/lib/x86_64/libcalendar_a.so"
        assertEquals(own, programShown(own) { "Calendar" })
        // Not quite a package and a certificate: shown as it is.
        assertEquals("org.example.calendar ABC", programShown("org.example.calendar ABC") { "Calendar" })
    }
}
