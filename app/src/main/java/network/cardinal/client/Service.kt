package network.cardinal.client

import android.net.LocalSocket
import android.net.LocalSocketAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** The interface this client was written for (`hello`'s `api`). */
const val API = 2

/** The service said no: its words, and its error's number ([Api.FAILED] and the rest). */
class ServiceError(message: String, val status: Long = Api.FAILED) : Exception(message)

/**
 * The Cardinal service, as this client reaches it: one record of the base
 * encoding to a message, over a local socket that keeps each message whole
 * (`apps.md#the-local-interface`).
 */
class ServiceLink(private val path: String) {
    /** Asks the service something. Throws [ServiceError] if it says no. */
    suspend fun ask(request: Ask): Rec = withContext(Dispatchers.IO) { askNow(request) }

    /**
     * Asks and waits, on this thread. An answer that comes in pages by
     * position is asked for page by page, on one connection, and put
     * together, unless the request asks for a page of its own (`after`);
     * `messages` gives one page, back from the newest or from `before`.
     */
    fun askNow(request: Ask): Rec = connect(path).use { socket ->
        val first = once(socket, request)
        val spec = Api.spec(request.name)
        if (spec.page != Api.Page.After || request.args.containsKey("after")) return first
        val pages = mutableListOf(first)
        var page = first
        while (page.optBoolean("more") && page.has("next") && pages.size < MAX_PAGES) {
            val next = Ask(request.name).also { it.args.putAll(request.args) }
            page = once(socket, next.put("after", page.optLong("next")))
            pages += page
        }
        if (pages.size == 1) first else Api.joined(spec, pages)
    }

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
    private val audio = Api.streams.getValue("call-media").first { it.name == "audio" }
    private val other = Api.streams.getValue("call-media").first { it.name == "frame" }
    private val audioBytes = audio.arg("audio")!!.n
    private val audioFrom = audio.arg("from")!!.n
    private val otherBytes = other.arg("frame")!!.n
    private val otherFormat = other.arg("format")!!.n
    private val otherFrom = other.arg("from")!!.n

    /** A frame that came: audio, or of another format, from whom in a group. */
    class Frame(val audio: Boolean, val bytes: ByteArray, val format: ByteArray?, val from: ByteArray?)

    fun audio(packet: ByteArray): ByteArray = Base.encode(Record().with(0, audio.n).with(audioBytes, packet))

    fun other(packet: ByteArray, format: ByteArray): ByteArray =
        Base.encode(Record().with(0, other.n).with(otherBytes, packet).with(otherFormat, format))

    /** A frame off the wire; null for one this client does not know. */
    fun read(message: ByteArray): Frame? {
        val r = Base.decodeRecord(message)
        return when (r[0]) {
            audio.n -> (r[audioBytes] as? ByteArray)?.let { Frame(true, it, null, r[audioFrom] as? ByteArray) }
            other.n -> (r[otherBytes] as? ByteArray)?.let {
                Frame(false, it, r[otherFormat] as? ByteArray, r[otherFrom] as? ByteArray)
            }
            else -> null
        }
    }
}
