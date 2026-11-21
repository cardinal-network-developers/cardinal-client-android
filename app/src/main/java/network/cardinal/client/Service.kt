package network.cardinal.client

import android.net.LocalSocket
import android.net.LocalSocketAddress
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** The interface this client was written for. */
const val API = 1

/** The service said no: its words, and the whole reply, for what else it says. */
class ServiceError(message: String, val reply: JSONObject? = null) : Exception(message)

/**
 * The Cardinal service, as this client reaches it: one JSON request per line
 * over a local socket (`apps.md#the-local-interface`).
 */
class ServiceLink(private val path: String) {
    private fun open(): LocalSocket {
        val socket = LocalSocket()
        socket.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
        return socket
    }

    /** Asks the service something. Throws [ServiceError] if it says no. */
    suspend fun ask(request: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val reply = open().use { socket ->
            socket.outputStream.write((request.toString() + "\n").toByteArray())
            socket.outputStream.flush()
            BufferedReader(InputStreamReader(socket.inputStream)).readLine()
                ?: throw ServiceError("no answer")
        }
        val json = JSONObject(reply)
        if (!json.optBoolean("ok")) {
            throw ServiceError(json.optString("error", "no answer"), json)
        }
        json
    }

    /** Emits true each time something changed, and false if the service went away. */
    fun news(): Flow<Boolean> = flow {
        while (true) {
            try {
                open().use { socket ->
                    socket.outputStream.write("{\"cmd\":\"watch\"}\n".toByteArray())
                    socket.outputStream.flush()
                    val lines = BufferedReader(InputStreamReader(socket.inputStream))
                    while (lines.readLine() != null) {
                        emit(true)
                    }
                }
            } catch (_: java.io.IOException) {
            }
            emit(false)
            delay(1000)
        }
    }.flowOn(Dispatchers.IO)
}

fun request(cmd: String, vararg fields: Pair<String, Any?>): JSONObject {
    val json = JSONObject().put("cmd", cmd)
    for ((key, value) in fields) {
        json.put(key, value)
    }
    return json
}
