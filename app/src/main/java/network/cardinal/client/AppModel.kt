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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The parts of Settings, in the order they are listed. */
enum class SettingsPart { CONVERSATIONS, NOTIFICATIONS, RECOVERY, STORAGE, HELPING, NETWORK, ABOUT }

sealed interface Screen {
    /** Chats: the list of conversations. */
    data object People : Screen
    data class Chat(val id: String) : Screen
    /** Details of a person or a group. */
    data class About(val id: String) : Screen
    /** Details › Connection: how this person's devices reach theirs, for the few who want to know. */
    data class Connection(val id: String) : Screen
    data object Files : Screen
    /** Settings › Devices: this person's devices, and adding one. */
    data object Devices : Screen
    /** Invite someone, or (not [invite]) use an invitation. */
    data class Add(val invite: Boolean = false) : Screen
    /** Settings: the profile, and the list of its parts. */
    data object Settings : Screen
    data class Part(val part: SettingsPart) : Screen
}

sealed interface SetupStep {
    data object Start : SetupStep
    data class Words(val words: List<String>, val ask: List<Int>) : SetupStep
    data class Check(val ask: List<Int>) : SetupStep
    /**
     * The code shown for a device of the person's to type, and what the
     * service says of the pairing since (`pair-status`): above all, the
     * power the typing device chose, before this one joins.
     */
    data class Pairing(val code: String, val said: String? = null) : SetupStep
    /** Adding this phone to the person's others: what to call it, offered. */
    data class NameDevice(val offered: String) : SetupStep
    /** Lost every device and the words: a guardian's invitation starts the way back. */
    data object Recover : SetupStep
    /** The five words to read out, and how far the recovery has come. */
    data class Reading(val now: Recovering) : SetupStep
    /** Back: the new words, shown once. */
    data class NewWords(val back: Back) : SetupStep
    /** Then the devices to pair again. */
    data class PairAgain(val back: Back) : SetupStep
}

/** The setup steps that stay on show once the phone is the person's again. */
private val SetupStep.afterRecovery: Boolean
    get() = this is SetupStep.Reading || this is SetupStep.NewWords || this is SetupStep.PairAgain

/** An invitation to pass on, as text and a QR code. */
data class ShownInvitation(val heading: String, val says: String, val code: String)

/**
 * What is on show. It holds what the service last said, and asks again when
 * the service says something changed, so it cannot drift from the service.
 */
class AppModel(application: Application) : AndroidViewModel(application) {
    private val service = ServiceLink(CardinalService.socketPath(application))

    private var shownScreen by mutableStateOf<Screen>(Screen.People)
    var screen: Screen
        get() = shownScreen
        private set(value) {
            shownScreen = value
            tellNotices()
        }
    var people by mutableStateOf(emptyList<Person>())
        private set

    /** What `hello` said of the service's interface: below 3, nothing of groups made for a call is shown. */
    var api by mutableStateOf(API_OLDEST)
        private set

    /** Groups made for a call, joined or offered, as Calls lists them: the most recent call first. */
    var calls by mutableStateOf(emptyList<CallGroup>())
        private set

    /** Chats: people and groups, without the groups made for a call, which are under Calls. */
    val chats: List<Person> get() = people.filter { p -> calls.none { it.id == p.id } }

    /** This person's role in each group they are in, by its id. */
    private var groupRoles = mapOf<String, String>()

    /** Groups someone added this person to, and introductions, until answered. */
    var waiting by mutableStateOf(emptyList<Waiting>())
        private set

    /** The members of the group on show. */
    var members by mutableStateOf(emptyList<Member>())
        private set

    /** Who has left the group on show, said beneath its members, or nothing. */
    var leftTheGroup by mutableStateOf<String?>(null)
        private set

    /** Who was taken out of the group on show when it moved on, said beneath its members, or nothing. */
    var takenOutOfGroup by mutableStateOf<String?>(null)
        private set

    /** This person's role in the group on show, as its members say; empty where it ended for them. */
    var myRole by mutableStateOf("")
        private set

    /** How this person met the person on show. */
    var met by mutableStateOf("")
        private set
    /** In About a person, whether they can be reached now ([reachNowLine]); null until asked. */
    var reachNow by mutableStateOf<String?>(null)
        private set
    /** In About a person, whether they are a neighbour (D86), where the service says. */
    var neighbour by mutableStateOf<String?>(null)
        private set
    /** Whom this person hosts and who hosts them (D87), in About a person and Settings. */
    var hostings by mutableStateOf<Hostings?>(null)
        private set
    /** Each hosting offer as a card in the conversation with the host, as `hosting` says ([cardsOf]). */
    val hostCards: List<HostCard> get() = hostings?.let(::cardsOf).orEmpty()

    /**
     * An action that waits on the service: what it is ("accept who"), while
     * it waits, so that its button shows it and the others wait too.
     */
    var pending by mutableStateOf<String?>(null)
        private set

    /** Why the last action of [pending]'s kind failed, by the same name, said beside it. */
    var failed by mutableStateOf(mapOf<String, String>())
        private set
    /** Whether Android lets Cardinal run while the phone sleeps, so that a call rings (D86). */
    var sleepAllowed by mutableStateOf(sleepAllowedNow())
        private set
    /** Whether calls fill the screen over the lock screen, as Android allows (from Android 14). */
    var fullScreenAllowed by mutableStateOf(true)
        private set
    /** Whether new messages are told of quietly ([QUIET_MESSAGES]). */
    var quietMessages by mutableStateOf(Notices.quiet(application))
        private set
    /** The one-time question, after the first call: [SLEEP_RING]. */
    var askSleep by mutableStateOf(false)
        private set
    /** Under their name, where their guardians recovered them: said quietly, in the service's words. */
    var recovered by mutableStateOf<Recovered?>(null)
        private set
    /** Under their name, where their device speaks a Cardinal this one cannot read: the service's sentence. */
    var unreadable by mutableStateOf<String?>(null)
        private set
    var messages by mutableStateOf(emptyList<Message>())
        private set
    var files by mutableStateOf(emptyList<FileEntry>())
        private set
    var path by mutableStateOf("")
        private set

    /** What the folder shown is, as the service says. */
    var place by mutableStateOf(Place())
        private set

    /** A file to open in another app, once it is here. */
    var toOpen by mutableStateOf<File?>(null)
        private set

    /** Pictures fetched to show in a conversation, counted so they redraw. */
    var picturesHere by mutableStateOf(0)
        private set
    private val fetching = mutableSetOf<String>()

    /** How the folder shown is sorted. */
    var sort by mutableStateOf(Sort.Name)

    /** How much of the person's files this phone keeps, as the service says. */
    private var retention = ""

    /** Small pictures of files are made one at a time. */
    private val thumbing = Mutex()
    var devices by mutableStateOf(emptyList<Device>())
        private set
    var copies by mutableStateOf("")
        private set
    var sync by mutableStateOf("")
        private set
    var away by mutableStateOf<String?>("Starting Cardinal")
        private set

    /** Changes in the folder that could not be saved, where there are any. */
    var notSaved by mutableStateOf<String?>(null)
        private set

    /** What is asked about someone just refused who still sees the always-on device's address. */
    private var stillSees by mutableStateOf<Waiting?>(null)

    /** Always-on devices that are new: the person is asked once which groups to share each with. */
    var newDevices by mutableStateOf(emptyList<AlwaysOn>())
        private set
    private var whose = ""
    /** Whether this person has any always-on device, as last listed. */
    var haveAlwaysOn by mutableStateOf(false)
        private set

    /** The network this phone is on, as the service says it (`network`). */
    var network by mutableStateOf(Network())
        private set
    /** Whether this person's devices ask routers (`router`). */
    var routers by mutableStateOf(Routers())
        private set
    /** Bluetooth on this phone (`bluetooth`). */
    var bluetooth by mutableStateOf(BluetoothState())
        private set
    /** Whether others see what this person has read; null where the service cannot say. */
    var readMarkers by mutableStateOf<Boolean?>(null)
        private set
    /** What each space costs on this phone (`space-usage`); null where the service cannot say. */
    var usage by mutableStateOf<List<SpaceUsage>?>(null)
        private set
    /** How long this phone keeps history, as the service says it (`status`'s `old.keep`). */
    var keepOld by mutableStateOf("")
        private set
    /** What Empty now let go, said under it until Settings is left. */
    var emptied by mutableStateOf<String?>(null)
        private set
    /**
     * Group changes the person's old devices confirmed before they lost
     * them, which stand after the recovery (D84): listed until dismissed.
     */
    var keptChanges by mutableStateOf(emptyList<KeptChange>())
        private set

    /**
     * Data another version of Cardinal wrote, which the service will not
     * start on, as its program says: the person is told so in words, and
     * nothing is changed unless they start again.
     */
    var refused by mutableStateOf<Store?>(null)
        private set
    private var asking = false

    /** How many times in a row the service was looked for and not found. */
    private var awayFor = 0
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
    /** The window is in the foreground. */
    var looking = false
        set(value) {
            field = value
            tellNotices()
        }

    /**
     * Nothing is told of the conversation on the screen, and what was said
     * of it goes: the person is reading it.
     */
    private fun tellNotices() {
        val open = (screen as? Screen.Chat)?.id?.takeIf { looking }
        Notices.open = open
        if (open != null) Notices.cancel(getApplication(), open)
    }

    /** A conversation to call once the people are known: Call back on a missed call. */
    private var callingBack: String? = null

    fun callBack(id: String) {
        callingBack = id
        refresh()
    }

    /** The call under way, by the service's id for it. */
    private var callId: String? = null
    var callName by mutableStateOf<String?>(null)
    /** The picture this person sees for whom the call is with, if any. */
    var callPicture by mutableStateOf<String?>(null)
    /** The name this person gives themselves, as Your devices shows it. */
    var myName by mutableStateOf("")
        private set
    var callState by mutableStateOf("")
        private set
    var callSeconds by mutableStateOf(0L)
        private set

    /** In a group call, how many are on it. */
    var callPeople by mutableStateOf<Int?>(null)
        private set
    var callInGroup by mutableStateOf(false)

    /** Who a call with one person is with, by id. */
    var callWho by mutableStateOf<String?>(null)

    /** The group a group call is in. */
    var callGroup by mutableStateOf<String?>(null)
        private set

    /**
     * In a group call, whose each voice heard on it is, by the voice a
     * frame's `from` says (as hex): only those the service could name from a
     * member's device key, so a face shows a name only when it is theirs.
     */
    var callVoices by mutableStateOf<Map<String, CallVoice>>(emptyMap())
        private set

    /** This phone's link is metered, as the service was told: a group call asks for small pictures at most. */
    private var metered = false

    /** The call page steps aside, for the rest of the app, while the call goes on. */
    var callAside by mutableStateOf(false)
        private set
    var muted by mutableStateOf(false)
        private set

    /** The call's sound comes from the loudspeaker, not the earpiece. */
    var speaker by mutableStateOf(false)
        private set
    private var inCall = false
    private var sound: CallSound? = null

    /** The call's video, while it is live and took some. */
    var callVideo by mutableStateOf<CallVideo?>(null)
        private set
    /** Whether this person's camera goes to the call. */
    var cameraOn by mutableStateOf(false)
        private set
    /** What went wrong with the camera in this call, if anything. */
    var cameraTrouble by mutableStateOf<String?>(null)
    /**
     * Whether this person said Show video in this call: until then nothing of
     * the others' video is shown or asked for; one yes covers everyone in a
     * group, and Hide video goes back.
     */
    var videoShown by mutableStateOf(false)
        private set
    /**
     * Whose cameras are on, where the service says (`basics/video.md#cameras`):
     * who is asked about and who shown. Null from a service that does not
     * say, where the page asks as it did before.
     */
    private var cameras: Cameras? = null
    /** Whether the service says whose camera is on in this call. */
    var camerasSaid by mutableStateOf(false)
        private set
    /** The names of those sharing video and not shown, to be asked about. */
    var sharing by mutableStateOf(listOf<String>())
        private set
    /**
     * Between two, a Show or Hide video said to the service and not yet
     * answered: another tap waits for it.
     */
    private var answering = false
    private var clock: Job? = null

    /** The conversation text size on this device ([TextSize]): 1 is as the phone says. */
    var chatScale by mutableStateOf(1f)
        private set

    /** Keeps the conversation text size on this device. */
    fun keepChatScale(v: Float) {
        chatScale = v
        viewModelScope.launch { TextSize.keep(getApplication(), v) }
    }

    /** What is written and not yet sent, by conversation: kept while the app runs. */
    private val drafts = mutableMapOf<String, String>()

    fun draftOf(id: String): String = drafts[id].orEmpty()

    fun keepDraft(id: String, text: String) {
        if (text.isEmpty()) drafts.remove(id) else drafts[id] = text
    }

    /** The window is a small picture-in-picture one: a call's video alone. */
    var pip by mutableStateOf(false)

    /** Their video is on the call page now: leaving the app keeps it in picture-in-picture. */
    var videoShowing by mutableStateOf(false)

    /** A video call asked for: the camera goes on once it is live. */
    private var wantCamera = false

    /** "Is this your network?" put aside on this phone for the network it asked of: never asked here again. */
    var networkPutAside by mutableStateOf(
        application.getSharedPreferences("network", 0).getString("put-aside", null),
    )
        private set

    fun putNetworkAside() {
        val which = network.line + (network.router ?: "")
        networkPutAside = which
        getApplication<Application>().getSharedPreferences("network", 0).edit().putString("put-aside", which).apply()
    }

    init {
        viewModelScope.launch {
            TextSize.of(getApplication()).collect { chatScale = it }
        }
        // The service sends no news when a check of a copy comes back, so
        // Your devices is asked again while it is shown.
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(5_000)
                if (screen == Screen.Devices && away == null) load()
                // Nor when a path to someone is checked: About them is asked again too.
                val about = (screen as? Screen.About)?.id ?: (screen as? Screen.Connection)?.id
                about?.let {
                    if (away == null && !it.startsWith(GROUP_ID)) {
                        loadReach(it)
                        loadHostings()
                    }
                }
            }
        }
        // Nor when the radio comes on, or stops, or comes back by itself: the
        // Bluetooth line is asked for again while Settings shows it switched on.
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(2_000)
                if (screen == Screen.Part(SettingsPart.NETWORK) && away == null && bluetooth.nearby) {
                    try {
                        bluetooth = bluetoothFrom(service.ask(request("bluetooth")))
                    } catch (_: ServiceError) {
                    } catch (_: java.io.IOException) {
                    }
                }
            }
        }
        val app = getApplication<Application>()
        app.startForegroundService(Intent(app, CardinalService::class.java))
        viewModelScope.launch {
            service.news().collectLatest { alive ->
                if (alive) {
                    awayFor = 0
                    refused = null
                    load()
                } else {
                    gone()
                }
            }
        }
    }

    /**
     * Nothing answers. The service's program is asked what data it would
     * start on, since a phone has no `cardinal` command to say why it did
     * not. It counts what is there to answer, so it is asked only once the
     * service has not come for a moment, and after that now and then; and
     * once it has said another version wrote the data, not again until the
     * person starts again.
     */
    private fun gone() {
        // What the service's program said as it stopped stands until it is asked again.
        if (away != ALREADY_RUNNING && away?.startsWith("Cardinal cannot lock") != true) away = "Starting Cardinal"
        awayFor += 1
        if (refused != null || asking || awayFor % ASK_WHY_EVERY != 2) return
        asking = true
        // On its own, so that the next news of the service being away does
        // not cut the question short.
        viewModelScope.launch {
            val app = getApplication<Application>()
            val store = withContext(Dispatchers.IO) { CardinalService.store(app) }
            // Where its program stopped because another holds the data, it
            // said so last of all.
            val stopped = withContext(Dispatchers.IO) { CardinalService.lastSaid(app) }
            asking = false
            refused = store?.takeIf { it.refused }
            if (refused == null && away != null) {
                away = when {
                    saysAlreadyRunning(stopped) -> ALREADY_RUNNING
                    else -> cannotLock(stopped) ?: "Starting Cardinal"
                }
            }
        }
    }

    /**
     * Removes Cardinal's data from this phone, on the person's word, and
     * starts the service on nothing: it opens on setup.
     */
    fun startAgain() {
        // Only data an earlier version wrote is ever cleared from here.
        if (refused?.earlier != true) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val why = withContext(Dispatchers.IO) { CardinalService.clear(app) }
            if (why != null) {
                note = if (saysAlreadyRunning(why)) ALREADY_RUNNING else why
                return@launch
            }
            TextSize.clear(app)
            refused = null
            awayFor = 0
            setup = SetupStep.Start
            app.startForegroundService(Intent(app, CardinalService::class.java))
        }
    }

    private companion object {
        /** How often the program is asked again, counted in looks for the service, a second apart. */
        const val ASK_WHY_EVERY = 15

        /** The most messages a page of a conversation holds. */
        const val MESSAGES_PAGE = 200

        /** The most messages too large to show passed over for one page. */
        const val MOST_PASSED_OVER = 20
    }

    fun clearNote() {
        note = null
    }

    fun show(next: Screen) {
        val whose = { at: Screen -> (at as? Screen.About)?.id ?: (at as? Screen.Connection)?.id }
        if (whose(screen) != whose(next)) {
            reachNow = null
            neighbour = null
        }
        if (next !is Screen.Connection || next.id != offering) offering = null
        screen = next
        emptied = null
        if (next is Screen.Files) path = ""
        if (next is Screen.Chat) {
            messages = emptyList()
            earlier = false
            pagesBack = 1
            recovered = null
            unreadable = null
            if ((shownScreen as? Screen.About)?.id != next.id) {
                members = emptyList()
                myRole = ""
            }
        }
        refresh()
    }

    fun back(): Boolean {
        when (val s = screen) {
            is Screen.About -> show(Screen.Chat(s.id))
            is Screen.Connection -> show(Screen.About(s.id))
            is Screen.Chat, is Screen.Add, Screen.Settings -> show(Screen.People)
            Screen.Files -> if (path.isNotEmpty()) up() else show(Screen.People)
            Screen.Devices, is Screen.Part -> show(Screen.Settings)
            Screen.People -> return false
        }
        return true
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val said = service.ask(request("hello")).optInt("api")
            if (said !in API_OLDEST..API) {
                away = "Cardinal on this phone is a different version."
                return
            }
            api = said
            val status = service.ask(request("status"))
            // Back with guardians' help, the person is shown their new
            // words before anything else, though the phone is theirs again.
            if (status.isNull("identity") || setup.afterRecovery) {
                needsSetup = true
                away = null
                // A recovery under way on this phone goes on where it was.
                if (setup == SetupStep.Start && !resumed) {
                    resumed = true
                    takeUpRecovery()
                }
                // A code already on show (the window opened again) is shown again, and followed.
                val pairing = status.optRec("pairing")
                if (setup == SetupStep.Start && pairing != null && pairing.optString("state") in setOf("showing", "joining")) {
                    setup = SetupStep.Pairing(pairing.optString("code"), pairingLine(pairing))
                    followPairing()
                }
                return
            }
            needsSetup = false
            away = null
            phoneKeeps(status)
            metered = status.optRec("conditions")?.optBoolean("metered") == true
            retention = status.optString("retention")
            sync = syncLine(status)
            notSaved = notSavedLine(status)
            network = networkFrom(status.optRec("network"))
            lookForNewDevices(status)
            loadCall()
            val them = list(service.ask(request("conversations")), "conversations", ::personFrom)
            val groups = service.ask(request("groups"))
            // Groups and people together, the most recent first.
            val made = list(groups, "groups", ::groupFrom)
            rejoin = list(groups, "rejoin", ::rejoinFrom)
            groupRoles = groups.recs("groups").associate { it.getString("group") to it.optString("role") }
            // Groups made for a call are listed under Calls, and shown by
            // their members' names as this person names them.
            calls = if (api >= CALL_GROUPS_API) loadCalls(groups, made, them) else emptyList()
            val shownAs = calls.associate { it.id to callShownName(it) }
            val theirs = made.map { g -> shownAs[g.id]?.let { g.copy(name = it) } ?: g }
            people = (them + theirs).sortedByDescending { it.lastTime ?: 0L }
            callingBack?.let { id ->
                callingBack = null
                people.firstOrNull { it.id == id }?.let(::call)
            }
            // What waits above everything: groups offered, then someone new
            // who can see where the always-on device is, then introductions.
            val offers = groups.recs("offers").filter { api < CALL_GROUPS_API || !it.optBoolean("for_call") }
            waiting = listOfNotNull(stillSees) + offers.map(::offerFrom) +
                theirs.mapNotNull(::addedFrom) +
                list(service.ask(request("introductions")), "introductions", ::introductionFrom)
            // A group on show that moved on is on show under its new id,
            // as it was: the same group.
            when (val s = screen) {
                is Screen.Chat -> movedTo(people, s.id)?.let { screen = Screen.Chat(it) }
                is Screen.About -> movedTo(people, s.id)?.let { screen = Screen.About(it) }
                else -> {}
            }
            when (val s = screen) {
                is Screen.Chat -> {
                    loadChat(s.id)
                    if (!s.id.startsWith(GROUP_ID)) loadHostings()
                }
                is Screen.About -> if (s.id.startsWith(GROUP_ID)) {
                    loadMembers(s.id)
                } else {
                    loadReach(s.id)
                    loadHostings()
                }
                is Screen.Connection -> {
                    loadReach(s.id)
                    loadHostings()
                }
                Screen.People -> {
                    loadKept()
                    loadHostings()
                }
                is Screen.Add -> {}
                Screen.Files -> {
                    val reply = service.ask(request("files", "path" to path))
                    files = list(reply, "files", ::fileFrom)
                    place = placeFrom(reply.optRec("place"))
                }
                Screen.Devices -> {
                    myName = service.ask(request("me")).optString("name")
                    devices = list(status, "devices", ::deviceFrom)
                    copies = (listOf(copiesLine(status)) + holderLines(status)).joinToString("\n")
                    loadGuardians()
                }
                Screen.Settings, is Screen.Part -> {
                    myName = service.ask(request("me")).optString("name")
                    if (showsGuardians(s)) loadGuardians()
                    sleepAllowed = sleepAllowedNow()
                    fullScreenAllowed = fullScreenAllowedNow()
                    quietMessages = Notices.quiet(getApplication())
                    loadHostings()
                    routers = routersFrom(status.optRec("router"))
                    bluetooth = try {
                        bluetoothFrom(service.ask(request("bluetooth")))
                    } catch (_: ServiceError) {
                        bluetoothFrom(status.optRec("bluetooth"))
                    }
                    // A service that cannot turn them off shows nothing to turn off.
                    readMarkers = try {
                        readMarkersFrom(service.ask(request("read-markers")))
                    } catch (_: ServiceError) {
                        null
                    }
                    keepOld = status.optRec("old")?.optString("keep").orEmpty()
                    // A service that cannot count them shows no figures.
                    usage = try {
                        list(service.ask(request("space-usage")), "spaces", ::usageFrom)
                    } catch (_: ServiceError) {
                        null
                    }
                }
            }
        } catch (_: java.io.IOException) {
            away = "Starting Cardinal"
        } catch (e: ServiceError) {
            note = e.message
        }
    }

    /** The last call that ended, as first seen: null until the first look. */
    private var endedSeen: String? = null

    private suspend fun loadCall() {
        val reply = service.ask(request("call"))
        val call = reply.optRec("call")
        // A call this person made that met someone busy says so; any other
        // ending is plain to see. Not one that ended before the app looked.
        val ended = reply.optRec("ended")
        val endedId = ended?.optString("id").orEmpty()
        val before = endedSeen
        endedSeen = endedId
        if (before != null && before != endedId && ended?.optString("how") == "busy") {
            note = "${ended.optString("name", "They")} is on another call."
        }
        val talk = call?.optString("state") in setOf("live", "calling")
        if (talk != inCall) {
            inCall = talk
            talking(talk)
        }
        if (call == null) {
            // After the first call, the phone is asked once to let Cardinal
            // ring while it sleeps, where it does not yet.
            if (callId != null) firstCallOver()
            callId = null
            callName = null
            callPicture = null
            callWho = null
            callGroup = null
            callVoices = emptyMap()
            groupCallFrom(null)
            callAside = false
            wantCamera = false
            callState = ""
            muted = false
            sound?.stop()
            sound = null
            callVideo = null
            cameraOn = false
            cameraTrouble = null
            videoShown = false
            cameras = null
            camerasSaid = false
            sharing = emptyList()
            clock?.cancel()
            clock = null
            return
        }
        callName = call.getString("name")
        // Each call asks afresh.
        if (call.optString("id") != callId) {
            videoShown = false
            answering = false
            cameras = null
            camerasSaid = false
            sharing = emptyList()
        }
        callId = call.optString("id")
        callPicture = if (call.isNull("picture")) null else call.optString("picture")
        callState = call.getString("state")
        callSeconds = call.optLong("seconds")
        callInGroup = !call.isNull("group")
        callWho = if (callInGroup) null else call.optString("who")
        callGroup = if (callInGroup) call.optString("group") else null
        callPeople = if (call.isNull("people")) null else call.optInt("people")
        callVoices = voicesFrom(call).takeIf { it != callVoices } ?: callVoices
        groupCallFrom(call)
        val offered = call.optList("offered")
        // A ring that offers video rings as any other: a client that can do
        // video always offers it, so that either side can turn a camera on
        // later, and offering is not asking.
        if (callState == "live") {
            if (sound == null) {
                val app = getApplication<Application>()
                val path = CardinalService.socketPath(app)
                // Video between two whenever the ring offered it, though the
                // answer took voice alone: it is there to take on Show video.
                // In a group, wherever this phone can show it
                // (`basics/video.md#groups`).
                val video = videoHere && (callInGroup || names(offered, VIDEO_FORMAT_ID))
                sound = CallSound(path, app.filesDir, callInGroup, if (video) app else null).also { it.start() }
                callVideo = sound?.video
                callVideo?.showing = videoShown
            }
            callVideo?.metered = metered
            // A video call: this person's camera, once there is a call to show it on.
            if (wantCamera && callVideo != null) {
                wantCamera = false
                setCamera(true)
            }
            // Between two, this person's camera goes only to a side taking video.
            if (!callInGroup) callVideo?.theyTake = theyTakeVideo(call.optList("they_take"), call.optList("taken"))
            camerasFrom(call)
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

    /** Whether Android leaves Cardinal running while the phone sleeps. */
    private fun sleepAllowedNow(): Boolean {
        val app = getApplication<Application>()
        return app.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(app.packageName)
    }

    private fun fullScreenAllowedNow(): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 34) return true
        val app = getApplication<Application>()
        return app.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()
    }

    /** Messages told of quietly, or with sound, vibration, a banner and the screen on. */
    fun quietMessages(on: Boolean) {
        Notices.setQuiet(getApplication(), on)
        quietMessages = on
    }

    /** Asked once: a file says it was, so that tests can say so too. */
    private fun askedSleep() = java.io.File(getApplication<Application>().filesDir, "asked-sleep")

    private fun firstCallOver() {
        val asked = askedSleep()
        if (asked.exists()) return
        runCatching { asked.createNewFile() }
        if (!sleepAllowedNow()) askSleep = true
    }

    /** The one-time question is answered, or put aside. */
    fun sleepAsked() {
        askSleep = false
    }

    /** Whether a person can be reached now, as `contact-status` says. */
    private suspend fun loadReach(id: String) {
        try {
            val s = service.ask(request("contact-status", "who" to Id(id)))
            reachNow = reachNowLine(s)
            neighbour = neighbourLine(s)
        } catch (_: ServiceError) {
            reachNow = null
            neighbour = null
        } catch (_: java.io.IOException) {
        }
    }

    /** What `hosting` says; nothing is shown of it by a service that cannot say. */
    private suspend fun loadHostings() {
        hostings = try {
            hostingsFrom(service.ask(request("hosting")))
        } catch (e: ServiceError) {
            // What was shown stays through a passing error; nothing is shown
            // by a service that has no such request.
            android.util.Log.i("Cardinal", "hosting: ${e.message}")
            if (hostings == null || e.message.orEmpty().contains("unknown", ignoreCase = true)) null else hostings
        } catch (_: java.io.IOException) {
            hostings
        }
    }

    /**
     * Offers to host [who] on [devices], or, where an offer stands, sets its
     * quota: [envelopes] and [relayMb] where given, the service's own otherwise.
     */
    fun hostOffer(who: String, devices: List<String>, envelopes: Long?, relayMb: Long?) = act {
        val said = service.ask(
            request(
                "host-offer", "who" to Id(who), "devices" to devices.ifEmpty { null },
                "envelopes" to envelopes, "relay_mb" to relayMb,
            ),
        )
        said.optString("sees").ifEmpty { null }?.let { hostSaid = hostSaid.filterKeys { k -> !sameWho(k, who) } + (who to it) }
    }

    /**
     * What an offer's devices together see, as `host-offer` said it, by the
     * id offered to: shown with the offer.
     */
    var hostSaid by mutableStateOf(mapOf<String, String>())
        private set

    /** Whose Connection shows the devices to offer to keep their messages on: opened from Details. */
    var offering by mutableStateOf<String?>(null)

    /** Says yes to a contact's offer to host this person. */
    fun hostAccept(who: String) = waiting("accept $who") {
        service.ask(request("host-accept", "who" to Id(who)))
    }

    /** Ends a hosting on either side, or declines or withdraws an offer. */
    fun hostEnd(who: String, what: String = "end") = waiting("$what $who") {
        service.ask(request("host-end", "who" to Id(who)))
    }

    /**
     * Does [work] as [what], one at a time: [pending] says it waits, and
     * where it fails, [failed] says why, beside the button, until it is
     * tried again.
     */
    fun waiting(what: String, work: suspend () -> Unit) {
        if (pending != null) return
        pending = what
        failed = failed - what
        viewModelScope.launch {
            try {
                work()
            } catch (e: ServiceError) {
                failed = failed + (what to (e.message ?: "That did not work. Try again."))
            } catch (_: java.io.IOException) {
                failed = failed + (what to "Cardinal isn't running.")
            }
            load()
            pending = null
        }
    }

    fun call(person: Person, video: Boolean = false) {
        if (!person.trusted) {
            note = callsOff(person.name)
            return
        }
        wantCamera = video
        act { service.ask(withFormats(request("call-start", target(person.id)), person.id.startsWith(GROUP_ID))) }
    }

    /**
     * Answers, with voice alone: between two nothing of the other's video is
     * sent here until this person says Show video (`basics/video.md`,
     * Turning it off), which answers again.
     */
    fun answer() = answering(null, shown = false)

    /**
     * What a call between two is started with: voice, and video where this
     * phone can do it, offered; or answered with: what [taking] says.
     */
    private fun withFormats(req: Ask, group: Boolean, video: Boolean = true): Ask {
        if (!group) req.put("format_names", taking(video && videoHere))
        return req
    }

    /**
     * Show video, or Hide video: the others' pictures, for the rest of this
     * call. Between two it is a new answer, taking video too or voice alone
     * again, so that nothing of theirs is sent here until yes; said only on
     * the person's tap, since older software ends a call on an answer it
     * was not waiting for. Shown once the service takes the yes; hidden at
     * once.
     */
    fun showVideo(on: Boolean) {
        val c = cameras
        if (callInGroup || callVideo == null) {
            if (c == null) {
                shownOrHidden(on)
            } else {
                if (on) c.yes() else c.hide()
                applyCameras()
            }
            return
        }
        if (answering || (c == null && videoShown == on)) return
        answering = true
        if (!on) {
            if (c == null) {
                shownOrHidden(false)
            } else {
                c.hide()
                applyCameras()
            }
        }
        val call = callId
        viewModelScope.launch {
            try {
                service.ask(withFormats(request("call-answer"), group = false, video = on))
                if (on && callId == call) {
                    if (c == null) {
                        shownOrHidden(true)
                    } else {
                        c.yes()
                        applyCameras()
                    }
                }
            } catch (e: ServiceError) {
                note = e.message
            } catch (_: java.io.IOException) {
                note = "Cardinal is not running"
            }
            if (callId == call) answering = false
            load()
        }
    }

    private fun shownOrHidden(on: Boolean) {
        videoShown = on
        callVideo?.showing = on
    }

    /**
     * Whose cameras are on, as a live call says: between two its `camera`,
     * in a group each voice's. Nothing is changed by a service that does not
     * say.
     */
    private fun camerasFrom(call: Rec) {
        val voices = call.recs("voices")
        val said = if (callInGroup) voices.any { it.has("camera") } else call.has("camera")
        if (!said && cameras == null) return
        val c = cameras ?: Cameras().also { cameras = it }
        val on = if (callInGroup) {
            voices.filter { it.optBoolean("camera") }.mapNotNullTo(LinkedHashSet()) { it.optString("voice").ifEmpty { null } }
        } else {
            if (call.optBoolean("camera")) setOf(Cameras.THEM) else emptySet()
        }
        c.update(on, cameraOn)
        camerasSaid = true
        applyCameras()
    }

    /** What [cameras] says, on the page and to the call's video. */
    private fun applyCameras() {
        val c = cameras ?: return
        if (callInGroup) {
            callVideo?.shownVoices = c.shown()
            sharing = c.asking().map { callVoices[it]?.shown?.ifEmpty { null } ?: "Someone" }
            videoShown = c.shown().isNotEmpty()
        } else {
            val shows = c.shows(Cameras.THEM)
            callVideo?.showing = shows
            sharing = if (Cameras.THEM in c.asking()) listOf(callName ?: "They") else emptyList()
            videoShown = shows
        }
    }

    /**
     * The quiet line's words, if it asks: of those sharing video, where the
     * service says whose camera is on; otherwise, as before, whenever
     * nothing of theirs is shown.
     */
    fun videoLine(): String? = when {
        camerasSaid -> sharingVideoLine(sharing)
        videoShown -> null
        callInGroup -> GROUP_VIDEO_HIDDEN
        else -> hiddenVideoLine(callName.orEmpty())
    }

    /** Turns this person's camera on for the call, or off. */
    fun setCamera(on: Boolean) {
        val video = callVideo ?: return
        video.camera = on
        cameraOn = on
        // With this person's camera on, those sharing video are shown without
        // asking: between two the service takes their video itself.
        cameras?.own(on)
        applyCameras()
    }

    /** The camera went wrong, and turned itself off: the page says so. */
    fun cameraFailed(why: String) {
        cameraOn = false
        cameraTrouble = why
        cameras?.own(false)
        applyCameras()
    }

    fun endCall() = act {
        // Declined here, it was not missed.
        if (callState == "ringing") Notices.declined = callId
        service.ask(request("call-end"))
    }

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

    /** Whether the conversation on show has messages before those shown. */
    var earlier by mutableStateOf(false)
        private set

    /** How many pages of the conversation on show are shown, back from the newest. */
    private var pagesBack = 1

    /** Shows the page of messages before those shown. */
    fun showEarlier() {
        pagesBack += 1
        refresh()
    }

    /**
     * A page of a conversation, back from the message `before` names, or
     * from the newest. A message too large for a reply on its own (error 4,
     * saying which) is passed over, and the page before it is shown.
     */
    private suspend fun messagesPage(id: String, before: Id?): Rec {
        var from = before
        var skipped = 0
        while (true) {
            try {
                return service.ask(request("messages", target(id), "before" to from, "limit" to MESSAGES_PAGE))
            } catch (e: ServiceError) {
                val past = e.id
                if (e.status != Api.TOO_LARGE || past == null || skipped >= MOST_PASSED_OVER) throw e
                from = Id(past)
                skipped += 1
            }
        }
    }

    private suspend fun loadChat(id: String) {
        // A page at a time back from the newest, as many as the person went back.
        var page = messagesPage(id, null)
        var all = list(page, "messages", ::messageFrom)
        var pages = 1
        while (pages < pagesBack && page.optBoolean("more") && page.has("next")) {
            page = messagesPage(id, Id(page.getString("next")))
            all = list(page, "messages", ::messageFrom) + all
            pages += 1
        }
        messages = all.distinctBy { it.id }
        earlier = page.optBoolean("more")
        if (id.startsWith(GROUP_ID)) {
            loadMembers(id)
        } else {
            val all = service.ask(request("contacts")).optList("contacts")
            val theirs = all?.let { a -> (0 until a.length()).map { a.getRec(it) } }
                ?.firstOrNull { it.optString("identity") == id }
            met = metLine(theirs?.optRec("met"))
            recovered = recoveredLine(people.firstOrNull { it.id == id }?.name ?: theirs?.optString("name") ?: "", theirs)
            unreadable = unreadableLine(theirs)
        }
        val unread = people.firstOrNull { it.id == id }?.unread ?: 0
        if (unread > 0 && looking) {
            service.ask(request("mark-read", target(id)))
        }
    }

    /**
     * Who is in a group. The service goes on listing someone who has left,
     * and says so of them: they are not among its members, and are named
     * beneath them.
     */
    private suspend fun loadMembers(id: String) {
        val all = list(service.ask(request("group-members", target(id))), "members", ::memberFrom)
        members = membersShown(all)
        leftTheGroup = leftLine(all)
        takenOutOfGroup = takenOutMembersLine(all)
        myRole = roleIn(all, people.firstOrNull { it.id == id }?.moves ?: Moves())
    }

    /**
     * Gives one of its answers to something that waits above the list. An
     * answer about someone just refused is given once, whatever it is.
     */
    fun answer(about: Waiting, answer: Answer) = act {
        if (about.refusing) stillSees = null
        for (r in answer.requests) {
            try {
                val reply = service.ask(request(r.cmd, *r.fields.toTypedArray()))
                tellIfWaiting(reply, r.fields.firstOrNull { it.first == "group" }?.second.let { (it as? Id)?.hex ?: it as? String })
            } catch (e: ServiceError) {
                note = e.message
            }
        }
    }

    /** Says, where the service answered that a yes waits for the always-on device, that it does. */
    private fun tellIfWaiting(reply: Rec, group: String?) {
        val name = people.firstOrNull { it.group == group }?.name ?: "this group"
        waitsFor(reply, name)?.let { note = it }
    }

    /**
     * Finds the always-on devices that are new since this window last
     * looked. The service says nothing of one being new, and shares it by
     * itself only where everyone else is the person's contact (D75): the window asks once, when it is set up. A window
     * that has never looked notes what is there and asks about none of it.
     */
    private suspend fun lookForNewDevices(status: Rec) {
        // Noted by the hosts' static keys in hex: those noted under "always-on:"
        // were the recovery sheet's text, which no key now matches, so that a
        // window that had looked looks afresh, as for the first time.
        whose = "always-on-key:" + status.optString("identity")
        // Whatever the service says against listing them, the rest is still drawn.
        val now = try {
            alwaysOnFrom(service.ask(request("recovery-sheet")))
        } catch (_: ServiceError) {
            return
        }
        haveAlwaysOn = now.isNotEmpty()
        val prefs = getApplication<Application>().getSharedPreferences("cardinal", 0)
        val seen = prefs.getStringSet(whose, null)
        if (seen == null) prefs.edit().putStringSet(whose, now.map { it.key }.toSet()).apply()
        newDevices = newAlwaysOn(seen, now)
    }

    /**
     * The person's answer about an always-on device that was new: it is
     * shared with the groups they ticked, and stops where they unticked one
     * it named itself in; and it is new no longer.
     */
    fun shareNewDevice(device: AlwaysOn, changes: List<Pair<Person, Boolean>>) = act {
        val prefs = getApplication<Application>().getSharedPreferences("cardinal", 0)
        val seen = prefs.getStringSet(whose, emptySet()).orEmpty()
        prefs.edit().putStringSet(whose, seen + device.key).apply()
        newDevices = newDevices.filter { it.key != device.key }
        for ((g, share) in changes) {
            try {
                val reply = service.ask(request("group-reach", "group" to g.group?.let(::Id), "share" to share))
                waitsFor(reply, g.name)?.let { note = it }
            } catch (e: ServiceError) {
                note = e.message
            }
        }
    }

    /**
     * Shares where this person's always-on device is with a group, or stops.
     * The service keeps the answer, and says what is shared.
     */
    fun shareHere(id: String, share: Boolean) = act {
        val reply = service.ask(request("group-reach", target(id), "share" to share))
        tellIfWaiting(reply, id.removePrefix(GROUP_ID))
    }

    /** The people this person may put in a group or introduce: those they trust. */
    fun trusted(but: Set<String> = emptySet()): List<Person> =
        people.filter { !it.isGroup && it.trusted && it.name !in but }

    /** The members of each call group, as last asked, by group: with what they were asked for. */
    private val callMembersSeen = mutableMapOf<String, Pair<String, List<Member>>>()

    /**
     * The groups made for a call, joined or offered, each with its members
     * as `group-members` names them, asked again only where how many are
     * in it, or this person's names for their contacts, changed. An offered
     * group that has not opened yet has none to give: it is shown by the
     * name it holds.
     */
    private suspend fun loadCalls(groups: Rec, made: List<Person>, them: List<Person>): List<CallGroup> {
        val names = them.joinToString("\u0000") { it.id + "=" + it.name }.hashCode()
        val out = mutableListOf<CallGroup>()
        for (g in groups.recs("groups").filter { it.optBoolean("for_call") }) {
            val id = g.getString("group")
            out += CallGroup(
                id, g.optString("name"), lastCallFrom(g.optRec("last_call")),
                person = made.firstOrNull { it.group == id }, role = g.optString("role"),
            )
            membersOf(id, "${g.optInt("members")}/$names")
        }
        for (o in groups.recs("offers").filter { it.optBoolean("for_call") }) {
            val id = o.getString("group")
            out += CallGroup(
                id, o.optString("name"), lastCallFrom(o.optRec("last_call")),
                offer = offerFrom(o), from = o.optString("from"),
            )
            membersOf(id, "${o.optInt("members")}/$names")
        }
        callMembersSeen.keys.retainAll(out.map { it.group }.toSet())
        return callsInOrder(out)
    }

    private suspend fun membersOf(group: String, asked: String?): List<Member> {
        if (asked != null) callMembersSeen[group]?.takeIf { it.first == asked }?.let { return it.second }
        val all = try {
            list(service.ask(request("group-members", "group" to Id(group))), "members", ::memberFrom)
        } catch (_: ServiceError) {
            emptyList()
        }
        if (all.isNotEmpty()) callMembersSeen[group] = (asked ?: "") to all
        return all
    }

    /** How a call group is shown: its members' names as this person names them, or the name it holds. */
    fun callShownName(g: CallGroup): String =
        callMembersSeen[g.group]?.second?.takeIf { it.isNotEmpty() }?.let(::callGroupShown) ?: g.stored

    /** The call group of exactly these contacts and this person: one there is, or one made for the call. */
    private suspend fun callGroupOf(chosen: List<Person>): String {
        val joined = calls.filter { !it.offered }.map { it to membersOf(it.group, null) }
        findCallGroup(joined, chosen.map { it.id }.toSet())?.let { return it.group }
        val mine = service.ask(request("me")).optString("name")
        val made = service.ask(
            request(
                "group-create", "name" to callGroupName(mine, chosen.map(::suggestedName)),
                "people" to chosen.map { Id(it.id) }, "for_call" to true,
            ),
        )
        return made.getString("group")
    }

    /** The contacts picked by what this person calls them. */
    private fun picked(who: List<String>): List<Person> = who.mapNotNull { n -> trusted().firstOrNull { it.name == n } }

    /**
     * New group call: two or more contacts, called in the call group of
     * exactly them and this person, which is made where there is none.
     */
    fun newGroupCall(who: List<String>) = act {
        if (api < CALL_GROUPS_API) return@act
        val chosen = picked(who)
        if (chosen.size < 2) return@act
        val g = callGroupOf(chosen)
        service.ask(request("call-start", "group" to Id(g)))
    }

    /** Calls a group again, from its row under Calls. */
    fun callAgain(g: CallGroup) = act {
        service.ask(request("call-start", "group" to Id(g.group)))
    }

    /**
     * Add people, on a call between two, once the person said yes to what
     * it does: the call group of everyone is found or made, this call ends,
     * and the group is rung, the one on this call too.
     */
    fun widenCall(who: List<String>) = act {
        if (api < CALL_GROUPS_API) return@act
        val with = callWho ?: return@act
        val other = people.firstOrNull { !it.isGroup && sameWho(with, it.id) } ?: return@act
        val chosen = listOf(other) + picked(who).filter { it.id != other.id }
        val g = callGroupOf(chosen)
        service.ask(request("call-end"))
        service.ask(request("call-start", "group" to Id(g)))
    }

    /**
     * Add people, on a group call: they are added to the group, which is
     * offered to them, and rung into this call, and nobody else is.
     */
    fun addToCall(who: List<String>) = act {
        val g = callGroup ?: return@act
        val chosen = picked(who)
        if (chosen.isEmpty()) return@act
        service.ask(request("group-add", "group" to Id(g), "people" to chosen.map { Id(it.id) }))
        service.ask(request("call-start", "group" to Id(g), "ring" to chosen.map { Id(it.id) }))
        callMembersFor = null
    }

    /** Ring, beside a member who is not on the call: rings them into it. */
    fun ringMember(m: Member) = act {
        val g = callGroup ?: return@act
        service.ask(request("call-start", "group" to Id(g), "ring" to listOf(Id(m.id))))
        note = "Ringing ${m.name}"
    }

    /** Keep this group: the call group becomes an ordinary one, for everyone, under [name]. */
    fun keepGroup(id: String, name: String) = act {
        service.ask(request("group-set", target(id), "name" to name.trim().ifEmpty { null }, "for_call" to false))
        note = keptLine(name.trim())
    }

    /** The name a call group holds, to keep it under. */
    fun storedName(id: String): String = calls.firstOrNull { it.id == id }?.stored.orEmpty()

    /** Whether the group with this conversation id is one made for a call. */
    fun isCallGroup(id: String) = calls.any { it.id == id }

    /** This person's role in a group, as `groups` says it. */
    fun roleIn(group: String?): String = group?.let { groupRoles[it] }.orEmpty()

    /** The ringing call in a group: what its screen says. Null otherwise. */
    var ring by mutableStateOf<Ring?>(null)
        private set

    /** Who looks after the group the call is in, by this person's names: owner first. */
    var callAdmins by mutableStateOf(emptyList<String>())
        private set

    /** The members of the group the call is in, this person left out, for its list of people. */
    var callMembers by mutableStateOf(emptyList<Member>())
        private set

    /** The identities heard on the group call, as hex. */
    var onTheCall by mutableStateOf(emptySet<String>())
        private set

    /** The call group's members were asked for this call; asked again for each new call, and while the list is open. */
    private var callMembersFor: String? = null

    /** The list of people on a group call is open: its members are asked each time the call is. */
    var callPeopleOpen by mutableStateOf(false)

    /** The call's sheet on show: picking people to add, what adding does, the people in the group. */
    var callSheet by mutableStateOf(CallSheet.NONE)

    /** Those picked to add to the call, by what this person calls them. */
    var callPicked by mutableStateOf(emptyList<String>())

    /** What a group call says of itself: who rang, who looks after it, whether answering joins it. */
    private suspend fun groupCallFrom(call: Rec?) {
        val g = call?.takeIf { !it.isNull("group") }?.optString("group")
        if (call == null || g == null) {
            ring = null
            callAdmins = emptyList()
            callMembers = emptyList()
            onTheCall = emptySet()
            callMembersFor = null
            // The sheets of a call between two stay; none outlives the call.
            if (call == null) {
                callPeopleOpen = false
                callSheet = CallSheet.NONE
            }
            return
        }
        val id = call.optString("id")
        if (callMembersFor != id || callPeopleOpen) {
            val all = membersOf(g, null)
            if (all.isNotEmpty()) {
                callMembers = all.filter { !it.you && !it.left && !it.takenOut }
                callMembersFor = id
            }
        }
        onTheCall = call.recs("voices").mapNotNull { it.optString("identity").lowercase().ifEmpty { null } }.toSet()
        // This person among them is "you", as on the Linux client.
        callAdmins = call.recs("admins").mapNotNull { if (it.optBoolean("you")) "you" else it.optString("name").ifEmpty { null } }
        // A call group is shown by its members, as everywhere.
        if (call.optBoolean("for_call") && callMembers.isNotEmpty()) {
            callGroupShown(callMembers)?.let { callName = it }
        }
        if (callState != "ringing") {
            ring = null
            return
        }
        // Never this person: then the group is said, not a guess.
        val caller = call.optRec("caller")?.takeIf { !it.optBoolean("you") }
        val callerId = caller?.optString("id")?.lowercase()
        ring = Ring(
            shown = callName.orEmpty(),
            caller = caller?.optString("name")?.ifEmpty { null },
            others = callMembers.filter { it.id.lowercase() != callerId }.map { it.name },
            admins = callAdmins,
            joins = call.optBoolean("joins"),
            reach = reachFrom(call.optRec("reach")),
            callerPicture = caller?.takeIf { !it.isNull("picture") }?.optString("picture")?.ifEmpty { null },
        )
    }

    /** Answers a ringing call; in a group only offered, with the person's answer about their hosts where asked. */
    fun answerRing(reach: Boolean?) = answering(reach, shown = true)

    /**
     * Answers. `join` goes only where answering joins the group and the
     * ringing screen said so ([shown], with [ring] saying it joins): Answer
     * on the notification says nothing of it, and the service then answers
     * with the sentence, which the window shows over the ringing screen.
     */
    private fun answering(reach: Boolean?, shown: Boolean) = act {
        val ringing = service.ask(request("call")).optRec("call")
        val req = withFormats(request("call-answer"), ringing?.isNull("group") == false, video = false)
        if (shown && ring?.joins == true && ringing?.optBoolean("joins") == true) req.put("join", true)
        if (reach != null) req.put("reach", reach)
        service.ask(req)
    }

    fun newGroup(name: String, who: List<String>) = act {
        val made = service.ask(request("group-create", "name" to name.trim(), "people" to who))
        refresh()
        show(Screen.Chat(GROUP_ID + made.getString("group")))
    }

    fun addPeople(id: String, who: List<String>) = act {
        service.ask(request("group-add", target(id), "people" to who))
    }

    /**
     * Takes someone out of a group: its owner's, and the group moves on
     * without them. The page follows it to its new id when it is listed.
     */
    fun takeOutOfGroup(id: String, group: String, who: String) = act {
        service.ask(request("group-remove", target(id), "who" to who))
        note = takenOutLine(who, group)
    }

    /** Gives someone another role in a group; a lower one moves the group on, as taking someone out does. */
    fun changeRole(id: String, group: String, who: String, role: String) = act {
        service.ask(request("group-role", target(id), "who" to who, "role" to role))
        note = roleChangedLine(who, role, group)
    }

    /** Posts again what this device held back from a group that moved on. */
    fun postAgain(id: String) = act {
        service.ask(request("group-post-again", target(id)))
    }

    /** The person has seen how a group moved on: the note of it goes. */
    fun movedSeen(id: String) = act {
        service.ask(request("group-moved-seen", target(id)))
    }

    /**
     * The person's OK to how another of their devices moved a group on
     * (`group-confirm-move`): the move is kept whatever becomes of that
     * device, and the note of it goes. Sent only on their word, naming
     * only the moves they were shown ([movesShown]): one that came after is
     * not kept by it.
     */
    fun confirmMove(id: String, moves: List<String>) = act {
        service.ask(request("group-confirm-move", target(id), "moves" to moves.map(::Id)))
    }

    /**
     * What leaving the group on show would leave behind (`group-leaving`),
     * asked before Leave group… asks anything (D89). A service that cannot
     * say leaves only the plain question.
     */
    var leaving by mutableStateOf<LeaveAsk?>(null)
        private set

    fun askLeave(group: Person) = act {
        val asked = try {
            leaveAskFrom(service.ask(request("group-leaving", target(group.id))), group.group ?: "", group.name)
        } catch (_: ServiceError) {
            LeaveAsk(group.group ?: "", group.name)
        }
        // A call group is named as it is shown, and leaving one that holds
        // messages or files says that they go with it.
        val call = calls.firstOrNull { it.id == group.id }
        // Who may look after it is chosen from its members: from its row
        // under Calls, they are not on show yet.
        if (call != null) loadMembers(group.id)
        leaving = if (call != null) {
            asked.copy(name = callShownName(call), holds = leavingCallGroupLine(group.lastTime != null, holdsFiles(group.id)))
        } else {
            asked
        }
    }

    /** Whether a group's folder holds anything. */
    private suspend fun holdsFiles(id: String): Boolean {
        val at = sharedFolder(id) ?: return false
        return list(service.ask(request("files", "path" to at)), "files", ::fileFrom).isNotEmpty()
    }

    fun stopLeaving() {
        leaving = null
    }

    /**
     * Leaves a group, making those chosen its admins in the entry that
     * leaves, and past the warning of whom this phone passed messages
     * between where the person said Leave anyway.
     */
    fun leaveGroup(id: String, admins: List<String> = emptyList(), anyway: Boolean = false) = act {
        leaving = null
        val reply = service.ask(
            request(
                "group-leave", target(id),
                "admins" to admins.takeIf { it.isNotEmpty() }?.map(::Id),
                "anyway" to (if (anyway) true else null),
            ),
        )
        reply.texts("admins").takeIf { it.isNotEmpty() }?.let { note = andList(it) + " look after it now" }
        show(Screen.People)
    }

    /** The groups this person left and may come back to (`groups`' rejoin). */
    var rejoin by mutableStateOf(emptyList<Rejoin>())
        private set

    /** Back in a group this person owns or was an admin of and left (`group-rejoin`). */
    fun rejoinGroup(r: Rejoin) = act {
        // As its id in text: node d89's group-rejoin finds a group by the
        // text it is given, and does not take an id given as bytes.
        val back = service.ask(request("group-rejoin", "group" to r.group))
        note = "You are back in " + back.optString("name").ifEmpty { r.name }
    }

    fun askToMeet(id: String, shown: String) = act {
        service.ask(request("group-connect", target(id), "who" to shown))
        note = "Asked"
    }

    fun introduce(who: String, to: String) = act {
        service.ask(request("introduce", "who" to who, "to" to to))
        note = "Asked $to whether to meet $who"
    }

    private fun <T> list(reply: Rec, key: String, make: (Rec) -> T): List<T> {
        val items: Items = reply.optList(key) ?: return emptyList()
        return (0 until items.length()).map { make(items.getRec(it)) }
    }

    /** This person's own guardians, as the service says; null for a service without them. */
    var mine by mutableStateOf<Mine?>(null)
        private set
    /** Those who asked this person to guard them, and the people they guard. */
    var guarding by mutableStateOf(Guarding())
        private set
    /** An invitation to pass on: its heading, what to say of it, and the code. */
    var shownInvitation by mutableStateOf<ShownInvitation?>(null)
    private var waitEnds: Job? = null

    private suspend fun loadGuardians() {
        // An older service has no guardians: the page leaves them out.
        val own = try {
            service.ask(request("guardians"))
        } catch (_: ServiceError) {
            mine = null
            return
        }
        mine = mineFrom(own)
        val theirs = service.ask(request("guarding"))
        guarding = guardingFrom(theirs)
        // A wait that ends offers, then, what it held back.
        waitEnds?.cancel()
        nextWait(theirs)?.let { ms ->
            waitEnds = viewModelScope.launch {
                delay(ms + 200)
                if (showsGuardians(screen)) load()
            }
        }
    }

    /** Trusted contacts this person could ask to be a guardian. */
    suspend fun trustedContacts(): List<String> = try {
        val all = service.ask(request("contacts")).optList("contacts") ?: Items(emptyList())
        (0 until all.length()).map { all.getRec(it) }
            .filter { it.optBoolean("trusted") && !it.optBoolean("refused") }
            .map { it.optString("name") }
    } catch (_: Exception) {
        emptyList()
    }

    /** Whom this person asked to be a guardian, not yet answered, and whom they have now. */
    suspend fun guardiansNow(): Rec = try {
        service.ask(request("guardians"))
    } catch (_: Exception) {
        Rec()
    }

    /** Asks someone to be a guardian: they accept on their own device. Null, or what went wrong. */
    suspend fun askGuardian(who: String): String? = tried { service.ask(request("guardians-ask", "who" to who)) }

    /** Accepts guarding someone who asked. */
    fun acceptGuarding(who: String) = act {
        val r = service.ask(request("guarding-accept", "who" to who))
        note = accepted(r.optString("name").ifEmpty { who })
    }

    /**
     * Names guardians: who, how many must agree, and how long they wait (s);
     * the first take the 24 words, a change none, and waits for the
     * guardians in office.
     */
    fun setGuardians(who: List<String>, threshold: Int, delay: Long, words: String?, done: (String?) -> Unit) {
        viewModelScope.launch {
            val req = request("guardians-set", "who" to who, "threshold" to threshold, "delay" to delay)
            if (words != null) req.put("words", words.trim())
            try {
                val r = service.ask(req)
                done(null)
                note = if (r.optBoolean("pending")) {
                    "Your guardians are asked to confirm the change."
                } else {
                    "Your guardians are chosen."
                }
            } catch (e: ServiceError) {
                done(e.message)
            } catch (_: java.io.IOException) {
                done("Cardinal is not running")
            }
            load()
        }
    }

    /** A recovery of this person's that is not them: it waits twice as long. */
    fun objectTo(fingerprint: String) = act {
        service.ask(request("guardians-object", "fingerprint" to fingerprint))
        note = OBJECTED_NOW
    }

    /** A recovery invitation for someone this person guards, for their new device. */
    fun recoveryInvitation(who: String) = act {
        val code = service.ask(request("guarding-invite", "who" to who)).optString("code")
        shownInvitation = ShownInvitation("For $who's new device", recoveryInvitationSays(who), code)
    }

    /** The service's warning before agreeing or confirming, however `who` names them. */
    suspend fun caution(who: String): String? = try {
        service.ask(request("guarding-caution", "who" to who)).optString("caution").ifEmpty { null }
    } catch (_: Exception) {
        null
    }

    /**
     * Agrees to or confirms someone's recovery, with the five words they read
     * out, or confirms a change of their guardians, having been shown the
     * warning. Null, or what went wrong.
     */
    suspend fun heed(act: Heed, who: String, understood: Boolean, words: String, fingerprint: String?): String? {
        val req = request(act.cmd, "who" to who, "understood" to understood)
        if (act.asksWords) req.put("fingerprint", words.trim())
        else if (fingerprint != null) req.put("fingerprint", fingerprint)
        val wrong = tried { service.ask(req) }
        if (wrong == null) {
            note = act.done(who)
            load()
        }
        return wrong
    }

    /** Never to confirm a recovery of someone guarded, on all this person's devices. */
    suspend fun never(who: String, fingerprint: String): String? {
        val wrong = tried { service.ask(request("guarding-never", "who" to who, "fingerprint" to fingerprint)) }
        load()
        return wrong
    }

    /** Null where the request went through, else what went wrong, in the service's words. */
    private suspend fun tried(work: suspend () -> Unit): String? = try {
        work()
        null
    } catch (e: ServiceError) {
        e.message ?: "That did not work"
    } catch (_: java.io.IOException) {
        "Cardinal is not running"
    }

    // The welcome page's way back with guardians.

    /** What was last said on the recovery pages: progress, or what went wrong. */
    var recoverSaid by mutableStateOf("")
    var finishSaid by mutableStateOf("")
    /** A finish under way: how far it has come is not asked meanwhile. */
    var finishing by mutableStateOf(false)
        private set
    private var following: Job? = null
    /** Whether a recovery under way was looked for since the app opened. */
    private var resumed = false

    /**
     * The group changes kept after a recovery here (D84), as `recover` lists
     * them; a finish the service had not got to the end of shows its words
     * first, as on the welcome page. An older service lists none.
     */
    private suspend fun loadKept() {
        val now = try {
            service.ask(request("recover"))
        } catch (_: ServiceError) {
            keptChanges = emptyList()
            return
        }
        if (now.optBoolean("finished")) {
            setup = SetupStep.NewWords(backFrom(now))
            needsSetup = true
            return
        }
        keptChanges = keptChangesFrom(now)
    }

    /** Undoes a kept change, as the group's owner (`recover-undo`): it stays listed, undone, until dismissed. */
    fun undoKept(k: KeptChange) = act {
        val r = service.ask(request("recover-undo", "to" to Id(k.to)))
        keptChanges = keptChangesFrom(r)
        note = "${k.group} moved on again."
    }

    /** Dismisses the kept changes shown (`recover-kept-seen`): one that came after stays. */
    fun keptSeen(shown: List<KeptChange>) = act {
        val r = service.ask(request("recover-kept-seen", "to" to shown.map { Id(it.to) }))
        keptChanges = keptChangesFrom(r)
    }

    /** Keeps history on this phone for so many days, or forever (`keep-old`). */
    fun keepHistory(keep: String) = act {
        keepOld = service.ask(request("keep-old", "keep" to keep)).optString("keep")
    }

    /** Lets history go on this phone now (`history-empty`), from one space, or every one. */
    fun emptyHistory(space: String?) = act {
        val req = request("history-empty")
        if (space != null) req.put("space", Id(space))
        val r = service.ask(req)
        emptied = emptiedLine(r.optLong("bytes"), r.optLong("objects"))
    }

    /** "I lost my devices": one already under way on this phone goes on from where it was. */
    fun lostDevices() {
        recoverSaid = ""
        setup = SetupStep.Recover
        viewModelScope.launch { takeUpRecovery() }
    }

    /** Where a recovery on this phone stands, shown: true if there is one. */
    private suspend fun takeUpRecovery(): Boolean {
        val now = try {
            service.ask(request("recover"))
        } catch (_: Exception) {
            return false
        }
        when {
            now.optBoolean("finished") -> setup = SetupStep.NewWords(backFrom(now))
            now.optBoolean("under_way") -> reading(now)
            else -> return false
        }
        return true
    }

    private fun reading(now: Rec) {
        setup = SetupStep.Reading(recoveringFrom(now))
        follow()
    }

    /** While the five words are on show, how far the recovery has come is asked again and again. */
    private fun follow() {
        if (following?.isActive == true) return
        following = viewModelScope.launch {
            while (setup is SetupStep.Reading) {
                delay(1_500)
                if (finishing) continue
                val now = try {
                    service.ask(request("recover"))
                } catch (_: Exception) {
                    continue
                }
                if (setup !is SetupStep.Reading || finishing) continue
                when {
                    now.optBoolean("finished") -> setup = SetupStep.NewWords(backFrom(now))
                    now.optBoolean("under_way") -> setup = SetupStep.Reading(recoveringFrom(now))
                }
            }
        }
    }

    /** Starts a recovery with a guardian's invitation, or none, for a guardian who is here. */
    fun startRecovery(code: String?) = viewModelScope.launch {
        recoverSaid = if (code != null) "Reaching your guardian's device…" else ""
        val req = request("recover-start")
        if (code != null) req.put("code", code.trim())
        val wrong = tried { service.ask(req) }
        if (wrong != null) {
            recoverSaid = wrong
            return@launch
        }
        recoverSaid = ""
        finishSaid = ""
        if (!takeUpRecovery()) recoverSaid = "The recovery did not start. Try again."
        if (code == null) inviteHere()
    }

    /** Another guardian's invitation, once one is under way. */
    fun anotherGuardian(code: String) = viewModelScope.launch {
        finishSaid = tried { service.ask(request("recover-start", "code" to code.trim())) }
            ?: "That guardian has your recovery too."
    }

    /** An invitation made here, for a guardian who is here with the person. */
    fun inviteHere() = viewModelScope.launch {
        try {
            val code = service.ask(request("recover-invite")).optString("code")
            shownInvitation = ShownInvitation("For a guardian here with you", HERE_SAYS, code)
        } catch (e: ServiceError) {
            finishSaid = e.message ?: ""
        } catch (_: java.io.IOException) {
            finishSaid = "Cardinal is not running"
        }
    }

    /** Finishes a recovery in effect: this phone becomes the person's. */
    fun finishRecovery(lostWhen: Int, withoutAccount: Boolean) = viewModelScope.launch {
        val req = request("recover-finish")
        lostAt(lostWhen)?.let { req.put("lost_at", it) }
        if (withoutAccount) req.put("without_account", true)
        finishing = true
        finishSaid = "Finishing…"
        try {
            val done = service.ask(req)
            finishSaid = ""
            setup = SetupStep.NewWords(backFrom(done))
        } catch (e: ServiceError) {
            finishSaid = e.message ?: ""
        } catch (_: java.io.IOException) {
            finishSaid = "Cardinal is not running"
        }
        finishing = false
    }

    /** The new words are written down: the devices to pair again, if any, then the app. */
    fun newWordsWritten(back: Back) {
        if (back.pairAgain.isNotEmpty() || back.setAside.isNotEmpty()) {
            setup = SetupStep.PairAgain(back)
        } else {
            backToStart()
        }
    }

    /** Back to the welcome page from asking for an invitation. */
    fun recoverBack() {
        setup = SetupStep.Start
    }

    fun backToStart() {
        setup = SetupStep.Start
        refresh()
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
                "save-attachment", target(id), "id" to Id(file.messageId), "index" to file.index, "to" to here.path,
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
            service.ask(request("edit-message", target(id), "id" to Id(editing), "text" to text))
        } else {
            service.ask(request("say", target(id), "text" to text, "reply_to" to replyTo?.let(::Id), "attach" to files))
            files.filter { it.contains("/outgoing/") }.forEach { File(it).delete() }
        }
    }

    /** Sets this person's reaction to a message, or takes it away with nothing. */
    fun react(id: String, message: String, text: String) = act {
        service.ask(request("react", target(id), "id" to Id(message), "text" to text))
    }

    fun takeBack(id: String, message: String) = act {
        service.ask(request("delete-message", target(id), "id" to Id(message)))
    }

    /**
     * The person's answer to "Is this your network?", for every device of
     * theirs; unanswered is a no, as the service takes it (D76).
     */
    fun answerNetwork(mine: Boolean) {
        network = network.copy(ask = false)
        act { service.ask(request("network", "mine" to mine)) }
    }

    /** Asking routers, on every device of the person's or on this one alone (`router`). */
    fun setRouters(on: Boolean, thisDevice: Boolean) = act {
        val reply = if (thisDevice) {
            service.ask(request("router", "on" to on, "this_device" to true))
        } else {
            service.ask(request("router", "on" to on))
        }
        routers = routersFrom(reply)
    }

    /** Bluetooth on this phone: `off`, `open` or `always` (`bluetooth`). */
    fun setBluetooth(mode: String) = act {
        bluetooth = bluetoothFrom(service.ask(request("bluetooth", "mode" to mode)))
        // The radio takes a moment to come on, or to say why it cannot.
        for (i in 0 until 10) {
            val b = bluetooth
            if (b.mode == "off" || b.on || b.whyNot != null || b.error != null) break
            delay(1000)
            bluetooth = bluetoothFrom(service.ask(request("bluetooth")))
        }
    }

    /** Whether others see what this person has read, on every device of theirs (`read-markers`). */
    fun setReadMarkers(on: Boolean) = act {
        readMarkers = readMarkersFrom(service.ask(request("read-markers", "on" to on))) ?: on
    }

    /** The person says yes or no to telling someone where their always-on devices are (D75). */
    fun tellWhere(id: String, name: String, yes: Boolean) = act {
        val reply = service.ask(request("contact", "who" to Id(id), "setting" to if (yes) "name-hosts" else "no-hosts"))
        namedLine(reply.optString("named"), name)?.let { note = it }
    }

    /** Takes one always-on device out, for someone. */
    fun takeOut(id: String, name: String, device: String) = act {
        val reply = service.ask(request("contact", "who" to Id(id), "setting" to "no-host", "host" to device))
        namedLine(reply.optString("named"), name, device)?.let { note = it }
    }

    fun regard(id: String, setting: String) = act {
        service.ask(request("contact", "who" to Id(id), "setting" to setting))
    }

    fun rename(id: String, name: String) = act {
        service.ask(request("contact", "who" to Id(id), "name" to name))
    }

    fun refuse(id: String, name: String) = act {
        val reply = service.ask(request("contact", "who" to Id(id), "setting" to "refuse"))
        // The service names the groups where they still see the always-on
        // device's address, now and not again.
        stillSees = stillSeesFrom(name, reply)
        show(Screen.People)
        note = "$name refused. They are not told."
    }

    /**
     * A phone fetches files when they are opened, and keeps pictures as they
     * come (`profiles.md#shared-folder`). Said once, so a person who chooses
     * otherwise is not overruled.
     */
    private suspend fun phoneKeeps(status: Rec) {
        val prefs = getApplication<Application>().getSharedPreferences("cardinal", 0)
        if (prefs.getBoolean("retention-chosen", false)) return
        if (status.optString("retention") != "on-demand") {
            service.ask(request("retention", "mode" to "on-demand"))
        }
        prefs.edit().putBoolean("retention-chosen", true).apply()
    }

    fun open(entry: FileEntry) {
        val at = joined(path, entry.name)
        if (entry.folder) {
            path = at
            refresh()
        } else {
            openFile(at, entry.name)
        }
    }

    /** A folder of this app's cache. */
    private fun cache(what: String) = File(getApplication<Application>().cacheDir, what).apply { mkdirs() }

    /**
     * Fetches a file into the cache and asks for it to be opened. A file
     * `opened` beside the service's gets its path instead, for tests.
     */
    fun openFile(at: String, name: String) = act {
        val dir = File(cache("open"), System.currentTimeMillis().toString()).apply { mkdirs() }
        val here = File(dir, File(name).name)
        service.ask(request("save", "path" to at, "to" to here.path))
        val app = getApplication<Application>()
        val noted = File(app.filesDir, "opened")
        if (noted.exists()) noted.writeText(here.path) else toOpen = here
    }

    fun opened() {
        toOpen = null
    }

    /** Opens a file already on the phone, such as a picture in a conversation. */
    fun openLocal(file: File) {
        val noted = File(getApplication<Application>().filesDir, "opened")
        if (noted.exists()) noted.writeText(file.path) else toOpen = file
    }

    fun say(text: String) {
        note = text
    }

    /** Saves a copy where the person chose, on the phone. */
    fun saveAs(at: String, name: String, to: android.net.Uri?) = act {
        val app = getApplication<Application>()
        val keep = File(app.filesDir, "save-here").exists()
        val dir = if (keep) File(app.filesDir, "saved").apply { mkdirs() } else cache("saving")
        val here = File(dir, if (keep) File(name).name else java.util.UUID.randomUUID().toString())
        service.ask(request("save", "path" to at, "to" to here.path))
        if (!keep && to != null) {
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(to)?.use { out -> here.inputStream().use { it.copyTo(out) } }
                here.delete()
            }
        }
        note = "Saved $name"
    }

    fun saveToMine(at: String) = act {
        service.ask(request("copy", "from" to at, "to" to ""))
        note = "Saved to your files"
    }

    /** The people a file can be shared with: name, id and category. */
    suspend fun sharable(): List<Triple<String, String, String>> {
        val all = service.ask(request("contacts")).optList("contacts") ?: return emptyList()
        return (0 until all.length()).map { all.getRec(it) }
            .filter { !it.optBoolean("refused") }
            .map { Triple(it.getString("name"), it.getString("identity"), it.optString("category", "People")) } // glossary: ok (the People folder)
            .sortedWith(compareBy({ it.third }, { it.first.lowercase() }))
    }

    fun share(at: String, who: String, name: String, text: String) = act {
        service.ask(request("share", "who" to Id(who), "paths" to listOf(at), "text" to text))
        note = "Shared with $name"
    }

    fun renameFile(name: String, to: String) = act {
        if (to.isNotBlank() && to != name) {
            service.ask(request("move", "from" to joined(path, name), "to" to joined(path, to.trim())))
        }
    }

    fun delete(name: String) = act {
        service.ask(request("remove", "path" to joined(path, name)))
    }

    /**
     * Waits on the service, and says what came of it, or what failed: in the
     * note, and in a file `said` beside the service's, where there is one,
     * for tests. The page is loaded again either way.
     */
    private suspend fun waited(work: suspend () -> String): String {
        val words = try {
            work()
        } catch (e: ServiceError) {
            e.message ?: "Cardinal could not do that"
        } catch (_: java.io.IOException) {
            "Cardinal is not running"
        }
        note = words
        val said = File(getApplication<Application>().filesDir, "said")
        if (said.exists()) withContext(Dispatchers.IO) { said.appendText(words + "\n") }
        load()
        return words
    }

    /** Every version of a file, the newest first (`history`). */
    suspend fun versions(at: String): List<FileVersion> =
        versionsShown(list(service.ask(request("history", "path" to at)), "versions", ::versionFrom))

    /**
     * Opens an earlier version without bringing it back: a copy, under the
     * file's own name, kept with the files of the conversation of those it
     * is shared with (`chat`), or else with the person's own opened.
     */
    fun openVersion(at: String, name: String, version: Long, chat: String?) = act {
        val here = versionFile(getApplication<Application>().cacheDir, chat, at, version, name)
        here.parentFile?.mkdirs()
        service.ask(request("save", "path" to at, "to" to here.path, "version" to version))
        val noted = File(getApplication<Application>().filesDir, "opened")
        if (noted.exists()) noted.writeText(here.path) else toOpen = here
    }

    /** Brings an earlier version back; the one there now stays among the versions. */
    suspend fun restoreVersion(at: String, version: Long) = waited {
        service.ask(request("restore", "path" to at, "version" to version))
        "Restored"
    }

    /** What was deleted from a folder, the most recent first (`deleted`); names starting with "." are left out. */
    suspend fun deletedIn(folder: String): List<DeletedFile> =
        list(service.ask(request("deleted", "path" to folder)), "files", ::deletedFrom)

    /**
     * Brings back something deleted from `folder`, by its name, and by its
     * id where more than one of that name was deleted there; says where it
     * now shows, beside another of its name.
     */
    suspend fun undelete(folder: String, d: DeletedFile, listed: List<DeletedFile>) = waited {
        val at = joined(folder, d.name)
        val id = if (undeleteNeedsId(listed, d.name)) Id(d.id) else null
        val reply = service.ask(request("undelete", "path" to at, "id" to id))
        undeletedNote(d.name, reply.optString("path", at))
    }

    fun newFolder(name: String) = act {
        if (name.isNotBlank()) service.ask(request("mkdir", "path" to joined(path, name.trim())))
    }

    /** Copies files the person picked into the folder shown. */
    fun addFrom(uris: List<android.net.Uri>) = act {
        val app = getApplication<Application>()
        var added = 0
        for (uri in uris) {
            val name = app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val at = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (at >= 0 && c.moveToFirst()) c.getString(at) else null
            } ?: "file"
            val dir = File(cache("adding"), System.currentTimeMillis().toString()).apply { mkdirs() }
            val copy = File(dir, File(name).name)
            withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
            }
            service.ask(request("put", "from" to copy.path, "to" to path))
            dir.deleteRecursively()
            added += 1
        }
        note = if (added == 1) "Added 1 file" else "Added $added files"
    }

    /** Puts a file of the phone's own in the folder shown, by its path. */
    fun addPath(from: String) = act {
        service.ask(request("put", "from" to from, "to" to path))
        note = "Added ${File(from).name}"
    }

    /** A picture that came with a message, kept in the cache once fetched. */
    fun picture(who: String, a: Attached): File? {
        val kept = File(cache("pictures"), "${who.replace(':', '-')}-${a.messageId}-${a.index}-${File(a.name).name}")
        if (kept.exists()) return kept
        if (fetching.add(kept.path)) {
            viewModelScope.launch {
                try {
                    service.ask(
                        request("save-attachment", target(who), "id" to Id(a.messageId), "index" to a.index, "to" to kept.path),
                    )
                    picturesHere += 1
                } catch (_: Exception) {
                } finally {
                    fetching.remove(kept.path)
                }
            }
        }
        return null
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
        show(Screen.Add(invite = false))
    }

    fun tookArrived() {
        arrived = null
    }

    /**
     * A recovery invitation a new device made for whomever its guardian
     * names: the invitation, and the people this person guards, to choose from.
     */
    var askingWhom by mutableStateOf<Pair<String, List<String>>?>(null)

    fun useInvitation(code: String, whom: String? = null) = viewModelScope.launch {
        val req = request("accept", "code" to code.trim())
        if (whom != null) req.put("for", whom)
        // Connect waits on the service: its button says so, and why it failed stays by the field.
        pending = CONNECT
        failed = failed - CONNECT
        try {
            val r = service.ask(req)
            if (whom != null) {
                note = whomTakenUp(whom)
            } else if (!r.isNull("recovery_of")) {
                note = RECOVERY_TAKEN_UP
            } else {
                note = "Connected."
                show(Screen.People)
            }
        } catch (e: ServiceError) {
            if (whom == null && asksWhom(e.message, e.status)) {
                val guarded = try {
                    guardingFrom(service.ask(request("guarding"))).people.map { it.name }
                } catch (_: Exception) {
                    emptyList()
                }
                note = e.message
                askingWhom = code to guarded
            } else if (whom == null) {
                failed = failed + (CONNECT to invitationTrouble(e.message))
            } else {
                note = e.message
            }
        } catch (_: java.io.IOException) {
            failed = failed + (CONNECT to "Cardinal isn't running. Open it again, then Connect.")
        }
        pending = null
        load()
    }

    /**
     * Adds the device showing [code], at the power this person chose for it
     * (`pair-type` `admin`): an admin manages their other devices too. The
     * new device shows which before it joins.
     */
    fun addDevice(code: String, admin: Boolean = false) = act {
        val req = request("pair-type", "code" to code.trim())
        if (admin) req.put("admin", true)
        val name = service.ask(req).optString("name")
        note = if (admin) "$name is added. It can manage your other devices." else "$name is added."
    }

    fun beginSetup() = act {
        val begun = service.ask(request("setup-begin"))
        val words = begun.getList("words").let { w -> (0 until w.length()).map { w.getString(it) } }
        val ask = begun.getList("ask").let { a -> (0 until a.length()).map { a.getInt(it) } }
        setup = SetupStep.Words(words, ask)
    }

    fun wordsWritten(ask: List<Int>) {
        setup = SetupStep.Check(ask)
    }

    /**
     * `name` is the person's, the name they give the people they invite. The
     * phone is named as its settings name it, which the service cannot read.
     */
    fun finishSetup(name: String, first: String, second: String) = waiting(SETUP) {
        val answers = listOf(first, second)
        service.ask(
            request("setup-finish", "name" to name.trim(), "device" to phoneName(), "answers" to answers),
        )
    }

    /** Asks what to call this phone before it is added; the person's own name is not asked again. */
    fun nameThisDevice() {
        setup = SetupStep.NameDevice(phoneName())
    }

    fun joinDevices(device: String) = act {
        val code = service.ask(request("pair-show", "device" to device.trim().ifEmpty { phoneName() }))
            .optString("code")
        setup = SetupStep.Pairing(code)
        followPairing()
    }

    private var pairingFollowed: Job? = null

    /**
     * While the code is on show, asks the service each second how the
     * pairing goes, four times a second, since it says nothing of it otherwise
     * and joining takes a moment only: once the device
     * that typed the code has chosen the power this one joins at, that is
     * said before it joins, and once it has. It stops when the phone is the
     * person's.
     */
    private fun followPairing() {
        if (pairingFollowed?.isActive == true) return
        pairingFollowed = viewModelScope.launch {
            while (setup is SetupStep.Pairing) {
                try {
                    val now = service.ask(request("pair-status"))
                    if (now.optString("state") == "joined") {
                        // Joining takes a moment only: what it joined as is said once it has.
                        joinedLine(now)?.let { note = it }
                        load()
                        if (!needsSetup) break
                    }
                    val step = setup
                    if (step is SetupStep.Pairing) {
                        setup = step.copy(code = (if (now.isNull("code")) "" else now.optString("code")).ifEmpty { step.code }, said = pairingLine(now))
                    }
                } catch (_: ServiceError) {
                } catch (_: java.io.IOException) {
                }
                delay(250)
            }
        }
    }

    /** What the phone's settings call it, or its maker and model. */
    fun phoneName(): String {
        val app = getApplication<Application>()
        val set = android.provider.Settings.Global.getString(app.contentResolver, "device_name")
        return set?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim()
    }

    /** Changes the name this person gives themselves, on all their devices. */
    fun setMe(name: String) = act {
        myName = service.ask(request("me", "name" to name.trim())).optString("name")
    }

    /** Calls someone by the name they gave themselves again. */
    fun clearName(id: String) = act {
        service.ask(request("contact", "who" to Id(id), "name" to ""))
    }

    /**
     * Sets the picture this person sees for someone: a file of the one
     * folder or on this phone; empty clears it. Only this person sees it.
     */
    fun setPicture(id: String, from: String) = act {
        service.ask(request("contact", "who" to Id(id), "picture" to from))
        if (from.isNotEmpty()) note = "Picture set"
    }

    /** A picture picked on the phone, as someone's: copied here first, for the service to read. */
    fun pictureFrom(id: String, uri: android.net.Uri) = act {
        val app = getApplication<Application>()
        val copy = File(cache("outgoing"), "picture-${System.currentTimeMillis()}")
        withContext(Dispatchers.IO) {
            app.contentResolver.openInputStream(uri)?.use { input ->
                copy.outputStream().use { input.copyTo(it) }
            }
        }
        service.ask(request("contact", "who" to Id(id), "picture" to copy.path))
        copy.delete()
        note = "Picture set"
    }

    /** A picture that came in a conversation, as the picture of whom it is with. */
    fun pictureFromMessage(who: String, a: Attached) = act {
        val kept = File(cache("pictures"), "${who.replace(':', '-')}-${a.messageId}-${a.index}-${File(a.name).name}")
        if (!kept.exists()) {
            service.ask(
                request("save-attachment", target(who), "id" to Id(a.messageId), "index" to a.index, "to" to kept.path),
            )
        }
        service.ask(request("contact", "who" to Id(who), "picture" to kept.path))
        note = "Picture set"
    }

    /** Renames one of the person's devices, this one or another, on all of them. */
    fun renameDevice(key: String, name: String) = act {
        try {
            service.ask(request("device-rename", "device" to Id(key), "name" to name.trim()))
        } catch (e: ServiceError) {
            if (e.message?.contains("unknown command") == true) {
                note = "This version of Cardinal cannot rename devices. Update it to rename one."
            } else {
                throw e
            }
        }
    }

    /** Moves a file or folder into another folder, under the same name. */
    fun moveTo(from: String, folder: String) = act {
        val name = from.substringAfterLast('/')
        service.ask(request("move", "from" to from, "to" to joined(folder, name)))
        note = "Moved $name to " + (folder.substringAfterLast('/').ifEmpty { "your files" })
    }

    /** A folder's folders, and whether it is a folder of people, for choosing where to move something. */
    suspend fun foldersIn(folder: String): Pair<List<FileEntry>, Boolean> {
        val reply = service.ask(request("files", "path" to folder))
        return list(reply, "files", ::fileFrom).filter { it.folder } to placeFrom(reply.optRec("place")).category
    }

    /**
     * A small picture of a picture or a PDF the phone holds, made off the
     * window's thread and kept in the cache: pictures are kept as they come
     * on a phone (up to 16 MiB), and a PDF only where this phone keeps all of
     * the person's files, so showing a folder fetches nothing.
     */
    suspend fun thumbnail(at: String, f: FileEntry): android.graphics.Bitmap? {
        if (!(f.picture || f.pdf)) return null
        val size = f.size ?: 0
        val keepsAll = retention != "on-demand"
        if (!keepsAll && (f.pdf || size > (16L shl 20))) return null
        if (size > 50_000_000L) return null
        val key = Integer.toHexString("$at|${f.size}|${f.time}".hashCode())
        val small = File(cache("thumbs"), "file-$key.png")
        return thumbing.withLock {
            withContext(Dispatchers.IO) {
                if (!small.exists()) {
                    val copy = File(cache("thumbs-from"), File(f.name).name)
                    try {
                        service.ask(request("save", "path" to at, "to" to copy.path))
                        makeThumb(copy, f.pdf, small, 192)
                    } catch (_: Exception) {
                    } finally {
                        copy.delete()
                    }
                }
                if (small.exists()) android.graphics.BitmapFactory.decodeFile(small.path) else null
            }
        }
    }

    /** A picture that came with a message, small, made off the window's thread. */
    suspend fun smallPicture(kept: File): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
        val small = File(cache("thumbs"), "msg-" + kept.name + ".png")
        if (!small.exists()) makeThumb(kept, false, small, 720)
        if (small.exists()) android.graphics.BitmapFactory.decodeFile(small.path) else null
    }

    /** Where a photo taken now is kept until it is sent. */
    fun photoFile(): File {
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HH.mm.ss", java.util.Locale.US).format(java.util.Date())
        return File(cache("camera"), "Photo $stamp.jpg")
    }

    /**
     * Opens the folder shared with someone, found by who it is shared with as
     * the service lists it, and not by their name.
     */
    fun openShared(who: String, fromCall: Boolean = false) = act {
        val at = sharedFolder(who)
        if (at == null) {
            note = "There is no folder shared with them yet."
            return@act
        }
        if (fromCall) callAside = true
        screen = Screen.Files
        path = at
    }

    /**
     * The path of the folder shared with someone, or with a group by its
     * conversation's id, as the service lists each category's folders.
     */
    private suspend fun sharedFolder(who: String): String? {
        val top = service.ask(request("files", "path" to ""))
        val categories = list(top, "files", ::fileFrom).filter { it.category }.map { it.name }
        var found: String? = null
        for (c in categories) {
            val inside = service.ask(request("files", "path" to c)).optList("files") ?: continue
            for (i in 0 until inside.length()) {
                val f = inside.getRec(i)
                val theirs = if (f.isNull("group")) f.optString("who") == who else GROUP_ID + f.optString("group") == who
                if (theirs) found = joined(c, f.getString("name"))
            }
        }
        return found
    }

    /** What another app shared with Cardinal, to share with someone: files, or words. */
    data class Incoming(val uris: List<android.net.Uri>, val text: String)

    /** What a file handed over by another app is called, as that app names it. */
    fun shownName(uri: android.net.Uri): String =
        try {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { c ->
                val at = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (at >= 0 && c.moveToFirst()) c.getString(at) else null
            }
        } catch (_: Exception) {
            null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"

    /** Asked about until shared with someone, or let go. */
    var incoming by mutableStateOf<Incoming?>(null)

    /**
     * Shares what another app handed over. With a message, or words handed
     * over, the files go in a message, which also puts them in the folder
     * shared with that person; with neither they are copied into that folder,
     * and the conversation shows nothing.
     */
    fun shareIncoming(what: Incoming, who: String, name: String, message: String) = act {
        val app = getApplication<Application>()
        // Words handed over alone are the message; with files, what came
        // with them was offered in the box, and the box is the message.
        val text = if (what.uris.isEmpty()) {
            listOf(what.text.trim(), message.trim()).filter { it.isNotEmpty() }.joinToString("\n")
        } else {
            message.trim()
        }
        val dir = File(cache("sharing"), System.currentTimeMillis().toString()).apply { mkdirs() }
        try {
            val copies = what.uris.mapIndexed { i, uri ->
                val copy = File(File(dir, i.toString()).apply { mkdirs() }, File(shownName(uri)).name)
                val read = withContext(Dispatchers.IO) {
                    try {
                        app.contentResolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
                    } catch (_: Exception) {
                        // No longer ours to read (a share brought back after
                        // a restart), or the app that had it says no.
                        null
                    }
                }
                if (read == null) {
                    note = "${copy.name} could not be read from the app that shared it"
                    return@act
                }
                copy.path
            }
            if (text.isNotEmpty()) {
                service.ask(request("say", "who" to Id(who), "text" to text, "attach" to copies))
            } else if (copies.isNotEmpty()) {
                val to = sharedFolder(who)
                if (to == null) {
                    note = "There is no folder shared with them yet."
                    return@act
                }
                for (c in copies) service.ask(request("put", "from" to c, "to" to to))
            }
            note = "Shared with $name"
        } finally {
            dir.deleteRecursively()
        }
    }

    /** Goes to the conversation with whoever a shared folder is shared with. */
    fun openConversation(who: String) {
        show(Screen.Chat(who))
    }

    /** Back to the call page from the rest of the app. */
    fun backToCall() {
        callAside = false
    }

    /**
     * Back on a call: the call steps aside to its conversation, with the
     * "On a call" strip above it, and goes on.
     */
    fun stepAside() {
        callAside = true
        val id = callConversation ?: return
        if ((screen as? Screen.Chat)?.id != id) show(Screen.Chat(id))
    }

    /** The conversation the call is in: the person's, or the group's. */
    val callConversation: String?
        get() = callGroup?.let { GROUP_ID + it } ?: callWho?.let { who ->
            people.firstOrNull { !it.isGroup && sameWho(who, it.id) }?.id ?: who
        }
}

/** Draws [src] small, no larger than [most] on either side, as a PNG at [to]. */
fun makeThumb(src: File, pdf: Boolean, to: File, most: Int) {
    val bitmap = if (pdf) {
        android.os.ParcelFileDescriptor.open(src, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            android.graphics.pdf.PdfRenderer(fd).use { doc ->
                if (doc.pageCount == 0) return
                doc.openPage(0).use { page ->
                    val scale = most.toFloat() / maxOf(page.width, page.height)
                    val w = maxOf(1, (page.width * scale).toInt())
                    val h = maxOf(1, (page.height * scale).toInt())
                    val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                    b.eraseColor(android.graphics.Color.WHITE)
                    page.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    b
                }
            }
        }
    } else {
        // Turned as the camera says it was held.
        try {
            android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(src)) { d, info, _ ->
                val scale = minOf(1f, most.toFloat() / maxOf(info.size.width, info.size.height))
                d.setTargetSize(maxOf(1, (info.size.width * scale).toInt()), maxOf(1, (info.size.height * scale).toInt()))
                d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (_: Exception) {
            return
        }
    }
    to.parentFile?.mkdirs()
    val part = File(to.path + ".part")
    part.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    part.renameTo(to)
}

/** What [AppModel.pending] and [AppModel.failed] call Connect, and Finish in setup. */
const val CONNECT = "connect"
const val SETUP = "setup"

/** Why an invitation did not connect, as a sentence that says what to do. */
fun invitationTrouble(said: String?): String {
    val s = said.orEmpty().trim()
    return when {
        s.isEmpty() -> "That didn't connect. Check what you pasted, or ask them to send it again."
        s.contains("invitation", ignoreCase = true) && (s.contains("not") || s.contains("invalid")) ->
            "This isn't a Cardinal invitation. Ask them to send it again."
        else -> s.replaceFirstChar { it.uppercase() }.let { if (it.endsWith('.')) it else "$it." }
    }
}
