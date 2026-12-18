package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardiansTest {
    @Test
    fun waits_are_said_in_words() {
        assertEquals("1 day", waitWords(86_400))
        assertEquals("7 days", waitWords(7 * 86_400))
        assertEquals("5 hours", waitWords(5 * 3600))
        assertEquals("20 minutes", waitWords(20 * 60))
        assertEquals("1 second", waitWords(0))
        assertEquals("48 hours", waitWords(2 * 86_400 - 1))
        assertEquals("3 days", waitWords(2 * 86_400 + 1))
    }

    @Test
    fun names_are_listed_as_said() {
        assertEquals("", andList(emptyList()))
        assertEquals("Bo", andList(listOf("Bo")))
        assertEquals("Bo, Cy and Di", andList(listOf("Bo", "Cy", "Di")))
    }

    @Test
    fun guardians_are_described() {
        val none = mineFrom(fixture("""{"guardians":0}"""))
        assertTrue(none.text.startsWith("If you lose every device"))
        assertEquals("Choose guardians…", none.choose)
        val two = mineFrom(fixture("""{"guardians":2,"threshold":2,"delay":86400,"delay_text":"1 day","names":["Bo","Cy"]}"""))
        assertEquals("Bo and Cy, all of them, can give you back who you are, after 1 day.", two.text)
        assertEquals("Change guardians…", two.choose)
        assertEquals(
            "Bo, Cy and Di: any 2 of them can give you back who you are, after 7 days.",
            mineFrom(fixture("""{"guardians":3,"threshold":2,"delay":604800,"names":["Bo","Cy","Di"]}""")).text,
        )
        assertEquals(
            "3 guardians: any 2 of them can give you back who you are, after 3 days.",
            mineFrom(fixture("""{"guardians":3,"threshold":2,"delay_text":"3 days","names":[]}""")).text,
        )
    }

    @Test
    fun those_asked_and_ready_are_said() {
        val m = mineFrom(fixture("""{"guardians":0,"asked":["Bo","Cy"],"ready":["Di"]}"""))
        assertEquals("Accepted, and can be chosen: Di. Asked, with no answer yet: Bo and Cy.", m.ready)
        assertNull(mineFrom(fixture("""{"guardians":0}""")).ready)
        assertEquals("accepted", standing("Di", listOf("Di"), listOf("Bo"), listOf("Di")))
        assertEquals("asked, no answer yet", standing("Bo", listOf("Di"), listOf("Bo"), emptyList()))
        assertEquals("your guardian now: kept, they accept again", standing("Ed", emptyList(), emptyList(), listOf("Ed")))
        assertEquals("not asked yet", standing("Fy", emptyList(), emptyList(), emptyList()))
    }

    @Test
    fun a_change_of_ones_own_waits_for_the_guardians_in_office() {
        val reply = fixture(JSONObject(
            """{"guardians":2,"threshold":2,"delay_text":"4 seconds","names":["Bo","Cy"],
               "changes":[{"fingerprint":"p q r s t","names":["Bo","Di"],"threshold":2,"confirmed":1,"needed":2,
               "waits_until_ms":4000,"objected":false}]}""",
        ))
        val c = mineFrom(reply, now = 1000).changing.single()
        assertEquals(
            "A change of your guardians to Bo and Di, any 2 of them, waits for your guardians: 1 of the 2 " +
                "needed confirmed. They can confirm it in about 3 seconds. Until then your guardians stay as they are.",
            c.text,
        )
        assertEquals("p q r s t", c.fingerprint)
        assertFalse(c.objected)
        assertTrue(mineFrom(reply, now = 5000).changing.single().text.contains("They can confirm it now."))
    }

    @Test
    fun a_recovery_of_ones_own_is_a_warning_until_in_effect() {
        val m = mineFrom(
            fixture(JSONObject(
                """{"guardians":2,"recoveries":[{"fingerprint":"wealth above drive initial couple","endorsed":1,"confirmed":0,"in_effect":false,"objected":false},
                   {"fingerprint":"one two three four five","in_effect":true}]}""",
            )),
        )
        val (open, back) = m.recoveries
        assertTrue(open.warning)
        assertFalse(open.objected)
        assertTrue(open.text.contains("“wealth above drive initial couple”: 1 of them agreed, 0 confirmed"))
        assertFalse(back.warning)
        assertTrue(back.text.startsWith("Your guardians gave you back who you are"))
    }

    private fun guarded(recovery: String, now: Long = 1000) = guardingFrom(
        fixture(JSONObject(
            """{"now_ms":$now,"guarding":[{"name":"Ana","guardians":2,"threshold":2,"delay_text":"1 day",
               "account_copy":true,"recoveries":[$recovery],"never":["a b c d e"],"warning":null,"changes":[]}]}""",
        )),
    ).people.single()

    @Test
    fun a_guardian_agrees_then_confirms_after_the_wait() {
        val fresh = guarded("""{"fingerprint":"F","endorsed":0,"endorsed_by_me":false,"confirmed_by_me":false,"pending":false,"in_effect":false,"caution":"Careful."}""")
        assertEquals("Ana: one of 2 guardians, any 2 of them after 1 day.", fresh.line)
        assertTrue(fresh.accountCopy!!.startsWith("You hold a sealed copy of Ana's account"))
        assertEquals(listOf("You said never to confirm the recovery “a b c d e”."), fresh.never)
        assertNull(fresh.warning)
        val h = fresh.recoveries.single()
        assertEquals(Heed.Endorse, h.act)
        assertEquals("Careful.", h.caution)
        assertEquals("The new device shows “F”.", h.shows)
        val waiting = guarded(
            """{"fingerprint":"F","endorsed":2,"endorsed_by_me":true,"confirmed_by_me":false,"pending":true,"confirm_from_ms":3601000,"in_effect":false}""",
        ).recoveries.single()
        assertNull(waiting.act)
        assertTrue(waiting.state.contains("You can confirm in 1 hour, after checking with Ana again."))
        val due = guarded(
            """{"fingerprint":"F","endorsed":2,"endorsed_by_me":true,"confirmed_by_me":false,"pending":true,"confirm_from_ms":500,"in_effect":false}""",
        ).recoveries.single()
        assertEquals(Heed.Confirm, due.act)
        val done = guarded(
            """{"fingerprint":"F","endorsed":2,"confirmed":1,"endorsed_by_me":true,"confirmed_by_me":true,"pending":true,"confirm_from_ms":500,"in_effect":false}""",
        ).recoveries.single()
        assertNull(done.act)
        assertTrue(done.state.endsWith("You confirmed; 1 of the 2 needed have."))
        val keeps = guarded("""{"fingerprint":"F","keeps_keys":true,"in_effect":false}""").recoveries.single()
        assertNull(keeps.act)
        val back = guarded("""{"fingerprint":"F","in_effect":true}""").recoveries.single()
        assertEquals("Ana is back, on their new device.", back.back)
    }

    @Test
    fun a_change_is_confirmed_after_its_wait() {
        val said = """{"now_ms":1000,"asked":["Bo"],"accepted":["Cy"],"named_in_change":["Di"],
               "guarding":[{"name":"Ana","guardians":2,"threshold":2,"delay_text":"4 seconds","recoveries":[],
               "changes":[{"guardians":2,"threshold":2,"delay_text":"4 seconds","confirmed":0,"confirmed_by_me":false,
               "in_effect":false,"objected":true,"confirm_from_ms":4000,"caution":"Check.","fingerprint":"x"}]}]}"""
        val reply = fixture(said)
        val g = guardingFrom(reply)
        assertEquals(listOf("Bo"), g.asked)
        assertEquals(listOf("You accepted guarding Cy. They have not chosen you yet."), g.accepted)
        val named = guardingFrom(fixture(said.replace("\"Di\"", "\"Cy\"")))
        assertTrue(named.accepted.single().startsWith("You accepted guarding Cy, and they named you in a change"))
        val c = g.people.single().changes.single()
        assertFalse(c.canConfirm)
        assertEquals(
            "Ana asked to change their guardians: 2 guardians, any 2 of them after 4 seconds. You can " +
                "confirm it in 3 seconds, after checking with Ana that they asked.",
            c.text,
        )
        assertTrue(c.objected!!.startsWith("One of Ana's own devices objected"))
        assertEquals(3000L, nextWait(reply))
        val due = guardingFrom(fixture(said.replace("\"now_ms\":1000", "\"now_ms\":5000")))
        assertTrue(due.people.single().changes.single().canConfirm)
        assertNull(nextWait(fixture(said.replace("\"now_ms\":1000", "\"now_ms\":5000"))))
    }

    @Test
    fun five_words_are_counted_however_typed() {
        assertEquals(5, typedWords("wealth above drive initial couple"))
        assertEquals(5, typedWords("  WEAL-abov, driv initial  coup "))
        assertEquals(4, typedWords("wealth above drive initial"))
        assertEquals(0, typedWords(""))
    }

    @Test
    fun a_recovery_comes_along_a_step_at_a_time() {
        val first = recoveringFrom(
            fixture("""{"under_way":true,"fingerprint":"a b c d e","guardians":0,"threshold":0,"asked":false,"held":0,"lost_devices":[]}"""),
        )
        assertEquals("a b c d e", first.fingerprint)
        assertEquals(6, first.steps.size)
        assertTrue(first.steps.none { it.done })
        assertFalse(first.lostDevices)
        val later = recoveringFrom(
            fixture(JSONObject(
                """{"under_way":true,"fingerprint":"a b c d e","guardians":2,"threshold":2,"asked":true,"endorsed":2,
                   "confirmed":2,"in_effect":true,"held":1,"lost_devices":[{"key":"0123456789abcdef","name":null}]}""",
            )),
        )
        assertTrue(later.steps.all { it.done })
        assertEquals("Agreed: 2 of the 2 needed.", later.steps[2].words)
        assertTrue(later.inEffect && later.held && later.lostDevices)
    }

    @Test
    fun the_new_words_and_devices_to_pair_again() {
        val back = backFrom(
            fixture(JSONObject(
                """{"words":"one two three","pair_again":[{"key":"0123456789abcdef","name":"Laptop"},{"key":"fedcba9876543210","name":null}],
                   "lost_devices":[{"key":"0123456789abcdef","name":"Laptop","set_aside":3},{"key":"x","name":null,"set_aside":0}]}""",
            )),
        )
        assertEquals(listOf("one", "two", "three"), back.words)
        assertEquals(listOf("Laptop", "A device whose name is not remembered"), back.pairAgain.map { it.name })
        assertEquals(
            listOf("3 things written with Laptop wait for your review, and are shown marked until then."),
            back.setAside,
        )
    }

    @Test
    fun a_contact_recovered_is_said_under_their_name() {
        assertEquals(
            Recovered("Ana was recovered by guardians they chose, after 7 days.", false),
            recoveredLine("Ana", fixture("""{"recovered":"was recovered by guardians they chose, after 7 days."}""")),
        )
        // Guardians chosen by the day this device first saw them: the phone's own day, said quietly.
        val seen = 1_793_000_000_000L // 2026-10-26 UTC
        val day = java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG, java.util.Locale.UK)
            .format(java.util.Date(seen))
        assertEquals(
            Recovered("Ana was recovered by guardians they had chosen by $day, after 7 days. If in doubt, check " +
                "with them in person.", false),
            recoveredLine("Ana", fixture("""{"recovered":"was recovered by guardians they had chosen by 2026-10-26, """ +
                """after 7 days. If in doubt, check with them in person.","recovered_seen":$seen,""" +
                """"recovered_new_guardians":false}"""), java.util.Locale.UK),
        )
        // Guardians new to this device when the recovery came: a warning, in the service's words.
        val fresh = "was recovered by guardians, after 7 days. These guardians were new to this device when the " +
            "recovery came. Check with Ana another way."
        assertEquals(
            Recovered("Ana $fresh", true),
            recoveredLine("Ana", fixture("""{"recovered":"$fresh","recovered_new_guardians":true}""")),
        )
        // And said, should a service's words leave it out.
        assertEquals(
            Recovered("Ana was recovered by guardians, after 7 days. These guardians were new to this device when " +
                "the recovery came. Check with Ana another way.", true),
            recoveredLine("Ana", fixture("""{"recovered":"was recovered by guardians, after 7 days.",""" +
                """"recovered_new_guardians":true}""")),
        )
        // From the fields: the wait from recovered_delay and the phone's own day, whatever the text says.
        assertEquals(
            Recovered("Ana was recovered by guardians they had chosen by $day, after 3 days. If in doubt, check " +
                "with them in person.", false),
            recoveredLine("Ana", fixture("""{"recovered":"was recovered by guardians they had chosen by 2026-10-27 """ +
                """(UTC), after 72 hours. If in doubt, check with them in person.","recovered_seen":$seen,""" +
                """"recovered_new_guardians":false,"recovered_delay":259200}"""), java.util.Locale.UK),
        )
        assertEquals(
            Recovered("Ana was recovered by guardians, after 2 hours. These guardians were new to this device when " +
                "the recovery came. Check with Ana another way.", true),
            recoveredLine("Ana", fixture("""{"recovered":"anything","recovered_new_guardians":true,""" +
                """"recovered_delay":7200}""")),
        )
        assertNull(recoveredLine("Ana", fixture("""{"recovered":null}""")))
        assertNull(recoveredLine("Ana", null))
    }

    @Test
    fun those_no_longer_needing_one_are_said_in_the_services_words() {
        val g = guardingFrom(
            fixture(
                """{"now_ms":1,"no_longer_needed":[{"name":"Ana","id":"ab","at_ms":1,"text":"Ana no longer needs you as a guardian"},
                   {"name":"Bo","id":"cd","at_ms":2}]}""",
            ),
        )
        assertEquals(
            listOf("Ana no longer needs you as a guardian.", "Bo no longer needs you as a guardian."),
            g.noLongerNeeded,
        )
        assertFalse(g.empty)
        assertTrue(guardingFrom(fixture("""{"now_ms":1}""")).empty)
    }

    @Test
    fun an_invitation_for_whomever_asks_whom() {
        assertTrue(asksWhom("that invitation is to help someone recover their identity: say whom, of those you guard"))
        assertFalse(asksWhom("that is not an invitation"))
        assertFalse(asksWhom(null))
        assertTrue(asksWhom("Say whom this is for", Api.NEEDS_FOR))
        assertTrue(asksWhom("anything", Api.NEEDS_FOR))
    }

    @Test
    fun a_wait_that_ends_reloads_wherever_guardians_are_shown() {
        assertTrue(showsGuardians(Screen.Part(SettingsPart.RECOVERY)))
        assertTrue(showsGuardians(Screen.Devices))
        assertFalse(showsGuardians(Screen.Settings))
        assertFalse(showsGuardians(Screen.Part(SettingsPart.NOTIFICATIONS)))
        assertFalse(showsGuardians(Screen.People))
    }

    @Test
    fun the_new_words_are_proved_before_the_device_forgets_them() {
        val words = (1..24).map { "w$it" }
        repeat(50) {
            val ask = wordsToAsk(24, java.util.Random(it.toLong()))
            assertEquals(3, ask.size)
            assertTrue(ask[0] in 0..7 && ask[1] in 8..15 && ask[2] in 16..23)
        }
        assertTrue(newWordsMatch(words, listOf(0, 9, 20), listOf("w1", " W10 ", "w21")))
        assertFalse(newWordsMatch(words, listOf(0, 9, 20), listOf("w1", "w10", "w22")))
        assertFalse(newWordsMatch(words, listOf(0, 9, 20), listOf("w1", "w10")))
        assertFalse(newWordsMatch(words, listOf(30), listOf("w31")))
    }

    /** A key as a sheet prints it (the node's host::sheet_key), with any three check bytes. */
    private fun printed(key: ByteArray, check: ByteArray): String {
        val letters = "0123456789abcdefghjkmnpqrstvwxyz"
        val out = StringBuilder()
        var acc = 0
        var bits = 0
        for (b in key + check) {
            acc = (acc shl 8) or (b.toInt() and 0xff)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                if (out.isNotEmpty() && out.count { it != '-' } % 4 == 0) out.append('-')
                out.append(letters[(acc shr bits) and 31])
            }
            acc = acc and ((1 shl bits) - 1)
        }
        return out.toString()
    }

    @Test
    fun a_sheet_key_reads_back_however_it_is_typed() {
        val key = ByteArray(32) { 0x5a }
        val s = printed(key, byteArrayOf(1, 2, 3))
        assertEquals(56 + 13, s.length)
        org.junit.Assert.assertArrayEquals(key, sheetKey(s))
        org.junit.Assert.assertArrayEquals(key, sheetKey(s.uppercase()))
        org.junit.Assert.assertArrayEquals(key, sheetKey(s.replace('-', ' ')))
        val ones = ByteArray(32) { 1 }
        val k = printed(ones, byteArrayOf(9, 9, 9))
        org.junit.Assert.assertArrayEquals(ones, sheetKey(k.replace('1', 'l')))
        org.junit.Assert.assertArrayEquals(ones, sheetKey(k.replace('0', 'O')))
        assertNull(sheetKey("5a5a"))
        assertNull(sheetKey(s + "u"))
        assertEquals("You are back, from your always-on device at 192.168.1.20:7172.", restoredLine("192.168.1.20:7172"))
    }
}
