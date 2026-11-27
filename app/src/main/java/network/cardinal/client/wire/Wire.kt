@file:Suppress("UNCHECKED_CAST")

package network.cardinal.client.wire

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CharsetDecoder
import java.nio.charset.CodingErrorAction
import network.cardinal.client.Malformed
import network.cardinal.client.ServiceError
import network.cardinal.client.toHex

/*
 * The typed records' shared routines: what every record generated in
 * Interface.kt (from interface/interface.bin, by the generator in the unit
 * tests, `GeneratedTest`) is written and read by. A generated record is
 * only its fields and the list of them ([Desc]); measuring, writing,
 * reading, checking, comparing, showing and paging are written once here,
 * so that a record costs its fields and no more code. Bytes stay bytes
 * from the socket to the record: no tree by name, no hex.
 */


/**
 * What a field holds, as `interface.bin` says: text, bytes (of one length
 * where [size] says), uint, int, bool, ref, kind, int or text, a list of
 * [item], or the record named [record].
 */
class Ty internal constructor(@JvmField val code: Int, @JvmField val size: Int = -1, @JvmField val item: Ty? = null, @JvmField val record: String? = null) {
    /** The record's list of fields, found by name once: a record may hold itself. */
    internal val desc: Desc<*> by lazy { Descs.named(record!!) }

    companion object {
        const val C_TEXT = 0
        const val C_BYTES = 1
        const val C_UINT = 2
        const val C_INT = 3
        const val C_BOOL = 4
        const val C_REF = 5
        const val C_KIND = 6
        const val C_SCALAR = 7
        const val C_LIST = 8
        const val C_REC = 9

        @JvmField val TEXT = Ty(C_TEXT)
        @JvmField val BYTES = Ty(C_BYTES)
        @JvmField val UINT = Ty(C_UINT)
        @JvmField val INT = Ty(C_INT)
        @JvmField val BOOL = Ty(C_BOOL)
        @JvmField val REF = Ty(C_REF)
        @JvmField val KIND = Ty(C_KIND)
        @JvmField val SCALAR = Ty(C_SCALAR)

        /**
         * A type as a layout writes it: `T` text, `B` bytes (`B32` of 32),
         * `U` uint, `I` int, `O` bool, `R` ref, `K` kind, `S` int or text,
         * `L` a list of what follows, `@` the record named by the rest.
         */
        fun of(s: String, at: Int = 0): Ty = when (s[at]) {
            'T' -> TEXT
            'B' -> if (at + 1 < s.length) Ty(C_BYTES, size = s.substring(at + 1).toInt()) else BYTES
            'U' -> UINT
            'I' -> INT
            'O' -> BOOL
            'R' -> REF
            'K' -> KIND
            'S' -> SCALAR
            'L' -> Ty(C_LIST, item = of(s, at + 1))
            '@' -> Ty(C_REC, record = s.substring(at + 1))
            else -> throw IllegalStateException("no type $s")
        }
    }
}

/** A field: its number, its name in the tables, what it holds, and whether a message may leave it out. */
class F(@JvmField val n: Int, @JvmField val name: String, @JvmField val ty: Ty, @JvmField val optional: Boolean)

/** A ref (`apps.md`, Numbers): text a person typed, or an id's bytes, which name that id alone. */
sealed class Ref {
    class Typed(@JvmField val text: String) : Ref() {
        override fun equals(other: Any?) = other is Typed && other.text == text
        override fun hashCode() = text.hashCode()
        override fun toString() = Show.text(text)
    }

    class Id(@JvmField val bytes: ByteArray) : Ref() {
        override fun equals(other: Any?) = other is Id && other.bytes.contentEquals(bytes)
        override fun hashCode() = bytes.contentHashCode()
        override fun toString() = "h'${bytes.toHex()}'"
    }
}

/** A kind: a small number, or the bytes that name one. */
sealed class Kind {
    data class Number(val n: Long) : Kind()

    class Named(@JvmField val bytes: ByteArray) : Kind() {
        override fun equals(other: Any?) = other is Named && other.bytes.contentEquals(bytes)
        override fun hashCode() = bytes.contentHashCode()
        override fun toString() = "h'${bytes.toHex()}'"
    }
}

/** An int or text. */
sealed class Scalar {
    data class Int(val n: Long) : Scalar()
    data class Text(val text: String) : Scalar()
}

/**
 * A record of the interface: its fields' values in the order of [wireDesc]'s
 * fields, null for one left out. Two are equal where their values are, bytes
 * by their content.
 */
abstract class Typed(@JvmField val wireDesc: Desc<*>) {
    abstract fun wireValues(): Array<Any?>

    override fun equals(other: Any?): Boolean =
        other is Typed && other.wireDesc === wireDesc && other.wireValues().contentDeepEquals(wireValues())

    override fun hashCode() = wireValues().contentDeepHashCode()

    /** The text rendering, with the tables' names. */
    override fun toString() = Show.record(this)
}

/** What makes each record of a kind from its values: one method for all of them, by [Desc.id]. */
abstract class Maker {
    abstract fun make(id: Int, v: Array<Any?>): Typed
}

/**
 * A record's list of fields, by number: its [layout], `number:name:type`
 * apart by `|`, `?` before a type a message may leave out (types as
 * [Ty.of] reads them), read once when first used; and how one is made.
 */
open class Desc<R : Typed>(@JvmField val name: String, private val layout: String, private val maker: Maker, private val id: Int) {
    val fields: Array<F> by lazy {
        if (layout.isEmpty()) {
            arrayOf()
        } else {
            layout.split('|').map { f ->
                val a = f.indexOf(':')
                val b = f.indexOf(':', a + 1)
                val opt = f[b + 1] == '?'
                F(f.substring(0, a).toInt(), f.substring(a + 1, b), Ty.of(f, if (opt) b + 2 else b + 1), opt)
            }.toTypedArray()
        }
    }

    /** The place in [fields] of each number, plus one; 0 for a number not declared. */
    private val places: IntArray by lazy {
        IntArray((fields.maxOfOrNull { it.n } ?: 0) + 1).also { p -> fields.forEachIndexed { i, f -> p[f.n] = i + 1 } }
    }

    internal fun place(key: Long): Int = places.let { if (key < it.size) it[key.toInt()] - 1 else -1 }

    /** The place of the field of this name; -1 where there is none. */
    fun indexOf(name: String): Int = fields.indexOfFirst { it.name == name }

    fun make(v: Array<Any?>): R = maker.make(id, v) as R
}

/** A message of a stream (`watch`'s events, `call-media`'s frames): its number is key 0. */
class MessageDesc<R : Typed>(@JvmField val n: Long, name: String, layout: String, maker: Maker, id: Int) : Desc<R>(name, layout, maker, id)

/** How a request's answer comes (`apps.md`, Pages). */
enum class Page { Whole, After, Before }

/** A request's arguments, and so the request: [request] says which. */
abstract class Args<R : Typed>(@JvmField val request: Request<R>) : Typed(request)

/**
 * A request: its number and name, how its answer pages and through which
 * of the reply's [lists] (apart by commas), its reply's fields, whether a
 * stream follows it, and its arguments' fields (this list).
 */
class Request<R : Typed>(
    @JvmField val n: Long,
    name: String,
    @JvmField val page: Page,
    lists: String,
    @JvmField val reply: Desc<R>,
    @JvmField val stream: Boolean,
    layout: String,
    maker: Maker,
    id: Int,
) : Desc<Args<R>>(name, layout, maker, id) {
    internal val after by lazy { indexOf("after") }
    internal val more by lazy { reply.indexOf("more") }
    internal val next by lazy { reply.indexOf("next") }
    internal val lists: IntArray by lazy {
        lists.split(',').filter { it.isNotEmpty() }
            .map { l -> reply.indexOf(l).also { require(it >= 0) { "$name pages $l" } } }.toIntArray()
    }
}

/** A reply with nothing in it but that it was done. */
class Done private constructor() : Typed(DONE) {
    override fun wireValues() = arrayOf<Any?>()

    internal companion object : Maker() {
        val ONE by lazy { Done() }
        override fun make(id: Int, v: Array<Any?>): Typed = ONE
    }
}

/** The reply of every request that answers only that it was done. */
@JvmField val DONE = Desc<Done>("done", "", Done, 0)

/**
 * A message that is the base encoding but not what the interface declares:
 * a field of another type than its table says, one always sent that is not
 * there, bytes of the wrong length. It names the record and field.
 */
class NotAsDeclared(why: String) : Malformed(why)

/** Writing and reading the interface's messages. */
object Wire {
    /** The most a message may be (`apps.md#the-local-interface`). */
    const val MAX_MESSAGE = 256 * 1024
    const val TOO_LARGE = 4L
    private const val MALFORMED = 2L
    private const val MAX_INT = (1L shl 60) - 1
    private const val MIN_INT = -(1L shl 60)
    const val MAX_DEPTH = 32

    /** The most items a list's header makes room for before they are read, as the reference's `MOST_RESERVED`. */
    const val MOST_RESERVED = 256L

    /** A request as a message: key 0 its number, then its arguments. */
    fun encode(args: Args<*>): ByteArray = write(args.request, args.wireValues(), args.request.n)

    /** A message of a stream: key 0 what it is, then its fields. */
    fun encode(message: Typed): ByteArray {
        val d = message.wireDesc as MessageDesc<*>
        return write(d, message.wireValues(), d.n)
    }

    /**
     * A reply to [args] off the wire, or the service's no ([ServiceError]):
     * its status and why, and of error 4 which item was too large.
     */
    fun <R : Typed> reply(args: Args<R>, msg: ByteArray): R = reply(args.request.reply, msg)

    fun <R : Typed> reply(desc: Desc<R>, msg: ByteArray): R {
        val r = In(msg)
        val count = r.recordHeader()
        // One record, whose key 0 is not its status: not as a reply is declared.
        if (count == 0L) throw NotAsDeclared("a reply's key 0 is its status")
        if (r.varint() != 0L) throw NotAsDeclared("a reply's key 0 is its status")
        val h = r.varint()
        if (h and 7 >= 6L) throw Malformed("reserved type")
        if (h and 7 != 0L) throw NotAsDeclared("a reply's key 0 is its status")
        val status = h ushr 3
        if (status != 0L) {
            val e = r.fields(ERROR, count - 1, 0, 0L, 1L)
            r.end()
            val why = (e[0] as String?).orEmpty().ifEmpty { errorName(status) }
            throw ServiceError(why, status, e[1] as Long?, (e[2] as ByteArray?)?.toHex(), e[2] as ByteArray?)
        }
        val v = r.fields(desc, count - 1, 0, 0L, 2L)
        r.end()
        return desc.make(v)
    }

    /**
     * A message of a stream off the wire; null for one of a kind this client
     * does not know (a later service's), read to its end as strictly as any,
     * as the reference reads one.
     */
    fun read(msg: ByteArray, kinds: Array<out MessageDesc<*>>): Typed? {
        val r = In(msg)
        val count = r.recordHeader()
        if (count == 0L || r.varint() != 0L) throw NotAsDeclared("a stream's message is named by key 0")
        val h = r.varint()
        if (h and 7 >= 6L) throw Malformed("reserved type")
        if (h and 7 != 0L) throw NotAsDeclared("a stream's message is named by key 0")
        val kind = kinds.firstOrNull { it.n == h ushr 3 }
        if (kind == null) {
            r.fields(DONE, count - 1, 0, 0L, 1L)
            r.end()
            return null
        }
        val v = r.fields(kind, count - 1, 0, 0L, 1L)
        r.end()
        return kind.make(v)
    }

    /** What the errors' numbers are called, where the service gave no words. */
    fun errorName(status: Long) = when (status) {
        1L -> "failed"
        2L -> "malformed"
        3L -> "unknown request"
        4L -> "too large"
        5L -> "needs words"
        6L -> "needs for"
        else -> "error $status"
    }

    /** What an error's reply carries: why (key 1), and of error 4 where (`at`, `id`). */
    private val ERROR = Desc<Done>("error", "1:why:?T|2:at:?U|3:id:?B", Done, 0)

    /**
     * Asks with [once], and where the answer comes in pages by position
     * (`after`), page by page, put together, unless [args] ask for a page of
     * their own. An item too large for a message on its own (error 4, saying
     * where) is left out, and what comes after it is still asked for; with
     * nothing else to show, the error is the answer.
     */
    fun <R : Typed> paged(args: Args<R>, maxPages: Int, once: (Args<R>) -> R): R {
        val q = args.request
        val given = args.wireValues()
        if (q.page != Page.After || q.after < 0 || given[q.after] != null) return once(args)
        val pages = mutableListOf<R>()
        var after: Long? = null
        var tooLarge: ServiceError? = null
        for (asked in 0 until maxPages) {
            val next = q.make(given.copyOf().also { it[q.after] = after }) as Args<R>
            val page = try {
                once(next)
            } catch (e: ServiceError) {
                val at = e.at
                if (e.status != TOO_LARGE || at == null || at < (after ?: 0L)) throw e
                tooLarge = e
                after = at + 1
                continue
            }
            pages += page
            val v = page.wireValues()
            if (v[q.more] != true || v[q.next] == null) break
            after = v[q.next] as Long
        }
        return when {
            pages.isEmpty() -> throw tooLarge ?: ServiceError("${q.name}: no answer", MALFORMED)
            pages.size == 1 && tooLarge == null -> pages[0]
            else -> {
                val v = pages[0].wireValues().copyOf()
                for (l in q.lists) {
                    val all = pages.mapNotNull { it.wireValues()[l] as List<*>? }
                    if (all.isNotEmpty()) v[l] = all.flatten()
                }
                v[q.more] = false
                v[q.next] = null
                q.reply.make(v)
            }
        }
    }

    // Writing: measured first, then written into one array of exactly that size.

    private fun varintSize(x: Long): Int {
        var v = x
        var n = 1
        while (v and 0x7fL.inv() != 0L) {
            v = v ushr 7
            n += 1
        }
        return n
    }

    private fun headSize(n: Long) = varintSize(n shl 3)

    /**
     * The message: measured, then written into one array of exactly that
     * size. Text is encoded once, as it is measured ([Texts]), and those
     * bytes are what is written: measuring and writing cannot disagree. A
     * string Java cannot encode whole (an unpaired surrogate) is sent as
     * its encoder writes it, with "?" for what it cannot, as the way by
     * name sent it.
     */
    private fun write(desc: Desc<*>, values: Array<Any?>, kind: Long): ByteArray {
        val texts = Texts()
        val size = measureFields(texts, desc, values, kind)
        val out = Out(ByteArray(size), texts.encoded)
        writeFields(out, desc, values, kind)
        check(out.at == size && out.text == texts.encoded.size) { "${desc.name} was written otherwise than measured" }
        return out.b
    }

    /** Each string's bytes, in the order measuring met them, which is the order writing meets them. */
    private class Texts {
        val encoded = ArrayList<ByteArray>()

        fun size(s: String): Int {
            val b = s.toByteArray(Charsets.UTF_8)
            encoded.add(b)
            return b.size
        }
    }

    private fun unencodable(desc: Desc<*>, f: F, why: String): Nothing =
        throw IllegalArgumentException("${desc.name}.${f.name} $why")

    private fun measureFields(t: Texts, desc: Desc<*>, values: Array<Any?>, kind: Long): Int {
        var count = 0L
        var size = 0
        if (kind >= 0) {
            count += 1
            size += 1 + headSize(kind)
        }
        for (i in desc.fields.indices) {
            val v = values[i]
            if (v == null) {
                if (!desc.fields[i].optional) unencodable(desc, desc.fields[i], "is always sent")
                continue
            }
            count += 1
            size += varintSize(desc.fields[i].n.toLong()) + measure(t, desc, desc.fields[i], desc.fields[i].ty, v)
        }
        return headSize(count) + size
    }

    private fun measure(t: Texts, desc: Desc<*>, f: F, ty: Ty, v: Any): Int = when (ty.code) {
        Ty.C_TEXT -> t.size(v as String).let { headSize(it.toLong()) + it }
        Ty.C_BYTES -> (v as ByteArray).let {
            if (ty.size >= 0 && it.size != ty.size) unencodable(desc, f, "should be ${ty.size} bytes, not ${it.size}")
            headSize(it.size.toLong()) + it.size
        }
        Ty.C_UINT -> (v as Long).let {
            if (it < 0 || it > MAX_INT) unencodable(desc, f, "should be below 2^60, not $it")
            headSize(it)
        }
        Ty.C_INT -> int(desc, f, v as Long)
        Ty.C_BOOL -> { v as Boolean; 1 }
        Ty.C_REF -> when (val r = v as Ref) {
            is Ref.Typed -> measure(t, desc, f, Ty.TEXT, r.text)
            is Ref.Id -> measure(t, desc, f, Ty.BYTES, r.bytes)
        }
        Ty.C_KIND -> when (val k = v as Kind) {
            is Kind.Number -> measure(t, desc, f, Ty.UINT, k.n)
            is Kind.Named -> measure(t, desc, f, Ty.BYTES, k.bytes)
        }
        Ty.C_SCALAR -> when (val x = v as Scalar) {
            is Scalar.Int -> int(desc, f, x.n)
            is Scalar.Text -> measure(t, desc, f, Ty.TEXT, x.text)
        }
        Ty.C_LIST -> (v as List<*>).let { l -> headSize(l.size.toLong()) + l.sumOf { measure(t, desc, f, ty.item!!, it!!) } }
        else -> (v as Typed).let { measureFields(t, it.wireDesc, it.wireValues(), -1) }
    }

    private fun int(desc: Desc<*>, f: F, n: Long): Int {
        if (n < MIN_INT || n > MAX_INT) unencodable(desc, f, "should be within ±2^60, not $n")
        return if (n >= 0) headSize(n) else headSize(-1 - n)
    }

    private class Out(val b: ByteArray, val texts: List<ByteArray>) {
        var at = 0

        /** The next of [texts] to write. */
        var text = 0

        fun varint(x: Long) {
            var v = x
            while (v and 0x7fL.inv() != 0L) {
                b[at++] = ((v and 0x7f) or 0x80).toByte()
                v = v ushr 7
            }
            b[at++] = v.toByte()
        }

        fun head(type: Int, n: Long) = varint((n shl 3) or type.toLong())

        fun bytes(x: ByteArray, type: Int) {
            head(type, x.size.toLong())
            System.arraycopy(x, 0, b, at, x.size)
            at += x.size
        }
    }

    private fun writeFields(out: Out, desc: Desc<*>, values: Array<Any?>, kind: Long) {
        var count = if (kind >= 0) 1L else 0L
        for (v in values) if (v != null) count += 1
        out.head(5, count)
        if (kind >= 0) {
            out.varint(0)
            out.head(0, kind)
        }
        for (i in desc.fields.indices) {
            val v = values[i] ?: continue
            out.varint(desc.fields[i].n.toLong())
            put(out, desc.fields[i].ty, v)
        }
    }

    private fun put(out: Out, ty: Ty, v: Any) {
        when (ty.code) {
            Ty.C_TEXT -> out.bytes(out.texts[out.text++], 3)
            Ty.C_BYTES -> out.bytes(v as ByteArray, 2)
            Ty.C_UINT -> out.head(0, v as Long)
            Ty.C_INT -> putInt(out, v as Long)
            Ty.C_BOOL -> out.head(0, if (v as Boolean) 1 else 0)
            Ty.C_REF -> when (v) {
                is Ref.Typed -> put(out, Ty.TEXT, v.text)
                is Ref.Id -> put(out, Ty.BYTES, v.bytes)
            }
            Ty.C_KIND -> when (v) {
                is Kind.Number -> out.head(0, v.n)
                is Kind.Named -> put(out, Ty.BYTES, v.bytes)
            }
            Ty.C_SCALAR -> when (v) {
                is Scalar.Int -> putInt(out, v.n)
                is Scalar.Text -> put(out, Ty.TEXT, v.text)
            }
            Ty.C_LIST -> (v as List<*>).let { l ->
                out.head(4, l.size.toLong())
                for (x in l) put(out, ty.item!!, x!!)
            }
            else -> (v as Typed).let { writeFields(out, it.wireDesc, it.wireValues(), -1) }
        }
    }

    private fun putInt(out: Out, n: Long) = if (n >= 0) out.head(0, n) else out.head(1, -1 - n)

    // Reading: straight from the message's bytes into each record's values,
    // as strictly as the base encoding reads (`encoding.md`), and then as the
    // tables declare.

    private class In(val b: ByteArray) {
        var at = 0
        private var utf8: CharsetDecoder? = null

        fun varint(): Long {
            var v = 0L
            var shift = 0
            for (i in 0 until 9) {
                if (at >= b.size) throw Malformed("unexpected end")
                val c = b[at++].toInt() and 0xff
                v = v or ((c and 0x7f).toLong() shl shift)
                if (c and 0x80 == 0) {
                    if (c == 0 && i > 0) throw Malformed("non-minimal varint")
                    return v
                }
                shift += 7
            }
            throw Malformed("varint longer than 9 bytes")
        }

        fun end() {
            if (at != b.size) throw Malformed("trailing bytes")
        }

        fun recordHeader(): Long {
            val h = varint()
            if (h and 7 != 5L) throw Malformed("not a record")
            val n = h ushr 3
            if (n > b.size - at) throw Malformed("length exceeds input")
            return n
        }

        fun take(n: Long): ByteArray {
            if (n > b.size - at) throw Malformed("length exceeds input")
            val out = b.copyOfRange(at, at + n.toInt())
            at += n.toInt()
            return out
        }

        fun text(n: Long): String {
            if (n > b.size - at) throw Malformed("length exceeds input")
            val len = n.toInt()
            // Plain ASCII, as most is, needs no decoder to be sure of it.
            var ascii = true
            for (i in at until at + len) if (b[i] < 0) { ascii = false; break }
            val s = if (ascii) {
                String(b, at, len, Charsets.ISO_8859_1)
            } else {
                val d = utf8 ?: Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .also { utf8 = it }
                try {
                    d.reset().decode(ByteBuffer.wrap(b, at, len)).toString()
                } catch (_: CharacterCodingException) {
                    throw Malformed("invalid utf-8")
                }
            }
            at += len
            return s
        }

        /** A value of no field this client knows: read as strictly, and passed over. */
        fun skip(depth: Int) {
            val h = varint()
            val n = h ushr 3
            when ((h and 7).toInt()) {
                0, 1 -> {}
                2 -> { if (n > b.size - at) throw Malformed("length exceeds input"); at += n.toInt() }
                3 -> text(n)
                4 -> {
                    if (depth + 1 > MAX_DEPTH) throw Malformed("too deep")
                    if (n > b.size - at) throw Malformed("length exceeds input")
                    repeat(n.toInt()) { skip(depth + 1) }
                }
                5 -> {
                    if (depth + 1 > MAX_DEPTH) throw Malformed("too deep")
                    if (n > b.size - at) throw Malformed("length exceeds input")
                    var last = -1L
                    repeat(n.toInt()) {
                        val k = varint()
                        if (k == last) throw Malformed("duplicate key")
                        if (k < last) throw Malformed("unsorted keys")
                        last = k
                        skip(depth + 1)
                    }
                }
                else -> throw Malformed("reserved type")
            }
        }

        /**
         * [count] more fields of a record whose last key read was [last],
         * into [desc]'s values: those numbered below [first] (status and why)
         * and those not declared passed over, every field always sent there.
         */
        fun fields(desc: Desc<*>, count: Long, depth: Int, last0: Long, first: Long): Array<Any?> {
            val fs = desc.fields
            val v = arrayOfNulls<Any>(fs.size)
            var last = last0
            var i = 0L
            while (i < count) {
                val k = varint()
                if (k == last) throw Malformed("duplicate key")
                if (k < last) throw Malformed("unsorted keys")
                last = k
                val p = if (k >= first) desc.place(k) else -1
                if (p < 0) skip(depth + 1) else v[p] = value(desc, fs[p], fs[p].ty, depth + 1)
                i += 1
            }
            for (j in fs.indices) {
                if (v[j] == null && !fs[j].optional) throw NotAsDeclared("${desc.name}: ${fs[j].name} is always sent, and is not there")
            }
            return v
        }

        private fun wrong(desc: Desc<*>, f: F, what: String): Nothing =
            throw NotAsDeclared("${desc.name}: ${f.name} should be $what")

        fun value(desc: Desc<*>, f: F, ty: Ty, depth: Int): Any {
            val h = varint()
            val type = (h and 7).toInt()
            val n = h ushr 3
            // No value is of these: not the base encoding at all, whatever was declared.
            if (type >= 6) throw Malformed("reserved type")
            return when (ty.code) {
                Ty.C_TEXT -> if (type == 3) text(n) else wrong(desc, f, "text")
                Ty.C_BYTES -> when {
                    type != 2 -> wrong(desc, f, "bytes")
                    ty.size >= 0 && n != ty.size.toLong() -> wrong(desc, f, "${ty.size} bytes, not $n")
                    else -> take(n)
                }
                Ty.C_UINT -> if (type == 0) n else wrong(desc, f, "a uint")
                Ty.C_INT -> when (type) {
                    0 -> n
                    1 -> -1 - n
                    else -> wrong(desc, f, "an int")
                }
                Ty.C_BOOL -> if (type == 0 && n <= 1) n == 1L else wrong(desc, f, "0 or 1")
                Ty.C_REF -> when (type) {
                    3 -> Ref.Typed(text(n))
                    2 -> Ref.Id(take(n))
                    else -> wrong(desc, f, "text or bytes")
                }
                Ty.C_KIND -> when (type) {
                    0 -> Kind.Number(n)
                    2 -> Kind.Named(take(n))
                    else -> wrong(desc, f, "a uint or bytes")
                }
                Ty.C_SCALAR -> when (type) {
                    0 -> Scalar.Int(n)
                    1 -> Scalar.Int(-1 - n)
                    3 -> Scalar.Text(text(n))
                    else -> wrong(desc, f, "an int or text")
                }
                Ty.C_LIST -> {
                    if (type != 4) wrong(desc, f, "a list")
                    if (depth + 1 > MAX_DEPTH) throw Malformed("too deep")
                    // Every item takes a byte at least.
                    if (n > b.size - at) throw Malformed("length exceeds input")
                    val item = ty.item!!
                    // Room for no more than [MOST_RESERVED] at first, however
                    // many the header claims: the list grows as items come, so
                    // no header can make a reader take more than the input
                    // holds (`encoding.md`, Limits), as the reference reads.
                    val out = ArrayList<Any>(minOf(n, MOST_RESERVED).toInt())
                    repeat(n.toInt()) { out.add(value(desc, f, item, depth + 1)) }
                    out
                }
                else -> {
                    if (type != 5) wrong(desc, f, "a record")
                    if (depth + 1 > MAX_DEPTH) throw Malformed("too deep")
                    if (n > b.size - at) throw Malformed("length exceeds input")
                    val d = ty.desc
                    d.make(fields(d, n, depth, -1L, 0L))
                }
            }
        }
    }
}

/** The text rendering (`encoding.md#text-rendering`) with the tables' names, for tools and tests. */
internal object Show {
    fun record(r: Typed): String {
        val d = r.wireDesc
        val v = r.wireValues()
        return d.fields.indices.filter { v[it] != null }
            .joinToString(", ", "{", "}") { "${d.fields[it].name}: ${value(v[it]!!)}" }
    }

    fun value(v: Any): String = when (v) {
        is Typed -> record(v)
        is ByteArray -> "h'${v.toHex()}'"
        is String -> text(v)
        is Boolean -> if (v) "1" else "0"
        is List<*> -> v.joinToString(", ", "[", "]") { value(it!!) }
        is Ref, is Kind -> v.toString()
        is Scalar.Int -> v.n.toString()
        is Scalar.Text -> text(v.text)
        else -> v.toString()
    }

    fun text(s: String) = network.cardinal.client.Base.render(s)
}
