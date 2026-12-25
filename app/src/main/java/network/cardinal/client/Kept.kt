package network.cardinal.client

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import network.cardinal.client.look.Stage
import org.json.JSONException
import org.json.JSONObject

/*
 * What somebody was writing, and where they were, when Android took the app
 * away behind another. What is typed into a chat is in a file of this
 * phone's own, until it is sent; the rest Android keeps with the screen, as
 * it does for any app, until the person closes it.
 *
 * Not kept so: what looks like recovery words or holds an invitation
 * ([mayKeep]), and nothing at all of the fields that ask for either, for a
 * code, or for a key. Those are only ever in memory.
 */

/** Whether something typed may be written down until the person is back. The library knows the recovery words. */
fun mayKeep(context: Context, text: String): Boolean =
    text.length < SHORT && !text.contains("cardinal:", ignoreCase = true) || Stage.of(context).look.ask("Keeps", text) == true

/** Shorter than any thirteen of the recovery words, the fewest that are not kept. */
private const val SHORT = 13 * 3

/**
 * What was typed into a field, there again however the page comes back: but
 * see [mayKeep]. A page that stands beside another on a wide screen is in
 * another place there than alone, so what it keeps has a name, its [key].
 */
@Composable
fun rememberTyped(vararg of: Any?, key: String? = null, first: () -> String = { "" }): MutableState<String> {
    val context = LocalContext.current
    return rememberSaveable(*of, stateSaver = Saver({ it.takeIf { t -> mayKeep(context, t) } }, { it }), key = key) { mutableStateOf(first()) }
}

/** The same of a field whose words are chosen at first, so that typing replaces them. */
@Composable
fun rememberTypedOver(vararg of: Any?, first: () -> String): MutableState<TextFieldValue> {
    val context = LocalContext.current
    val saver = Saver<TextFieldValue, String>({ it.text.takeIf { t -> mayKeep(context, t) } }, { TextFieldValue(it, TextRange(it.length)) })
    return rememberSaveable(*of, stateSaver = saver) { mutableStateOf(first().let { TextFieldValue(it, TextRange(0, it.length)) }) }
}

/** Names picked from a list. */
val pickedSaver = listSaver<Set<String>, String>({ it.toList() }, { it.toSet() })

/**
 * What is written in the conversations and not yet sent, by the conversation's
 * key: on this device alone, in a file that no backup and no move to another
 * phone takes along. It is asked for and changed on the main thread.
 */
class Drafts(private val file: File, private val may: (String) -> Boolean) {
    private val all = mutableStateMapOf<String, String>()
    private val writer = Executors.newSingleThreadExecutor()

    /** What the file has. */
    private var written = emptyMap<String, String>()

    init {
        try {
            val had = JSONObject(file.readText())
            written = had.keys().asSequence().associateWith { had.getString(it) }
        } catch (_: IOException) {
            // None yet.
        } catch (_: JSONException) {
            file.delete()
        }
        all.putAll(written)
    }

    fun of(id: ConversationId): String = all[id.key].orEmpty()

    fun keep(id: ConversationId, text: String) {
        if (text.isEmpty()) all.remove(id.key) else all[id.key] = text
    }

    /** Those of conversations there are; a group's goes with it where it moved on, and one of none goes. */
    fun only(there: List<Person>) {
        for (key in all.keys.toList()) {
            val id = ConversationId.ofKey(key)
            if (id != null && there.any { it.id == id }) continue
            val text = all.remove(key).orEmpty()
            id?.let { movedTo(there, it) }?.let { if (of(it).isEmpty()) keep(it, text) }
        }
        write()
    }

    fun clear() {
        all.clear()
        write()
    }

    /** Has the file say what there is now, where it does not. */
    fun write() {
        val now = all.filterValues(may)
        if (now == written) return
        written = now
        writer.execute {
            try {
                if (now.isEmpty()) {
                    file.delete()
                } else {
                    val whole = File(file.path + ".new")
                    whole.outputStream().use {
                        it.write(JSONObject(now).toString().toByteArray())
                        it.fd.sync()
                    }
                    whole.renameTo(file)
                }
            } catch (_: IOException) {
                // No room: it is in memory still.
            }
        }
    }

    /** The same, and it is there when this returns: Android may end the app next. */
    fun writeNow() {
        write()
        runCatching { writer.submit {}.get(2, TimeUnit.SECONDS) }
    }
}

/** What the message being written is besides new words: an answer to one, or one of the person's changed, with the words as they are now. */
data class Writing(val chat: ConversationId, val replying: Id? = null, val editing: Id? = null, val text: String = "")

/**
 * A page in words, to be opened again by [screenOf]. The page of a code that
 * went with the app is the one it was opened from.
 */
fun Screen.inWords(): List<String> = when (this) {
    Screen.People -> listOf("people")
    is Screen.Chat -> listOf("chat", id.key)
    is Screen.About -> listOf("about", id.key)
    is Screen.Connection -> listOf("connection", id.key)
    is Screen.HelpBack -> from.inWords()
    is Screen.Keeping -> listOf("keeping", id.key, "$offering") + from.inWords()
    Screen.Files -> listOf("files")
    Screen.Apps -> listOf("apps")
    is Screen.AppsWith -> listOf("apps-with", id.key)
    is Screen.OfApp -> listOfNotNull("of-app", key, name, with?.key)
    Screen.Devices -> listOf("devices")
    Screen.Review -> listOf("review")
    Screen.ReachPeople -> listOf("reach-people")
    Screen.OtherDevices -> listOf("other-devices")
    Screen.Seen -> listOf("seen")
    is Screen.Add -> listOf("add", "$invite")
    Screen.Settings -> listOf("settings")
    is Screen.Part -> listOf("part", part.name)
    is Screen.OfProgram -> listOf("of-program", key.name, key.program, key.on)
    is Screen.OfKind -> listOf("of-kind", key.name, key.program, key.on, application.hex)
    is Screen.Things -> listOf("things", kind)
    is Screen.OneThing -> listOf("one-thing", space.hex, kind)
}

/** The page [inWords] wrote; null for what is none, as from another version of the app. */
fun screenOf(words: List<String>): Screen? {
    fun word(n: Int) = words.getOrNull(n)
    fun conversation() = word(1)?.let(ConversationId::ofKey)
    fun program() = words.drop(1).takeIf { it.size >= 3 }?.let { (name, program, on) -> ProgramKey(name, program, on) }
    return when (word(0)) {
        "people" -> Screen.People
        "chat" -> conversation()?.let(Screen::Chat)
        "about" -> conversation()?.let(Screen::About)
        "connection" -> conversation()?.let(Screen::Connection)
        "keeping" -> conversation()?.let { Screen.Keeping(it, screenOf(words.drop(3)) ?: Screen.About(it), word(2) == "true") }
        "files" -> Screen.Files
        "apps" -> Screen.Apps
        "apps-with" -> conversation()?.let(Screen::AppsWith)
        "of-app" -> word(2)?.let { Screen.OfApp(words[1], it, word(3)?.let(ConversationId::ofKey)) }
        "devices" -> Screen.Devices
        "review" -> Screen.Review
        "reach-people" -> Screen.ReachPeople
        "other-devices" -> Screen.OtherDevices
        "seen" -> Screen.Seen
        "add" -> Screen.Add(word(1) == "true")
        "settings" -> Screen.Settings
        "part" -> SettingsPart.entries.firstOrNull { it.name == word(1) }?.let(Screen::Part)
        "of-program" -> program()?.let(Screen::OfProgram)
        "of-kind" -> program()?.let { p -> word(4)?.let(Id::ofHex)?.let { Screen.OfKind(p, it) } }
        "things" -> word(1)?.let(Screen::Things)
        "one-thing" -> word(1)?.let(Id::ofHex)?.let { s -> word(2)?.let { Screen.OneThing(s, it) } }
        else -> null
    }
}
