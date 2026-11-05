package network.cardinal.client

import android.app.Application
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface Screen {
    data object People : Screen
    data class Chat(val id: String) : Screen
    data class About(val id: String) : Screen
    data object Files : Screen
    data object Devices : Screen
    data object Add : Screen
}

sealed interface SetupStep {
    data object Start : SetupStep
    data class Words(val words: List<String>, val ask: List<Int>) : SetupStep
    data class Check(val ask: List<Int>) : SetupStep
    data class Pairing(val code: String) : SetupStep
}

/**
 * What is on show. It holds what the service last said, and asks again when
 * the service says something changed, so it cannot drift from the service.
 */
class AppModel(application: Application) : AndroidViewModel(application) {
    private val service = ServiceLink(CardinalService.socketPath(application))

    var screen by mutableStateOf<Screen>(Screen.People)
        private set
    var people by mutableStateOf(emptyList<Person>())
        private set
    var messages by mutableStateOf(emptyList<Message>())
        private set
    var files by mutableStateOf(emptyList<FileEntry>())
        private set
    var path by mutableStateOf("")
        private set
    var devices by mutableStateOf(emptyList<Device>())
        private set
    var copies by mutableStateOf("")
        private set
    var sync by mutableStateOf("")
        private set
    var away by mutableStateOf<String?>("Starting Cardinal")
        private set
    var needsSetup by mutableStateOf(false)
        private set
    var setup by mutableStateOf<SetupStep>(SetupStep.Start)
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var invitation by mutableStateOf<String?>(null)
        private set

    /** An invitation another app handed over as a `cardinal:` link, for the field. */
    var arrived by mutableStateOf<String?>(null)
        private set
    var looking = false
    var callName by mutableStateOf<String?>(null)
        private set
    var callState by mutableStateOf("")
        private set
    var callSeconds by mutableStateOf(0L)
        private set
    var muted by mutableStateOf(false)
        private set

    /** The call's sound comes from the loudspeaker, not the earpiece. */
    var speaker by mutableStateOf(false)
        private set
    private var inCall = false
    private var sound: CallSound? = null
    private var clock: Job? = null

    init {
        val app = getApplication<Application>()
        app.startForegroundService(Intent(app, CardinalService::class.java))
        viewModelScope.launch {
            service.news().collectLatest { alive ->
                if (alive) {
                    load()
                } else {
                    away = "Starting Cardinal"
                }
            }
        }
    }

    fun clearNote() {
        note = null
    }

    fun show(next: Screen) {
        screen = next
        if (next is Screen.Files) path = ""
        if (next is Screen.Chat) messages = emptyList()
        refresh()
    }

    fun back(): Boolean {
        when (val s = screen) {
            is Screen.About -> show(Screen.Chat(s.id))
            is Screen.Chat, Screen.Add -> show(Screen.People)
            Screen.Files -> if (path.isNotEmpty()) up() else show(Screen.People)
            Screen.Devices -> show(Screen.People)
            Screen.People -> return false
        }
        return true
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            if (service.ask(request("hello")).optInt("api") != API) {
                away = "Cardinal on this phone is a different version."
                return
            }
            val status = service.ask(request("status"))
            if (status.isNull("identity")) {
                needsSetup = true
                away = null
                return
            }
            needsSetup = false
            away = null
            sync = syncLine(status)
            loadCall()
            people = list(service.ask(request("conversations")), "conversations", ::personFrom)
            when (val s = screen) {
                is Screen.Chat -> loadChat(s.id)
                is Screen.About, Screen.People, Screen.Add -> {}
                Screen.Files -> {
                    files = list(service.ask(request("files", "path" to path)), "files", ::fileFrom)
                }
                Screen.Devices -> {
                    devices = list(status, "devices", ::deviceFrom)
                    copies = copiesLine(status)
                }
            }
        } catch (_: java.io.IOException) {
            away = "Starting Cardinal"
        } catch (e: ServiceError) {
            note = e.message
        }
    }

    private suspend fun loadCall() {
        val call = service.ask(request("call")).optJSONObject("call")
        val talk = call?.optString("state") in setOf("live", "calling")
        if (talk != inCall) {
            inCall = talk
            talking(talk)
        }
        if (call == null) {
            callName = null
            callState = ""
            muted = false
            sound?.stop()
            sound = null
            clock?.cancel()
            clock = null
            return
        }
        callName = call.getString("name")
        callState = call.getString("state")
        callSeconds = call.optLong("seconds")
        if (callState == "live") {
            if (sound == null) {
                val app = getApplication<Application>()
                val path = CardinalService.socketPath(app)
                sound = CallSound(path, app.filesDir).also { it.start() }
            }
            if (clock == null) {
                clock = viewModelScope.launch {
                    while (true) {
                        delay(1000)
                        load()
                    }
                }
            }
        }
    }

    fun call(person: Person) {
        if (!person.trusted) {
            note = callsOff(person.name)
            return
        }
        act { service.ask(request("call-start", "who" to person.id)) }
    }

    fun answer() = act { service.ask(request("call-answer")) }

    fun endCall() = act { service.ask(request("call-end")) }

    fun toggleSpeaker() {
        speaker = !speaker
        route()
    }

    /** The phone's sound set for a call, or back as it was. */
    private fun talking(on: Boolean) {
        val audio = getApplication<Application>().getSystemService(AudioManager::class.java)
        audio.mode = if (on) AudioManager.MODE_IN_COMMUNICATION else AudioManager.MODE_NORMAL
        if (!on) speaker = false
        route()
    }

    private fun route() {
        val audio = getApplication<Application>().getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= 31) {
            val loud = audio.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            if (speaker && loud != null) audio.setCommunicationDevice(loud) else audio.clearCommunicationDevice()
        } else {
            @Suppress("DEPRECATION")
            audio.isSpeakerphoneOn = speaker
        }
    }

    fun toggleMute() {
        muted = !muted
        sound?.muted = muted
    }

    private suspend fun loadChat(id: String) {
        messages = list(service.ask(request("messages", "who" to id)), "messages", ::messageFrom)
        val unread = people.firstOrNull { it.id == id }?.unread ?: 0
        if (unread > 0 && looking) {
            service.ask(request("mark-read", "who" to id))
        }
    }

    private fun <T> list(reply: JSONObject, key: String, make: (JSONObject) -> T): List<T> {
        val items: JSONArray = reply.optJSONArray(key) ?: return emptyList()
        return (0 until items.length()).map { make(items.getJSONObject(it)) }
    }

    private fun act(work: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                work()
            } catch (e: ServiceError) {
                note = e.message
            } catch (_: java.io.IOException) {
                note = "Cardinal is not running"
            }
            load()
        }
    }

    /** Files that go with the next message, as paths the service can read. */
    var attaching by mutableStateOf(listOf<String>())
        private set

    fun addFile(path: String) {
        attaching = attaching + path
    }

    fun sendNoFiles() {
        attaching = emptyList()
    }

    /** Copies a file the person picked to where the service can read it. */
    fun attachFrom(uri: android.net.Uri) = act {
        val app = getApplication<Application>()
        val name = app.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val at = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (at >= 0 && c.moveToFirst()) c.getString(at) else null
        } ?: "file"
        val dir = File(app.cacheDir, "outgoing").apply { mkdirs() }
        val copy = File(dir, File(name).name)
        withContext(Dispatchers.IO) {
            app.contentResolver.openInputStream(uri)?.use { input ->
                copy.outputStream().use { input.copyTo(it) }
            }
        }
        addFile(copy.path)
    }

    /**
     * Saves a file that came with a message: the service writes it here, and
     * it goes on to where the person chose. A `save-here` file in the app's
     * folder keeps it in `saved/`, for tests that cannot work a picker.
     */
    fun saveFile(id: String, file: Attached, to: android.net.Uri?) = act {
        val app = getApplication<Application>()
        val keep = File(app.filesDir, "save-here").exists()
        val dir = File(if (keep) app.filesDir else app.cacheDir, if (keep) "saved" else "incoming")
        dir.mkdirs()
        val here = File(dir, if (keep) File(file.name).name else java.util.UUID.randomUUID().toString())
        service.ask(
            request(
                "save-attachment", "who" to id, "id" to file.messageId, "index" to file.index, "to" to here.path,
            ),
        )
        if (!keep && to != null) {
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(to)?.use { out -> here.inputStream().use { it.copyTo(out) } }
                here.delete()
            }
        }
        note = "Saved ${file.name}"
    }

    /** Says something, in reply to a message if given, or changes one of this person's. */
    fun send(id: String, text: String, replyTo: String? = null, editing: String? = null) = act {
        val files = attaching
        attaching = emptyList()
        if (editing != null) {
            service.ask(request("edit-message", "who" to id, "id" to editing, "text" to text))
        } else {
            val attach = JSONArray(files)
            service.ask(request("say", "who" to id, "text" to text, "reply_to" to replyTo, "attach" to attach))
            files.filter { it.contains("/outgoing/") }.forEach { File(it).delete() }
        }
    }

    /** Sets this person's reaction to a message, or takes it away with nothing. */
    fun react(id: String, message: String, text: String) = act {
        service.ask(request("react", "who" to id, "id" to message, "text" to text))
    }

    fun takeBack(id: String, message: String) = act {
        service.ask(request("delete-message", "who" to id, "id" to message))
    }

    fun regard(id: String, setting: String) = act {
        service.ask(request("contact", "who" to id, "setting" to setting))
    }

    fun rename(id: String, name: String) = act {
        service.ask(request("contact", "who" to id, "name" to name))
    }

    fun refuse(id: String, name: String) = act {
        service.ask(request("contact", "who" to id, "setting" to "refuse"))
        show(Screen.People)
        note = "$name refused. They are not told."
    }

    fun open(entry: FileEntry) {
        if (entry.folder) {
            path = if (path.isEmpty()) entry.name else "$path/${entry.name}"
            refresh()
        }
    }

    fun up() {
        path = path.substringBeforeLast('/', "")
        refresh()
    }

    fun makeInvitation(hostsOnly: Boolean, address: String) = act {
        val req = request("invite", "hosts_only" to hostsOnly)
        if (address.isNotBlank()) req.put("address", address.trim())
        invitation = service.ask(req).optString("code")
    }

    fun arrive(link: String) {
        arrived = link
        show(Screen.Add)
    }

    fun tookArrived() {
        arrived = null
    }

    fun useInvitation(code: String) = act {
        service.ask(request("accept", "code" to code.trim()))
        note = "Connected."
        show(Screen.People)
    }

    fun addDevice(code: String) = act {
        val name = service.ask(request("pair-type", "code" to code.trim())).optString("name")
        note = "$name is added."
    }

    fun beginSetup() = act {
        val begun = service.ask(request("setup-begin"))
        val words = begun.getJSONArray("words").let { w -> (0 until w.length()).map { w.getString(it) } }
        val ask = begun.getJSONArray("ask").let { a -> (0 until a.length()).map { a.getInt(it) } }
        setup = SetupStep.Words(words, ask)
    }

    fun wordsWritten(ask: List<Int>) {
        setup = SetupStep.Check(ask)
    }

    fun finishSetup(name: String, first: String, second: String) = act {
        val answers = JSONArray().put(first).put(second)
        service.ask(request("setup-finish", "name" to name, "answers" to answers))
    }

    fun joinDevices() = act {
        val code = service.ask(request("pair-show")).optString("code")
        setup = SetupStep.Pairing(code)
    }
}
