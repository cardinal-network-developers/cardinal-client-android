package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Test

/** The avatar colour every client gives a contact: the first 4 bytes of the id, big-endian, mod 8. */
class AvatarTest {
    @Test
    fun theColourComesFromTheFirstFourBytes() {
        assertEquals(0, avatarIndex("00000000ffff"))
        assertEquals(1, avatarIndex("00000001"))
        assertEquals((0xdeadbeefL % 8).toInt(), avatarIndex("deadbeef0011"))
        // A group's id is its group's bytes.
        assertEquals(avatarIndex("deadbeef"), avatarIndex(GROUP_ID + "deadbeef"))
    }

    @Test
    fun aDeviceIsDrawnByItsKind() {
        assertEquals("phone", deviceKind("sdk_gphone64_x86_64"))
        assertEquals("phone", deviceKind("Maria's Pixel 8"))
        assertEquals("laptop", deviceKind("Sam's laptop"))
        assertEquals("desktop", deviceKind("grandma-desktop"))
    }
}
