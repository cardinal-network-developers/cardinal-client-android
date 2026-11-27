package network.cardinal.client

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.util.TreeMap

/**
 * A record of the base encoding (`encoding.md`): fields by key, in order.
 * Its values are what [Base] reads and writes: a [Long] for an integer, a
 * [ByteArray], a [String], a [List] or a [Record].
 */
class Record(val fields: TreeMap<Long, Any> = TreeMap()) {
    operator fun get(key: Long): Any? = fields[key]
    operator fun set(key: Long, value: Any) {
        fields[key] = value
    }

    fun with(key: Long, value: Any): Record = also { it[key] = value }
}

/**
 * Input that is not one canonical value, and the rule it breaks. From the
 * service, it is as good as a link that broke.
 */
open class Malformed(why: String) : java.io.IOException(why)

/**
 * The base encoding (`encoding.md`): every value one way only, so what is
 * read is exactly what was written, and nothing else is accepted.
 */
object Base {
    /** How deep lists and records may nest. */
    const val MAX_DEPTH = 32

    private const val MIN_INT = -(1L shl 60)
    private const val MAX_INT = (1L shl 60) - 1

    fun encode(value: Any): ByteArray = ByteArrayOutputStream().also { write(it, value) }.toByteArray()

    private fun varint(out: ByteArrayOutputStream, x: Long) {
        var v = x
        while (v and 0x7fL.inv() != 0L) {
            out.write(((v and 0x7f) or 0x80).toInt())
            v = v ushr 7
        }
        out.write(v.toInt())
    }

    private fun header(out: ByteArrayOutputStream, type: Int, n: Long) = varint(out, (n shl 3) or type.toLong())

    private fun write(out: ByteArrayOutputStream, value: Any) {
        when (value) {
            is Int -> write(out, value.toLong())
            is Long -> {
                require(value in MIN_INT..MAX_INT) { "$value is outside what an integer may be" }
                if (value >= 0) header(out, 0, value) else header(out, 1, -1 - value)
            }
            is Boolean -> header(out, 0, if (value) 1 else 0)
            is ByteArray -> {
                header(out, 2, value.size.toLong())
                out.write(value)
            }
            is String -> {
                val bytes = value.toByteArray(Charsets.UTF_8)
                header(out, 3, bytes.size.toLong())
                out.write(bytes)
            }
            is List<*> -> {
                header(out, 4, value.size.toLong())
                value.forEach { write(out, requireNotNull(it) { "a list holds no null" }) }
            }
            is Record -> {
                header(out, 5, value.fields.size.toLong())
                for ((k, v) in value.fields) {
                    require(k >= 0) { "a key is unsigned" }
                    varint(out, k)
                    write(out, v)
                }
            }
            else -> throw IllegalArgumentException("${value::class.java.simpleName} has no encoding")
        }
    }

    /** The one value `bytes` holds, with nothing after it. */
    fun decode(bytes: ByteArray): Any {
        val r = Reader(bytes)
        val v = r.value(0)
        if (r.at != bytes.size) throw Malformed("trailing bytes")
        return v
    }

    /** The one record `bytes` holds. */
    fun decodeRecord(bytes: ByteArray): Record =
        decode(bytes) as? Record ?: throw Malformed("not a record")

    private class Reader(val bytes: ByteArray) {
        var at = 0

        val left: Long get() = (bytes.size - at).toLong()

        fun varint(): Long {
            var v = 0L
            var shift = 0
            for (i in 0 until 9) {
                if (at >= bytes.size) throw Malformed("unexpected end")
                val b = bytes[at++].toInt() and 0xff
                v = v or ((b and 0x7f).toLong() shl shift)
                if (b and 0x80 == 0) {
                    if (b == 0 && i > 0) throw Malformed("non-minimal varint")
                    return v
                }
                shift += 7
            }
            throw Malformed("varint longer than 9 bytes")
        }

        fun take(n: Long): ByteArray {
            if (n > left) throw Malformed("length exceeds input")
            val out = bytes.copyOfRange(at, at + n.toInt())
            at += n.toInt()
            return out
        }

        fun value(depth: Int): Any {
            val h = varint()
            val n = h ushr 3
            return when ((h and 7).toInt()) {
                0 -> n
                1 -> -1 - n
                2 -> take(n)
                3 -> text(take(n))
                4 -> {
                    if (depth + 1 > MAX_DEPTH) throw Malformed("too deep")
                    // Every item takes a byte at least.
                    if (n > left) throw Malformed("length exceeds input")
                    // Room for at most 256 before they are read: no header
                    // makes this take more than the input holds.
                    ArrayList<Any>(minOf(n, 256L).toInt()).also { l -> repeat(n.toInt()) { l.add(value(depth + 1)) } }
                }
                5 -> {
                    if (depth + 1 > MAX_DEPTH) throw Malformed("too deep")
                    if (n > left) throw Malformed("length exceeds input")
                    val r = Record()
                    var last = -1L
                    repeat(n.toInt()) {
                        val k = varint()
                        if (k == last) throw Malformed("duplicate key")
                        if (k < last) throw Malformed("unsorted keys")
                        last = k
                        r[k] = value(depth + 1)
                    }
                    r
                }
                else -> throw Malformed("reserved type")
            }
        }

        fun text(b: ByteArray): String = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(b)).toString()
        } catch (_: CharacterCodingException) {
            throw Malformed("invalid utf-8")
        }
    }

    /** The canonical text rendering (`encoding.md#text-rendering`), for showing traffic and for tests. */
    fun render(value: Any): String = when (value) {
        is Int, is Long -> value.toString()
        is Boolean -> if (value) "1" else "0"
        is ByteArray -> "h'" + value.toHex() + "'"
        is String -> quoted(value)
        is List<*> -> value.joinToString(", ", "[", "]") { render(it!!) }
        is Record -> value.fields.entries.joinToString(", ", "{", "}") { (k, v) -> "$k: ${render(v)}" }
        else -> value.toString()
    }

    private fun quoted(s: String): String {
        val out = StringBuilder("\"")
        var i = 0
        while (i < s.length) {
            val c = s.codePointAt(i)
            when {
                c == '"'.code -> out.append("\\\"")
                c == '\\'.code -> out.append("\\\\")
                c == '\n'.code -> out.append("\\n")
                c <= 0x1f || c in 0x7f..0x9f -> out.append("\\u{").append(Integer.toHexString(c)).append('}')
                else -> out.appendCodePoint(c)
            }
            i += Character.charCount(c)
        }
        return out.append('"').toString()
    }
}

fun ByteArray.toHex(): String {
    val digits = "0123456789abcdef"
    val out = StringBuilder(size * 2)
    for (b in this) {
        val v = b.toInt() and 0xff
        out.append(digits[v shr 4]).append(digits[v and 0xf])
    }
    return out.toString()
}

/** The bytes a string of hex digits spells, or null where it spells none. */
fun String.hexBytes(): ByteArray? {
    if (length % 2 != 0) return null
    val out = ByteArray(length / 2)
    for (i in out.indices) {
        val hi = Character.digit(this[2 * i], 16)
        val lo = Character.digit(this[2 * i + 1], 16)
        if (hi < 0 || lo < 0) return null
        out[i] = ((hi shl 4) or lo).toByte()
    }
    return out
}
