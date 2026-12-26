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
 * Pairing says which labels it speaks (D313): a code or an invitation from
 * Cardinal 0.1 is refused in the service's words, and so is a device
 * showing a code that speaks other labels; the app shows them as said, where
 * Your devices' Add and Use an invitation show a refusal. And the Files
 * app's root is named as the folder is on a computer (the author,
 * 2026-12-18).
 */
class D313Test {
    // The node's `pair::BEFORE_FRESH_START`, and its refusal for other labels (v0.2.0, ca956f3).
    private val from01 = "That is from Cardinal 0.1. Both devices need Cardinal Contact."
    private val otherLabels = "the device showing the code speaks something this app doesn't"

    private fun <R : Typed> refused(ask: Args<R>, why: String): ServiceError {
        val no = Base.encode(Record().with(0, Api.FAILED).with(1, why))
        return org.junit.Assert.assertThrows(ServiceError::class.java) { ServiceLink.replyTo(ask, no) }
    }

    @Test
    fun a_code_from_cardinal_0_1_is_said_as_the_service_says_it() {
        val e = refused(Asks.PairType(code = "4-amber-harbor-quiet"), from01)
        assertEquals(from01, pairingTrouble(e.message))
    }

    @Test
    fun a_device_showing_other_labels_is_said_to_speak_something_this_app_does_not() {
        val e = refused(Asks.PairType(code = "4-amber-harbor-quiet"), otherLabels)
        assertEquals("The device showing the code speaks something this app doesn't.", pairingTrouble(e.message))
        // D132: never "update", "newer" or "older".
        for (w in listOf("update", "newer", "older")) assertFalse(pairingTrouble(e.message).contains(w))
    }

    @Test
    fun any_other_refusal_of_a_code_is_the_services_too() {
        assertEquals("Pairing failed: wrong code.", pairingTrouble("pairing failed: wrong code"))
        assertEquals("That code added no device. Check it on the new device, and try again.", pairingTrouble(" "))
    }

    @Test
    fun an_invitation_from_cardinal_0_1_is_said_as_the_service_says_it() {
        val e = refused(Asks.Accept(code = "cardinal:abc"), from01)
        assertEquals(from01, invitationTrouble(e.message))
    }

    @Test
    fun only_what_is_no_invitation_is_called_none() {
        assertEquals("This isn't a Cardinal invitation. Ask them to send it again.", invitationTrouble("that is not an invitation"))
        // Good invitations that failed, each with "invitation" and "not" in the service's words.
        val away = "could not reach them at 192.0.2.7:7172 (no answer), nor through the host the invitation names (it did not answer)"
        assertEquals("C" + away.drop(1) + ".", invitationTrouble(away))
        val recovery = "that recovery invitation names its own maker or you; nothing was sent"
        assertEquals("T" + recovery.drop(1) + ".", invitationTrouble(recovery))
    }

    @Test
    fun a_refused_code_stays_under_the_add_field() {
        // Your devices' Add shows why under the field, by the model's failed[ADD_DEVICE], not as a passing note.
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        assertTrue(model.contains("failed = failed + (ADD_DEVICE to pairingTrouble(e.message))"))
        val window = File("src/main/java/network/cardinal/client/MainActivity.kt").readText()
        assertTrue(window.contains("val trouble = app.failed[ADD_DEVICE]"))
    }

    @Test
    fun the_files_apps_root_is_named_cardinal_dev() {
        assertEquals("Cardinal Dev", FOLDER)
        val provider = File("src/main/java/network/cardinal/client/CardinalDocuments.kt").readText()
        assertTrue(provider.contains(".add(Root.COLUMN_TITLE, FOLDER)"))
        assertTrue(provider.contains(".add(Document.COLUMN_DISPLAY_NAME, FOLDER)"))
        assertFalse(provider.contains("R.string.app_name"))
    }
}
