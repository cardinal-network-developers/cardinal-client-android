package network.cardinal.client

import network.cardinal.client.wire.Wire

/**
 * The way by name, which the app asked and read by before its records were
 * typed, kept whole for the tests that hold the typed way to it: the local
 * interface's messages (`apps.md#the-local-interface`), each one record of
 * the base encoding, its fields numbered as the spec's tables say
 * ([REQUEST_ROWS], copied from the spec itself, not from the node's export
 * the typed records are generated from). A key, an id or a hash comes as
 * bytes and is held here as lowercase hex; one sent back goes as bytes
 * again ([HexId]).
 */
object Api {
    /** What a field holds, as the tables say. */
    sealed interface Ty {
        data object Text : Ty
        data object Bytes : Ty
        data object Uint : Ty
        data object Int : Ty
        data object Bool : Ty
        /** Text a person types (a name, or the start of an id in hex), or an id's bytes. */
        data object Ref : Ty
        /** A small unsigned integer, or the 32 bytes that name a kind. */
        data object Kind : Ty
        /** An integer or text. */
        data object Scalar : Ty
        data class Of(val item: Ty) : Ty
        data class Rec(val name: String) : Ty
    }

    class Field(val n: Long, val name: String, val ty: Ty, val gone: Boolean)

    /** How a request's answer comes in pages (`apps.md`, Pages). */
    enum class Page { Whole, After, Before }

    class Spec(val n: Long, val name: String, val args: List<Field>, val reply: List<Field>, val gone: Boolean) {
        val page: Page = when {
            args.any { it.name == "before" } -> Page.Before
            args.any { it.name == "after" } -> Page.After
            else -> Page.Whole
        }
        fun arg(name: String) = args.firstOrNull { it.name == name }
        fun field(n: Long) = reply.firstOrNull { it.n == n }
    }

    /** A reply's key 0 when it was done, and the errors' numbers, as the export names them. */
    const val OK = network.cardinal.client.wire.Records.STATUS_OK
    const val FAILED = network.cardinal.client.wire.Records.STATUS_FAILED
    const val MALFORMED = network.cardinal.client.wire.Records.STATUS_MALFORMED
    const val UNKNOWN = network.cardinal.client.wire.Records.STATUS_UNKNOWN_REQUEST
    const val TOO_LARGE = network.cardinal.client.wire.Records.STATUS_TOO_LARGE
    const val NEEDS_WORDS = network.cardinal.client.wire.Records.STATUS_NEEDS_WORDS
    const val NEEDS_FOR = network.cardinal.client.wire.Records.STATUS_NEEDS_FOR

    /** The most a message may be, as the export says. */
    const val MAX_MESSAGE = network.cardinal.client.wire.Records.MAX_MESSAGE

    private val fieldPattern = Regex("""(\d+) `([^`]+)` (.+?)(?=, \d+ `|$)""")

    /** The type a field's cell begins with; what follows it (a note, as interface.md has them) is not the type's. */
    private val leadingType = Regex("""^(\[\*[^*]+\*\]|\[[a-z ]+\]|\*[^*]+\*|int or text|[a-z]+)""")

    private fun type(text: String): Ty {
        val t = leadingType.find(text.trim())?.value ?: text.trim()
        return when {
            t.startsWith("[") && t.endsWith("]") -> Ty.Of(type(t.substring(1, t.length - 1)))
            t.startsWith("*") && t.endsWith("*") -> Ty.Rec(t.trim('*'))
            t == "int or text" -> Ty.Scalar
            t == "text" -> Ty.Text
            t == "bytes" -> Ty.Bytes
            t == "uint" -> Ty.Uint
            t == "int" -> Ty.Int
            t == "bool" -> Ty.Bool
            t == "ref" -> Ty.Ref
            t == "kind" -> Ty.Kind
            else -> throw IllegalStateException("the tables have no type $t")
        }
    }

    private fun fields(cell: String): List<Field> = fieldPattern.findAll(cell.trim()).map { m ->
        val (n, name, ty) = m.destructured
        val gone = ty.endsWith("(no longer used)")
        Field(n.toLong(), name, type(ty.removeSuffix("(no longer used)")), gone)
    }.toList()

    private fun cells(row: String) = row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

    private val tick = Regex("`([^`]+)`")

    val requests: List<Spec> by lazy {
        REQUEST_ROWS.lines().filter { it.startsWith("|") }.map { row ->
            val c = cells(row)
            val name = tick.find(c[1])!!.groupValues[1]
            Spec(c[0].toLong(), name, fields(c[2]), fields(c[3]), c[1].contains("no longer answered"))
        }
    }

    private val byName: Map<String, Spec> by lazy { requests.filter { !it.gone }.associateBy { it.name } }

    val records: Map<String, List<Field>> by lazy {
        RECORD_ROWS.lines().filter { it.startsWith("|") }.associate { row ->
            val c = cells(row)
            c[0].trim('*') to fields(c[1])
        }
    }

    /**
     * What the service's program writes when asked with an option
     * (`--store`, `--clear`): its reply's fields, numbered as a reply's are.
     */
    val program: Map<String, List<Field>> by lazy {
        PROGRAM_ROWS.lines().filter { it.startsWith("|") }.associate { row ->
            val c = cells(row)
            tick.find(c[0])!!.groupValues[1] to fields(c[1])
        }
    }

    /** The fields an error's reply may carry after key 1 (`apps.md`, What an error says). */
    val errorFields: List<Field> by lazy { fields(ERROR_FIELDS.trim()) }

    /** The messages of a stream: `watch`'s events and `call-media`'s frames, by what key 0 says. */
    val streams: Map<String, List<Spec>> by lazy {
        STREAM_ROWS.lines().filter { it.startsWith("|") }.map { row ->
            val c = cells(row)
            tick.find(c[0])!!.groupValues[1] to Spec(c[1].toLong(), c[2], fields(c[3]), emptyList(), false)
        }.groupBy({ it.first }, { it.second })
    }

    fun spec(name: String): Spec = byName[name] ?: throw IllegalArgumentException("there is no request $name")

    /** The wire form of a value given by name, as the field's type says. */
    private fun toWire(ty: Ty, v: Any, at: String): Any {
        fun wrong(what: String): Nothing =
            throw IllegalArgumentException("$at should be $what, not ${v::class.java.simpleName}")
        return when (ty) {
            Ty.Text -> v as? String ?: wrong("text")
            Ty.Bytes -> when (v) {
                is ByteArray -> v
                is HexId -> v.bytes()
                is String -> v.hexBytes() ?: wrong("hex")
                else -> wrong("bytes")
            }
            Ty.Uint -> (number(v) ?: wrong("a number")).also { if (it < 0) wrong("unsigned") }
            Ty.Int -> number(v) ?: wrong("a number")
            Ty.Bool -> if (v is Boolean) (if (v) 1L else 0L) else wrong("true or false")
            Ty.Ref -> when (v) {
                // An id is its bytes; what is not hex is sent as typed.
                is HexId -> v.hex.hexBytes() ?: v.hex
                is ByteArray -> v
                is String -> v
                else -> wrong("text or an id")
            }
            Ty.Kind -> number(v) ?: toWire(Ty.Bytes, v, at)
            Ty.Scalar -> number(v) ?: toWire(Ty.Text, v, at)
            is Ty.Of -> {
                val items = when (v) {
                    is List<*> -> v
                    is Array<*> -> v.toList()
                    else -> wrong("a list")
                }
                items.mapIndexed { i, x -> toWire(ty.item, x ?: wrong("no null"), "$at[$i]") }
            }
            is Ty.Rec -> {
                val r = v as? Rec ?: wrong("a record")
                recordOf(records[ty.name]!!, r.map, at)
            }
        }
    }

    private fun number(v: Any): Long? = when (v) {
        is Long -> v
        is Int -> v.toLong()
        is Short -> v.toLong()
        else -> null
    }

    private fun recordOf(fields: List<Field>, named: Map<String, Any?>, at: String): Record {
        val r = Record()
        for ((k, v) in named) {
            if (v == null) continue
            val f = fields.firstOrNull { it.name == k && !it.gone }
                ?: throw IllegalArgumentException("$at.$k has no number")
            r[f.n] = toWire(f.ty, v, "$at.$k")
        }
        return r
    }

    /**
     * A value off the wire as the app holds it: text, a [Long], a [Boolean],
     * hex for bytes, a [List] or a [Rec]. One of another type than the
     * table says is left out, as a field this client does not know is.
     */
    private fun fromWire(ty: Ty, v: Any): Any? = when (ty) {
        Ty.Text -> v as? String
        Ty.Bytes -> (v as? ByteArray)?.toHex()
        Ty.Uint -> (v as? Long)?.takeIf { it >= 0 }
        Ty.Int -> v as? Long
        Ty.Bool -> when (v) {
            0L -> false
            1L -> true
            else -> null
        }
        Ty.Ref, Ty.Kind -> when (v) {
            is ByteArray -> v.toHex()
            is String, is Long -> v
            else -> null
        }
        Ty.Scalar -> v.takeIf { it is Long || it is String }
        is Ty.Of -> (v as? List<*>)?.mapNotNull { x -> x?.let { fromWire(ty.item, it) } }
        is Ty.Rec -> (v as? Record)?.let { named(records[ty.name]!!, it, 1) }
    }

    private fun named(fields: List<Field>, r: Record, first: Long): Rec {
        val out = LinkedHashMap<String, Any>()
        for ((k, v) in r.fields) {
            if (k < first) continue
            val f = fields.firstOrNull { it.n == k && !it.gone } ?: continue
            fromWire(f.ty, v)?.let { out[f.name] = it }
        }
        return Rec(out)
    }

    /** A request as a message. */
    fun encode(req: Ask): ByteArray {
        val spec = spec(req.name)
        val r = recordOf(spec.args, req.args, req.name)
        r[0] = spec.n
        return Base.encode(r)
    }

    /**
     * A reply to `req` off the wire: its fields by name, or the service's
     * no, read as strictly as a typed reply's ([Wire.reply]): by the one
     * reader of refusals.
     */
    fun reply(req: Ask, msg: ByteArray): Rec {
        val r = Base.decodeRecord(msg)
        if (r[0] is Long && r[0] != OK) Wire.reply(network.cardinal.client.wire.DONE, msg)
        return done(r, spec(req.name).reply)
    }

    /**
     * What the service's program wrote when asked with `option` (`--store`,
     * `--clear`): one record, numbered as a reply is, read as [reply] reads
     * one.
     */
    fun said(option: String, msg: ByteArray): Rec {
        val fields = program[option] ?: throw IllegalArgumentException("the program says nothing for $option")
        val r = Base.decodeRecord(msg)
        if (r[0] is Long && r[0] != OK) Wire.reply(network.cardinal.client.wire.DONE, msg)
        return done(r, fields)
    }

    /**
     * A reply's fields, from key 2, or its error: why, and of error 4 to a
     * paged request, which item was too large ([ServiceError.at], [ServiceError.id]).
     */
    private fun done(r: Record, reply: List<Field>): Rec {
        val status = r[0] as? Long ?: throw network.cardinal.client.wire.NotAsDeclared("a reply's key 0 is its status")
        if (status != OK) {
            val why = (r[1] as? String).orEmpty().ifEmpty { errorName(status) }
            val said = named(errorFields, r, 2)
            throw ServiceError(why, status, said.map["at"] as? Long, (said.map["id"] as? String)?.let(Id::ofHex))
        }
        return named(reply, r, 2)
    }

    /** A message of a stream (`watch`, `call-media`): what key 0 names it, and its fields; null for one unknown. */
    fun stream(stream: String, msg: ByteArray): Pair<String, Rec>? {
        val r = Base.decodeRecord(msg)
        val kind = streams[stream]?.firstOrNull { it.n == r[0] } ?: return null
        return kind.name to named(kind.args, r, 1)
    }

    /** A message of a stream to send: `kind` as the table names it, with its fields. */
    fun streamMessage(stream: String, kind: String, vararg fields: Pair<String, Any?>): ByteArray {
        val spec = streams[stream]!!.first { it.name == kind }
        val r = recordOf(spec.args, mapOf(*fields), kind)
        r[0] = spec.n
        return Base.encode(r)
    }

    /** What a refusal with no why is called: as [Wire.errorName] says. */
    fun errorName(status: Long) = Wire.errorName(status)

    /**
     * Pages of an answer put together (`apps.md`, Pages): the first page's
     * fields, with the lists of every page in turn.
     */
    fun joined(spec: Spec, pages: List<Rec>): Rec {
        val out = LinkedHashMap(pages.first().map)
        for (f in spec.reply) {
            if (f.ty !is Ty.Of) continue
            val all = pages.mapNotNull { it.map[f.name] as? List<*> }
            if (all.isNotEmpty()) out[f.name] = all.flatten()
        }
        out["more"] = false
        out.remove("next")
        return Rec(out)
    }
}

/**
 * An id the app holds as hex, sent as its bytes: one the service gave,
 * whole or as short as a reply gave it, for bytes name that id and nothing
 * else (`apps.md`, Numbers). A name, or the start of an id a person typed,
 * is sent as text instead, a [String].
 */
data class HexId(val hex: String) {
    fun bytes(): ByteArray = hex.hexBytes() ?: throw IllegalArgumentException("$hex is not an id")
    override fun toString() = hex
}

/** A request: its name, and its arguments by name, as the tables give them. */
class Ask(val name: String) {
    val args = LinkedHashMap<String, Any>()

    /** Sets an argument; null leaves it out. */
    fun put(key: String, value: Any?): Ask {
        if (value == null) args.remove(key) else args[key] = value
        return this
    }

    override fun toString() = "{request: $name" + args.entries.joinToString("") { (k, v) -> ", $k: ${shown(v)}" } + "}"
}

fun request(cmd: String, vararg fields: Pair<String, Any?>): Ask {
    val req = Ask(cmd)
    for ((key, value) in fields) req.put(key, value)
    return req
}

/**
 * A record of a reply, by the tables' names. What it does not hold reads as
 * nothing: empty text, 0, false, or null for a record or a list.
 */
class Rec(val map: Map<String, Any> = emptyMap()) {
    fun has(key: String) = map.containsKey(key)
    fun isNull(key: String) = !has(key)

    fun optString(key: String, fallback: String = ""): String = when (val v = map[key]) {
        null -> fallback
        is String -> v
        else -> v.toString()
    }

    fun getString(key: String): String = map[key]?.let { it as? String ?: it.toString() }
        ?: throw NoSuchElementException("no $key")

    fun optLong(key: String, fallback: Long = 0L): Long = when (val v = map[key]) {
        is Long -> v
        is Boolean -> if (v) 1L else 0L
        is String -> v.toLongOrNull() ?: fallback
        else -> fallback
    }

    fun optInt(key: String, fallback: Int = 0): Int = optLong(key, fallback.toLong()).toInt()
    fun getLong(key: String): Long = if (has(key)) optLong(key) else throw NoSuchElementException("no $key")
    fun getInt(key: String): Int = getLong(key).toInt()

    fun optBoolean(key: String, fallback: Boolean = false): Boolean = when (val v = map[key]) {
        is Boolean -> v
        is Long -> v != 0L
        is String -> v == "true"
        else -> fallback
    }

    fun optRec(key: String): Rec? = map[key] as? Rec
    fun optList(key: String): Items? = (map[key] as? List<*>)?.let(::Items)
    fun getList(key: String): Items = optList(key) ?: throw NoSuchElementException("no $key")

    /** The records of a list, none where there is none. */
    fun recs(key: String): List<Rec> = optList(key)?.recs.orEmpty()

    /** The text of a list, none where there is none. */
    fun texts(key: String): List<String> = optList(key)?.texts.orEmpty()

    override fun toString() = shown(this)
}

/** A list of a reply. */
class Items(val items: List<Any?>) {
    fun length() = items.size
    fun getRec(i: Int): Rec = items[i] as Rec
    fun optRec(i: Int): Rec? = items.getOrNull(i) as? Rec
    fun getString(i: Int): String = items[i].let { it as? String ?: it.toString() }
    fun optString(i: Int, fallback: String = ""): String = items.getOrNull(i)?.let { it as? String ?: it.toString() } ?: fallback
    fun optLong(i: Int): Long = items.getOrNull(i) as? Long ?: 0L
    fun getInt(i: Int): Int = (items[i] as Long).toInt()
    val recs: List<Rec> get() = items.filterIsInstance<Rec>()
    val texts: List<String> get() = items.mapNotNull { it?.let { x -> x as? String ?: x.toString() } }
}

/** A record made by hand, as a reply would hold it: for tests, and for what the app keeps itself. */
fun rec(vararg fields: Pair<String, Any?>): Rec {
    fun held(v: Any): Any = when (v) {
        is Int -> v.toLong()
        is List<*> -> v.filterNotNull().map(::held)
        else -> v
    }
    val out = LinkedHashMap<String, Any>()
    for ((k, v) in fields) if (v != null) out[k] = held(v)
    return Rec(out)
}

/** A named value as a tool shows it, in the text rendering with names. */
private fun shown(v: Any?): String = when (v) {
    null -> "null"
    is Rec -> v.map.entries.joinToString(", ", "{", "}") { (k, x) -> "$k: ${shown(x)}" }
    is List<*> -> v.joinToString(", ", "[", "]") { shown(it) }
    is String -> Base.render(v)
    is Boolean -> if (v) "1" else "0"
    is HexId -> "h'${v.hex}'"
    is ByteArray -> Base.render(v)
    else -> v.toString()
}

/** How the app's link to the service asked by name, for the tests. */
object LinkByName {
    /** The reply to a request by name, or the service's no; one that cannot be read is an [UnreadableReply]. */
    fun replyTo(request: Ask, reply: ByteArray): Rec = ServiceLink.readable(request.name) { Api.reply(request, reply) }

    /**
     * Asks with [once], and where the answer comes in pages by position,
     * page by page, put together; unless the request asks for a page of
     * its own (`after`). `messages` gives one page, back from the newest
     * or from `before`. An item too large for a message on its own
     * (error 4, saying where) is left out, and what comes after it is
     * still asked for (`apps.md`, Pages); with nothing else to show, the
     * error is the answer.
     */
    fun paged(request: Ask, once: (Ask) -> Rec): Rec {
        val spec = Api.spec(request.name)
        if (spec.page != Api.Page.After || request.args.containsKey("after")) return once(request)
        val pages = mutableListOf<Rec>()
        var after: Long? = null
        var tooLarge: ServiceError? = null
        for (asked in 0 until ServiceLink.MAX_PAGES) {
            val next = Ask(request.name).also { it.args.putAll(request.args) }.put("after", after)
            val page = try {
                once(next)
            } catch (e: ServiceError) {
                val at = e.at
                if (e.status != Api.TOO_LARGE || at == null || at < (after ?: 0L)) throw e
                tooLarge = e
                after = at + 1
                continue
            }
            pages += page
            if (!page.optBoolean("more") || !page.has("next")) break
            after = page.optLong("next")
        }
        return when {
            pages.isEmpty() -> throw tooLarge ?: ServiceError("${request.name}: no answer", Api.MALFORMED)
            pages.size == 1 && tooLarge == null -> pages[0]
            else -> Api.joined(spec, pages)
        }
    }
}
