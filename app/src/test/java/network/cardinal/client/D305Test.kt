package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Made
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * D305's four additions to the window, which the records had and the
 * screens did not show: a removal previewed before it is confirmed, the
 * not-added note put aside with OK, a change of guardians another device
 * made alerted with its device, and a fresh start said as one.
 */
class D305Test {
    @Test
    fun a_removal_says_what_stays_before_it_is_confirmed() {
        val preview = Made.removal(
            "Phone", listOf("Tablet"), listOf("Barn" to listOf("Dee")), listOf(Triple("Barn", 1, 0L), Triple("Club", 0, 0L), Triple("Choir", 2, 3L)),
        )
        assertEquals(
            listOf(
                removeDeviceSays("Phone"),
                "Phone added Tablet, which stay your devices until you remove them too.",
                "Phone added Dee to Barn; they stay until its owner takes them out.",
                "What Phone wrote in Barn before the group moved on stays there: 1 message.",
                "What Phone wrote in Choir before the group moved on stays there: 2 messages and 3 other things.",
            ),
            removeDeviceBody("Phone", preview),
        )
        // Without a preview, or with nothing in it, the dialog says what removing means alone.
        assertEquals(listOf(removeDeviceSays("Phone")), removeDeviceBody("Phone", null))
        assertEquals(listOf(removeDeviceSays("Phone")), removeDeviceBody("Phone", Made.removal("Phone", null, null, null)))
        // The removal's own reply says what was carried too.
        assertEquals(
            "What Phone wrote in Barn before the group moved on stays there: 1 message.",
            removedLines(Made.removal("Phone", null, null, listOf(Triple("Barn", 1, 0L))), lost = false).last(),
        )
        // Refused as the removal would be: said in place of the dialog; the words needed, or anything else: the dialog alone.
        assertEquals("you cannot remove this device", previewTaken(ServiceError("you cannot remove this device")))
        assertNull(previewTaken(ServiceError("only the recovery words can", Records.STATUS_NEEDS_WORDS)))
        assertNull(previewTaken(ServiceError("unknown", Records.STATUS_MALFORMED)))
    }

    @Test
    fun the_not_added_note_is_put_aside_with_ok() {
        val group = ConversationId.of(Id(ByteArray(32) { 7 }))
        assertEquals(Asks.GroupNotAddedSeen(group = Ref.Id(ByteArray(32) { 7 })), notAddedSeenAsk(group))
        assertEquals("OK", NOT_ADDED_SEEN)
        assertEquals(
            "You added Dee and Eve to Barn just as it moved on, so they aren't in it now. Add them again, or leave them out.",
            notAddedLine(andList(listOf("Dee", "Eve")), "Barn"),
        )
    }

    @Test
    fun a_change_of_guardians_from_another_device_is_alerted() {
        val now = 1_000L
        val g = Made.guardiansChanging(
            Made.guardianChange("amber", listOf("Bo", "Di"), "laptop", inEffect = false, objected = false),
            Made.guardianChange("blue", listOf("Bo"), null, inEffect = false, objected = false),
            Made.guardianChange("cold", listOf("Bo"), "laptop", inEffect = true, objected = false),
            Made.guardianChange("dark", listOf("Bo"), " ", inEffect = null, objected = false),
        )
        val cards = changeAlerts(g, admin = true, now = now)
        assertEquals(1, cards.size)
        assertEquals(
            listOf(
                "Your laptop asked to change your guardians. If this isn't you, object.",
                "A change of your guardians to Bo and Di, any 2 of them, waits for your guardians: 0 of the 2 needed " +
                    "confirmed. They can confirm it now. Until then your guardians stay as they are.",
            ),
            cards[0].lines,
        )
        assertEquals(Asks.GuardiansObject(fingerprint = "amber"), cards[0].answers.single().ask)
        // Objected: it stays, saying so, with nothing to press.
        val objected = changeAlerts(
            Made.guardiansChanging(Made.guardianChange("amber", listOf("Bo"), "laptop", inEffect = false, objected = true)), admin = true, now = now,
        ).single()
        assertEquals(OBJECTED, objected.lines.last())
        assertTrue(objected.answers.isEmpty())
        // On a device that is not an admin: no Object, and where to object from.
        val notAdmin = changeAlerts(g, admin = false, now = now).single()
        assertEquals(ONLY_ADMINS_OBJECT, notAdmin.lines.last())
        assertTrue(notAdmin.answers.isEmpty())
        // A recovery's alert likewise.
        val r = recoveryAlerts(Made.guardians(Made.recovery("amber", 2, 0, inEffect = false, objected = false, pending = true)), admin = false)
        assertEquals(ONLY_ADMINS_OBJECT, r.single().lines.last())
        assertTrue(r.single().answers.isEmpty())
    }

    private fun group(moved: Records.GroupChange? = null, fell: List<Records.GroupChange> = emptyList(), confirm: Boolean = false) =
        movesFrom(Made.groupMoved("Barn", moved, fell)).let { if (confirm) it.copy(confirm = listOf(Id(ByteArray(32)))) else it }

    @Test
    fun a_fresh_start_says_what_was_deleted_was_left_behind() {
        assertEquals(
            "Ana started Barn fresh. Messages and files that were deleted were left behind, and can't be brought back here.",
            movedLine("Barn", group(moved = Made.freshChange("Ana", null, null, true))),
        )
        assertEquals(
            "Ana moved Barn on: its owner took someone out of it, or changed what someone may do there. It carries on here with what it had.",
            movedLine("Barn", group(moved = Made.freshChange("Ana", null, null, false))),
        )
        assertEquals(
            "Your phone started Barn fresh. Was this you?",
            movedLine("Barn", group(moved = Made.freshChange("You", "phone", null, true), confirm = true)),
        )
        assertEquals(
            listOf(Fallen("Your lost phone started Barn fresh. That was undone.")),
            group(fell = listOf(Made.freshChange("You", "phone", true, true))).fell,
        )
    }

    @Test
    fun a_removal_says_what_becomes_of_the_group_changes_the_device_made() {
        val r = Made.removal(
            "Ana's phone", null, listOf("Family" to listOf("Cy", "Dee")), null,
            keptChanges = listOf(Made.keptChange("Choir", listOf("Bo"))),
            waiting = listOf(
                Made.change(listOf("Eve"), "Ana's phone", lost = true, waits = true, name = "Garden club"),
                Made.change(emptyList(), "Ana's phone", lost = true, handedTo = "Fay"),
            ),
        )
        val changes = listOf(
            "Your lost phone removed Bo from Choir. That stands. Undo it, if it wasn't you.",
            "Your lost phone removed Eve from Garden club, and the group waits for you to say so.",
        )
        val undone = "Your lost phone handed a group to Fay. That is undone, unless you say in a group that it was you."
        // Before: what is only so where somebody might have used it stands with that question (D374).
        assertEquals(
            listOf(
                removeDeviceSays("Ana's phone"),
                "Ana's phone added Cy and Dee to Family; they stay until its owner takes them out.",
            ),
            removeDeviceBody("Ana's phone", r),
        )
        assertEquals(listOf("If somebody else might have used it:") + changes + undone, ifSomebody(r))
        assertEquals(emptyList<String>(), ifSomebody(Made.removal("Phone", null, null, null)))
        assertEquals(emptyList<String>(), ifSomebody(null))
        // In a group of their own, the person takes them out themselves.
        assertEquals("Ana's phone added Cy and Dee to Family; you can take them out afterwards.", removeDeviceBody("Ana's phone", r) { true }[1])
        assertEquals("Ana's phone added Cy and Dee to Family; you can take them out.", removedLines(r, lost = true) { true }[1])
        // After: and where each is answered.
        assertEquals(changes + CHANGES_ANSWERED + undone, removedLines(r, lost = true).takeLast(4))
        // Whom only the removal keeps is said once, with what to do.
        val kept = Made.removal(
            "Ana's phone", null, listOf("Family" to listOf("Cy", "Dee")), null,
            keptMembers = listOf(Made.keptMember("Family", "Cy", mine = true, device = "Ana's phone", space = ByteArray(32))),
        )
        assertEquals(
            listOf(
                "Your lost phone added Cy to Family. Take them out, if this wasn't you.",
                "Ana's phone added Dee to Family; they stay until its owner takes them out.",
                CHANGES_ANSWERED,
            ),
            removedLines(kept, lost = true).drop(1),
        )
    }
}
