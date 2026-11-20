package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        assertEquals(
            true,
            guardiansLine(JSONObject("""{"guardians":0}""")).startsWith("If you lose every device"),
        )
        assertEquals(
            "Bo and Cy, all of them, can give you back who you are, after 1 day.",
            guardiansLine(JSONObject("""{"guardians":2,"threshold":2,"delay":86400,"names":["Bo","Cy"]}""")),
        )
        assertEquals(
            "Bo, Cy and Di: any 2 of them can give you back who you are, after 7 days.",
            guardiansLine(JSONObject("""{"guardians":3,"threshold":2,"delay":604800,"names":["Bo","Cy","Di"]}""")),
        )
        assertEquals(
            "3 guardians: any 2 of them can give you back who you are, after 3 days.",
            guardiansLine(JSONObject("""{"guardians":3,"threshold":2,"delay":259200,"names":[]}""")),
        )
    }

    @Test
    fun only_recoveries_not_in_effect_are_shown() {
        val r = recoveriesFrom(
            JSONObject(
                """{"recoveries":[{"fingerprint":"AAAAA-BBBBB","endorsed":1,"in_effect":false,"objected":false},
                   {"fingerprint":"CCCCC-DDDDD","endorsed":2,"in_effect":true,"objected":false}]}""",
            ),
        )
        assertEquals(listOf("AAAAA-BBBBB"), r.map { it.fingerprint })
    }

    private fun guarding(recovery: String, now: Long = 1000) = guardedFrom(
        JSONObject(
            """{"now_ms":$now,"guarding":[{"name":"Ana","guardians":2,"threshold":2,"delay":86400,
               "recoveries":[$recovery]}]}""",
        ),
    ).single()

    @Test
    fun a_guardian_agrees_then_confirms_after_the_wait() {
        val fresh = guarding("""{"fingerprint":"F","endorsed":0,"endorsed_by_me":false,"confirmed_by_me":false,"pending":false,"in_effect":false}""")
        assertEquals("Ana: one of 2 guardians, any 2 after 1 day", fresh.line)
        assertEquals(GuardAct.Agree, fresh.recoveries.single().act)
        val waiting = guarding(
            """{"fingerprint":"F","endorsed":2,"endorsed_by_me":true,"confirmed_by_me":false,"pending":true,"confirm_from_ms":3601000,"in_effect":false}""",
        ).recoveries.single()
        assertNull(waiting.act)
        assertEquals(true, waiting.line.endsWith("You can confirm it in 1 hour."))
        val due = guarding(
            """{"fingerprint":"F","endorsed":2,"endorsed_by_me":true,"confirmed_by_me":false,"pending":true,"confirm_from_ms":500,"in_effect":false}""",
        ).recoveries.single()
        assertEquals(GuardAct.Confirm, due.act)
        val done = guarding(
            """{"fingerprint":"F","endorsed":2,"endorsed_by_me":true,"confirmed_by_me":true,"pending":true,"confirm_from_ms":500,"in_effect":false}""",
        ).recoveries.single()
        assertNull(done.act)
    }
}
