package network.cardinal.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A person's own picture (D371), cut and sized as on the Linux client. */
class OwnPictureTest {
    /** A stand-in for an encoder: as long as its points and quality make it. */
    private fun found(side: Int, per: Double): Triple<Int, Int, Int> {
        val b = smallestPicture(side) { s, q ->
            ByteArray((s * s * per * q / 100).toInt() + 2).also { it[0] = (s / 8).toByte(); it[1] = q.toByte() }
        }!!
        return Triple(b[0].toInt() * 8, b[1].toInt(), b.size)
    }

    @Test
    fun itIsAsLargeAsLooksWellInWhatTheServiceTakes() {
        assertEquals(512 to 92, found(3000, 0.01).let { it.first to it.second })
        for (per in listOf(0.05, 0.1, 0.12, 0.15, 0.2, 0.25)) {
            val (side, q, bytes) = found(3000, per)
            assertTrue(bytes <= MOST_PICTURE_BYTES)
            assertTrue("$side at $q", q >= 55 || side == 256)
        }
        assertEquals(448, found(3000, 0.12).first)
        val (side, q, bytes) = found(3000, 2.0)
        assertTrue(side == 256 && q < 55 && bytes <= MOST_PICTURE_BYTES)
        assertNull(smallestPicture(512) { _, _ -> ByteArray(MOST_PICTURE_BYTES + 1) })
        assertNull(smallestPicture(512) { _, _ -> null })
    }

    @Test
    fun aSmallPictureIsNotMadeLarger() {
        assertEquals(400, found(400, 0.01).first)
        assertEquals(120, found(120, 0.01).first)
        assertEquals(384, found(400, 0.2).first)
    }

    @Test
    fun theSquareNeverLeavesThePicture() {
        val c = Cut.of(4000, 3000)
        assertEquals(Triple(500, 0, 3000), c.square())
        assertEquals(Triple(0, 0, 3000), c.moved(1.0, 1.0).square())
        val near = c.at(3.0)
        assertEquals(Triple(1500, 1000, 1000), near.square())
        assertEquals(Triple(1000, 1250, 1000), near.moved(0.5, -0.25).square())
        assertEquals(Triple(1000, 0, 3000), near.moved(-9.0, -9.0).at(1.0).square())
        assertEquals(300, c.at(100.0).square().third)
        assertEquals(96, Cut.of(120, 200).at(9.0).square().third)
        assertEquals(Triple(0, 5, 20), Cut.of(20, 30).at(4.0).square())
        assertEquals(Triple(0, 0, 1), Cut.of(1, 1).square())
    }

    @Test
    fun turnedItKeepsThePartInIt() {
        val c = Cut.of(4000, 3000).at(3.0).moved(1.0, 0.5)
        assertEquals(Triple(500, 500, 1000), c.square())
        assertEquals(Triple(1500, 500, 1000), c.turned().square())
        assertEquals(c.square(), c.turned().turned().turned().turned().square())
    }

    @Test
    fun whatSaysItIsTooLargeIsNotOpened() {
        assertTrue(mayOpen(512, 512))
        assertTrue(mayOpen(12_000, 9_000))
        assertFalse(mayOpen(60_000, 60_000))
        assertFalse(mayOpen(-1, -1))
    }

    @Test
    fun whoseAContactsPictureIs() {
        assertEquals("Your picture for Ben", pictureOf("Ben", true, true))
        assertEquals("Their picture", pictureOf("Ben", true, false))
        // None, or a service from before: nothing is said of whose.
        assertNull(pictureOf("Ben", false, null))
        assertNull(pictureOf("Ben", true, null))
        assertEquals("Use theirs again", pictureAway(true))
        assertEquals("Remove picture", pictureAway(false))
    }
}
