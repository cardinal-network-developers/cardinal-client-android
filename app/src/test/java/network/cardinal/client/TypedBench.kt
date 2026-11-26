package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Wire
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * How long reading takes, and what it allocates, by name and typed: a
 * conversation list of 300 and a folder of 5,000 entries, from records
 * captured in a drive, through to what the app shows (Person, FileEntry); and
 * a call's audio frames written and read. Only with CARDINAL_BENCH=1 (on the
 * JVM of the build machine, not a phone: the ratio is what to read).
 */
class TypedBench {
    private fun captured(name: String): Record {
        val dir = javaClass.getResource("/replies")!!.path
        return java.io.File(dir).listFiles()!!.sorted().flatMap { it.readLines() }.filter { it.startsWith("$name\t") }
            .map { Base.decodeRecord(it.split('\t')[2].hexBytes()!!) }
            .maxBy { (it[2] as List<*>).size }
    }

    private fun many(name: String, n: Int, nameKey: Long): ByteArray {
        val r = captured(name)
        val items = r[2] as List<*>
        val made = (0 until n).map { i -> Record(java.util.TreeMap((items[i % items.size] as Record).fields)).with(nameKey, "entry $i.txt") }
        return Base.encode(Record(java.util.TreeMap(r.fields)).with(2, made))
    }

    // The JVM's own count of what a thread allocated (android.jar, which the tests compile against, lacks it).
    private val threads = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
    private val allocated = Class.forName("com.sun.management.ThreadMXBean").getMethod("getThreadAllocatedBytes", Long::class.javaPrimitiveType)
    private fun allocatedBy(id: Long) = allocated.invoke(threads, id) as Long

    private fun measure(what: String, times: Int, f: () -> Any) {
        repeat(times / 2) { f() }
        val id = Thread.currentThread().id
        val a0 = allocatedBy(id)
        val t0 = System.nanoTime()
        repeat(times) { f() }
        val ns = (System.nanoTime() - t0) / times
        val bytes = (allocatedBy(id) - a0) / times
        println(String.format("%-44s %10.3f ms %12d bytes allocated", what, ns / 1e6, bytes))
    }

    @Test
    fun reading_by_name_and_typed() {
        assumeTrue(System.getenv("CARDINAL_BENCH") == "1")
        val conversations = many("conversations", 300, 5)
        val files = many("files", 5000, 5)
        println("conversations: ${conversations.size} bytes; files: ${files.size} bytes")
        for (round in 1..2) {
            println("round $round")
            measure("300 conversations by name", 400) { Api.reply(Ask("conversations"), conversations).recs("conversations").map(::personFrom) }
            measure("300 conversations typed", 400) { Wire.reply(Asks.Conversations(), conversations).conversations.map(::personFrom) }
            measure("5,000 files by name", 60) { Api.reply(Ask("files"), files).recs("files").map(::fileFrom) }
            measure("5,000 files typed", 60) { Wire.reply(Asks.Files(), files).files.map(::fileFrom) }
            val packet = ByteArray(84) { it.toByte() }
            val frame = Frames.audio(packet)
            measure("10,000 audio frames written by name", 20) { repeat(10_000) { FramesByName.audio(packet) } }
            measure("10,000 audio frames written typed", 20) { repeat(10_000) { Frames.audio(packet) } }
            measure("10,000 audio frames read by name", 20) { repeat(10_000) { FramesByName.read(frame) } }
            measure("10,000 audio frames read typed", 20) { repeat(10_000) { Frames.read(frame) } }
        }
    }
}
