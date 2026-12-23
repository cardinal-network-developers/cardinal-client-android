package network.cardinal.program

import android.app.Activity
import android.app.Instrumentation
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.system.StructCmsghdr
import android.system.StructMsghdr
import android.system.StructPollfd
import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import network.cardinal.apps.IApplicationInterface

/**
 * For tests only: a program of another app, asking Cardinal through the
 * application interface the way any app's program does (applications.md):
 * it binds to Cardinal, takes a connection, and says `hello` with the
 * calendar's document (`assets/calendar.document`, what the node's
 * `cardinal-calendar document` prints, or the `document` argument, in
 * hex, several apart by commas: it asks for the first, and the person is
 * asked once for all of them). Run by the drive:
 *
 *     am instrument -w -e ask approve network.cardinal.program/.Ask
 *
 * `ask`: `hello` (the default), `approve` (to see and change the person's
 * calendars, which waits on the person the first time), `new-space` (one
 * named `space`), `share` (the one called `space`, with whom the person picks,
 * `holds` saying what a copy of it holds), `leave` (the one called `space`,
 * which the person deletes or leaves), `send-copy` (of the one called
 * `space`, or of the thing in it that `thing` names, holding `holds`),
 * `write` (a thing called `thing` into the one called `space`: the first
 * kind of its document, whose first field is its name), `read` (that), or
 * `files` (a file of this app's put into the first space it may change,
 * and got back, each handed over open; and `path` asked for by its path,
 * which is refused). It then lists the spaces it may see. What it learnt
 * is its result, each key on a line: `left` and `sent` whether the person
 * did, `things` what is in the `space` read or written, `program` and `isolated` from
 * `hello`, `approved` a space it has or started (its handle in hex, or
 * `yes` for a yes with none, `nothing` for a no), `spaces`
 * each space's name and whether it may change it, `put` the bytes stored
 * and `got` whether the same came back, `by_path` and `to_path` what a
 * path was answered, and `error` where something said no. [Screen] asks
 * the same from a window of its own.
 */
class Ask : Instrumentation() {
    private var args = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        args = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        val out = Bundle()
        try {
            Asking(context, args).ask(out)
        } catch (e: Exception) {
            out.putString("error", "${e.javaClass.simpleName}: ${e.message}")
        }
        finish(Activity.RESULT_OK, out)
    }
}

/** What [Ask] and [Screen] ask of Cardinal, by their arguments. */
class Asking(private val context: Context, private val args: Bundle, private val asksThePerson: () -> Unit = {}) {
    fun ask(out: Bundle) {
        val waitMs = (args.getString("wait")?.toLong() ?: 120) * 1000
        connect(context).use { c ->
            val documents = args.getString("document")?.split(",")?.map(::unhex)
                ?: listOf(context.assets.open("calendar.document").use { it.readBytes() })
            val name = args.getString("name") ?: "Test calendar"
            val hello = c.ask(Records.record(0L to 1L, 1L to name, 2L to documents), waitMs)
            out.putString("program", hello[5L] as? String ?: "")
            out.putString("isolated", (hello[6L] == 1L).toString())
            val application = (hello[4L] as List<*>).first() as ByteArray
            val what = args.getString("ask") ?: "hello"
            // A program is asked about once: with a yes already, only a share waits on the person.
            val allowed = (hello[8L] as? List<*>).orEmpty().any { application.contentEquals(it as ByteArray) }
            if (what in listOf("share", "leave", "send-copy") || (!allowed && what in listOf("approve", "new-space"))) asksThePerson()
            when (what) {
                "hello" -> {}
                "approve" -> {
                    val r = c.ask(Records.record(0L to 3L, 2L to true, 3L to application), waitMs)
                    val approved = r[2L] as? Map<*, *>
                    out.putString("approved", (approved?.get(3L) as? ByteArray)?.hex() ?: if (r[3L] == 1L) "yes" else "nothing")
                }
                "new-space" -> {
                    val space = args.getString("space") ?: "Test calendar"
                    val r = c.ask(Records.record(0L to 4L, 1L to application, 2L to space), waitMs)
                    out.putString("approved", (r[2L] as ByteArray).hex())
                }
                "share" -> {
                    val asked = Records.record(0L to 11L, 1L to called(c, waitMs), 2L to args.getString("holds"))
                    val members = c.ask(asked, waitMs)[2L] as? List<*>
                    out.putString("members", members.orEmpty().size.toString())
                }
                "leave" -> {
                    val done = c.ask(Records.record(0L to 17L, 1L to called(c, waitMs)), waitMs)[2L]
                    out.putString("left", if (done == 1L) "yes" else "no")
                }
                "send-copy" -> {
                    val space = called(c, waitMs)
                    val node = args.getString("thing")?.let { name -> things(c, space, waitMs).first { it.second == name }.first }
                    val asked = Records.record(0L to 18L, 1L to space, 2L to node, 3L to args.getString("thing"), 4L to args.getString("holds"))
                    val sent = c.ask(asked, waitMs)[2L]
                    out.putString("sent", if (sent == 1L) "yes" else "no")
                }
                "write" -> {
                    val fields = Records.record(1L to args.getString("thing"))
                    val op = Records.record(0L to 32L, 1L to 1L, 2L to ByteArray(16), 3L to "", 4L to fields)
                    c.ask(Records.record(0L to 8L, 1L to called(c, waitMs), 2L to listOf(op)), waitMs)
                }
                "read" -> {}
                "files" -> files(c, waitMs, out)
                else -> throw IllegalArgumentException("no ask $what")
            }
            if (what in listOf("write", "read")) {
                out.putString("things", things(c, called(c, waitMs), waitMs).map { it.second }.sorted().joinToString(" | "))
            }
            val spaces = c.ask(Records.record(0L to 5L), waitMs)[2L] as? List<*> ?: emptyList<Any>()
            out.putString(
                "spaces",
                spaces.joinToString(" | ") { s ->
                    val space = s as Map<*, *>
                    "${space[2L]} (${if (space[5L] == 1L) "change" else "see"})"
                },
            )
        }
    }

    /** The space called `space`, by its handle. */
    private fun called(c: Connection, waitMs: Long): ByteArray {
        val spaces = c.ask(Records.record(0L to 5L), waitMs)[2L] as? List<*> ?: emptyList<Any>()
        val name = args.getString("space")
        return spaces.map { it as Map<*, *> }.firstOrNull { it[2L] == name }?.get(1L) as? ByteArray
            ?: throw IllegalStateException("no space called $name")
    }

    /** What is in a space: each thing's id and its first field, its name. */
    private fun things(c: Connection, space: ByteArray, waitMs: Long): List<Pair<ByteArray, String>> {
        val nodes = c.ask(Records.record(0L to 7L, 1L to space), waitMs)[2L] as? List<*> ?: emptyList<Any>()
        return nodes.map { it as Map<*, *> }.mapNotNull { n ->
            val name = (n[5L] as? List<*>).orEmpty().map { it as Map<*, *> }.firstOrNull { it[1L] == 1L }?.get(2L)
            (name as? String)?.let { n[1L] as ByteArray to it }
        }
    }

    /**
     * `file-put` and `file-get` (`apps.md`, "Files where programs are
     * isolated"): this app opens its own files and hands them over, and
     * names none. A path is refused, whatever it leads to.
     */
    private fun files(c: Connection, waitMs: Long, out: Bundle) {
        val spaces = c.ask(Records.record(0L to 5L), waitMs)[2L] as? List<*> ?: emptyList<Any>()
        val space = spaces.map { it as Map<*, *> }.first { it[5L] == 1L }[1L] as ByteArray
        val photo = File(context.filesDir, "photo").apply { writeBytes(ByteArray(300_000) { (it * 7 % 251).toByte() }) }
        val back = File(context.filesDir, "back").apply { writeBytes(ByteArray(400_000)) }

        val put = ParcelFileDescriptor.open(photo, ParcelFileDescriptor.MODE_READ_ONLY).use {
            c.ask(Records.record(0L to 9L, 1L to space), waitMs, listOf(it))
        }
        out.putString("put", put[3L].toString())
        val file = put[2L] as ByteArray
        ParcelFileDescriptor.open(back, ParcelFileDescriptor.MODE_READ_WRITE).use {
            c.ask(Records.record(0L to 10L, 1L to space, 2L to file), waitMs, listOf(it))
        }
        out.putString("got", if (back.readBytes().contentEquals(photo.readBytes())) "the same" else "something else")

        val path = args.getString("path") ?: photo.path
        out.putString("by_path", refusal { c.ask(Records.record(0L to 9L, 1L to space, 2L to path), waitMs) })
        out.putString("to_path", refusal { c.ask(Records.record(0L to 10L, 1L to space, 2L to file, 3L to path), waitMs) })
    }

    private fun refusal(ask: () -> Unit): String = try {
        ask()
        "taken"
    } catch (e: IllegalStateException) {
        e.message.orEmpty()
    }

    /** Binds to Cardinal, and takes a connection to the application interface. */
    private fun connect(context: Context): Connection {
        val bound = CountDownLatch(1)
        var service: IApplicationInterface? = null
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                service = IApplicationInterface.Stub.asInterface(binder)
                bound.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {}
        }
        val intent = Intent("network.cardinal.apps.APPLICATION_INTERFACE").setPackage("network.cardinal.client2")
        check(context.bindService(intent, conn, Context.BIND_AUTO_CREATE)) { "Cardinal is not on this phone" }
        try {
            check(bound.await(20, TimeUnit.SECONDS)) { "Cardinal did not answer the binding" }
            // The connection is the program's own once it has it: the binding can go.
            return Connection(service!!.connect())
        } finally {
            context.unbindService(conn)
        }
    }
}

/** A connection to the application interface: one record to a message, each way. */
class Connection(private val pfd: ParcelFileDescriptor) : Closeable {
    private val fd = pfd.fileDescriptor

    /**
     * Sends [request], with the open [files] beside it, waits up to
     * [waitMs] for its reply, and answers it, or throws the service's no.
     */
    fun ask(request: Map<Long, Any>, waitMs: Long, files: List<ParcelFileDescriptor> = emptyList()): Map<*, *> {
        val bytes = Records.encode(request)
        if (files.isEmpty()) Os.write(fd, bytes, 0, bytes.size) else sendWith(bytes, files)
        val poll = StructPollfd().apply {
            this.fd = this@Connection.fd
            events = OsConstants.POLLIN.toShort()
        }
        check(Os.poll(arrayOf(poll), waitMs.toInt()) == 1) { "no answer in ${waitMs / 1000} s" }
        val buf = ByteArray(MOST + 1)
        val n = Os.read(fd, buf, 0, buf.size)
        check(n > 0) { "Cardinal closed the connection" }
        val reply = Records.decode(buf.copyOf(n)) as Map<*, *>
        val status = reply[0L] as Long
        if (status != 0L) throw IllegalStateException("${reply[1L]} (error $status)")
        return reply
    }

    /** One message with open files beside it (`SCM_RIGHTS`): their numbers here, which the kernel makes the service's own. */
    private fun sendWith(bytes: ByteArray, files: List<ParcelFileDescriptor>) {
        check(Build.VERSION.SDK_INT >= 33) { "Android gives an app sendmsg from 13 on" }
        val rights = ByteBuffer.allocate(4 * files.size).order(ByteOrder.nativeOrder())
        files.forEach { rights.putInt(it.fd) }
        val beside = StructCmsghdr(OsConstants.SOL_SOCKET, SCM_RIGHTS, rights.array())
        Os.sendmsg(fd, StructMsghdr(null, arrayOf(ByteBuffer.wrap(bytes)), arrayOf(beside), 0), 0)
    }

    override fun close() = pfd.close()

    companion object {
        /** The most bytes of a message (`apps.md`, 256 KiB). */
        const val MOST = 256 * 1024

        /** Open files beside a message: the kernel's number for it, which Android has no name for. */
        const val SCM_RIGHTS = 1
    }
}

private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
