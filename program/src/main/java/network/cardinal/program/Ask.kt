package network.cardinal.program

import android.app.Activity
import android.app.Instrumentation
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import java.io.Closeable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import network.cardinal.apps.IApplicationInterface

/**
 * For tests only: a program of another app, asking Cardinal through the
 * application interface the way any app's program does (applications.md):
 * it binds to Cardinal, takes a connection, and says `hello` with the
 * calendar's document (`assets/calendar.document`, what the node's
 * `cardinal-calendar document` prints, or the `document` argument, in
 * hex). Run by the drive:
 *
 *     am instrument -w -e ask approve network.cardinal.program/.Ask
 *
 * `ask`: `hello` (the default), `approve` (one calendar, to see and change
 * it, which waits on the person), or `new-space` (one named `space`). It
 * then lists the spaces it may see. What it learnt is its result, each
 * key on a line: `program` and `isolated` from `hello`, `approved` the
 * space approved (its handle in hex), `spaces` each space's name and
 * whether it may change it, and `error` where something said no.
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
            ask(out)
        } catch (e: Exception) {
            out.putString("error", "${e.javaClass.simpleName}: ${e.message}")
        }
        finish(Activity.RESULT_OK, out)
    }

    private fun ask(out: Bundle) {
        val waitMs = (args.getString("wait")?.toLong() ?: 120) * 1000
        connect(context).use { c ->
            val document = args.getString("document")?.let(::unhex)
                ?: context.assets.open("calendar.document").use { it.readBytes() }
            val name = args.getString("name") ?: "Test calendar"
            val hello = c.ask(Records.record(0L to 1L, 1L to name, 2L to listOf(document)), waitMs)
            out.putString("program", hello[5L] as? String ?: "")
            out.putString("isolated", (hello[6L] == 1L).toString())
            val application = (hello[4L] as List<*>).first() as ByteArray
            when (val what = args.getString("ask") ?: "hello") {
                "hello" -> {}
                "approve" -> {
                    val r = c.ask(Records.record(0L to 3L, 2L to true, 3L to application), waitMs)
                    val approved = r[2L] as? Map<*, *>
                    out.putString("approved", (approved?.get(3L) as? ByteArray)?.hex() ?: "nothing")
                }
                "new-space" -> {
                    val space = args.getString("space") ?: "Test calendar"
                    val r = c.ask(Records.record(0L to 4L, 1L to application, 2L to space), waitMs)
                    out.putString("approved", (r[2L] as ByteArray).hex())
                }
                else -> throw IllegalArgumentException("no ask $what")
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

    /** Sends [request], waits up to [waitMs] for its reply, and answers it, or throws the service's no. */
    fun ask(request: Map<Long, Any>, waitMs: Long): Map<*, *> {
        val bytes = Records.encode(request)
        Os.write(fd, bytes, 0, bytes.size)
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

    override fun close() = pfd.close()

    companion object {
        /** The most bytes of a message (`apps.md`, 256 KiB). */
        const val MOST = 256 * 1024
    }
}

private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
