package network.cardinal.client

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONObject

/** One person this person talks to. */
data class Person(
    val name: String,
    val id: String,
    val trusted: Boolean,
    val introductions: Boolean,
    val unread: Int,
    val preview: String,
    val connected: Boolean = false,
    val relayed: Boolean = false,
) {
    val initial: String get() = name.firstOrNull()?.uppercase() ?: "?"
    val standing: String
        get() = if (trusted) "Trusted" else "Through always-on devices only"

    /** How this device is in touch with them right now. */
    val connection: String
        get() = when {
            !connected -> "Not connected right now"
            relayed -> "Connected through an always-on device"
            else -> "Connected directly"
        }
}

data class Message(
    val id: String,
    val mine: Boolean,
    val text: String,
    val time: Long?,
    val state: String?,
    val replyTo: String? = null,
    val edited: Boolean = false,
    val reactions: List<Reactions> = emptyList(),
    val files: List<Attached> = emptyList(),
)

/** A file that came with a message. */
data class Attached(
    val name: String,
    val size: Long?,
    val index: Int,
    val messageId: String,
    /** Its media type, such as `image/jpeg`. */
    val kind: String = "",
) {
    val line: String get() = if (size != null) "$name · ${sizeWord(size)}" else name
    val picture: Boolean get() = kind.startsWith("image/")
}

/** One reaction to a message, with how many gave it. */
data class Reactions(val text: String, val count: Int, val mine: Boolean)

/** The reactions a window offers. */
val REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")

/** What a reply says of the message it answers. */
fun replyingTo(original: Message?, name: String): String {
    if (original == null) return "Replying to a message that was deleted"
    val who = if (original.mine) "you" else name
    val text = if (original.text.length > 60) original.text.take(60) + "…" else original.text
    return "Replying to $who: $text"
}

data class FileEntry(
    val name: String,
    val folder: Boolean,
    val size: Long?,
    val time: Long?,
    /** A folder of people, such as People. */
    val category: Boolean = false,
    /** Whose folder this is, for one shared with someone. */
    val who: String? = null,
)

/** What a folder of the Cardinal folder is, as the service says. */
data class Place(val kind: String = "", val who: String? = null, val name: String? = null) {
    val shared: Boolean get() = kind == "shared"
    val category: Boolean get() = kind == "category"

    /** The page's title, and the line under it. */
    fun heading(path: String): Pair<String, String> {
        val last = path.substringAfterLast('/').takeIf { it.isNotEmpty() }
        return when {
            last == null -> "Files" to "Your Cardinal folder, the same on every device you own"
            category -> last to "A folder for each person you know, shared with them"
            shared -> last to "Shared with ${name ?: last}: you both see what is here"
            else -> last to path
        }
    }
}

fun placeFrom(p: JSONObject?) = Place(
    kind = p?.optString("kind").orEmpty(),
    who = p?.takeIf { !it.isNull("who") }?.optString("who"),
    name = p?.takeIf { !it.isNull("name") }?.optString("name"),
)

/** A path in a folder. */
fun joined(folder: String, name: String) = if (folder.isEmpty()) name else "$folder/$name"

data class Device(val name: String, val note: String, val online: Boolean)

fun personFrom(c: JSONObject): Person {
    val last = c.optJSONObject("last")
    val preview = when {
        last == null -> "No messages yet"
        last.optBoolean("mine") -> "You: " + last.optString("text")
        else -> last.optString("text")
    }
    return Person(
        name = c.getString("name"),
        id = c.getString("id"),
        trusted = c.optBoolean("trusted"),
        introductions = c.optBoolean("introductions"),
        unread = c.optInt("unread"),
        connected = c.optBoolean("connected"),
        relayed = c.optBoolean("relayed"),
        preview = preview,
    )
}

fun messageFrom(m: JSONObject) = Message(
    id = m.getString("id"),
    mine = m.optBoolean("mine"),
    text = m.optString("text"),
    time = if (m.isNull("time")) null else m.getLong("time"),
    state = if (m.isNull("state")) null else m.getString("state"),
    replyTo = if (m.isNull("reply_to")) null else m.getString("reply_to"),
    edited = m.optBoolean("edited"),
    reactions = m.optJSONArray("reactions")?.let { list ->
        (0 until list.length()).map { i ->
            val r = list.getJSONObject(i)
            Reactions(r.getString("text"), r.optInt("count", 1), r.optBoolean("mine"))
        }
    } ?: emptyList(),
    files = m.optJSONArray("attachments")?.let { list ->
        (0 until list.length()).map { i ->
            val a = list.getJSONObject(i)
            Attached(
                a.getString("name"),
                if (a.isNull("size")) null else a.getLong("size"),
                i,
                m.getString("id"),
                a.optString("type"),
            )
        }
    } ?: emptyList(),
)

fun fileFrom(f: JSONObject) = FileEntry(
    name = f.getString("name"),
    folder = f.optBoolean("folder"),
    size = if (f.isNull("size")) null else f.getLong("size"),
    time = if (f.isNull("time")) null else f.getLong("time"),
    category = f.optBoolean("category"),
    who = if (f.has("who") && !f.isNull("who")) f.getString("who") else null,
)

fun deviceFrom(d: JSONObject): Device {
    val note = when {
        d.optBoolean("this") -> "This device"
        d.optString("power") == "admin" || d.optString("power") == "root" -> "Manages your other devices"
        else -> "One of your devices"
    }
    return Device(d.optString("name", "?"), note, d.optBoolean("this") || d.optBoolean("online"))
}

/** What a message's state is called. The same words on every client. */
/** The squares of a QR code, row by row, without the border scanners need around it. */
class Qr(val width: Int, private val dark: BooleanArray) {
    fun isDark(x: Int, y: Int) = dark[y * width + x]

    /** The squares across the whole picture, border included. */
    val side: Int get() = width + 2 * QUIET

    companion object {
        /** The light border around the code, in squares. */
        const val QUIET = 4

        /** An invitation as a QR code. It holds the text exactly (contact.md#invitations). */
        fun of(text: String): Qr {
            val hints = mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
            val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
            return Qr(m.width, BooleanArray(m.width * m.height) { m.get(it % m.width, it / m.width) })
        }
    }
}

fun qrButton(showing: Boolean) = if (showing) "Hide QR code" else "Show QR code"

const val INVITATION_LASTS = "It works once, and stops working after 30 days."

fun stateWord(state: String, name: String): String = when (state) {
    "waiting" -> "Waiting for $name"
    "read" -> "Read"
    else -> "Sent"
}

fun messageLine(m: Message, name: String, now: Date = Date()): String {
    val time = m.time?.let { whenSaid(it, now) }
    val edited = if (m.edited) "Edited" else null
    val state = m.state?.let { stateWord(it, name) }
    return listOfNotNull(time, edited, state).joinToString(" · ")
}

/** When something happened, as a person says it. */
fun whenSaid(ms: Long, now: Date = Date()): String {
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance().apply { time = now }
    val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))
    val sameYear = then.get(Calendar.YEAR) == today.get(Calendar.YEAR)
    val days = today.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && days == 0 -> clock
        sameYear && days == 1 -> "Yesterday $clock"
        sameYear && days in 2..6 ->
            SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(ms)) + " " + clock
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ms)) + " " + clock
    }
}

fun sizeWord(bytes: Long): String {
    if (bytes < 1000) return "$bytes bytes"
    var v = bytes / 1000.0
    val units = listOf("kB", "MB", "GB", "TB")
    var unit = 0
    while (v >= 1000 && unit < units.size - 1) {
        v /= 1000
        unit += 1
    }
    return String.format(Locale.US, "%.1f %s", v, units[unit])
}

fun callLine(state: String, seconds: Long): String = when (state) {
    "calling" -> "Ringing"
    "ringing" -> "Is calling you"
    else -> String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}

fun callsOff(name: String): String =
    "You reach $name through always-on devices only, so calls are off. You can change that in About $name."

fun syncLine(status: JSONObject): String {
    val files = status.optJSONObject("progress")?.optInt("files_pending") ?: 0
    return when {
        files == 1 -> "Fetching 1 file"
        files > 1 -> "Fetching $files files"
        status.optBoolean("pending_changes") -> "Saving your changes"
        else -> "Up to date"
    }
}

fun copiesLine(status: JSONObject): String {
    return when (val n = status.optJSONObject("copies")?.optInt("count") ?: 0) {
        0 -> "No copies of your files have been checked yet"
        1 -> "Your files older than an hour are on one device"
        else -> "Your files older than an hour are on $n devices"
    }
}
