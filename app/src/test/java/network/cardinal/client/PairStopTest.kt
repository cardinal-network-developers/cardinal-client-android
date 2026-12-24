package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A clean way out of pairing (D315; the author, 2026-12-19: "The phone
 * needs a clean way to exit pairing"): the page with the code has Cancel
 * and the system Back, which ask `pair-stop` (request 19) and go back to
 * the start; refused while the device is being added, said and stayed on;
 * a service without `pair-stop` is left all the same. A failed pairing
 * offers Show a new code. A window opened again lists the code's
 * addresses from `status`'s `pairing` field 6.
 */
class PairStopTest {
    private fun sent(ask: Asks.PairStop) = Base.render(Base.decode(Wire.encode(ask)))

    private val window = File("src/main/java/network/cardinal/client/MainActivity.kt").readText()

    private val addrs = listOf("10.0.2.16:41641", "127.0.0.1:41641")

    private fun status(vararg fields: Pair<Int, Any>): Records.Replies.PairStatus {
        var r = Record().with(0, Api.OK)
        for ((k, v) in fields) r = r.with(k.toLong(), v)
        return ServiceLink.replyTo(Asks.PairStatus(), Base.encode(r))
    }

    /** What `pair-stop` comes to, from the bytes a service answers with. */
    private fun stopped(reply: Record): String? = try {
        ServiceLink.replyTo(Asks.PairStop(), Base.encode(reply))
        stopRefused(null)
    } catch (e: ServiceError) {
        stopRefused(e)
    }

    @Test
    fun pair_stop_is_request_19_with_nothing_more() {
        assertEquals("{0: 19}", sent(Asks.PairStop()))
    }

    @Test
    fun stopped_the_page_is_left() {
        assertNull(stopped(Record().with(0, Api.OK)))
    }

    @Test
    fun a_service_without_pair_stop_is_left_all_the_same() {
        // A service before D315 (0.2.1) answers 19 as unknown request.
        val unknown = Record().with(0, Api.UNKNOWN).with(1, "unknown request 19")
        val e = assertThrows(ServiceError::class.java) { ServiceLink.replyTo(Asks.PairStop(), Base.encode(unknown)) }
        assertEquals(Records.STATUS_UNKNOWN_REQUEST, e.status)
        assertNull(stopped(unknown))
        // Nor does a reply that cannot be read keep the person on the page.
        assertNull(stopRefused(UnreadableReply("pair-stop: not one record")))
    }

    @Test
    fun while_the_device_is_being_added_the_refusal_is_said_and_the_page_stays() {
        // node 75be23c, pair.rs `stop`, while `joining`.
        val said = "this device is being added to your devices by \"Ana's laptop\"; it can no longer be stopped here"
        assertEquals(
            "This device is being added to your devices by \"Ana's laptop\"; it can no longer be stopped here.",
            stopped(Record().with(0, Api.FAILED).with(1, said)),
        )
        // Followed on, the refusal stays said beside what the service says of the joining.
        val step = SetupStep.Pairing("4-amber-harbor-quiet", addrs = addrs, refused = "Being added.")
        val now = followedPairing(
            step,
            status(3 to "4-amber-harbor-quiet", 6 to "joining", 7 to "admin", 2 to "Ana's laptop"),
        )
        assertEquals("Being added.", now.refused)
        assertEquals(
            "This device will be able to manage your other devices: add and remove them. Ana's laptop is adding it.",
            now.said,
        )
        assertFalse(now.failed)
    }

    @Test
    fun opened_again_a_code_on_show_lists_its_addresses() {
        val step = pairingAgain(Made.pairing(Records.Pairing.STATE_SHOWING, "4-amber-harbor-quiet", addrs))
        assertEquals("4-amber-harbor-quiet", step.code)
        assertEquals(PAIR_ADDRESSES_SAY to addrs, pairingAddresses(step.addrs))
        // A service before D315 gives none: not known here, as before.
        val before = pairingAgain(Made.pairing(Records.Pairing.STATE_SHOWING, "4-amber-harbor-quiet"))
        assertEquals(PAIR_ADDRESSES_UNKNOWN to emptyList<String>(), pairingAddresses(before.addrs))
        // Followed, `pair-status` field 8 gives them too.
        val followed = followedPairing(before, status(3 to "4-amber-harbor-quiet", 6 to "showing", 8 to addrs))
        assertEquals(addrs, followed.addrs)
        assertNull(followed.said)
    }

    @Test
    fun a_failed_pairing_says_so_and_offers_a_new_code() {
        // node 382d8a4 (5b64bbb), pair.rs `shower_ended`: three wrong tries, in words that name no command.
        val why = "the code was typed wrong too often: show a new code"
        val step = followedPairing(
            SetupStep.Pairing("4-amber-harbor-quiet", addrs = addrs),
            status(4 to why, 6 to "failed"),
        )
        assertTrue(step.failed)
        assertEquals(
            "Adding this device did not finish. The code was typed wrong too often: show a new code.",
            step.said,
        )
        // The new code is a page of its own: not failed, nothing refused.
        val reply = Base.encode(Record().with(0, Api.OK).with(2, addrs).with(3, "7-quiet-amber-harbor"))
        val again = shownPairing(ServiceLink.replyTo(Asks.PairShow(device = "Pixel"), reply))
        assertFalse(again.failed)
        assertNull(again.refused)
        assertEquals("7-quiet-amber-harbor", again.code)
        assertEquals("Show a new code", SHOW_NEW_CODE)
    }

    @Test
    fun the_reason_is_a_sentence_of_its_own_after_the_line() {
        // The service's reasons since 5b64bbb hold a colon of their own ("…: show a new code"), so the
        // app's line ends before the reason begins, rather than a second colon in one sentence.
        val reasons = mapOf(
            "no device typed the code in time: show a new code" to
                "Adding this device did not finish. No device typed the code in time: show a new code.",
            "the device that typed the code sent a contact message: it may speak something this app doesn't. " +
                "Show a new code to try again" to
                "Adding this device did not finish. The device that typed the code sent a contact message: it may " +
                "speak something this app doesn't. Show a new code to try again.",
        )
        for ((why, line) in reasons) {
            assertEquals(line, pairingLine(status(4 to why, 6 to "failed")))
            assertEquals(1, line.count { it == ':' })
        }
        assertEquals("Adding this device did not finish.", pairingLine(status(6 to "failed")))
    }

    @Test
    fun every_page_of_adding_this_device_has_a_way_back() {
        // The name step: Back, and the system Back, to the start.
        val naming = window.substringAfter("is SetupStep.NameDevice ->").substringBefore("is SetupStep.Pairing ->")
        assertTrue(naming.contains("BackHandler { app.leaveNaming() }"))
        assertTrue(naming.contains("TextButton(onClick = { app.leaveNaming() }) { Text(\"Back\") }"))
        // The code: Cancel and the system Back ask `pair-stop`; failed, Show a new code beside Back.
        val code = window.substringAfter("is SetupStep.Pairing ->").substringBefore("fun PairingAddresses")
        assertTrue(code.contains("BackHandler { app.leavePairing() }"))
        assertTrue(code.contains("TextButton(onClick = { app.leavePairing() }) { Text(CANCEL_PAIRING) }"))
        assertTrue(Regex("""if \(step\.failed\) \{\s*Button\(onClick = \{ app\.showNewCode\(\) \}""").containsMatchIn(code))
        assertTrue(code.contains("TextButton(onClick = { app.leavePairing() }) { Text(\"Back\") }"))
        assertEquals("Cancel", CANCEL_PAIRING)
        // The way back stops the code: `pair-stop`, the following ended first.
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        val leave = model.substringAfter("fun leavePairing()").substringBefore("private var pairingFollowed")
        assertTrue(leave.indexOf("pairingFollowed?.cancel()") in 0 until leave.indexOf("stopPairing()"))
        val stop = model.substringAfter("private suspend fun stopPairing()").substringBefore("\n\n")
        assertTrue(stop.contains("service.ask(Asks.PairStop())"))
    }

    @Test
    fun show_a_new_code_clears_the_failure_first() {
        // D317 (node 728dd44): the failed pairing left by Show a new code is cleared by `pair-stop` before
        // `pair-show`, as the way back clears it; the following ended first, so that the page never reads
        // `idle` between the two and shows the old code again.
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        val again = model.substringAfter("fun showNewCode()").substringBefore("\n    /**")
        val follow = again.indexOf("pairingFollowed?.cancel()")
        val stop = again.indexOf("stopPairing()")
        val show = again.indexOf("joinDevices(")
        assertTrue(again, follow in 0 until stop && stop < show)
        // Refused (the device is being added after all), the page stays, and says so.
        assertTrue(again.contains("refused = refused"))
    }

    @Test
    fun opened_again_a_failure_is_never_brought_back() {
        // D317: a failed pairing left by Back was cleared (`pair-stop`); a service before D317 keeps it, and
        // `status` still gives it, but the window opened again shows the start page, not the failure.
        val failed = Made.pairing(Records.Pairing.STATE_FAILED, "4-amber-harbor-quiet", error = "no device typed the code in time")
        assertFalse(pairingShownAgain(failed, null))
        assertFalse(pairingShownAgain(failed, "4-amber-harbor-quiet"))
        assertFalse(pairingShownAgain(null, null))
        // A code on show comes back, unless it is the one the person left (a service without `pair-stop`).
        val showing = Made.pairing(Records.Pairing.STATE_SHOWING, "4-amber-harbor-quiet", addrs)
        assertTrue(pairingShownAgain(showing, null))
        assertTrue(pairingShownAgain(showing, "7-quiet-amber-harbor"))
        assertFalse(pairingShownAgain(showing, "4-amber-harbor-quiet"))
        assertTrue(pairingShownAgain(Made.pairing(Records.Pairing.STATE_JOINING, "4-amber-harbor-quiet"), null))
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        assertTrue(model.contains("if (setup == SetupStep.Start && pairingShownAgain(pairing, pairingLeft))"))
    }

    @Test
    fun clearing_the_failure_on_a_service_that_keeps_it_leaves_all_the_same() {
        // A service before D317 answers `pair-stop` ok and keeps the failure; one before D315 does not know it.
        // Either way the page is left (Back) or a new code shown (Show a new code): nothing refused.
        assertNull(stopped(Record().with(0, Api.OK)))
        assertNull(stopped(Record().with(0, Api.UNKNOWN).with(1, "unknown request 19")))
    }

    @Test
    fun the_version_about_shows_is_a_whole_one() {
        // `0.2.3`, or one to try before it (`0.2.3-trial.4`); its number is the release's to say, not a test's.
        val gradle = File("build.gradle.kts").readText()
        assertTrue(Regex("versionName = \"\\d+\\.\\d+\\.\\d+(-trial\\.\\d+)?\"").containsMatchIn(gradle))
    }
}
