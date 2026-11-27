package network.cardinal.client

import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Asks
import android.net.LocalSocket
import android.net.LocalSocketAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import network.cardinal.client.wire.Args
import network.cardinal.client.wire.NotAsDeclared
import network.cardinal.client.wire.Records.CallMedia
import network.cardinal.client.wire.Typed
import network.cardinal.client.wire.Wire

/**
 * The interface this client was written for (`hello`'s `api`): 3, and it
 * works with a service that says 2, hiding what that one does not have
 * (groups made for a call, ringing some of a group).
 */
const val API = 3

/** The earliest interface this client works with. */
const val API_OLDEST = 2

/**
 * The service said no: its words, and its error's number ([Api.FAILED] and
 * the rest). Of error 4 ([Api.TOO_LARGE]) to a paged request, which item was
 * too large for a message on its own: its place, as `after` counts ([at]),
 * and its id where its records have one ([id], as hex).
 */
open class ServiceError(
    message: String,
    val status: Long = Api.FAILED,
    val at: Long? = null,
    val id: String? = null,
    /** The same id, as its bytes, from a typed reply ([Wire.reply]). */
    val idBytes: ByteArray? = null,
) : Exception(message)

/**
 * The service answered, and what it said could not be read: not one record
 * of the base encoding, or not what the request answers. Said plainly,
 * naming the request, as the Windows window says it; never as the service
 * being away, since it is there.
 */
class UnreadableReply(message: String) : ServiceError(message, Api.MALFORMED)

/**
 * The Cardinal service, as this client reaches it: one record of the base
 * encoding to a message, over a local socket that keeps each message whole
 * (`apps.md#the-local-interface`).
 */
class ServiceLink(private val path: String) {
    /** Asks the service something. Throws [ServiceError] if it says no. */
    suspend fun ask(request: Ask): Rec = withContext(Dispatchers.IO) { askNow(request) }

    /**
     * Asks and waits, on this thread, as [paged] asks: an answer that comes
     * in pages by position page by page, on one connection.
     */
    fun askNow(request: Ask): Rec = connect(path).use { socket -> paged(request) { once(socket, it) } }

    private fun once(socket: LocalSocket, request: Ask): Rec {
        val message = try {
            Api.encode(request)
        } catch (e: IllegalArgumentException) {
            // This window's mistake, said as the service would say it.
            throw ServiceError("${request.name}: ${e.message}", Api.MALFORMED)
        }
        send(socket, message)
        val reply = receive(socket) ?: throw java.io.IOException("no answer")
        return replyTo(request, reply)
    }

    /**
     * Asks the service something, typed: its arguments' record out, its
     * reply's record back, bytes as bytes (`wire/`). Throws [ServiceError]
     * if it says no, or where its reply is not what the interface declares.
     */
    suspend fun <R : Typed> ask(args: Args<R>): R = withContext(Dispatchers.IO) { askNow(args) }

    /** Asks and waits, on this thread, typed, as [Wire.paged] asks: page by page, on one connection. */
    fun <R : Typed> askNow(args: Args<R>): R =
        connect(path).use { socket -> Wire.paged(args, MAX_PAGES) { once(socket, it) } }

    /**
     * Asks once, typed, and takes the first page as the service cuts it,
     * however many more there are: of a conversation, its newest
     * messages. Not page after page, as [ask] asks where the arguments
     * ask for no page of their own.
     */
    suspend fun <R : Typed> askFirstPage(args: Args<R>): R =
        withContext(Dispatchers.IO) { connect(path).use { socket -> once(socket, args) } }

    private fun <R : Typed> once(socket: LocalSocket, args: Args<R>): R {
        val name = args.request.name
        val message = try {
            Wire.encode(args)
        } catch (e: IllegalArgumentException) {
            // This window's mistake, said as the service would say it.
            throw ServiceError("$name: ${e.message}", Api.MALFORMED)
        }
        send(socket, message)
        val reply = receive(socket) ?: throw java.io.IOException("no answer")
        return replyTo(args, reply)
    }

    /** Emits true each time something changed, and false if the service went away. */
    fun news(): Flow<Boolean> = flow {
        while (true) {
            try {
                connect(path).use { socket ->
                    val watch = Asks.Watch()
                    send(socket, Wire.encode(watch))
                    replyTo(watch, receive(socket) ?: throw java.io.IOException("no answer"))
                    while (true) {
                        val message = receive(socket) ?: break
                        if (Wire.read(message, Records.Watch.KINDS) is Records.Watch.Changed) emit(true)
                    }
                }
            } catch (_: java.io.IOException) {
            } catch (_: ServiceError) {
            }
            emit(false)
            delay(1000)
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        /**
         * The reply to a request, typed, or the service's no ([ServiceError]);
         * one that cannot be read is an [UnreadableReply].
         */
        fun <R : Typed> replyTo(args: Args<R>, reply: ByteArray): R = readable(args.request.name) { Wire.reply(args, reply) }

        /**
         * What the service's program wrote when asked with [option] (`--store`,
         * `--clear`): one record, numbered as a reply is, read as one; its no
         * a [ServiceError]. What is not one record, or not as declared, is
         * [Malformed], as before: the program said something else.
         */
        fun programSaid(option: String, msg: ByteArray): Typed = Wire.reply(Wire.program(option), msg)

        /** The reply to a request by name, or the service's no; one that cannot be read is an [UnreadableReply]. */
        fun replyTo(request: Ask, reply: ByteArray): Rec = readable(request.name) { Api.reply(request, reply) }

        /**
         * What [read] makes of a reply to the request [name]: not one record
         * ([Malformed]), or not as the request's reply is declared
         * ([NotAsDeclared]), is said so in words, as the Windows window says
         * it. Not that the service is away: it answered.
         */
        private inline fun <T> readable(name: String, read: () -> T): T = try {
            read()
        } catch (e: NotAsDeclared) {
            throw UnreadableReply("The answer to $name could not be read: ${e.message}.")
        } catch (e: Malformed) {
            throw UnreadableReply("The answer to $name was not one record (${e.message}).")
        }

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
            for (asked in 0 until MAX_PAGES) {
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

        /** What a message is read into. */
        const val BUFFER = Api.MAX_MESSAGE + 1

        /** Pages of one answer asked for at most, so that a service that always says more cannot hold a client. */
        const val MAX_PAGES = 1000

        /** A connection to the service: a socket that keeps messages whole. */
        fun connect(path: String): LocalSocket {
            val socket = LocalSocket(LocalSocket.SOCKET_SEQPACKET)
            socket.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
            // Linux will not send a message larger than the send buffer.
            runCatching { socket.sendBufferSize = 2 * Api.MAX_MESSAGE }
            return socket
        }

        /** Sends one message. */
        fun send(socket: LocalSocket, message: ByteArray) {
            require(message.size <= Api.MAX_MESSAGE) { "a message is at most ${Api.MAX_MESSAGE} bytes" }
            socket.outputStream.write(message)
        }

        /**
         * The next message, or null when the service closed the connection.
         * A connection that receives many (a call's) gives a [buffer] of its
         * own to read into, of [BUFFER] bytes.
         */
        fun receive(socket: LocalSocket, buffer: ByteArray? = null): ByteArray? {
            // One read is one message, cut short where it is longer than
            // the buffer: a byte more than a message may hold tells which.
            val buf = buffer ?: ByteArray(BUFFER)
            require(buf.size >= BUFFER)
            val n = socket.inputStream.read(buf)
            if (n < 0) return null
            if (n > Api.MAX_MESSAGE) throw Malformed("a message larger than ${Api.MAX_MESSAGE} bytes")
            return buf.copyOf(n)
        }
    }
}

/** A call's frames (`call-media`), as the interface declares them (`Records.CallMedia`). */
object Frames {
    /**
     * A frame that came: audio, of another format, or a receiver's viewport
     * (`basics/video.md`), from whom in a group. In a group a picture has its
     * `size` (1 small, 2 large); the service says which sizes are `asked` of
     * this person's camera, and asks for a `key` picture of a size.
     */
    class Frame(
        val audio: Boolean,
        val bytes: ByteArray,
        val format: ByteArray?,
        val from: ByteArray?,
        val viewport: Pair<Int, Int>? = null,
        val size: Int = 0,
        val asked: Pair<Boolean, Boolean>? = null,
        val key: Int = 0,
    )

    fun audio(packet: ByteArray): ByteArray = Wire.encode(CallMedia.Audio(packet, null))

    /** A picture's packet; in a group, of its size. */
    fun other(packet: ByteArray, format: ByteArray, size: Int = 0): ByteArray =
        Wire.encode(CallMedia.Frame(packet, format, null, if (size > 0) size.toLong() else null))

    /** The shape of the area this window shows their video in. */
    fun viewport(width: Int, height: Int): ByteArray = Wire.encode(CallMedia.Viewport(width.toLong(), height.toLong(), null))

    /** The level this window asks of a sender in a group: 0 none, 1 small, 2 large. */
    fun level(from: ByteArray, level: Int): ByteArray = Wire.encode(CallMedia.Level(level.toLong(), from))

    /** A key picture of `size` asked of a sender. */
    fun key(from: ByteArray, size: Int): ByteArray = Wire.encode(CallMedia.Key(from, size.toLong()))

    /**
     * Whether this person's camera is on (`basics/video.md#cameras`): said
     * when the connection opens and whenever it changes. A service from
     * before it lets it go.
     */
    fun camera(on: Boolean): ByteArray = Wire.encode(CallMedia.Camera(on))

    /**
     * A frame off the wire; null for one this client does not know. One not
     * as declared is [Malformed], as one not in the base encoding is.
     */
    fun read(message: ByteArray): Frame? = when (val m = Wire.read(message, CallMedia.KINDS)) {
        is CallMedia.Audio -> Frame(true, m.audio, null, m.from)
        is CallMedia.Frame -> Frame(false, m.frame, m.format, m.from, size = m.size?.takeIf { it in 1..2 }?.toInt() ?: 0)
        is CallMedia.Viewport -> if (m.width in 1..65535 && m.height in 1..65535) {
            Frame(false, ByteArray(0), null, m.from, m.width.toInt() to m.height.toInt())
        } else {
            null
        }
        is CallMedia.Asked -> Frame(false, ByteArray(0), null, null, asked = m.small to m.large)
        is CallMedia.Key -> if (m.size in 1..2) Frame(false, ByteArray(0), null, m.from, key = m.size.toInt()) else null
        else -> null
    }
}
