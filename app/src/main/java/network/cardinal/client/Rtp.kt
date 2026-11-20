package network.cardinal.client

/**
 * VP8 in RTP, as a call's video goes on the wire (core `proposals/video.md`):
 * each frame is one RTP packet (RFC 3550) carrying VP8 as RFC 7741 says,
 * payload type 96, a 90 kHz clock, at most [MOST] bytes.
 *
 * Nothing here touches Android, so it is tested on the computer.
 */
object Rtp {
    /** The most bytes in one packet. */
    const val MOST = 1000
    const val PAYLOAD_TYPE = 96
    const val HEADER = 12

    /** Whether a VP8 picture is a key picture (RFC 6386: the P bit is 0). */
    fun isKey(picture: ByteArray): Boolean = picture.isNotEmpty() && picture[0].toInt() and 1 == 0
}

/**
 * Cuts each VP8 picture into RTP packets. The descriptor is the shortest
 * RFC 7741 allows, one byte: S on the picture's first packet, partition 0.
 */
class RtpPacker(private val ssrc: Int = java.util.Random().nextInt()) {
    private var seq = java.util.Random().nextInt(0x10000)

    /** The packets of one picture, taken at `timestamp` on the 90 kHz clock. */
    fun pack(picture: ByteArray, timestamp: Long): List<ByteArray> {
        val room = Rtp.MOST - Rtp.HEADER - 1
        val pieces = maxOf(1, (picture.size + room - 1) / room)
        return (0 until pieces).map { i ->
            val from = i * room
            val to = minOf(picture.size, from + room)
            val last = i == pieces - 1
            val p = ByteArray(Rtp.HEADER + 1 + (to - from))
            p[0] = 0x80.toByte()
            p[1] = ((if (last) 0x80 else 0) or Rtp.PAYLOAD_TYPE).toByte()
            p[2] = (seq shr 8).toByte()
            p[3] = seq.toByte()
            val ts = timestamp.toInt()
            for (b in 0 until 4) p[4 + b] = (ts shr (24 - 8 * b)).toByte()
            for (b in 0 until 4) p[8 + b] = (ssrc shr (24 - 8 * b)).toByte()
            p[Rtp.HEADER] = if (i == 0) 0x10 else 0x00
            System.arraycopy(picture, from, p, Rtp.HEADER + 1, to - from)
            seq = (seq + 1) and 0xffff
            p
        }
    }
}

/**
 * Puts VP8 pictures back together from RTP packets, in whatever order they
 * come. A picture is whole when it has its first packet (S, partition 0), its
 * last (the marker bit), and every sequence number between. One not whole
 * after [wait] milliseconds is dropped; after a drop, pictures wait for the
 * next key picture, since the ones between refer to what was lost.
 */
class RtpAssembler(private val wait: Long = 200) {
    private class Piece(val seq: Int, val start: Boolean, val end: Boolean, val payload: ByteArray)

    private class Picture(val first: Long) {
        val pieces = HashMap<Int, Piece>()
    }

    /** Ten seconds on the 90 kHz clock. */
    private val RESTART = 900_000

    private val pictures = LinkedHashMap<Long, Picture>()
    private var needKey = true
    private var lastDone: Long? = null

    /** Pictures dropped for a missing piece, or while waiting for a key. */
    var dropped = 0
        private set

    /** Takes a packet that came at `now` (ms), and gives the pictures now whole. */
    fun push(packet: ByteArray, now: Long): List<ByteArray> {
        val piece = parse(packet) ?: return expire(now)
        val ts = timestamp(packet)
        // A picture already given, or given up on, is not started again.
        val done = lastDone
        // Far from the last, the sender started again: so does this.
        if (done != null && kotlin.math.abs(newer(done, ts)) > RESTART) {
            lastDone = null
            pictures.clear()
            needKey = true
        } else if (done != null && newer(ts, done) >= 0) {
            return expire(now)
        }
        val picture = pictures.getOrPut(ts) { Picture(now) }
        picture.pieces[piece.seq] = piece
        val out = ArrayList<ByteArray>()
        whole(picture)?.let { bytes ->
            // Anything older than a whole picture will not be shown.
            for (older in pictures.keys.filter { newer(it, ts) > 0 }) {
                pictures.remove(older)
                dropped += 1
                needKey = true
            }
            pictures.remove(ts)
            lastDone = ts
            if (needKey && !Rtp.isKey(bytes)) {
                dropped += 1
            } else {
                needKey = false
                out.add(bytes)
            }
        }
        return out + expire(now)
    }

    private fun expire(now: Long): List<ByteArray> {
        val old = pictures.entries.filter { now - it.value.first > wait }.map { it.key }
        for (ts in old) {
            pictures.remove(ts)
            dropped += 1
            needKey = true
            val done = lastDone
            if (done == null || newer(done, ts) > 0) lastDone = ts
        }
        return emptyList()
    }

    /** How far `a` is behind `b` on a 32-bit clock that wraps: above 0 when older. */
    private fun newer(a: Long, b: Long): Int = (b - a).toInt()

    private fun whole(p: Picture): ByteArray? {
        val first = p.pieces.values.firstOrNull { it.start } ?: return null
        val last = p.pieces.values.firstOrNull { it.end } ?: return null
        val count = ((last.seq - first.seq) and 0xffff) + 1
        if (count > p.pieces.size) return null
        val parts = (0 until count).map { p.pieces[(first.seq + it) and 0xffff] ?: return null }
        val out = java.io.ByteArrayOutputStream()
        for (part in parts) out.write(part.payload)
        return out.toByteArray()
    }

    private fun timestamp(p: ByteArray): Long =
        ((p[4].toLong() and 0xff) shl 24) or ((p[5].toLong() and 0xff) shl 16) or
            ((p[6].toLong() and 0xff) shl 8) or (p[7].toLong() and 0xff)

    /** The packet's place and its VP8 payload, past the RFC 7741 descriptor. */
    private fun parse(p: ByteArray): Piece? {
        if (p.size < Rtp.HEADER + 1 || (p[0].toInt() and 0xc0) != 0x80) return null
        if ((p[1].toInt() and 0x7f) != Rtp.PAYLOAD_TYPE) return null
        val padding = p[0].toInt() and 0x20 != 0
        val extension = p[0].toInt() and 0x10 != 0
        var at = Rtp.HEADER + 4 * (p[0].toInt() and 0x0f)
        if (extension) {
            if (p.size < at + 4) return null
            val words = ((p[at + 2].toInt() and 0xff) shl 8) or (p[at + 3].toInt() and 0xff)
            at += 4 + 4 * words
        }
        val end = if (padding) p.size - (p.last().toInt() and 0xff) else p.size
        if (at >= end) return null
        val d = p[at].toInt() and 0xff
        val start = d and 0x10 != 0 && d and 0x07 == 0
        at += 1
        if (d and 0x80 != 0) {
            if (at >= end) return null
            val x = p[at].toInt() and 0xff
            at += 1
            if (x and 0x80 != 0) {
                if (at >= end) return null
                at += if (p[at].toInt() and 0x80 != 0) 2 else 1
            }
            if (x and 0x40 != 0) at += 1
            if (x and 0x30 != 0) at += 1
        }
        if (at > end) return null
        val seq = ((p[2].toInt() and 0xff) shl 8) or (p[3].toInt() and 0xff)
        val marker = p[1].toInt() and 0x80 != 0
        return Piece(seq, start, marker, p.copyOfRange(at, end))
    }
}
