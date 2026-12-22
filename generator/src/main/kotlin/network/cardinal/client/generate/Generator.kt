package network.cardinal.client.generate

import java.security.MessageDigest
import network.cardinal.client.Base
import network.cardinal.client.Record
import network.cardinal.client.toHex

/**
 * Writes the typed records, Records.java and Asks.kt in app/.../wire, from
 * the node's export (`interface/interface.bin`; crates/interface/src/export.rs
 * in the node says what it holds), read with this client's own reader of the
 * base encoding (Base.kt). `./gradlew :generator:generate` writes them; every
 * build of the app first runs `:generator:checkGenerated`, which fails while
 * they are not what this writes from the interface.bin and FROM beside it.
 *
 * Each record comes out as a Java class of its fields, a constructor, its
 * values in order, and its list of fields as one string (its layout, read
 * once when first used: `Desc`); everything else (measuring, writing,
 * reading, checking, comparing, showing, paging) is `Wire`'s (Wire.kt),
 * written once. Java, because a Kotlin class carries its metadata and a
 * check of each argument: in Kotlin these were twice the code.
 *
 * As Kotlin sees them: text is String, bytes ByteArray (of one length where
 * the export says, checked both ways), uint and int Long, bool Boolean, ref
 * `Ref` (text typed, or an id's bytes), kind `Kind`, int or text `Scalar`, a
 * list List, a record its class (one that holds itself, inspection's
 * *value*, holds a list of its own class: its layout names it, found by name
 * when read). A field a message may leave out is nullable; one always sent
 * is not, and a message without it is `NotAsDeclared` (a [Malformed]). A
 * request's arguments are all of them optional: each a field, null till the
 * app sets it. A number no longer used has no field: it is never sent, and
 * passed over when read, as a number not declared is; the class says it in a
 * comment. A field whose name Java keeps for itself ends in `_` (`new_`).
 *
 * A request's arguments, Asks.kt, are Kotlin, each request a class whose
 * constructor takes every argument by name, all of them optional
 * (`Asks.Files(path = p)`): they are made once, whole, and never set after,
 * so no property around the call can stand in for one of them. A unit test
 * (`TypedTest`) holds every call in the app to naming its arguments.
 */
/** The version of the export's own records this generator was written for. */
private const val SCHEMA = 1L

class Generator(private val bin: ByteArray, private val from: String) {
    private val export = Base.decodeRecord(bin)

    private class TypeOf(val isa: String, val item: TypeOf?, val record: String?, val size: Long?)
    private class FieldOf(
        val gone: Boolean, val n: Long, val name: String, val optional: Boolean, val type: TypeOf, val known: List<String>,
    )
    private class RequestOf(
        val args: List<FieldOf>, val gone: Boolean, val lists: List<String>, val n: Long, val name: String,
        val own: Boolean, val page: String, val reply: List<FieldOf>, val stream: Boolean, val onePage: List<String>,
    )
    private class MessageOf(val fields: List<FieldOf>, val n: Long, val name: String)
    private class RecordOf(val fields: List<FieldOf>, val name: String)

    // The export's own records, numbered in the order of their names (export.rs).

    private fun Record.text(k: Long) = this[k] as? String ?: throw IllegalStateException("the export's key $k is not text")
    private fun Record.uint(k: Long) = this[k] as? Long ?: throw IllegalStateException("the export's key $k is not a uint")
    private fun Record.bool(k: Long) = when (this[k]) {
        0L -> false
        1L -> true
        else -> throw IllegalStateException("the export's key $k is not a bool")
    }
    private fun Record.recs(k: Long) = (this[k] as? List<*> ?: throw IllegalStateException("the export's key $k is not a list"))
        .map { it as Record }

    private fun Record.texts(k: Long) = (this[k] as? List<*>)?.map { it as? String ?: throw IllegalStateException("the export's key $k holds not text") }
        ?: if (this[k] == null) emptyList() else throw IllegalStateException("the export's key $k is not a list")

    private fun typeOf(r: Record): TypeOf = TypeOf(r.text(1), (r[2] as Record?)?.let(::typeOf), r[3] as String?, r[4] as Long?)
    private fun fieldOf(r: Record) = FieldOf(r.bool(1), r.uint(2), r.text(3), r.bool(4), typeOf(r[5] as Record), r.texts(6))
    private fun requestOf(r: Record) = RequestOf(
        r.recs(1).map(::fieldOf), r.bool(2), r.recs(3).map { it.text(2) }, r.uint(4), r.text(5), r.bool(6), r.text(7),
        r.recs(8).map(::fieldOf), r.bool(9), r.texts(12),
    )
    private fun messageOf(r: Record) = MessageOf(r.recs(1).map(::fieldOf), r.uint(2), r.text(3))

    /**
     * The version of the export's own records this generator reads
     * (crates/interface/src/export.rs, `SCHEMA`): one of another it
     * refuses, since what they say may have changed.
     */
    private val schema = (export[11] as? Long).also {
        require(it == SCHEMA) { "the export is of schema ${it ?: "none (before 1)"}; this generator reads schema $SCHEMA" }
    }

    private val error = export.recs(1).map(::fieldOf)
    private val events = export.recs(2).map(::messageOf)
    private val frames = export.recs(3).map(::messageOf)
    private val program = export.recs(4).map(::requestOf)
    private val records = export.recs(5).map { RecordOf(it.recs(1).map(::fieldOf), it.text(2)) }
    private val requests = export.recs(6).map(::requestOf)
    private val version = export.uint(7)
    private val layout = export[8] as? Record ?: throw IllegalStateException("the export has no layout")
    private val maxMessage = export.uint(9)
    private val statuses = export.recs(10).map { it.uint(1) to it.text(2) }
    private val minService = export.text(12)
    private val unnamedStatus = export.text(13)
    private val bridgeSays = export.recs(15).map(::messageOf)
    private val bridgeAsks = export.recs(16).map(::messageOf)
    private val bridgeVersion = export.uint(17)
    private val maxBridgeMessage = export.uint(18)
    private val why = fieldOf(export[14] as? Record ?: throw IllegalStateException("the export has no why"))

    // Kotlin names.

    private val keywords = setOf(
        "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is",
        "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof",
        "val", "var", "when", "while",
    )

    /** Names [Wire] and Kotlin hold, which no generated class may take. */
    private val taken = setOf(
        "Any", "Array", "Boolean", "ByteArray", "List", "Long", "String", "Int", "Typed", "Desc", "F", "Ty", "Ref",
        "Kind", "Scalar", "Done", "Args", "Request", "MessageDesc", "Page", "Wire", "Records", "Asks", "CallMedia",
        "Watch", "Program", "BridgeSays", "BridgeAsks", "Show", "NotAsDeclared", "Reply", "Replies", "Object", "HashMap", "NotNull", "Nullable",
        "Override", "SuppressWarnings", "Descs", "Maker", "IllegalStateException",
    )

    private fun className(name: String): String =
        name.split(' ', '-', '_').filter { it.isNotEmpty() }
            .joinToString("") { w -> w.replace("'", "").replaceFirstChar { it.uppercase() } }
            .also { require(it.isNotEmpty() && it[0].isLetter() && it.all(Char::isLetterOrDigit)) { "no class name for $name" } }

    private fun prop(name: String): String {
        val parts = name.split('_')
        val p = parts[0] + parts.drop(1).joinToString("") { w -> w.replaceFirstChar { it.uppercase() } }
        require(p.isNotEmpty() && p.all { it.isLetterOrDigit() } && p != "wireDesc" && p != "wireValues") { "no property for $name" }
        return if (p in keywords) "`$p`" else p
    }

    private val recordClass: Map<String, String> = records.associate { it.name to className(it.name) }.also { m ->
        val clash = m.values.groupBy { it }.filter { it.value.size > 1 }.keys + m.values.filter { it in taken }
        require(clash.isEmpty()) { "records named alike in Kotlin: $clash" }
    }

    private fun recordRef(name: String) = "network.cardinal.client.wire." +
        (recordClass[name] ?: throw IllegalStateException("no record $name"))

    private fun kotlinType(t: TypeOf): String = when (t.isa) {
        "text" -> "String"
        "bytes" -> "ByteArray"
        "uint", "int" -> "Long"
        "bool" -> "Boolean"
        "ref" -> "Ref"
        "kind" -> "Kind"
        "int or text" -> "Scalar"
        "list" -> "List<${kotlinType(t.item!!)}>"
        "record" -> recordRef(t.record!!)
        else -> throw IllegalStateException("the export has no type ${t.isa}")
    }

    /** A type in a record's layout, as `Desc` reads it (Wire.kt). */
    private fun layoutOf(t: TypeOf): String = when (t.isa) {
        "text" -> "T"
        "bytes" -> if (t.size != null) "B${t.size}" else "B"
        "uint" -> "U"
        "int" -> "I"
        "bool" -> "O"
        "ref" -> "R"
        "kind" -> "K"
        "int or text" -> "S"
        "list" -> "L" + layoutOf(t.item!!)
        "record" -> "@" + t.record!!.also {
            recordRef(it)
            require(':' !in it && '|' !in it) { "a record's name holds : or |: $it" }
        }
        else -> throw IllegalStateException("the export has no type ${t.isa}")
    }

    private fun layout(fields: List<FieldOf>) = fields.joinToString("|") { f ->
        require(f.name.all { it.isLetterOrDigit() || it == '_' }) { "a field's name: ${f.name}" }
        "${f.n}:${f.name}:${if (f.optional) "?" else ""}${layoutOf(f.type)}"
    }

    private fun quoted(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""

    private fun shown(t: TypeOf): String = when (t.isa) {
        "list" -> "[${shown(t.item!!)}]"
        "record" -> "*${t.record}*"
        "bytes" -> if (t.size != null) "bytes (${t.size})" else "bytes"
        else -> t.isa
    }

    private fun doc(f: FieldOf) = "${f.n} `${f.name}` ${shown(f.type)}${if (f.optional) ", optional" else ""}" +
        if (f.known.isEmpty()) "" else ", one of ${f.known.joinToString(", ") { "`$it`" }}"

    /**
     * The values text of a closed set is declared with, as constants of its
     * record: `STATE_LIVE`, its field's name and the value's. The field is
     * still text, and a value not among them is shown as it came.
     */
    private fun known(indent: String, name: String, fields: List<FieldOf>) {
        val names = mutableSetOf<String>()
        for (f in fields) {
            if (f.known.isEmpty()) continue
            require(f.type.isa == "text") { "$name.${f.name} names values, and is not text" }
            for (v in f.known) {
                val c = descName(f.name) + "_" + descName(v)
                require(names.add(c)) { "$name names $c twice" }
                jline("$indent    /** `${f.name}` ${quoted(v).replace("\\$", "$")}. */")
                jline("$indent    public static final String $c = ${quoted(v).replace("\\$", "$")};")
            }
        }
    }

    // Java, for what the app reads and the frames it writes: a Java class is
    // its fields and nothing else (Kotlin's would carry its metadata, and a
    // check of each argument), which keeps the app's code small.

    private val javaWords = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue",
        "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if",
        "implements", "import", "instanceof", "int", "interface", "long", "native", "new", "package", "private",
        "protected", "public", "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
        "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false", "null", "var",
        "record", "yield",
    )

    /** A field's name in Java, and as Kotlin reads it from Java. */
    private fun jprop(name: String): String {
        val p = prop(name).trim('`')
        return if (p in javaWords) p + "_" else p
    }

    private fun jkprop(name: String): String = jprop(name).let { if (it in keywords) "`$it`" else it }

    private fun javaType(t: TypeOf, optional: Boolean, boxed: Boolean = false): String = when (t.isa) {
        "text" -> "String"
        "bytes" -> "byte[]"
        "uint", "int" -> if (optional || boxed) "Long" else "long"
        "bool" -> if (optional || boxed) "Boolean" else "boolean"
        "ref" -> "Ref"
        "kind" -> "Kind"
        "int or text" -> "Scalar"
        "list" -> "List<${javaType(t.item!!, false, boxed = true)}>"
        "record" -> "Records." + recordClass[t.record!!]!!
        else -> throw IllegalStateException("the export has no type ${t.isa}")
    }

    private val primitive = setOf("long", "boolean")

    private val java = StringBuilder()
    private fun jline(s: String = "") {
        java.append(s).append('\n')
    }

    private val asks = StringBuilder()
    private fun aline(s: String = "") {
        asks.append(s).append('\n')
    }

    /** One maker: every class of a kind made from its values by number, in one method. */
    private class Maker(val name: String) {
        val cases = mutableListOf<String>()
    }

    private val makers = listOf(Maker("RecordMaker"), Maker("ArgsMaker"), Maker("ReplyMaker"), Maker("MessageMaker"))
    private val descs = StringBuilder()

    private fun live(fields: List<FieldOf>, name: String) = fields.filter { !it.gone }.sortedBy { it.n }.also { l ->
        require(l.map { it.n }.distinct().size == l.size) { "$name numbers a field twice" }
    }

    private fun gone(fields: List<FieldOf>) = fields.filter { it.gone }.sortedBy { it.n }
        .map { "${it.n} `${it.name}` ${shown(it.type)}: no longer used, never sent, passed over when read" }

    /**
     * A Java class of fields: its constructor (package-private for what
     * only the reader makes, public for the frames and the records in a
     * request, which the app writes), its
     * values in order; its list of fields in [descs] (`desc` for its
     * declaration) and how it is made in [maker].
     */
    private fun jclass(
        indent: String, doc: String, name: String, path: String, fields: List<FieldOf>,
        maker: Maker, desc: String, descDecl: (layout: String, id: Int) -> String, public: Boolean,
    ) {
        val live = live(fields, name)
        jline("$indent/** $doc */")
        jline("${indent}public static final class $name extends Typed {")
        for (g in gone(fields)) jline("$indent    // $g")
        for (f in live) {
            val t = javaType(f.type, f.optional)
            val ann = if (t in primitive) "" else if (f.optional) "@Nullable " else "@NotNull "
            jline("$indent    /** ${doc(f)} */")
            jline("$indent    ${ann}public final $t ${jprop(f.name)};")
        }
        known(indent, name, live)
        jline()
        val params = live.joinToString(", ") { f ->
            val t = javaType(f.type, f.optional)
            (if (t in primitive) "" else if (f.optional) "@Nullable " else "@NotNull ") + "$t ${jprop(f.name)}"
        }
        jline("$indent    ${if (public) "public " else ""}$name($params) {")
        jline("$indent        super(Descs.$desc);")
        for (f in live) jline("$indent        this.${jprop(f.name)} = ${jprop(f.name)};")
        jline("$indent    }")
        jline()
        jline("$indent    @Override")
        jline("$indent    public @NotNull Object[] wireValues() {")
        jline("$indent        return new Object[] {${live.joinToString(", ") { jprop(it.name) }}};")
        jline("$indent    }")
        jline("$indent}")
        val id = maker.cases.size
        val args = live.withIndex().joinToString(", ") { (i, f) -> "(${javaType(f.type, f.optional, boxed = true)}) v[$i]" }
        maker.cases += "case $id: return new $path($args);"
        descs.append("    ").append(descDecl(quoted(layout(live)), id)).append('\n')
    }

    /** A Kotlin name Kotlin keeps for itself ends in `_`, as Java's do (`for_`). */
    private fun kprop(name: String): String {
        val p = prop(name).trim('`')
        require(p !in setOf("request", "wireDesc", "wireValues", "equals", "hashCode", "toString")) { "an argument named $name" }
        return if (p in keywords) p + "_" else p
    }

    /** An argument's type in Kotlin. */
    private fun ktType(t: TypeOf): String = when (t.isa) {
        "text" -> "String"
        "bytes" -> "ByteArray"
        "uint", "int" -> "Long"
        "bool" -> "Boolean"
        "ref" -> "Ref"
        "kind" -> "Kind"
        "int or text" -> "Scalar"
        "list" -> "List<${ktType(t.item!!)}>"
        "record" -> "Records." + recordClass[t.record!!]!!
        else -> throw IllegalStateException("the export has no type ${t.isa}")
    }

    /**
     * A request's arguments: a Kotlin class whose constructor takes each by
     * name, every one optional (null, left out of the message, where not
     * given), and nothing more; made whole, and never changed after.
     */
    private fun kargs(q: RequestOf, c: String, replyType: String, desc: String) {
        val live = live(q.args, q.name)
        require(live.all { it.optional }) { "${q.name} has an argument always sent: it would have no default" }
        val about = listOfNotNull(
            "`${q.name}` (${q.n})",
            "the node's own".takeIf { q.own },
            "a stream follows".takeIf { q.stream },
            "pages ${q.page} through ${q.lists.joinToString(", ")}".takeIf { q.page != "whole" },
        ).joinToString("; ")
        aline()
        aline("    /** $about */")
        if (live.isEmpty()) {
            aline("    class $c : Args<$replyType>(Descs.$desc) {")
        } else {
            aline("    class $c(")
            for (f in live) {
                aline("        /** ${doc(f)} */")
                aline("        @JvmField val ${kprop(f.name)}: ${ktType(f.type)}? = null,")
            }
            aline("    ) : Args<$replyType>(Descs.$desc) {")
        }
        for (g in gone(q.args)) aline("        // $g")
        aline("        override fun wireValues() = arrayOf<Any?>(${live.joinToString(", ") { kprop(it.name) }})")
        aline("    }")
        val id = makers[1].cases.size
        val args = live.withIndex().joinToString(", ") { (i, f) -> "(${javaType(f.type, true)}) v[$i]" }
        makers[1].cases += "case $id: return new Asks.$c($args);"
        val page = "Page." + q.page.replaceFirstChar { it.uppercase() }
        descs.append("    ").append(
            "static final Request<$replyType> $desc = new Request<>(${q.n}L, ${quoted(q.name)}, $page, " +
                "${quoted(q.lists.joinToString(","))}, ${quoted(q.onePage.joinToString(","))}, " +
                "${if (replyType == "Done") "WireKt.DONE" else "${desc}_REPLY"}, " +
                "${q.stream}, ${quoted(layout(live))}, ArgsMaker.ONE, $id);",
        ).append('\n')
    }

    private fun descName(s: String) = s.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_')

    private fun header(sha: String, comment: String) = listOf(
        "$comment Generated from interface/interface.bin ($from; sha-256 $sha)",
        "$comment by generator/ (./gradlew :generator:generate). Do not change it by hand: every build",
        "$comment of the app checks it is what interface.bin gives (:generator:checkGenerated).",
    )

    /** The two files: Asks.kt (the requests' arguments) and Records.java (the rest). */
    fun files(): Map<String, String> {
        // Read as declared, all four; the app uses only the first two: it asks `group-leaving` before it leaves.
        val reads = listOf(Triple(2L, "at", "uint"), Triple(3L, "id", "bytes"), Triple(4L, "choose_admins", "list"), Triple(5L, "relayed_for", "list"))
        require(error.map { Triple(it.n, it.name, it.type.isa) } == reads) {
            "an error carries more than Wire reads of it: ${error.map { it.name }}"
        }
        // Where a message's parts are, as Wire.kt reads them.
        val parts = mapOf(1L to "arguments_from", 2L to "fields_from", 3L to "kind", 4L to "number", 5L to "status", 6L to "stream_fields_from", 7L to "why")
            .mapValues { (k, name) -> layout[k] as? Long ?: throw IllegalStateException("the export's layout has no $name") }
        val read = mapOf(1L to 1L, 2L to 2L, 3L to 0L, 4L to 0L, 5L to 0L, 6L to 1L, 7L to 1L)
        require(parts == read) { "the export's layout is not what Wire.kt reads: $parts" }
        require(why.n == 1L && why.name == "why" && why.type.isa == "text" && !why.optional && !why.gone) {
            "an error's why is not what Wire.kt reads: always sent text, key 1"
        }
        val named = statuses.toMap()
        require(named.size == statuses.size) { "the export names a status twice" }
        require(named[0L] == "ok" && named[2L] == "malformed" && named[4L] == "too large") { "the statuses Wire.kt reads are not these: $named" }
        require(maxMessage in 1L..Int.MAX_VALUE) { "a message as large as $maxMessage" }
        require(maxBridgeMessage in 1L..maxMessage) { "a message of the bridge as large as $maxBridgeMessage" }
        val bridge = (bridgeSays + bridgeAsks).map { it.n }
        require(bridge.isNotEmpty() && bridge.toSet().size == bridge.size) { "the bridge numbers a message twice: $bridge" }
        for (q in requests.filter { !it.gone && it.page != "whole" }) {
            val args = q.args.filter { !it.gone }.map { it.name }.toSet()
            require(q.onePage.isNotEmpty() && args.containsAll(q.onePage)) { "${q.name} asks one page by ${q.onePage}, of $args" }
        }
        val sha = MessageDigest.getInstance("SHA-256").digest(bin).toHex()
        header(sha, "//").forEach(::jline)
        jline("package network.cardinal.client.wire;")
        jline()
        jline("import java.util.HashMap;")
        jline("import java.util.List;")
        jline("import org.jetbrains.annotations.NotNull;")
        jline("import org.jetbrains.annotations.Nullable;")
        jline()
        jline("/** The records the replies, events and frames hold, by the tables' names, each its fields. */")
        jline("@SuppressWarnings(\"unchecked\")")
        jline("public final class Records {")
        jline("    private Records() {}")
        jline()
        jline("    /** The interface these records are of, as `hello` answers it. */")
        jline("    public static final long VERSION = ${version}L;")
        jline()
        jline("    /** The most a message may be, either way, in bytes. */")
        jline("    public static final int MAX_MESSAGE = $maxMessage;")
        jline()
        jline("    /** The version of the Bluetooth bridge these messages are: the service's must be the same. */")
        jline("    public static final long BRIDGE_VERSION = ${bridgeVersion}L;")
        jline()
        jline("    /** The most a message of the Bluetooth bridge may be, in bytes. */")
        jline("    public static final int MAX_BRIDGE_MESSAGE = $maxBridgeMessage;")
        jline()
        jline("    /** The oldest service these records read (`hello`'s `version`, compared as `Wire.newEnough` says). */")
        jline("    public static final String MIN_SERVICE = ${quoted(minService).replace("\\$", "$")};")
        jline()
        jline("    /** What a refusal with no why is called where its status has no name here: one of a later service's. */")
        jline("    public static final String UNNAMED_STATUS = ${quoted(unnamedStatus).replace("\\$", "$")};")
        for ((n, name) in statuses) {
            jline()
            jline("    /** Status $n, ${quoted(name).replace("\\$", "$")}. */")
            jline("    public static final long STATUS_${descName(name)} = ${n}L;")
        }
        jline()
        jline("    /** A status's name; null for one this build does not know. */")
        jline("    public static @Nullable String statusName(long status) {")
        for ((n, name) in statuses) jline("        if (status == ${n}L) return ${quoted(name).replace("\\$", "$")};")
        jline("        return null;")
        jline("    }")
        // Records a request holds: the app makes these, and only reads the rest.
        val sent = requests.flatMap { it.args }.filter { !it.gone }.mapNotNull { it.type.record ?: it.type.item?.record }.toSet()
        for (r in records) {
            jline()
            val c = recordClass[r.name]!!
            val d = "R_" + descName(r.name)
            jclass("    ", "*${r.name}*", c, "Records.$c", r.fields, makers[0], d, { l, id ->
                "static final Desc<Records.$c> $d = new Desc<>(${quoted(r.name)}, $l, RecordMaker.ONE, $id);"
            }, public = r.name in sent)
        }
        jline()
        jline("    /** What each request answers, from key 2, by the request's name. */")
        jline("    public static final class Replies {")
        jline("        private Replies() {}")
        header(sha, "//").forEach(::aline)
        aline("package network.cardinal.client.wire")
        aline()
        aline("/**")
        aline(" * Every request answered (`apps.md`, and the node's own), by number: each")
        aline(" * its arguments, all of them optional, named where the request is made")
        aline(" * (`Asks.Files(path = p)`) and null where left out. A request is made")
        aline(" * whole and never set after: set inside `apply { }`, an argument could be")
        aline(" * shadowed by a property of its name around the call, and send nothing.")
        aline(" */")
        aline("object Asks {")
        val names = mutableSetOf<String>()
        for (q in requests.sortedBy { it.n }) {
            if (q.gone) {
                aline()
                aline("    // ${q.n} `${q.name}`: no longer answered")
                continue
            }
            val c = className(q.name)
            require(names.add(c) && c !in taken - setOf("Records", "Asks", "CallMedia", "Watch", "Program")) { "requests named alike: $c" }
            require(q.page in setOf("whole", "after", "before")) { "${q.name} pages ${q.page}" }
            val d = "Q_" + descName(q.name)
            val hasReply = q.reply.any { !it.gone }
            if (hasReply) {
                jline()
                jclass("        ", "What `${q.name}` answers.", c, "Records.Replies.$c", q.reply, makers[2], "${d}_REPLY", { l, id ->
                    "static final Desc<Records.Replies.$c> ${d}_REPLY = new Desc<>(${quoted(q.name + " reply")}, $l, ReplyMaker.ONE, $id);"
                }, public = false)
            }
            kargs(q, c, if (hasReply) "Records.Replies.$c" else "Done", d)
        }
        aline("}")
        jline("    }")
        streams("CallMedia", "`call-media`'s frames, by what key 0 says.", frames, "F_")
        streams("Watch", "`watch`'s events, by what key 0 says.", events, "E_")
        streams("BridgeSays", "What the app says to the service on the Bluetooth bridge, by what key 0 says.", bridgeSays, "BS_")
        streams("BridgeAsks", "What the service says to the app on the Bluetooth bridge, by what key 0 says.", bridgeAsks, "BA_")
        jline()
        jline("    /** What the service's program writes when asked with an option, numbered as a reply is. */")
        jline("    public static final class Program {")
        jline("        private Program() {}")
        for (p in program) {
            jline()
            val c = className(p.name)
            val d = "P_" + descName(p.name)
            jclass("        ", "`${p.name}`", c, "Records.Program.$c", p.reply, makers[2], d, { l, id ->
                "static final Desc<Records.Program.$c> $d = new Desc<>(${quoted(p.name)}, $l, ReplyMaker.ONE, $id);"
            }, public = false)
        }
        jline("    }")
        jline("}")
        jline()
        jline("/** Every record's list of fields, as `Desc` reads it: `number:name:type`, `?` before a type a message may leave out. */")
        jline("final class Descs {")
        jline("    private Descs() {}")
        jline()
        jline("    /** What an error's reply holds after its status: why, always; of error 4 where; of a leaving that asks first, whom. */")
        jline("    static final String ERROR_LAYOUT = ${quoted(layout(listOf(why) + error.filter { !it.gone }))};")
        java.append(descs)
        jline()
        jline("    private static final HashMap<String, Desc<?>> RECORDS = new HashMap<>();")
        jline()
        jline("    static {")
        for (r in records) jline("        RECORDS.put(${quoted(r.name)}, R_${descName(r.name)});")
        jline("    }")
        jline()
        jline("    /** The record of this name in the tables, for the fields that hold one. */")
        jline("    static @NotNull Desc<?> named(@NotNull String name) {")
        jline("        Desc<?> d = RECORDS.get(name);")
        jline("        if (d == null) throw new IllegalStateException(\"no record \" + name);")
        jline("        return d;")
        jline("    }")
        jline("}")
        for (m in makers) {
            jline()
            jline("@SuppressWarnings(\"unchecked\")")
            jline("final class ${m.name} extends Maker {")
            jline("    static final ${m.name} ONE = new ${m.name}();")
            jline()
            jline("    @Override")
            jline("    public @NotNull Typed make(int id, @NotNull Object[] v) {")
            jline("        switch (id) {")
            for (c in m.cases) jline("            $c")
            jline("            default: throw new IllegalStateException(\"no record \" + id);")
            jline("        }")
            jline("    }")
            jline("}")
        }
        return mapOf("Asks.kt" to asks.toString(), "Records.java" to java.toString())
    }

    private fun streams(name: String, doc: String, messages: List<MessageOf>, prefix: String) {
        jline()
        jline("    /** $doc */")
        jline("    public static final class $name {")
        jline("        private $name() {}")
        val ds = mutableListOf<String>()
        for (m in messages.sortedBy { it.n }) {
            jline()
            val c = className(m.name)
            val d = prefix + descName(m.name)
            ds += "Descs.$d"
            jclass("        ", "`${m.name}` (${m.n})", c, "Records.$name.$c", m.fields, makers[3], d, { l, id ->
                "static final MessageDesc<Records.$name.$c> $d = new MessageDesc<>(${m.n}L, ${quoted(m.name)}, $l, MessageMaker.ONE, $id);"
            }, public = true)
        }
        jline()
        jline("        /** Every kind, to read one by. */")
        jline("        public static final MessageDesc<?>[] KINDS = {${ds.joinToString(", ")}};")
        jline("    }")
    }
}

/**
 * `generate write ROOT` writes ROOT's app/.../wire/Asks.kt and
 * Records.java from ROOT/interface/interface.bin, its node commit named by
 * ROOT/interface/FROM; `generate check ROOT` fails where they are not what
 * that gives.
 */
fun main(args: Array<String>) {
    require(args.size == 2 && args[0] in setOf("write", "check")) { "generate write|check ROOT" }
    val root = java.io.File(args[1])
    val from = java.io.File(root, "interface/FROM").readLines().first().trim()
    require(Regex("""node [0-9a-f]{7,40}\b.*""").matches(from)) { "interface/FROM names the node's commit the export is of, not: $from" }
    val files = Generator(java.io.File(root, "interface/interface.bin").readBytes(), from).files()
    val dir = java.io.File(root, "app/src/main/java/network/cardinal/client/wire")
    var stale = false
    for ((name, code) in files) {
        val out = java.io.File(dir, name)
        if (args[0] == "write") {
            out.writeText(code)
            println("wrote $out")
        } else if (!out.exists() || out.readText() != code) {
            System.err.println("$out is not what interface/interface.bin gives: ./gradlew :generator:generate")
            stale = true
        }
    }
    if (stale) kotlin.system.exitProcess(1)
}
