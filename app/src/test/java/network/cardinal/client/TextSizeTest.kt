package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Test

/** Conversation text size: the stops, the cap at 48 sp, and what the pill says. */
class TextSizeTest {
    @Test
    fun aPinchSnapsToTheNearestStop() {
        assertEquals(1f, snapText(1.04f, 1f))
        assertEquals(1.3f, snapText(1.36f, 1f))
        assertEquals(2f, snapText(1.9f, 1f))
        assertEquals(0.85f, snapText(0.5f, 1f))
    }

    @Test
    fun theEffectiveSizeIsAtMost48sp() {
        // The phone's text at 2.0: 16 sp × 2.0 × 1.5 = 48 sp, and no further.
        assertEquals(1.5f, largestText(2f))
        assertEquals(1.5f, clampText(2f, 2f))
        assertEquals(1.5f, snapText(1.9f, 2f))
        assertEquals(2f, largestText(1f))
        assertEquals("Text size 150% · Largest", textSizeLine(1.5f, 2f))
        assertEquals("Text size 130%", textSizeLine(1.3f, 1f))
    }

    @Test
    fun a_name_over_a_conversation_has_room_beside_the_buttons() {
        assertEquals(emptySet<BarButton>(), intoMenu(411, 1f, calls = true))
        assertEquals(emptySet<BarButton>(), intoMenu(411, 1.5f, calls = true))
        assertEquals(setOf(BarButton.DETAILS), intoMenu(360, 1f, calls = true))
        assertEquals(setOf(BarButton.DETAILS, BarButton.VIDEO), intoMenu(320, 1.5f, calls = true))
        // A group that ended has no calls, and room enough.
        assertEquals(emptySet<BarButton>(), intoMenu(320, 1f, calls = false))
    }
}
