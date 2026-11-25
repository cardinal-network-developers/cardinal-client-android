package network.cardinal.client

import android.net.LocalSocket
import android.net.LocalSocketAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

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
class ServiceError(
    message: String,
    val status: Long = Api.FAILED,
    val at: Long? = null,
    val id: String? = null,
) : Exception(message)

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
        return Api.reply(request, reply)
    }

    /** Emits true each time something changed, and false if the service went away. */
    fun news(): Flow<Boolean> = flow {
        while (true) {
            try {
                connect(path).use { socket ->
                    val watch = request("watch")
                    send(socket, Api.encode(watch))
                    Api.reply(watch, receive(socket) ?: throw java.io.IOException("no answer"))
                    while (true) {
                        val message = receive(socket) ?: break
                        if (Api.stream("watch", message)?.first == "changed") emit(true)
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

/** A call's frames (`call-media`), numbered as the tables number them. */
object Frames {
    private fun spec(name: String) = Api.streams.getValue("call-media").first { it.name == name }
    private val audio = spec("audio")
    private val other = spec("frame")
    private val audioBytes = audio.arg("audio")!!.n
    private val audioFrom = audio.arg("from")!!.n
    private val otherBytes = other.arg("frame")!!.n
    private val otherFormat = other.arg("format")!!.n
    private val otherFrom = other.arg("from")!!.n
    private val otherSize = other.arg("size")!!.n
    private val view = spec("viewport")
    private val viewWidth = view.arg("width")!!.n
    private val viewHeight = view.arg("height")!!.n
    private val viewFrom = view.arg("from")!!.n
    private val level = spec("level")
    private val levelLevel = level.arg("level")!!.n
    private val levelFrom = level.arg("from")!!.n
    private val asked = spec("asked")
    private val askedSmall = asked.arg("small")!!.n
    private val askedLarge = asked.arg("large")!!.n
    private val key = spec("key")
    private val keyFrom = key.arg("from")!!.n
    private val keySize = key.arg("size")!!.n
    private val cam = spec("camera")
    private val camOn = cam.arg("camera")!!.n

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

    fun audio(packet: ByteArray): ByteArray = Base.encode(Record().with(0, audio.n).with(audioBytes, packet))

    /** A picture's packet; in a group, of its size. */
    fun other(packet: ByteArray, format: ByteArray, size: Int = 0): ByteArray {
        val r = Record().with(0, other.n).with(otherBytes, packet).with(otherFormat, format)
        if (size > 0) r.with(otherSize, size.toLong())
        return Base.encode(r)
    }

    /** The shape of the area this window shows their video in. */
    fun viewport(width: Int, height: Int): ByteArray =
        Base.encode(Record().with(0, view.n).with(viewWidth, width.toLong()).with(viewHeight, height.toLong()))

    /** The level this window asks of a sender in a group: 0 none, 1 small, 2 large. */
    fun level(from: ByteArray, level: Int): ByteArray =
        Base.encode(Record().with(0, this.level.n).with(levelLevel, level.toLong()).with(levelFrom, from))

    /** A key picture of `size` asked of a sender. */
    fun key(from: ByteArray, size: Int): ByteArray =
        Base.encode(Record().with(0, key.n).with(keyFrom, from).with(keySize, size.toLong()))

    /**
     * Whether this person's camera is on (`basics/video.md#cameras`): said
     * when the connection opens and whenever it changes. A service from
     * before it lets it go.
     */
    fun camera(on: Boolean): ByteArray = Base.encode(Record().with(0, cam.n).with(camOn, on))

    private fun bool(v: Any?) = v == true || v == 1L

    /** A frame off the wire; null for one this client does not know. */
    fun read(message: ByteArray): Frame? {
        val r = Base.decodeRecord(message)
        return when (r[0]) {
            audio.n -> (r[audioBytes] as? ByteArray)?.let { Frame(true, it, null, r[audioFrom] as? ByteArray) }
            other.n -> (r[otherBytes] as? ByteArray)?.let {
                val size = (r[otherSize] as? Long)?.takeIf { s -> s in 1..2 }?.toInt() ?: 0
                Frame(false, it, r[otherFormat] as? ByteArray, r[otherFrom] as? ByteArray, size = size)
            }
            view.n -> {
                val w = (r[viewWidth] as? Long)?.takeIf { it in 1..65535 }
                val h = (r[viewHeight] as? Long)?.takeIf { it in 1..65535 }
                if (w != null && h != null) {
                    Frame(false, ByteArray(0), null, r[viewFrom] as? ByteArray, w.toInt() to h.toInt())
                } else {
                    null
                }
            }
            asked.n -> Frame(false, ByteArray(0), null, null, asked = bool(r[askedSmall]) to bool(r[askedLarge]))
            key.n -> (r[keySize] as? Long)?.takeIf { it in 1..2 }?.let {
                Frame(false, ByteArray(0), null, r[keyFrom] as? ByteArray, key = it.toInt())
            }
            else -> null
        }
    }
}
