package network.cardinal.client

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RtpTest {
    /** A VP8 picture of `size` bytes: a key picture where `key`. */
    private fun picture(size: Int, key: Boolean, seed: Int = 0): ByteArray =
        ByteArray(size) { ((it * 31 + seed) and 0xff).toByte() }.also {
            it[0] = if (key) 0x10 else 0x11
        }

    @Test
    fun a_picture_goes_out_in_packets_of_at_most_1000_bytes_and_comes_back_whole() {
        val packer = RtpPacker(ssrc = 7)
        val back = RtpAssembler()
        val key = picture(4321, key = true)
        val packets = packer.pack(key, 90_000)
        assertEquals(5, packets.size)
        assertTrue(packets.all { it.size <= Rtp.MOST })
        // Version 2, payload type 96, the marker on the last packet only.
        assertTrue(packets.all { it[0] == 0x80.toByte() && (it[1].toInt() and 0x7f) == 96 })
        assertEquals(listOf(false, false, false, false, true), packets.map { it[1].toInt() and 0x80 != 0 })
        // S and partition 0 on the first packet's descriptor only.
        assertEquals(listOf(0x10, 0, 0, 0, 0), packets.map { it[Rtp.HEADER].toInt() })
        val out = packets.flatMap { back.push(it, 0) }
        assertEquals(1, out.size)
        assertArrayEquals(key, out[0])
        // The next, one picture later, has the next sequence numbers.
        val small = picture(10, key = false)
        val next = packer.pack(small, 96_000)
        assertEquals(1, next.size)
        val seq = { p: ByteArray -> ((p[2].toInt() and 0xff) shl 8) or (p[3].toInt() and 0xff) }
        assertEquals((seq(packets.last()) + 1) and 0xffff, seq(next[0]))
        assertArrayEquals(small, back.push(next[0], 66).single())
    }

    @Test
    fun packets_out_of_order_are_put_back() {
        val packer = RtpPacker()
        val back = RtpAssembler()
        val key = picture(2500, key = true)
        val packets = packer.pack(key, 0).reversed()
        assertTrue(back.push(packets[0], 0).isEmpty())
        assertTrue(back.push(packets[1], 0).isEmpty())
        assertArrayEquals(key, back.push(packets[2], 0).single())
    }

    @Test
    fun a_picture_missing_a_piece_is_dropped_and_the_next_key_is_waited_for() {
        val packer = RtpPacker()
        val back = RtpAssembler(wait = 200)
        packer.pack(picture(3000, key = true), 0).forEach { back.push(it, 0) }
        // The second picture loses its middle piece.
        val lossy = packer.pack(picture(3000, key = false, seed = 1), 6000)
        assertEquals(4, lossy.size)
        lossy.filterIndexed { i, _ -> i != 1 }.forEach { assertTrue(back.push(it, 66).isEmpty()) }
        // The third comes whole, but refers to what was lost: not shown.
        val after = packer.pack(picture(500, key = false, seed = 2), 12000)
        assertTrue(back.push(after.single(), 133).isEmpty())
        assertEquals(2, back.dropped)
        // The piece that was lost turns up late: nothing given for it.
        assertTrue(back.push(lossy[1], 140).isEmpty())
        // A key picture starts again.
        val key = picture(1200, key = true, seed = 3)
        val out = packer.pack(key, 18000).flatMap { back.push(it, 200) }
        assertArrayEquals(key, out.single())
    }

    @Test
    fun a_picture_whose_last_piece_never_comes_is_given_up_after_a_while() {
        val packer = RtpPacker()
        val back = RtpAssembler(wait = 200)
        val first = packer.pack(picture(1500, key = true), 0)
        assertTrue(back.push(first[0], 0).isEmpty())
        // Long after, a new key picture is shown, and the old one is counted lost.
        val key = picture(800, key = true, seed = 4)
        assertArrayEquals(key, back.push(packer.pack(key, 30000).single(), 500).single())
        assertEquals(1, back.dropped)
    }

    @Test
    fun the_clock_wraps() {
        val packer = RtpPacker()
        val back = RtpAssembler()
        val a = picture(100, key = true)
        val b = picture(100, key = false, seed = 5)
        assertArrayEquals(a, back.push(packer.pack(a, 0xffffff00L).single(), 0).single())
        assertArrayEquals(b, back.push(packer.pack(b, 0x100L).single(), 66).single())
    }

    @Test
    fun a_longer_descriptor_is_read_past() {
        // As GStreamer's rtpvp8pay sends by default: X, then I with a 15-bit picture id.
        val payload = picture(40, key = true)
        val p = ByteArray(Rtp.HEADER + 4 + payload.size)
        p[0] = 0x80.toByte()
        p[1] = (0x80 or 96).toByte()
        p[Rtp.HEADER] = 0x90.toByte()
        p[Rtp.HEADER + 1] = 0x80.toByte()
        p[Rtp.HEADER + 2] = 0x81.toByte()
        p[Rtp.HEADER + 3] = 0x23
        System.arraycopy(payload, 0, p, Rtp.HEADER + 4, payload.size)
        assertArrayEquals(payload, RtpAssembler().push(p, 0).single())
    }
}
