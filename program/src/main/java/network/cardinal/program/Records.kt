package network.cardinal.program

import java.io.ByteArrayOutputStream
import java.util.TreeMap

/**
 * The base encoding (`encoding.md`), as little of it as a program needs:
 * an integer is a [Long], a bool written as one (0 or 1), bytes a
 * [ByteArray], text a [String], a list a [List], a record a [Map] from key
 * to value. Written canonically (keys in order, shortest lengths), as the
 * service accepts nothing else; read strictly enough for a test.
 */
object Records {
    fun encode(value: Any): ByteArray = ByteArrayOutputStream().also { write(it, value) }.toByteArray()

    fun record(vararg fields: Pair<Long, Any?>): Map<Long, Any> =
        TreeMap<Long, Any>().apply { for ((k, v) in fields) if (v != null) put(k, v) }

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
            is Long -> if (value >= 0) header(out, 0, value) else header(out, 1, -1 - value)
            is Boolean -> header(out, 0, if (value) 1 else 0)
            is ByteArray -> {
                header(out, 2, value.size.toLong())
                out.write(value)
            }
            is String -> {
                val b = value.toByteArray(Charsets.UTF_8)
                header(out, 3, b.size.toLong())
                out.write(b)
            }
            is List<*> -> {
                header(out, 4, value.size.toLong())
                value.forEach { write(out, it!!) }
            }
            is Map<*, *> -> {
                val sorted = value.entries.sortedBy { it.key as Long }
                header(out, 5, sorted.size.toLong())
                for ((k, v) in sorted) {
                    varint(out, k as Long)
                    write(out, v!!)
                }
            }
            else -> throw IllegalArgumentException("${value::class.java.simpleName} has no encoding")
        }
    }

    /** The one value [bytes] hold. */
    fun decode(bytes: ByteArray): Any {
        var at = 0
        fun varint(): Long {
            var x = 0L
            var shift = 0
            while (true) {
                require(at < bytes.size && shift < 64) { "cut short" }
                val b = bytes[at++].toInt() and 0xff
                x = x or ((b and 0x7f).toLong() shl shift)
                if (b and 0x80 == 0) return x
                shift += 7
            }
        }
        fun take(n: Long): ByteArray {
            require(n >= 0 && at + n <= bytes.size) { "cut short" }
            return bytes.copyOfRange(at, at + n.toInt()).also { at += n.toInt() }
        }
        fun value(depth: Int): Any {
            require(depth < 32) { "too deep" }
            val h = varint()
            val n = h ushr 3
            return when ((h and 7).toInt()) {
                0 -> n
                1 -> -1 - n
                2 -> take(n)
                3 -> String(take(n), Charsets.UTF_8)
                4 -> List(n.toInt()) { value(depth + 1) }
                5 -> TreeMap<Long, Any>().apply { repeat(n.toInt()) { put(varint(), value(depth + 1)) } }
                else -> throw IllegalArgumentException("no type ${h and 7}")
            }
        }
        val v = value(0)
        require(at == bytes.size) { "trailing bytes" }
        return v
    }
}
