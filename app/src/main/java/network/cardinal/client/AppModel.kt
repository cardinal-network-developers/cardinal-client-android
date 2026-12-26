package network.cardinal.client

import network.cardinal.client.look.Stage
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import network.cardinal.client.wire.Typed
import android.app.Application
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.bundleOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The parts of Settings, in the order they are listed; Recently deleted under Applications. */
enum class SettingsPart { CONVERSATIONS, NOTIFICATIONS, RECOVERY, STORAGE, HELPING, NETWORK, APPLICATIONS, DELETED, ABOUT }

sealed interface Screen {
    /** Chats: the list of conversations. */
    data object People : Screen
    data class Chat(val id: ConversationId) : Screen
    /** Details of a person or a group. */
    data class About(val id: ConversationId) : Screen
    /** Details › Connection: how this person's devices reach theirs, for the few who want to know. */
    data class Connection(val id: ConversationId) : Screen
    /** Help *name* come back: a code for a contact who lost every device (`help-back`), opened from Details, or [from] elsewhere. */
    data class HelpBack(val id: ConversationId, val from: Screen = About(id)) : Screen
    /** Keeping copies of each other's things, with one person (D331): opened from Details, or [from] elsewhere. */
    data class Keeping(val id: ConversationId, val from: Screen = About(id), val offering: Boolean = false) : Screen
    data object Files : Screen
    /** Apps: those there are, or the one that is open (`look.Stage`). */
    data object Apps : AppsPlace
    /** What is shared with a contact, by its applications (D386). */
    data class AppsWith(val id: ConversationId) : AppsPlace
    /** One application's own page, by its [key], with all its spaces, or those that [with] is in. */
    data class OfApp(val key: String, val name: String, val with: ConversationId? = null) : AppsPlace
    /** Settings › Devices: this person's devices, and adding one. */
    data object Devices : Screen
    /** Review your spaces, after a loss (D212, D243). */
    data object Review : Screen
    /** Reach your people, after a recovery (step 6). */
    data object ReachPeople : Screen
    /** Their other devices, after coming back with the 24 words: is one lost (step 5). */
    data object OtherDevices : Screen
    /** People you have seen (D148), from Settings. */
    data object Seen : Screen
    /** Invite someone, or (not [invite]) use an invitation. */
    data class Add(val invite: Boolean = false) : Screen
    /** Settings: the profile, and the list of its parts. */
    data object Settings : Screen
    data class Part(val part: SettingsPart) : Screen

    /** Settings › Applications: what one program may have. */
    data class OfProgram(val key: ProgramKey) : AllowedPage
    /** How much of one kind of thing it has: by the kind's application, since the approval's id is another once a no is changed. */
    data class OfKind(val key: ProgramKey, val application: Id) : AllowedPage
    /** The person's things of one kind, by its name. */
    data class Things(val kind: String) : AllowedPage
    /** One of them, opened among its [kind]. */
    data class OneThing(val space: Id, val kind: String) : AllowedPage
}

/** A page the spaces of applications are opened from: the one that is open covers it. */
sealed interface AppsPlace : Screen

/** A page over Settings › Applications (Allowed.kt). */
sealed interface AllowedPage : Screen

sealed interface SetupStep {
    data object Start : SetupStep
    data class Words(val words: List<String>, val ask: List<Int>) : SetupStep
    data class Check(val ask: List<Int>) : SetupStep
    /**
     * The code shown for a device of the person's to type, and what the
     * service says of the pairing since (`pair-status`): above all, the
     * power the typing device chose, before this one joins. And this
     * device's addresses (`pair-show` `addrs`), for a device that cannot
     * find it to type with the code; for a code made before this window
     * opened, `status`'s `pairing` gives them (D315), and null where a
     * service before D315 gave none.
     */
    data class Pairing(
        val code: String,
        val said: String? = null,
        val addrs: List<String>? = null,
        /** The pairing failed (`failed`): the code is gone, and a new one may be shown. */
        val failed: Boolean = false,
        /** Why the way back was refused (the device is being added, D315). */
        val refused: String? = null,
    ) : SetupStep
    /** Adding this phone to the person's others: what to call it, offered. */
    data class NameDevice(val offered: String) : SetupStep
    /** Lost every device: with the 24 words, or with guardians. */
    data object Lost : SetupStep
    /** Back with the words: a contact's code (`restore-with-help`, D341), or on to the sheet. */
    data object WithWords : SetupStep
    /** Nobody who answered the contact's code has the account: what is left to do. */
    data class NobodyHas(val at: CameBack.NobodyHas) : SetupStep
    /** Lost every device and the words: a guardian's invitation starts the way back. */
    data object Recover : SetupStep
    /** Back with the recovery sheet: the words, and a host and its key from the sheet (`restore-from-host`). */
    data object Sheet : SetupStep
    /** The five words to read out, and how far the recovery has come. */
    data class Reading(val now: Recovering) : SetupStep
    /** Back: the new words, shown once. */
    data class NewWords(val back: Back) : SetupStep
    /** The new words proved, by the ones asked for, before the device forgets them (D199). */
    data class ProveNewWords(val back: Back, val ask: List<Int>) : SetupStep
    /** Then the devices to pair again. */
    data class PairAgain(val back: Back) : SetupStep
}

/** The name given this phone for its devices when a code was last asked for (`pair-show` `device`). */
private const val PAIRING_NAME = "pairing-device"

/** The setup steps that stay on show once the phone is the person's again. */
private val SetupStep.afterRecovery: Boolean
    get() = this is SetupStep.Reading || this is SetupStep.NewWords || this is SetupStep.ProveNewWords ||
        this is SetupStep.PairAgain

/** The setup steps the 24 words typed are for: on any other they are dropped. */
private val SetupStep.asksWords: Boolean
    get() = this == SetupStep.WithWords || this == SetupStep.Sheet || this is SetupStep.NobodyHas

/** An invitation to pass on, as text and a QR code. */
data class ShownInvitation(val heading: String, val says: String, val code: String)

/**
 * What is on show. It holds what the service last said, and asks again when
 * the service says something changed, so it cannot drift from the service.
 */
class AppModel(application: Application, saved: SavedStateHandle) : AndroidViewModel(application) {
    private val service = ServiceLink(CardinalService.socketPath(application))

    /** Where the person was, where Android took the app away behind another ([whereNow]). */
    private val was: Bundle? = saved[WHERE]

    /** The page that came back so, until it is known whether what it is of is still there. */
    private var cameBack = was != null

    private var shownScreen by mutableStateOf(was?.page(PAGE) ?: if (Trial.ON) Screen.Apps else Screen.People)
    var screen: Screen
        get() = shownScreen
        private set(value) {
            shownScreen = value
            tellNotices()
        }
    var people by mutableStateOf(emptyList<Person>())
        private set

    /** Groups made for a call, joined or offered, as Calls lists them: the most recent call first. */
    var calls by mutableStateOf(emptyList<CallGroup>())
        private set

    /** Chats: people and groups, without the groups made for a call, which are under Calls. */
    val chats: List<Person> get() = people.filter { p -> calls.none { it.id == p.id } }

    /** This person's role in each group they are in, by its id. */
    private var groupRoles = mapOf<Id, String>()

    /** Groups someone added this person to, and introductions, until answered. */
    var waiting by mutableStateOf(emptyList<Waiting>())
        private set

    /** What `watch` told that must not be missed (events 5 to 7): a card each, until the person's OK. */
    var told by mutableStateOf(emptyList<Waiting>())
        private set

    /** While this person's own identity is contested or frozen: what they write and offer waits (D146). */
    var writesWait by mutableStateOf<String?>(null)
        private set

    /** How this device keeps its secrets, and whether it is a warning (D147). */
    var secrets by mutableStateOf<Pair<String, Boolean>?>(null)
        private set

    /** Contacts not reached since a recovery (step 6), and those back in touch, who may be asked. */
    var toReach by mutableStateOf(emptyList<ToReach>())
        private set
    var reached by mutableStateOf(emptyList<Pair<Id, String>>())
        private set

    /**
     * The person started again with a contact's help, so there is no list of
     * their people: those in the groups that came back, instead. Null
     * otherwise, and once they set it aside.
     */
    var fromGroups by mutableStateOf<List<FromGroup>?>(null)
        private set

    private suspend fun loadFromGroups(me: ByteArray?, groups: Records.Replies.Groups) {
        val whose = getApplication<Application>().getSharedPreferences("cardinal", 0).getString(STARTED_AGAIN, null)
        fromGroups = if (whose == null || me == null || Id(me).hex != whose) null
        else peopleFromGroups(
            groups.groups.filter { it.forCall != true }.map(::groupFrom).filter { it.open }.map { g -> g to membersOf(g.id.id, asked = null) },
        )
    }

    /** Back with the words on this phone, and a device of theirs not answered for yet ([OtherDevicesPage]). */
    var lostOne by mutableStateOf(false)
        private set
    /** Each was kept or removed: nothing more is asked. */
    var othersAnswered by mutableStateOf(false)
        private set
    var otherDevices by mutableStateOf(emptyList<OtherDevice>())
        private set

    private val kept get() = getApplication<Application>().getSharedPreferences("cardinal", 0)

    private suspend fun loadOtherDevices(status: Records.Replies.Status) {
        val asks = status.identity?.let { Id(it).hex } == kept.getString(CAME_BACK, null)
        if (!asks && screen != Screen.OtherDevices) return
        val had = service.ask(Asks.Recover()).stillHad.orEmpty().map(::Id)
        val listed = otherDevices.isNotEmpty()
        otherDevices = otherDevices(status.devices.map(::deviceFrom), had)
        lostOne = asks && otherDevices.any { !it.kept }
        // None listed yet is an account still arriving; none left, once some were, is all removed.
        if (asks && !lostOne && (listed || otherDevices.isNotEmpty())) {
            othersAnswered = true
            kept.edit().remove(CAME_BACK).apply()
        }
    }

    /** Back as someone with other devices: those come next, before the chats. */
    private suspend fun askOfOthers() {
        val me = runCatching { service.ask(Asks.Status()).identity }.getOrNull()
        if (me == null) {
            note = YOU_ARE_BACK
            return
        }
        kept.edit().putString(CAME_BACK, Id(me).hex).apply()
        otherDevices = emptyList()
        othersAnswered = false
        show(Screen.OtherDevices)
    }

    /** The person has this one in hand (`recover-steps`, D296): their account holds it, for all their devices. */
    fun stillHave(d: Device) = act { service.ask(Asks.RecoverSteps(device = d.key.bytes, had = true)) }

    /** Their people are found, or not to be looked for here any more. */
    fun peopleFound() {
        getApplication<Application>().getSharedPreferences("cardinal", 0).edit().remove(STARTED_AGAIN).apply()
        fromGroups = null
        show(Screen.People)
    }

    /** Asks someone back in touch to put the person back in touch with [r] (`group-connect` `via`, D244). */
    fun askToReach(r: ToReach, via: Id, viaName: String, note: String) = act {
        service.ask(Asks.GroupConnect(who = r.id.ref, via = via.ref, note = note.trim().ifEmpty { null }))
        this@AppModel.note = askedLine(viaName, r.name)
    }

    /** People you have seen, as `contacts` with `seen` lists them. */
    var seen by mutableStateOf(emptyList<SeenShown>())
        private set

    /** Of each contact, by identity: the same-name warning and Introduce as. */
    var names by mutableStateOf(emptyMap<Id, ContactNames>())
        private set

    /** The names sheet on show: whom, and its lines (`names`). */
    var namesShown by mutableStateOf<Pair<String, List<NameLine>>?>(null)

    fun showNames(p: Person) = act {
        val n = service.ask(Asks.Names(who = p.id.id.ref))
        namesShown = p.name to namesLines(n)
    }

    /** Introduce as (`contact` `public_name`, D143): empty clears it. Says what it is now, and any same name. */
    fun introduceAs(id: Id, public: String) = act {
        val r = service.ask(Asks.Contact(who = id.ref, publicName = public.trim()))
        note = listOfNotNull(publicNameLine(public), sameNameSaid(r.sameName)).joinToString(" ")
    }

    /** Where the conversation on show's parts meet, where it moved (D225). */
    var parts by mutableStateOf(emptyList<PartDivider>())
        private set

    /** Of the person in the conversation on show: their conversation's suite, and the one it can move to (D290). */
    var chatSuite by mutableStateOf<Long?>(null)
        private set
    var chatMoveTo by mutableStateOf<Long?>(null)
        private set

    /** Moves a conversation to a stronger suite (`contact-move`, `group-move`), only on the person's Move. */
    fun moveSuite(p: Person, to: Long) = act {
        note = if (p.isGroup) {
            service.ask(Asks.GroupMove(group = p.id.groupRef, suite = to))
            movedToLine(p.name, true, to, null)
        } else {
            movedToLine(p.name, false, to, service.ask(Asks.ContactMove(who = p.id.id.ref, suite = to)).sent)
        }
    }

    /** How many of the person's spaces wait for their review, shown until none (D243). */
    var reviewsWaiting by mutableStateOf<String?>(null)
        private set

    /** Review your spaces, as `review` lists them. */
    var review by mutableStateOf(emptyList<ReviewShown>())
        private set

    /** Of the person in the conversation on show: the device met through was removed (D199). */
    var metRemoved by mutableStateOf<String?>(null)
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
    val hostCards: List<HostCard> get() = hostings?.let(::cardsOf).orEmpty() + storing?.let(::cardsOfStoring).orEmpty()

    /** Who keeps a copy of whose things, and which of this person's devices can (`storing`, D331). */
    var storing by mutableStateOf<Records.Replies.Storing?>(null)
        private set
    /** What `status` says of the copies of this person's files, and what this device is called. */
    var counted by mutableStateOf<Records.Copies?>(null)

    /** Whether the person has another device than this one, which the count may not know yet. */
    var otherDevice by mutableStateOf(false)
        private set
    var thisDevice by mutableStateOf("")
        private set
    /** This device is full, with the only copy of something (D353); and whether the person has seen it said on Chats. */
    var full by mutableStateOf<Full?>(null)
        private set
    var fullSeen by mutableStateOf(false)
    /** How many copies the person wants (`copies`), as on show: a number just pressed before it is sent. */
    var wanted by mutableStateOf<Wanted?>(null)
        private set
    /** What Look again did: on Storage until it is left. */
    var copySaid by mutableStateOf<String?>(null)
        private set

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
    /** What in the phone's settings keeps a call from ringing here. */
    var ringOff by mutableStateOf(CardinalService.ringOff(application))
        private set
    /** What of it was put aside with Not now: not said above the chats again until it changes. */
    var ringOffAside by mutableStateOf(asidePrefs(application).getString(RING_OFF_ASIDE, null))
        private set
    /** The one-time question, once there is someone who can call: [SLEEP_RING]. */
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
    var path by mutableStateOf(was?.getString(FOLDER).orEmpty())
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
    var away by mutableStateOf<String?>(STARTING)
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
    /** Where they are, as last listed: what a yes to sharing them shows. */
    private var alwaysOnAt = emptyList<String>()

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
     * Group changes a device the person lost made, which stand (D84,
     * D334): listed until seen.
     */
    var keptChanges by mutableStateOf(emptyList<KeptChange>())
        private set

    /** Files a sudden stop cut short ([recoveredFilesLine]), until seen. */
    var recoveredFiles by mutableStateOf<String?>(null)
        private set

    /** The new recovery words kept here cannot be read, in the service's words (`words_unreadable`). */
    var wordsUnreadable by mutableStateOf<String?>(null)
        private set

    /** Whom a device the person lost added to their groups, who stay (D338): listed until seen. */
    var keptMembers by mutableStateOf(emptyList<KeptMember>())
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
    private var shownSetup by mutableStateOf<SetupStep>(SetupStep.Start)
    var setup: SetupStep
        get() = shownSetup
        private set(next) {
            shownSetup = next
            if (!next.asksWords) dropWords()
        }

    /** The 24 words as typed, for the pages that ask for them, and gone with them ([dropWords]). */
    var backWords by mutableStateOf("")
        private set

    /** The code of the contact who helps, as typed or scanned. */
    var backCode by mutableStateOf("")
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var invitation by mutableStateOf<String?>(null)
        private set
    /** Whom the invitation on show was meant for, where the person said (D110). */
    var invitationFor by mutableStateOf<String?>(null)
        private set
    /** Where the invitation on show works, and whether a friend's device could take it further (D348). */
    var invitationReach by mutableStateOf(InvitationReach())
        private set
    /** Why the service made no invitation, as a sentence ([invitationRefused]); null once one is made. */
    var inviteRefused by mutableStateOf<String?>(null)
        private set

    /** What programs on this phone ask of the person, waiting for their answer (`app-questions`). */
    var appQuestions by mutableStateOf(emptyList<AppQuestion>())
        private set
    /**
     * Someone who used an invitation made for another name than the one
     * they give themselves (D110): "You meant this for Bob. They call
     * themselves Thunder." The person may keep the name or take theirs.
     */
    var meantFor by mutableStateOf<MeantFor?>(null)

    /** An invitation another app handed over as a `cardinal:` link, for the field. */
    var arrived by mutableStateOf<String?>(null)
        private set
    /**
     * The window is in the foreground with the screen on, and so in front of
     * the person. False as soon as the screen goes off, though the window
     * may stay resumed (`MainActivity`).
     */
    var looking = false
        set(value) {
            field = value
            tellNotices()
        }

    /**
     * Whether the person can be reading conversation [id] at this moment:
     * [looking], with it on the screen, and the screen still on. Asked as
     * something is marked read, as the screen may have gone off since a
     * refresh began: a message that comes as it does is left unread, and
     * told of. The screen found off, here or by [Notices] (which then takes
     * away what is open), ends looking, until the window is shown again: lit
     * again for a notification, before Android says it went off, the screen
     * has nobody looking at it.
     */
    private fun seeing(id: ConversationId): Boolean {
        if (!looking || (screen as? Screen.Chat)?.id != id) return false
        if (!Notices.screenOn(getApplication()) || Notices.open != id) {
            looking = false
            return false
        }
        return true
    }

    /**
     * Nothing is told of the conversation on the screen, and what was said
     * of it goes: the person is reading it.
     */
    private fun tellNotices() {
        val open = (screen as? Screen.Chat)?.id?.takeIf { looking }
        Notices.open = open
        if (open != null) Notices.cancel(getApplication(), open)
        val chats = looking && screen == Screen.People
        if (chats && !Notices.chatsShown) Notices.cancelSpaceOffers(getApplication())
        Notices.chatsShown = chats
    }

    /** A conversation to call once the people are known: Call back on a missed call. */
    private var callingBack: ConversationId? = null

    fun callBack(id: ConversationId) {
        callingBack = id
        refresh()
    }

    /** The call under way, by the service's id for it. */
    private var callId: Id? = null
    var callName by mutableStateOf<String?>(null)
    /** The picture this person sees for whom the call is with, if any. */
    var callPicture by mutableStateOf<String?>(null)
    /** The name this person gives themselves, as Your devices shows it. */
    var myName by mutableStateOf("")
        private set

    /** The person's own picture (D371), a file on this phone; and whether the service knows of one at all. */
    var myPicture by mutableStateOf<String?>(null)
        private set
    var hasMyPicture by mutableStateOf(false)
        private set

    /** The picture chosen, being cut; and whether the cut is on its way to the service. */
    var cutting by mutableStateOf<android.graphics.Bitmap?>(null)
    var settingPicture by mutableStateOf(false)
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
    var callWho by mutableStateOf<Id?>(null)

    /** The group a group call is in. */
    var callGroup by mutableStateOf<Id?>(null)
        private set

    /**
     * In a group call, whose each voice heard on it is, by the voice a
     * frame's `from` says: only those the service could name from a
     * member's device key, so a face shows a name only when it is theirs.
     */
    var callVoices by mutableStateOf<Map<Id, CallVoice>>(emptyMap())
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

    /** What is written and not yet sent, by conversation: until it is, on this device. */
    private val drafts = Drafts(File(application.noBackupFilesDir, "drafts")) { mayKeep(application, it) }
    private var writingDrafts: Job? = null

    fun draftOf(id: ConversationId): String = drafts.of(id)

    fun keepDraft(id: ConversationId, text: String) {
        drafts.keep(id, text)
        writingDrafts?.cancel()
        // Gone at once where it is sent or cleared; what is typed, at the next pause.
        if (text.isEmpty()) return drafts.write()
        writingDrafts = viewModelScope.launch {
            delay(DRAFT_PAUSE_MS)
            drafts.write()
        }
    }

    /** The window goes from the screen, and Android may end the app without another word. */
    fun keepDrafts() = drafts.writeNow()

    /** What is being answered or changed in the conversation on show. */
    var writing by mutableStateOf(was?.getStringArrayList(WRITING)?.let { w ->
        ConversationId.ofKey(w[0])?.let { Writing(it, Id.ofHex(w[1]), Id.ofHex(w[2]), w[3]) }?.takeIf { it.replying != null || it.editing != null }
    })

    /** An invitation being pasted: in memory alone, for as long as its page is open. */
    var invitationTyped by mutableStateOf("")

    /** Where the person is, as Android asks for it when the window goes from the screen. */
    private fun whereNow(): Bundle {
        val r = renaming
        val w = writing?.takeIf { it.editing == null || mayKeep(getApplication(), it.text) }
        return bundleOf(
            PAGE to ArrayList(screen.inWords()),
            DEVICES_FROM to devicesFrom?.let { ArrayList(it.inWords()) },
            CAME_FROM to cameFrom?.let { ArrayList(it.inWords()) },
            CAME_TO to cameTo,
            FOLDER to path,
            WRITING to w?.let { arrayListOf(it.chat.key, it.replying?.hex.orEmpty(), it.editing?.hex.orEmpty(), it.text) },
            RENAMING to r?.let { arrayListOf(it.space.hex, it.name, "${it.others}") },
            OPEN_APP to Stage.left(),
        )
    }

    private fun Bundle.page(name: String): Screen? = getStringArrayList(name)?.let(::screenOf)

    /** The copies of files in this app's cache. */
    private val inCache = Copies.of(application)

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
        saved.setSavedStateProvider(WHERE, ::whereNow)
        if (!Stage.made) Stage.was = was?.getString(OPEN_APP)
        viewModelScope.launch {
            TextSize.of(getApplication()).collect { chatScale = it }
        }
        // The service sends no news when a check of a copy comes back, so
        // Your devices is asked again while it is shown.
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(5_000)
                // So are the pages that say how much is kept where.
                val counts = screen == Screen.Devices || screen == Screen.Part(SettingsPart.STORAGE) || screen is Screen.Keeping
                if (counts && away == null) load()
                // Nor when a path to someone is checked: About them is asked again too.
                val about = (screen as? Screen.About)?.id ?: (screen as? Screen.Connection)?.id
                about?.let {
                    if (away == null && !it.group) {
                        loadReach(it.id)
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
                        bluetooth = bluetoothFrom(service.ask(Asks.Bluetooth())).bridged(BluetoothBridge.trouble)
                    } catch (_: ServiceError) {
                    } catch (_: java.io.IOException) {
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) { inCache.clean(System.currentTimeMillis()) }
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
        if (away != ALREADY_RUNNING && away?.startsWith("Cardinal cannot lock") != true) away = STARTING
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
                    else -> cannotLock(stopped) ?: STARTING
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

    fun recoveredFilesSeen() {
        recoveredSeen = true
        recoveredFiles = null
    }

    /** The new recovery words, which this device can no longer read, are written down (`recover-words-written`). */
    fun unreadableWordsWritten() = act { service.ask(Asks.RecoverWordsWritten()) }

    private companion object {
        /**
         * The person saw how many files a sudden stop cut short, since the
         * service last started; and how long that has been up, in seconds.
         * Kept beside the service, for as long, so by no window.
         */
        var recoveredSeen = false
        var upFor = 0L

        /** How often the program is asked again, counted in looks for the service, a second apart. */
        const val ASK_WHY_EVERY = 15

        /** So long after the last letter a draft is written down. */
        private const val DRAFT_PAUSE_MS = 2_000L

        // Where the person was, and its parts ([whereNow]).
        private const val WHERE = "where"
        private const val PAGE = "page"
        private const val DEVICES_FROM = "devices-from"
        private const val CAME_FROM = "came-from"
        private const val CAME_TO = "came-to"
        private const val FOLDER = "folder"
        private const val WRITING = "writing"
        private const val RENAMING = "renaming"
        private const val OPEN_APP = "open-app"
    }

    fun clearNote() {
        note = null
    }

    fun show(next: Screen) {
        if (Trial.ON && next == Screen.People) return show(Screen.Apps)
        // Leaving the page ends what it alone kept going: waiting for someone, and a code to come back with.
        stopLooking()
        if (next != screen) endHelp()
        val whose = { at: Screen -> (at as? Screen.About)?.id ?: (at as? Screen.Connection)?.id }
        if (whose(screen) != whose(next)) {
            reachNow = null
            neighbour = null
        }
        if (next !is Screen.Connection || next.id != offering) offering = null
        copySaid = null
        if ((next as? Screen.Chat)?.id != writing?.chat) writing = null
        if (next !is Screen.Add) invitationTyped = ""
        cameFrom = null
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

    /** Your devices, from another page than Settings, which Back leads to again. */
    fun showDevices(from: Screen) {
        devicesFrom = from
        show(Screen.Devices)
    }

    private var devicesFrom: Screen? = was?.page(DEVICES_FROM)

    /**
     * The page of the contact or group, or Chats, that a space of an
     * application or a shared folder was opened from, which Back leads to
     * from it (D384); none where it was opened under Apps or Files.
     */
    private var cameFrom by mutableStateOf(was?.page(CAME_FROM))

    /** The folder that was opened so. */
    private var cameTo = was?.getString(CAME_TO).orEmpty()

    /** [cameFrom], as the group is now where it moved on; none where whoever it is of is gone. */
    private fun from(): Screen? {
        val at = cameFrom ?: return null
        val id = (at as? Screen.Chat)?.id ?: (at as? Screen.About)?.id ?: return at
        // nothing is listed yet as the app comes back
        val now = if (people.isEmpty() || people.any { it.id == id }) id else movedTo(people, id) ?: return null
        return if (at is Screen.Chat) Screen.Chat(now) else Screen.About(now)
    }

    /** A page that something of a contact's can be opened from, and gone back to. */
    private fun here(): Screen? = screen.takeIf { it is Screen.Chat || it is Screen.About || it is Screen.People }

    /** Where Back leads to from a space of an application, in words. */
    fun outOfApp(): String = when (val at = from() ?: screen) {
        Screen.Apps -> "All apps"
        is Screen.OfApp -> at.name
        is Screen.AppsWith -> "Apps with ${people.firstOrNull { it.id == at.id }?.name ?: "them"}"
        is Screen.Chat -> people.firstOrNull { it.id == at.id }?.name
        is Screen.About -> people.firstOrNull { it.id == at.id }?.name
        else -> null
    } ?: "Chats"

    /** Out of a space of an application: to where it was opened from, or the page under it, which is on show then. */
    fun leaveApp() {
        if (from() != null) back()
    }

    /** The person goes on from the page of them all. */
    fun stayInApps() {
        cameFrom = null
    }

    fun back(): Boolean {
        val s = screen
        if (s == Screen.Files && path.isNotEmpty() && (path != cameTo || from() == null)) {
            up()
            return true
        }
        // nothing opens by itself later that was not waited for
        val stage = Stage.of(getApplication())
        if (s is AppsPlace && s != Screen.Apps && stage.waiting) {
            stage.close()
            return true
        }
        if (s == Screen.Apps && cameFrom != null) stage.close()
        val to = leadsBackTo(s) ?: return false
        if (s == Screen.Devices) devicesFrom = null
        show(to)
        return true
    }

    /** The page that Back leads to from [at]; null on Chats. */
    private fun leadsBackTo(at: Screen): Screen? = when (at) {
        Screen.People -> null
        is Screen.About -> Screen.Chat(at.id)
        is Screen.Connection -> Screen.About(at.id)
        is Screen.HelpBack -> at.from
        is Screen.Keeping -> at.from
        Screen.Devices -> devicesFrom ?: Screen.Settings
        Screen.Part(SettingsPart.DELETED), is Screen.OfProgram, is Screen.Things -> Screen.Part(SettingsPart.APPLICATIONS)
        is Screen.OfKind -> Screen.OfProgram(at.key)
        is Screen.OneThing -> Screen.Things(at.kind)
        is Screen.Part, Screen.Seen -> Screen.Settings
        Screen.Files, Screen.Apps -> from() ?: Screen.People
        is Screen.AppsWith -> Screen.About(at.id)
        is Screen.OfApp -> at.with?.let(Screen::AppsWith) ?: Screen.Apps
        is Screen.Chat, is Screen.Add, Screen.Settings, Screen.Review, Screen.ReachPeople, Screen.OtherDevices -> Screen.People
    }

    /** The page on show and those that Back leads to from it, each in turn: these keep their place. */
    fun wayBack(): List<Screen> {
        val way = mutableListOf<Screen>()
        var at: Screen? = screen
        while (at != null && at !in way) {
            way += at
            at = leadsBackTo(at)
        }
        return way
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val hello = service.ask(Asks.Hello())
            awayFrom(hello)?.let {
                away = it
                return
            }
            val status = service.ask(Asks.Status())
            // Back with guardians' help, the person is shown their new
            // words before anything else, though the phone is theirs again.
            // So is one coming back with a contact's help: until its answer is here, that page stays.
            if (status.identity == null || setup.afterRecovery || pending == COME_BACK) {
                // Nobody's phone yet, or nobody's any more.
                if (status.identity == null) drafts.clear()
                needsSetup = true
                away = null
                if (Trial.ON) return beSomeone()
                // A recovery under way on this phone goes on where it was.
                if (setup == SetupStep.Start && !resumed) {
                    resumed = true
                    takeUpRecovery()
                }
                // A code already on show (the window opened again) is shown again, with its
                // addresses, and followed; not one the person left here, nor a failure (D315, D317).
                val pairing = status.pairing
                if (setup == SetupStep.Start && pairingShownAgain(pairing, pairingLeft)) {
                    setup = pairingAgain(pairing!!)
                    followPairing()
                }
                return
            }
            needsSetup = false
            away = null
            // The person's log removed this device (D268, D287): it can only pair again.
            removedHere = status.removed
            phoneKeeps(status)
            metered = status.conditions.metered
            retention = status.retention
            sync = syncLine(status)
            notSaved = notSavedLine(status)
            counted = status.copies
            otherDevice = status.devices.size > 1
            thisDevice = status.devices.firstOrNull { it.this_ }?.name.orEmpty()
            full = fullOf(status.old, thisDevice, status.devices.filter { !it.this_ && !it.online }.map { it.name })
            if (full == null) fullSeen = false
            // Counted at the service's last start: said until seen, and again only after another.
            if (status.uptimeS < upFor) recoveredSeen = false
            upFor = status.uptimeS
            recoveredFiles = if (recoveredSeen) null else recoveredFilesLine(status.recoveredFiles)
            network = networkFrom(status.network)
            writesWait = writesWaitLine(status.writesWait)
            reviewsWaiting = reviewsWaitingLine(status.reviewsWaiting)
            secrets = secretsLine(status.secrets)
            lookForNewDevices(status)
            loadCall()
            val them = service.ask(Asks.Conversations()).conversations.map(::personFrom)
            loadMyPicture()
            val groups = service.ask(Asks.Groups())
            // Groups and people together, the most recent first.
            val made = groups.groups.map(::groupFrom)
            rejoin = groups.rejoin.orEmpty().map(::rejoinFrom)
            groupRoles = groupRolesFrom(groups)
            loadFromGroups(status.identity, groups)
            loadOtherDevices(status)
            // Groups made for a call are listed under Calls, and shown by
            // their members' names as this person names them.
            calls = loadCalls(groups, made, them)
            val shownAs = calls.associate { it.id to callShownName(it) }
            val theirs = made.map { g -> shownAs[g.id]?.let { g.copy(name = it) } ?: g }
            val before = people
            people = newestFirst(them + theirs, System.currentTimeMillis())
            lookAtRinging()
            // What contacts add of names: the same-name warning, Introduce as (D141, D143).
            runCatching { service.ask(Asks.Contacts()) }.getOrNull()?.let { c ->
                names = contactNames(c, people)
                // After a recovery: whom to reach again, and who is back in touch (step 6).
                toReach = toReach(c)
                reached = backInTouch(c)
            }
            // A program waits on its question: it is asked over whatever is shown.
            appQuestions = try {
                val asked = service.ask(Asks.AppQuestions()).questions.map(::appQuestionFrom)
                // One whose answer is under way stays on show until the reply.
                asked + appQuestions.filter { q -> answersGoing[q.id]?.doing != null && asked.none { it.id == q.id } }
            } catch (_: ServiceError) {
                emptyList()
            }
            callingBack?.let { id ->
                callingBack = null
                people.firstOrNull { it.id == id }?.let(::call)
            }
            // What waits above everything: groups offered, then someone new
            // who can see where the always-on device is, then introductions.
            val offers = offersWaiting(groups)
            // Someone refused was added to a group (D179), told until seen;
            // a group handed on is offered in the service's words.
            // Spaces this device or a member cannot read (D144, D145), asked
            // only where status counts notices (D276); whom to take out where it owns one.
            val notices = if ((status.lockedOutNotices ?: 0) > 0) {
                runCatching { service.ask(Asks.LockedOut()).notices.map { lockedOutNoticeCard(it) } }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            // A recovery of this person under way, on every device of theirs (D292), and a change
            // of their guardians another of their devices made (D305); Object on an admin device.
            val admin = status.devices.firstOrNull { it.this_ }?.power.let {
                it == null || it == Records.Device.POWER_ADMIN || it == Records.Device.POWER_ROOT
            }
            val alerts = runCatching {
                service.ask(Asks.Guardians()).let { g -> recoveryAlerts(g, admin) + changeAlerts(g, admin) }
            }.getOrDefault(emptyList())
            waiting = alerts + lockedOutCards(status.spaces) + notices + succeedWithoutCards(status.spaces) +
                listOfNotNull(stillSees) + groups.groups.mapNotNull(::refusedAddedFrom) +
                offers.map { handedOnFrom(it) ?: offerFrom(it) } + spacesOffered() + groups.groups.mapNotNull(::takeOnFrom) + spacesToTakeOn() +
                theirs.mapNotNull(::addedFrom) +
                service.ask(Asks.Introductions()).let { i ->
                    i.introductions.map(::introductionFrom) + i.requests.orEmpty().map(::requestFrom)
                }
            // A group on show that moved on is on show under its new id,
            // as it was: the same group.
            when (val s = screen) {
                is Screen.Chat -> movedTo(people, s.id)?.let {
                    writing = writing?.copy(chat = it)
                    screen = Screen.Chat(it)
                }
                is Screen.About -> movedTo(people, s.id)?.let { screen = Screen.About(it) }
                is Screen.HelpBack -> movedTo(people, s.id)?.let { screen = Screen.HelpBack(it) }
                is Screen.Keeping -> movedTo(people, s.id)?.let { screen = Screen.Keeping(it) }
                else -> {}
            }
            // One that is listed no more, as one handed on that this person has
            // not said they stay in, leaves no empty page: what is asked of it is on Chats.
            val on = when (val s = screen) {
                is Screen.Chat -> s.id
                is Screen.About -> s.id
                else -> null
            }
            if (on != null && groupGone(before, people, on)) show(Screen.People)
            // Nor does one that came back with the app, whoever it is of.
            val of = (screen as? Screen.Connection)?.id ?: (screen as? Screen.Keeping)?.id ?: on
            if (cameBack && of != null && people.none { it.id == of } && movedTo(people, of) == null) show(Screen.People)
            if (before.isNotEmpty() || people.isNotEmpty()) drafts.only(people)
            when (val s = screen) {
                is Screen.Chat -> {
                    loadChat(s.id)
                    if (!s.id.group) loadHostings()
                }
                is Screen.About -> if (s.id.group) {
                    loadMembers(s.id)
                } else {
                    loadReach(s.id.id)
                    loadHostings()
                }
                is Screen.Connection -> {
                    loadReach(s.id.id)
                    loadHostings()
                }
                Screen.People -> {
                    loadKept()
                    loadHostings()
                }
                is Screen.Keeping -> loadHostings()
                is Screen.Add, is Screen.HelpBack -> {}
                Screen.Files -> {
                    val reply = try {
                        service.ask(Asks.Files(path = path))
                    } catch (e: ServiceError) {
                        // The folder that came back with the app may be gone since.
                        if (!cameBack || path.isEmpty()) throw e
                        path = ""
                        service.ask(Asks.Files(path = path))
                    }
                    files = reply.files.map(::fileFrom)
                    place = placeFrom(reply.place)
                }
                Screen.ReachPeople, Screen.OtherDevices, is AppsPlace -> {}
                Screen.Seen -> seen = service.ask(Asks.Contacts(seen = true)).contacts.map { seenShown(it) }
                Screen.Review -> {
                    val journals = status.spaces.filter { it.kind == "journal" }.map { Id(it.id) }
                    review = service.ask(Asks.Review()).spaces.map { r ->
                        reviewShown(r, journal = journals.any { j -> Id(r.space).startsWith(j) })
                    }
                }
                Screen.Devices -> {
                    myName = service.ask(Asks.Me()).name
                    devices = status.devices.map(::deviceFrom)
                    // Under no heading here, it is said only of what was counted, or where there is nothing else.
                    val counted = enoughOf(status.copies, status.devices.size > 1).says.takeIf { it != NOT_COUNTED && it != NOTHING_LARGE }
                    copies = (listOfNotNull(counted) + holderLines(status)).joinToString("\n")
                    loadGuardians()
                }
                is AllowedPage -> {
                    loadDeleted((status.reviewsWaiting ?: 0) > 0)
                    loadAllowed()
                }
                Screen.Settings, is Screen.Part -> {
                    myName = service.ask(Asks.Me()).name
                    if (showsGuardians(s)) loadGuardians()
                    sleepAllowed = sleepAllowedNow()
                    fullScreenAllowed = fullScreenAllowedNow()
                    ringOff = CardinalService.ringOff(getApplication())
                    quietMessages = Notices.quiet(getApplication())
                    loadHostings()
                    routers = routersFrom(status.router)
                    bluetooth = try {
                        bluetoothFrom(service.ask(Asks.Bluetooth()))
                    } catch (_: ServiceError) {
                        bluetoothFrom(status.bluetooth)
                    }.bridged(BluetoothBridge.trouble)
                    // A service that cannot turn them off shows nothing to turn off.
                    readMarkers = try {
                        readMarkersFrom(service.ask(Asks.ReadMarkers()))
                    } catch (_: ServiceError) {
                        null
                    }
                    keepOld = status.old.keep
                    if (s == Screen.Part(SettingsPart.STORAGE) && wanting?.isActive != true) {
                        wanted = try {
                            wantedFrom(service.ask(Asks.Copies()))
                        } catch (_: ServiceError) {
                            null
                        }
                    }
                    if (s == Screen.Part(SettingsPart.DELETED) || s == Screen.Part(SettingsPart.APPLICATIONS)) {
                        loadDeleted((status.reviewsWaiting ?: 0) > 0)
                        loadAllowed()
                    }
                    // A service that cannot count them shows no figures.
                    usage = try {
                        service.ask(Asks.SpaceUsage()).spaces.map(::usageFrom)
                    } catch (_: ServiceError) {
                        null
                    }
                }
            }
            cameBack = false
        } catch (_: java.io.IOException) {
            away = STARTING
        } catch (e: ServiceError) {
            note = e.message
        }
    }

    /** The last call that ended, as first seen: null until the first look. */
    private var endedSeen: Id? = null

    /** A ring brought the window up, and its call is not looked up yet. */
    var ringComing by mutableStateOf(false)
        private set

    /**
     * A ring brought the window up: its call is asked for at once, before
     * all else a window opening asks. One over by then leaves none.
     */
    fun ringHere() {
        ringComing = true
        viewModelScope.launch {
            try {
                loadCall()
            } catch (_: java.io.IOException) {
            } catch (_: ServiceError) {
            } finally {
                ringComing = false
            }
        }
    }

    private suspend fun loadCall() {
        val reply = service.ask(Asks.Call())
        val call = reply.call?.let(::callNowFrom)
        // A call this person made that met someone busy says so; any other
        // ending is plain to see. Not one that ended before the app looked.
        val ended = callEndFrom(reply.ended)
        val endedId = ended?.id ?: Id.NONE
        val before = endedSeen
        endedSeen = endedId
        if (before != null && before != endedId && ended?.how == Records.CallEnded.HOW_BUSY) {
            note = "${ended.name} is on another call."
        }
        val talk = call?.state in setOf(Records.Call.STATE_LIVE, Records.Call.STATE_CALLING)
        if (talk != inCall) {
            inCall = talk
            talking(talk)
        }
        if (call == null) {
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
        callName = call.name
        val id = call.id
        // Each call asks afresh.
        if (id != callId) {
            videoShown = false
            answering = false
            cameras = null
            camerasSaid = false
            sharing = emptyList()
        }
        callId = id
        callPicture = call.picture
        callState = call.state
        callSeconds = call.seconds
        callInGroup = call.inGroup
        callWho = call.who
        callGroup = call.group
        callPeople = call.people
        callVoices = call.voices.takeIf { it != callVoices } ?: callVoices
        groupCallFrom(call)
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
                val video = videoHere && (callInGroup || call.offersVideo)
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
            if (!callInGroup) callVideo?.theyTake = call.theyTakeVideo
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

    /**
     * Whether a call would ring here, from when there is someone who can
     * call: before the first call, since one that does not ring is the one
     * that shows it. The phone is asked once to let Cardinal ring while it
     * sleeps, where it does not yet, and not while a call is on.
     */
    private fun lookAtRinging() {
        ringOff = CardinalService.ringOff(getApplication())
        if (ringOff == null && ringOffAside != null) ringOffAside(null)
        if (screen !is Screen.People || callId != null || trusted().isEmpty()) return
        val asked = askedSleep()
        if (asked.exists()) return
        runCatching { asked.createNewFile() }
        if (!sleepAllowedNow()) askSleep = true
    }

    /** Not now, on the line that says a call will not ring; or, with null, it rings again. */
    fun ringOffAside(off: RingOff?) {
        asidePrefs(getApplication()).edit().putString(RING_OFF_ASIDE, off?.name).apply()
        ringOffAside = off?.name
    }

    private fun asidePrefs(app: Application) = app.getSharedPreferences("aside", 0)

    /** The one-time question is answered, or put aside. */
    fun sleepAsked() {
        askSleep = false
    }

    /** Whether a person can be reached now, as `contact-status` says. */
    private suspend fun loadReach(id: Id) {
        try {
            val s = service.ask(Asks.ContactStatus(who = id.ref))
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
            hostingsFrom(service.ask(Asks.Hosting()))
        } catch (e: ServiceError) {
            // What was shown stays through a passing error; nothing is shown
            // by a service that has no such request.
            android.util.Log.i("Cardinal", "hosting: ${e.message}")
            if (hostings == null || e.message.orEmpty().contains("unknown", ignoreCase = true)) null else hostings
        } catch (_: java.io.IOException) {
            hostings
        }
        storing = try {
            service.ask(Asks.Storing())
        } catch (e: ServiceError) {
            if (e.message.orEmpty().contains("unknown", ignoreCase = true)) null else storing
        } catch (_: java.io.IOException) {
            storing
        }
    }

    /**
     * Offers to keep a copy of [who]'s things on [devices], up to [bytes] on
     * each, or changes what stands, which needs no new yes. [done] once the
     * service took it: what was typed stays where it did not.
     */
    fun storeOffer(who: Id, name: String, devices: List<String>, bytes: Long, changing: Boolean, done: () -> Unit) =
        waiting("store-offer $who") {
            service.ask(Asks.StoreOffer(who = who.ref, devices = devices.ifEmpty { null }, bytes = bytes))
            note = copyOffered(name, changing)
            done()
        }

    fun storeAccept(who: Id, name: String) = waiting("store-accept $who") {
        service.ask(Asks.StoreAccept(who = who.ref))
        note = copyAccepted(name)
    }

    /** Declines an offer to keep a copy of this person's things. */
    fun storeDecline(who: Id, name: String) = waiting("store-decline $who") {
        service.ask(Asks.StoreEnd(who = who.ref, mine = false))
        note = copyDeclined(name)
    }

    /** Ends keeping a copy, one way; with [delete], what this device keeps for them goes now. */
    fun storeEnd(who: Id, name: String, mine: Boolean, delete: Boolean) = waiting("store-end $who") {
        val r = service.ask(Asks.StoreEnd(who = who.ref, mine = mine, delete = delete.takeIf { it }))
        note = copyStopped(name, mine, r.deleted)
    }

    /** A number pressed, not yet sent: the person going from 2 to 5 says 5, not each on the way. */
    private var wanting: kotlinx.coroutines.Job? = null

    /** How many copies the person wants, and how many of them with other people. */
    fun wantCopies(copies: Long, away: Long) {
        val now = wanted ?: return
        wanting?.cancel()
        val was = wantedSaid ?: now
        wantedSaid = was
        wanted = Wanted(copies, away, now.copiesChosen && copies == now.copies, now.awayChosen && away == now.away)
        // Not with the page: a number pressed just before it is left is meant too.
        wanting = afterwards.launch {
            delay(WANT_SETTLED_MS)
            // Only what differs from what stood, so that a number Cardinal chose stays its own.
            want(Asks.Copies(copies = copies.takeIf { it != was.copies }, away = away.takeIf { it != was.away }))
        }
    }

    /** What the service last said, while what is on show is ahead of it. */
    private var wantedSaid: Wanted? = null

    /** Leaves both numbers to Cardinal again. */
    fun letCardinalChoose() {
        wanting?.cancel()
        wanting = afterwards.launch { want(Asks.Copies(unset = true)) }
    }

    private suspend fun want(ask: Asks.Copies) {
        failed = failed - HOW_MANY
        try {
            wanted = wantedFrom(service.ask(ask))
        } catch (e: ServiceError) {
            wanted = wantedSaid
            failed = failed + (HOW_MANY to e.message.orEmpty())
        } catch (_: java.io.IOException) {
            wanted = wantedSaid
        }
        wantedSaid = null
        wanting = null
        refresh()
    }

    /** Looks once more for what a full device can let go of (`free-space`): nothing that has no other copy. */
    fun lookAgain() = waiting(LOOK_AGAIN) {
        copySaid = lookedAgain(service.ask(Asks.FreeSpace()))
    }

    /** Whom to ask to keep a copy: those not doing it, the ones who keep the person's messages first: they have a device that is always on. */
    fun whoCouldKeep(): List<Person> = trusted()
        .filter { p -> storing?.let { standing(it, p.id.id, false) } == null }
        .sortedBy { hostings?.theirsOf(it.id.id)?.accepted != true }

    /** The conversation with [person], the words to ask with in its field, to send or change. Nothing is sent here. */
    fun askToKeep(person: Person) {
        keepDraft(person.id, putBefore(ASK_MESSAGE, draftOf(person.id)))
        show(Screen.Chat(person.id))
    }

    /**
     * Offers to host [who] on [devices], or, where an offer stands, sets its
     * quota: [envelopes] and [relayMb] where given, the service's own otherwise.
     */
    fun hostOffer(who: Id, devices: List<String>, envelopes: Long?, relayMb: Long?) = act {
        val said = service.ask(Asks.HostOffer(who = who.ref, devices = devices.ifEmpty { null }, envelopes = envelopes, relayMb = relayMb))
        said.sees.ifEmpty { null }?.let { hostSaid = hostSaid.filterKeys { k -> !sameWho(k, who) } + (who to it) }
    }

    /**
     * What an offer's devices together see, as `host-offer` said it, by the
     * id offered to: shown with the offer.
     */
    var hostSaid by mutableStateOf(mapOf<Id, String>())
        private set

    /** Whose Connection shows the devices to offer to keep their messages on: opened from Details. */
    var offering by mutableStateOf<ConversationId?>(null)

    /** Says yes to a contact's offer to host this person. */
    fun hostAccept(who: Id) = waiting("accept $who") {
        service.ask(Asks.HostAccept(who = who.ref))
    }

    /** Ends a hosting on either side, or declines or withdraws an offer. */
    fun hostEnd(who: Id, what: String = "end") = waiting("$what $who") {
        service.ask(Asks.HostEnd(who = who.ref))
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
                failed = failed + (what to "Cardinal Contact isn't running.")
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
        act {
            val group = person.id.groupRef
            service.ask(
                Asks.CallStart(
                    who = person.id.whoRef,
                    group = group,
                    formatNames = if (group == null) taking(videoHere) else null,
                ),
            )
        }
    }

    /**
     * Answers, with voice alone: between two nothing of the other's video is
     * sent here until this person says Show video (`basics/video.md`,
     * Turning it off), which answers again.
     */
    fun answer() = answering(null, shown = false)

    /**
     * An answer: on a call between two, with what [taking] says it takes,
     * video where asked and this phone can do it; joining the group and
     * the person's answer about their hosts where given.
     */
    private fun answerWith(group: Boolean, video: Boolean, join: Boolean? = null, reach: Boolean? = null) =
        Asks.CallAnswer(formatNames = if (!group) taking(video && videoHere) else null, join = join, reach = reach)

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
                service.ask(answerWith(group = false, video = on))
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
                note = "Cardinal Contact is not running"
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
    private fun camerasFrom(call: CallNow) {
        if (!call.camerasSaid && cameras == null) return
        val c = cameras ?: Cameras().also { cameras = it }
        c.update(call.camerasOn, cameraOn)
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
        service.ask(Asks.CallEnd())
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

    private suspend fun loadChat(id: ConversationId) {
        var newest: List<Records.ConversationPart>? = null
        val (all, more) = messagesBack(id, pagesBack) { a -> service.ask(a).also { if (newest == null) newest = it.parts.orEmpty() } }
        parts = partDividers(newest.orEmpty())
        val gone = Copies.gone(messages, all, whole = !more)
        messages = all
        earlier = more
        if (gone.isNotEmpty()) withContext(Dispatchers.IO) { inCache.forget(id, gone) }
        if (id.group) {
            loadMembers(id)
        } else {
            val contacts = service.ask(Asks.Contacts())
            val (how, back, cannotRead) = contactLines(contacts, id, people)
            contacts.contacts.firstOrNull { it.identity.contentEquals(id.id.bytes) }.let { c ->
                chatSuite = c?.suite
                chatMoveTo = c?.moveTo
            }
            metRemoved = metRemovedFrom(contacts, id, people)
            met = how
            recovered = back
            unreadable = cannotRead
        }
        val unread = people.firstOrNull { it.id == id }?.unread ?: 0
        if (unread > 0 && seeing(id)) {
            service.ask(Asks.MarkRead(who = id.whoRef, group = id.groupRef))
        }
    }

    /**
     * Who is in a group. The service goes on listing someone who has left,
     * and says so of them: they are not among its members, and are named
     * beneath them.
     */
    private suspend fun loadMembers(id: ConversationId) {
        val all = service.ask(Asks.GroupMembers(group = id.groupRef)).members.map(::memberFrom)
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
        val from = here()
        // A told card goes at the person's OK, and sends nothing.
        if (about in told) {
            told = told - about
            return@act
        }
        if (about.refusing) stillSees = null
        for (r in answer.requests) {
            try {
                val reply = service.ask(r.ask!!)
                tellIfWaiting(reply, r.group)
                if (reply is Records.Replies.AppJoin) Id(reply.space).let { openSpace(it.hex, onItsWay(reply.name, sharedBy[it]), from) }
                (r.ask as? Asks.AppTakeOn)?.let { note = tookOnLine(about.subject ?: "it", it.yes == true) }
                if (reply is Records.Replies.Refresh) note = letInLine(about.subject ?: "it", reply.leftOut)
            } catch (e: ServiceError) {
                note = e.message
            }
        }
    }

    /** Who shared each space offered, for what is said until it is here. */
    private var sharedBy = emptyMap<Id, String>()

    /** The spaces of applications offered to this person, each a card with its answers. */
    private suspend fun spacesOffered(): List<Waiting> = try {
        val offers = service.ask(Asks.AppOffers()).offers.map(::spaceOfferFrom)
        sharedBy = sharedBy + offers.associate { it.space to it.from }
        if (offers.isEmpty()) {
            emptyList()
        } else {
            offers.map { spaceOfferCard(it, alwaysOnAt) }
        }
    } catch (_: ServiceError) {
        emptyList()
    }

    /** The spaces of applications whose owners ask this person to look after them, each a card. */
    private suspend fun spacesToTakeOn(): List<Waiting> = try {
        service.ask(Asks.AppTaken()).taken.mapNotNull(::spaceTakeOnFrom)
    } catch (_: ServiceError) {
        emptyList()
    }

    /** Opens a space of an application, at once or as it arrives, with [until] said for as long. Back leads to [from] again. */
    fun openSpace(space: String, until: String, from: Screen? = here()) {
        show(Screen.Apps)
        cameFrom = from
        Stage.of(getApplication()).go(space, until)
    }

    /** What is shared with a contact, whatever was open before. */
    fun showAppsWith(id: ConversationId) {
        Stage.of(getApplication()).close()
        show(Screen.AppsWith(id))
    }

    /** Says, where the service answered that a yes waits for the always-on device, that it does. */
    private fun tellIfWaiting(reply: Typed, group: Id?) {
        val name = people.firstOrNull { it.group == group }?.name ?: "this group"
        waitsFor(reply, name)?.let { note = it }
    }

    /**
     * Finds the always-on devices that are new since this window last
     * looked. The service says nothing of one being new, and shares it by
     * itself only where everyone else is the person's contact (D75): the window asks once, when it is set up. A window
     * that has never looked notes what is there and asks about none of it.
     */
    private suspend fun lookForNewDevices(status: Records.Replies.Status) {
        // Noted by the hosts' static keys in hex: those noted under "always-on:"
        // were the recovery sheet's text, which no key now matches, so that a
        // window that had looked looks afresh, as for the first time.
        whose = "always-on-key:" + status.identity?.let(::Id)?.hex.orEmpty()
        // Whatever the service says against listing them, the rest is still drawn.
        val now = try {
            alwaysOnFrom(service.ask(Asks.RecoverySheet()))
        } catch (_: ServiceError) {
            return
        }
        haveAlwaysOn = now.isNotEmpty()
        alwaysOnAt = now.flatMap { it.addresses }.distinct()
        val prefs = getApplication<Application>().getSharedPreferences("cardinal", 0)
        val seen = prefs.getStringSet(whose, null)
        if (seen == null) prefs.edit().putStringSet(whose, now.map { it.key.hex }.toSet()).apply()
        newDevices = newAlwaysOn(seen?.mapNotNull(Id::ofHex)?.toSet(), now)
    }

    /**
     * The person's answer about an always-on device that was new: it is
     * shared with the groups they ticked, and stops where they unticked one
     * it named itself in; and it is new no longer.
     */
    fun shareNewDevice(device: AlwaysOn, changes: List<Pair<Person, Boolean>>) = act {
        val prefs = getApplication<Application>().getSharedPreferences("cardinal", 0)
        val seen = prefs.getStringSet(whose, emptySet()).orEmpty()
        prefs.edit().putStringSet(whose, seen + device.key.hex).apply()
        newDevices = newDevices.filter { it.key != device.key }
        for ((g, share) in changes) {
            try {
                val reply = service.ask(Asks.GroupReach(group = g.id.groupRef, share = share))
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
    fun shareHere(id: ConversationId, share: Boolean) = act {
        val reply = service.ask(Asks.GroupReach(group = id.groupRef, share = share))
        tellIfWaiting(reply, id.id)
    }

    /** The people this person may put in a group or introduce: those they trust. */
    fun trusted(but: Set<String> = emptySet()): List<Person> =
        people.filter { !it.isGroup && it.trusted && it.name !in but }

    /** The members of each call group, as last asked, by group: with what they were asked for. */
    private val callMembersSeen = mutableMapOf<Id, Pair<String, List<Member>>>()

    /**
     * The groups made for a call, joined or offered, each with its members
     * as `group-members` names them, asked again only where how many are
     * in it, or this person's names for their contacts, changed. An offered
     * group that has not opened yet has none to give: it is shown by the
     * name it holds.
     */
    private suspend fun loadCalls(groups: Records.Replies.Groups, made: List<Person>, them: List<Person>): List<CallGroup> {
        val out = mutableListOf<CallGroup>()
        for ((g, asked) in callGroupsFrom(groups, made, them)) {
            out += g
            membersOf(g.group, asked)
        }
        callMembersSeen.keys.retainAll(out.map { it.group }.toSet())
        return callsInOrder(out)
    }

    private suspend fun membersOf(group: Id, asked: String?): List<Member> {
        if (asked != null) callMembersSeen[group]?.takeIf { it.first == asked }?.let { return it.second }
        val all = try {
            service.ask(Asks.GroupMembers(group = group.ref)).members.map(::memberFrom)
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
    private suspend fun callGroupOf(chosen: List<Person>): Id {
        val joined = calls.filter { !it.offered }.map { it to membersOf(it.group, null) }
        findCallGroup(joined, chosen.map { it.id.id }.toSet())?.let { return it.group }
        val mine = service.ask(Asks.Me()).name
        val made = service.ask(
            Asks.GroupCreate(name = callGroupName(mine, chosen.map(::suggestedName)), people = chosen.map { it.id.ref }, forCall = true),
        )
        return Id(made.group)
    }

    /** The contacts picked by what this person calls them. */
    private fun picked(who: List<String>): List<Person> = who.mapNotNull { n -> trusted().firstOrNull { it.name == n } }

    /**
     * New group call: two or more contacts, called in the call group of
     * exactly them and this person, which is made where there is none.
     */
    fun newGroupCall(who: List<String>) = act {
        val chosen = picked(who)
        if (chosen.size < 2) return@act
        val g = callGroupOf(chosen)
        service.ask(Asks.CallStart(group = g.ref))
    }

    /** Calls a group again, from its row under Calls. */
    fun callAgain(g: CallGroup) = act {
        service.ask(Asks.CallStart(group = g.group.ref))
    }

    /**
     * Add people, on a call between two, once the person said yes to what
     * it does: the call group of everyone is found or made, this call ends,
     * and the group is rung, the one on this call too.
     */
    fun widenCall(who: List<String>) = act {
        val with = callWho ?: return@act
        val other = people.firstOrNull { !it.isGroup && sameWho(with, it.id.id) } ?: return@act
        val chosen = listOf(other) + picked(who).filter { it.id != other.id }
        val g = callGroupOf(chosen)
        service.ask(Asks.CallEnd())
        service.ask(Asks.CallStart(group = g.ref))
    }

    /**
     * Add people, on a group call: they are added to the group, which is
     * offered to them, and rung into this call, and nobody else is.
     */
    fun addToCall(who: List<String>) = act {
        val g = callGroup ?: return@act
        val chosen = picked(who)
        if (chosen.isEmpty()) return@act
        service.ask(Asks.GroupAdd(group = g.ref, people = chosen.map { it.id.ref }))
        service.ask(Asks.CallStart(group = g.ref, ring = chosen.map { it.id.ref }))
        callMembersFor = null
    }

    /** Ring, beside a member who is not on the call: rings them into it. */
    fun ringMember(m: Member) = act {
        val g = callGroup ?: return@act
        service.ask(Asks.CallStart(group = g.ref, ring = listOf(m.id.ref)))
        note = "Ringing ${m.name}"
    }

    /** Keep this group: the call group becomes an ordinary one, for everyone, under [name]. */
    fun keepGroup(id: ConversationId, name: String) = act {
        service.ask(Asks.GroupSet(group = id.groupRef, name = name.trim().ifEmpty { null }, forCall = false))
        note = keptLine(name.trim())
    }

    /** The name a call group holds, to keep it under. */
    fun storedName(id: ConversationId): String = calls.firstOrNull { it.id == id }?.stored.orEmpty()

    /** Whether the group with this conversation id is one made for a call. */
    fun isCallGroup(id: ConversationId) = calls.any { it.id == id }

    /** This person's role in a group, as `groups` says it. */
    fun roleIn(group: Id?): String = group?.let { groupRoles[it] }.orEmpty()

    /** The ringing call in a group: what its screen says. Null otherwise. */
    var ring by mutableStateOf<Ring?>(null)
        private set

    /** Who looks after the group the call is in, by this person's names: owner first. */
    var callAdmins by mutableStateOf(emptyList<String>())
        private set

    /** The members of the group the call is in, this person left out, for its list of people. */
    var callMembers by mutableStateOf(emptyList<Member>())
        private set

    /** The identities heard on the group call. */
    var onTheCall by mutableStateOf(emptySet<Id>())
        private set

    /** The call group's members were asked for this call; asked again for each new call, and while the list is open. */
    private var callMembersFor: Id? = null

    /** The list of people on a group call is open: its members are asked each time the call is. */
    var callPeopleOpen by mutableStateOf(false)

    /** The call's sheet on show: picking people to add, what adding does, the people in the group. */
    var callSheet by mutableStateOf(CallSheet.NONE)

    /** Those picked to add to the call, by what this person calls them. */
    var callPicked by mutableStateOf(emptyList<String>())

    /** What a group call says of itself: who rang, who looks after it, whether answering joins it. */
    private suspend fun groupCallFrom(call: CallNow?) {
        val g = call?.group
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
        val id = call.id
        if (callMembersFor != id || callPeopleOpen) {
            val all = membersOf(g, null)
            if (all.isNotEmpty()) {
                callMembers = all.filter { !it.you && !it.left && !it.takenOut }
                callMembersFor = id
            }
        }
        onTheCall = call.onTheCall
        // This person among them is "you", as on the Linux client.
        callAdmins = call.admins
        // A call group is shown by its members, as everywhere.
        if (call.forCall && callMembers.isNotEmpty()) {
            callGroupShown(callMembers)?.let { callName = it }
        }
        if (callState != "ringing") {
            ring = null
            return
        }
        // Never this person: then the group is said, not a guess.
        ring = Ring(
            shown = callName.orEmpty(),
            caller = call.callerName,
            others = callMembers.filter { it.id != call.callerId }.map { it.name },
            admins = callAdmins,
            joins = call.joins,
            reach = call.reach,
            callerPicture = call.callerPicture,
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
        val ringing = service.ask(Asks.Call()).call?.let(::callNowFrom)
        val joins = shown && ring?.joins == true && ringing?.joins == true
        service.ask(answerWith(ringing?.inGroup == true, video = false, join = if (joins) true else null, reach = reach))
    }

    fun newGroup(name: String, who: List<String>, share: Boolean? = null) = act {
        // People by id, never by a name another may share (D141); the
        // person's answer about their always-on device, where they have one
        // (D182): left out, it is a no.
        val made = service.ask(
            Asks.GroupCreate(name = name.trim(), people = peopleRefs(people, who), reach = if (haveAlwaysOn) share == true else null),
        )
        refresh()
        show(Screen.Chat(ConversationId.of(Id(made.group))))
    }

    fun addPeople(id: ConversationId, who: List<String>) = act {
        service.ask(Asks.GroupAdd(group = id.groupRef, people = peopleRefs(people, who)))
    }

    /**
     * Takes someone out of a group: its owner's, and the group moves on
     * without them. The page follows it to its new id when it is listed.
     */
    /** Messages of the person's own marked [NOT_ME] in their conversation (D281), each to its conversation. */
    var notMe by mutableStateOf(emptyMap<Id, ConversationId>())
        private set

    fun markNotMe(m: Id, chat: ConversationId, on: Boolean) {
        notMe = if (on) notMe + (m to chat) else notMe - m
    }

    /** What is ticked as not them in the review: held here, so that leaving the page to look at a conversation loses none. */
    private var ticked by mutableStateOf(emptySet<Id>())

    fun markInReview(id: Id, on: Boolean) {
        ticked = if (on) ticked + id else ticked - id
    }

    /** Of what the review shows of a space, what is ticked as not them. */
    fun markedIn(r: ReviewShown): Set<Id> = (r.changes + r.latest).map { it.first }.filterTo(mutableSetOf()) { it in ticked }

    /** What keeping a space leaves out: what is ticked in the review, and what is marked in its conversation. */
    fun leftOut(r: ReviewShown): List<Id> = notMeMarked(r.chat, notMe, (r.changes + r.latest).map { it.first }.filter { it in ticked })

    /** `review-keep` of a space, leaving out what they marked [NOT_ME] and after; the marks are let go once it is kept. */
    private suspend fun keep(r: ReviewShown, leftOut: List<Id>) {
        service.ask(reviewKeep(r.space, leftOut))
        ticked = ticked - leftOut.toSet()
        notMe = notMe.filterValues { it != r.chat }
        notKept = notKept - r.space
    }

    /** Keeps what was the person's in a space of the review. */
    fun keepReviewed(r: ReviewShown, notMe: List<Id>) = act {
        keep(r, notMe)
        note = reviewKeptLine(r.name, notMe.size)
    }

    /** Of [keepEverything]: each space that could not be kept, and why. */
    var notKept by mutableStateOf(emptyMap<Id, String>())
        private set

    /** Keeps each of [all] as its own button would (D374); one that fails holds up no other, and the review says which is left. */
    fun keepEverything(all: List<ReviewShown>) = act {
        val failed = mutableMapOf<Id, String>()
        for (r in all) {
            try {
                keep(r, leftOut(r))
            } catch (e: ServiceError) {
                failed[r.space] = e.message.orEmpty()
            }
        }
        // Kept on another device meanwhile, it is refused here and waits no more.
        if (failed.isNotEmpty()) {
            val left = service.ask(Asks.Review()).spaces.map { Id(it.space) }
            failed.keys.retainAll(left.toSet())
        }
        notKept = failed
        note = everythingKeptLine(all.size - failed.size, failed.size)
    }

    /**
     * Removes one of the person's devices, as [gone] says it went
     * (`remove-device`); where the service needs the recovery words (error
     * 5), says so and waits for them ([removing]). What it added that
     * stays, and whom the person guards that it held, are told after. A
     * removal that takes longer than half a second says that it goes on
     * ([removingNow]).
     */
    fun removeDevice(d: Device, gone: Gone, words: String? = null) = act {
        val says = viewModelScope.launch {
            delay(500)
            removingNow = d.name to gone
        }
        try {
            val r = service.ask(Asks.RemoveDevice(who = d.key.ref, lost = gone.lost, words = words?.trim()?.ifEmpty { null }))
            removing = null
            val guarding = runCatching { service.ask(Asks.Guarding()) }.getOrNull()
            val held = guarding?.takeIf { gone == Gone.Unused }?.let { stillHeldLine(r.name, it) }
            removed = removedLines(r, gone.lost) { roleIn(it) == "owner" } + listOfNotNull(held)
            guarding?.let(::lostHeldLine)?.let { line ->
                if (told.none { it.line == line }) told = told + toldCard(line)
            }
        } catch (e: ServiceError) {
            if (e.status == Records.STATUS_NEEDS_WORDS) removing = Removing(d, gone, removeWordsSays(e.message.orEmpty()))
            else throw e
        } finally {
            says.cancel()
            removingNow = null
        }
    }

    /** The device whose removal goes on, by name, and how it went, while it takes long enough to say so. */
    var removingNow by mutableStateOf<Pair<String, Gone>?>(null)
        private set

    /**
     * Remove… on a device: first what removing it would leave, as the
     * service previews it (`remove-device` `preview`, D305), then the
     * dialog that asks ([removalAsked]). A refusal as the removal would be
     * is said in place of the dialog; a preview the service does not give
     * (the words needed, or any other refusal) leaves the dialog without it.
     */
    fun askRemoval(d: Device) = viewModelScope.launch {
        removalAsked = try {
            // As lost: only then does the service say what becomes of the group changes it made (D334), and nothing else differs.
            val said = service.ask(Asks.RemoveDevice(who = d.key.ref, lost = true, preview = true))
            RemovalAsked(d, removeDeviceBody(d.name, said) { roleIn(it) == "owner" }, ifSomebody(said))
        } catch (e: ServiceError) {
            previewTaken(e)?.let { note = it; null } ?: RemovalAsked(d, removeDeviceBody(d.name, null), emptyList())
        } catch (_: java.io.IOException) {
            note = "Cardinal Contact is not running"
            null
        }
    }

    /**
     * The dialog that asks before a removal: the device, what the service's
     * preview said it leaves, and what becomes of its group changes if
     * somebody else might have used it; [lost], once the person said it was
     * lost, asks whether somebody could have (D374).
     */
    data class RemovalAsked(val device: Device, val says: List<String>, val ifSomebody: List<String>, val lost: Boolean = false)

    var removalAsked by mutableStateOf<RemovalAsked?>(null)

    /** A removal waiting for the person's recovery words: the device, how it went, and what the service said. */
    data class Removing(val device: Device, val gone: Gone, val said: String)

    var removing by mutableStateOf<Removing?>(null)

    /** What a removal said, until the person's OK. */
    var removed by mutableStateOf<List<String>?>(null)

    /** Asks a member to take the group on, or withdraws the ask (D293), by their id. */
    fun handOn(id: ConversationId, who: Id, ask: Boolean) = act {
        service.ask(Asks.GroupHandOn(group = id.groupRef, who = who.ref, ask = ask))
    }

    /** Whether the person's devices make the introductions people in the group ask for unasked (D167). */
    fun introduceUnasked(id: ConversationId, on: Boolean) = act {
        service.ask(Asks.GroupSet(group = id.groupRef, introduceUnasked = on))
    }

    /** Starts the group fresh (D294); the conversation follows it, as any move. */
    fun startFresh(id: ConversationId, group: String) = act {
        service.ask(Asks.GroupStartFresh(group = id.groupRef))
        note = startedFreshLine(group)
    }

    /** Puts aside, on this device, the note of whom a move left out of the group (D305). */
    fun notAddedSeen(id: ConversationId) = act {
        service.ask(notAddedSeenAsk(id))
    }

    /** Adds again someone added just as the group moved on (D295), by id. */
    fun addAgain(id: ConversationId, who: Pair<String, Id?>) = act {
        service.ask(Asks.GroupAdd(group = id.groupRef, people = listOf(who.second?.ref ?: Ref.Typed(who.first))))
    }

    /** Takes out of a group a member who can no longer be trusted, by their id: never by a name another may share. */
    fun takeOutFrozen(id: ConversationId, group: String, f: FrozenShown) = act {
        service.ask(Asks.GroupRemove(group = id.groupRef, who = Ref.Id(f.id.bytes)))
        note = takenOutLine(f.name, group)
    }

    fun takeOutOfGroup(id: ConversationId, group: String, who: String, whoId: Id? = null) = act {
        // By the member's id, never by a name another may share (D283, D288).
        service.ask(Asks.GroupRemove(group = id.groupRef, who = whoId?.ref ?: Ref.Typed(who)))
        note = takenOutLine(who, group)
    }

    /** Gives someone another role in a group; a lower one moves the group on, as taking someone out does. */
    fun changeRole(id: ConversationId, group: String, who: String, role: String, whoId: Id? = null) = act {
        service.ask(Asks.GroupRole(group = id.groupRef, who = whoId?.ref ?: Ref.Typed(who), role = role))
        note = roleChangedLine(who, role, group)
    }

    /** Posts again what this device held back from a group that moved on. */
    fun postAgain(id: ConversationId) = act {
        service.ask(Asks.GroupPostAgain(group = id.groupRef))
    }

    /** The person has seen how a group moved on: the note of it goes. */
    fun movedSeen(id: ConversationId) = act {
        service.ask(Asks.GroupMovedSeen(group = id.groupRef))
    }

    /**
     * The person's OK to how another of their devices moved a group on
     * (`group-confirm-move`): the move is kept whatever becomes of that
     * device, and the note of it goes. Sent only on their word, naming
     * only the moves they were shown ([movesShown]): one that came after is
     * not kept by it.
     */
    fun confirmMove(id: ConversationId, moves: List<Pair<Id, Id?>>) = act {
        service.ask(confirmAsk(id, moves))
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
            leaveAskFrom(service.ask(Asks.GroupLeaving(group = group.id.groupRef)), group.name)
        } catch (_: ServiceError) {
            LeaveAsk(group.id.id, group.name)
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
    private suspend fun holdsFiles(id: ConversationId): Boolean {
        val at = sharedFolder(id) ?: return false
        return service.ask(Asks.Files(path = at)).files.isNotEmpty()
    }

    fun stopLeaving() {
        leaving = null
    }

    /**
     * Leaves a group, making those chosen its admins in the entry that
     * leaves, and past the warning of whom this phone passed messages
     * between where the person said Leave anyway.
     */
    fun leaveGroup(id: ConversationId, admins: List<Id> = emptyList(), anyway: Boolean = false) = act {
        leaving = null
        val reply = service.ask(
            Asks.GroupLeave(
                group = id.groupRef,
                admins = admins.takeIf { it.isNotEmpty() }?.map { it.ref },
                anyway = if (anyway) true else null,
            ),
        )
        reply.admins.takeIf { it.isNotEmpty() }?.let { note = lookAfterLine(it) }
        show(Screen.People)
    }

    /** The groups this person left and may come back to (`groups`' rejoin). */
    var rejoin by mutableStateOf(emptyList<Rejoin>())
        private set

    /** Back in a group this person owns or was an admin of and left (`group-rejoin`). */
    fun rejoinGroup(r: Rejoin) = act {
        val back = service.ask(Asks.GroupRejoin(group = r.group.ref))
        // Whether the always-on device is shared there, as it stood (D278, D280), and any same name.
        note = listOfNotNull(rejoinedLine(back.name.ifEmpty { r.name }, back.shared, back.waiting), sameNameSaid(back.sameName))
            .joinToString(" ")
    }

    fun askToMeet(id: ConversationId, shown: String, who: Id? = null) = act {
        // By the member's id where known (D283), never by a name another may share.
        service.ask(Asks.GroupConnect(group = id.groupRef, who = who?.ref ?: Ref.Typed(shown)))
        note = "Asked"
    }

    fun introduce(who: String, to: String) = act {
        service.ask(Asks.Introduce(who = peopleRefs(people, listOf(who)).single(), to = peopleRefs(people, listOf(to)).single()))
        note = "Asked $to whether to meet $who"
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
            service.ask(Asks.Guardians())
        } catch (_: ServiceError) {
            mine = null
            return
        }
        mine = mineFrom(own)
        val theirs = service.ask(Asks.Guarding())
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
        trustedNames(service.ask(Asks.Contacts()))
    } catch (_: Exception) {
        emptyList()
    }

    /** Whom this person asked to be a guardian, not yet answered, and whom they have now. */
    suspend fun guardiansNow(): GuardiansNow = try {
        guardiansNowFrom(service.ask(Asks.Guardians()))
    } catch (_: Exception) {
        GuardiansNow()
    }

    /** Asks someone to be a guardian: they accept on their own device. Null, or what went wrong. */
    suspend fun askGuardian(who: String): String? = tried { service.ask(Asks.GuardiansAsk(who = peopleRefs(people, listOf(who)).single())) }

    /** Accepts guarding someone who asked. */
    fun acceptGuarding(who: String) = act {
        val r = service.ask(Asks.GuardingAccept(who = Ref.Typed(who)))
        note = accepted(r.name.ifEmpty { who })
    }

    /**
     * Names guardians: who, how many must agree, and how long they wait (s);
     * the first take the 24 words, a change none, and waits for the
     * guardians in office.
     */
    fun setGuardians(who: List<String>, threshold: Int, delay: Long, words: String?, done: (String?) -> Unit) {
        viewModelScope.launch {
            val req = Asks.GuardiansSet(
                who = peopleRefs(people, who), threshold = threshold.toLong(), delay = delay, words = words?.trim(),
            )
            try {
                val r = service.ask(req)
                done(null)
                note = if (r.pending) {
                    "Your guardians are asked to confirm the change."
                } else {
                    "Your guardians are chosen."
                }
            } catch (e: ServiceError) {
                done(e.message)
            } catch (_: java.io.IOException) {
                done("Cardinal Contact is not running")
            }
            load()
        }
    }

    /** A recovery of this person's that is not them: it waits twice as long. */
    fun objectTo(fingerprint: String) = act {
        service.ask(Asks.GuardiansObject(fingerprint = fingerprint))
        note = OBJECTED_NOW
    }

    /** A recovery invitation for someone this person guards, for their new device. */
    fun recoveryInvitation(who: String) = act {
        val code = service.ask(Asks.GuardingInvite(who = Ref.Typed(who))).code
        shownInvitation = ShownInvitation("For $who's new device", recoveryInvitationSays(who), code)
    }

    /** The service's warning before agreeing or confirming, however `who` names them. */
    suspend fun caution(who: String): String? = try {
        service.ask(Asks.GuardingCaution(who = Ref.Typed(who))).caution.ifEmpty { null }
    } catch (_: Exception) {
        null
    }

    /**
     * Agrees to or confirms someone's recovery, with the five words they read
     * out, or confirms a change of their guardians, having been shown the
     * warning. Null, or what went wrong.
     */
    suspend fun heed(act: Heed, who: String, understood: Boolean, words: String, fingerprint: String?): String? {
        val req = act.ask(who, understood, if (act.asksWords) words.trim() else fingerprint)
        val wrong = tried { service.ask(req) }
        if (wrong == null) {
            note = act.done(who)
            load()
        }
        return wrong
    }

    /** Never to confirm a recovery of someone guarded, on all this person's devices. */
    suspend fun never(who: String, fingerprint: String): String? {
        val wrong = tried { service.ask(Asks.GuardingNever(who = Ref.Typed(who), fingerprint = fingerprint)) }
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
        "Cardinal Contact is not running"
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
            service.ask(Asks.Recover())
        } catch (_: ServiceError) {
            keptChanges = emptyList()
            keptMembers = emptyList()
            return
        }
        if (now.finished == true) {
            setup = SetupStep.NewWords(backFrom(now))
            needsSetup = true
            return
        }
        keptChanges = keptChangesFrom(now.keptChanges)
        keptMembers = keptMembersFrom(now.keptMembers)
        wordsUnreadable = saidText(now.wordsUnreadable)?.let(::sentence)
    }

    /** Undoes a kept change, as the group's owner (`recover-undo`): it stays listed, undone, until dismissed. */
    fun undoKept(k: KeptChange) = act {
        val r = service.ask(Asks.RecoverUndo(to = k.to.bytes))
        keptChanges = keptChangesFrom(r.keptChanges)
        note = "${k.group} moved on again."
    }

    /** Dismisses the kept changes shown (`recover-kept-seen`): one that came after stays. */
    fun keptSeen(shown: List<KeptChange>) = act {
        val r = service.ask(Asks.RecoverKeptSeen(to = shown.map { it.to.bytes }))
        keptChanges = keptChangesFrom(r.keptChanges)
    }

    /** Whom a lost device added, seen: exactly those shown are listed no longer (`recover-kept-seen` `members`). */
    fun keptMembersSeen(shown: List<KeptMember>) = act {
        val r = service.ask(keptMembersAsk(shown))
        keptMembers = keptMembersFrom(r.keptMembers)
    }

    /** Keeps history on this phone for so many days, or forever (`keep-old`). */
    fun keepHistory(keep: String) = act {
        keepOld = service.ask(Asks.KeepOld(keep = keep)).keep
    }

    /** Lets history go on this phone now (`history-empty`), from one space, or every one. */
    fun emptyHistory(space: Id?) = act {
        val r = service.ask(Asks.HistoryEmpty(space = space?.ref))
        emptied = emptiedLine(r.bytes, r.objects)
    }

    fun typeWords(words: String) {
        backWords = words
        failed = failed - COME_BACK
        sheetSaid = ""
    }

    fun typeHelpCode(code: String) {
        backCode = code
        failed = failed - COME_BACK
    }

    /** The page that asked for the words is left: they, and what was asked with them, are gone from here. */
    private fun dropWords() {
        backWords = ""
        backCode = ""
        failed = failed - COME_BACK
    }

    fun withWords() {
        stopLooking()
        setup = SetupStep.WithWords
    }

    fun withGuardians() {
        setup = SetupStep.Recover
    }

    /**
     * Comes back with the words and a contact's code (`restore-with-help`).
     * [allGone], the name the person gives themselves, only once they said
     * that every other device of theirs is gone: it starts a new account.
     */
    fun comeBack(allGone: String? = null) = look(COME_BACK) {
        val req = helpAsk(backWords, backCode, allGone)
        try {
            when (val r = cameBack(service.ask(req))) {
                is CameBack.NobodyHas -> setup = SetupStep.NobodyHas(r)
                is CameBack.Yes -> {
                    nameThisPhone()
                    if (r.startedAgain) startedAgain() else askOfOthers()
                    r.card?.let { told = told + toldCard(it) }
                    setup = SetupStep.Start
                }
            }
        } catch (e: ServiceError) {
            // How it failed is for a report; what is shown says what to do.
            android.util.Log.i("Cardinal", "coming back: ${e.message}")
            failed = failed + (COME_BACK to comeBackRefused(e.message.orEmpty()))
        } catch (_: java.io.IOException) {
            failed = failed + (COME_BACK to "Cardinal Contact is not running.")
        }
    }

    /** Remembers whose list of people did not come back, until they set that aside. */
    private suspend fun startedAgain() {
        val me = runCatching { service.ask(Asks.Status()).identity }.getOrNull() ?: return
        getApplication<Application>().getSharedPreferences("cardinal", 0).edit().putString(STARTED_AGAIN, Id(me).hex).apply()
    }

    /**
     * Back with the words, this phone has no name but the service's own for
     * a machine it cannot name, "this device": it takes the phone's. Refused
     * while the account is still arriving, it is asked again for a while;
     * where the name is another device's, the person may name it later.
     */
    private fun nameThisPhone() {
        afterwards.launch {
            repeat(NAME_TRIES) {
                try {
                    service.ask(Asks.Status()).devices.firstOrNull { it.this_ }?.let { here ->
                        service.ask(Asks.DeviceRename(device = Id(here.key).ref, name = phoneName()))
                        return@launch
                    }
                } catch (_: ServiceError) {
                } catch (_: java.io.IOException) {
                }
                delay(NAME_AGAIN_MS)
            }
        }
    }

    /** "I lost my devices": one already under way on this phone goes on from where it was. */
    fun lostDevices() {
        stopLooking()
        recoverSaid = ""
        setup = SetupStep.Lost
        viewModelScope.launch { takeUpRecovery() }
    }

    /** Where a recovery on this phone stands, shown: true if there is one. */
    private suspend fun takeUpRecovery(): Boolean {
        val now = try {
            service.ask(Asks.Recover())
        } catch (_: Exception) {
            return false
        }
        when {
            now.finished == true -> setup = SetupStep.NewWords(backFrom(now))
            now.underWay -> reading(now)
            else -> return false
        }
        return true
    }

    private fun reading(now: Records.Replies.Recover) {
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
                    service.ask(Asks.Recover())
                } catch (_: Exception) {
                    continue
                }
                if (setup !is SetupStep.Reading || finishing) continue
                when {
                    now.finished == true -> setup = SetupStep.NewWords(backFrom(now))
                    now.underWay -> setup = SetupStep.Reading(recoveringFrom(now))
                }
            }
        }
    }

    /** Starts a recovery with a guardian's invitation, or none, for a guardian who is here. */
    fun startRecovery(code: String?) = viewModelScope.launch {
        recoverSaid = if (code != null) "Reaching your guardian's device…" else ""
        val wrong = tried { service.ask(Asks.RecoverStart(code = code?.trim())) }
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
        finishSaid = tried { service.ask(Asks.RecoverStart(code = code.trim())) }
            ?: "That guardian has your recovery too."
    }

    /** An invitation made here, for a guardian who is here with the person. */
    fun inviteHere() = viewModelScope.launch {
        try {
            val code = service.ask(Asks.RecoverInvite()).code
            shownInvitation = ShownInvitation("For a guardian here with you", HERE_SAYS, code)
        } catch (e: ServiceError) {
            finishSaid = e.message ?: ""
        } catch (_: java.io.IOException) {
            finishSaid = "Cardinal Contact is not running"
        }
    }

    /** Finishes a recovery in effect: this phone becomes the person's. */
    fun finishRecovery(withoutAccount: Boolean) = viewModelScope.launch {
        // D212: no `lost_at`; what the lost devices wrote waits for the review.
        val req = Asks.RecoverFinish(withoutAccount = if (withoutAccount) true else null)
        finishing = true
        finishSaid = "Finishing…"
        try {
            val done = service.ask(req)
            finishSaid = ""
            setup = SetupStep.NewWords(backFrom(done))
        } catch (e: ServiceError) {
            finishSaid = e.message ?: ""
        } catch (_: java.io.IOException) {
            finishSaid = "Cardinal Contact is not running"
        }
        finishing = false
    }

    /** The new words are written down: the devices to pair again, if any, then the app. */
    fun newWordsWritten(back: Back) {
        setup = SetupStep.ProveNewWords(back, wordsToAsk(back.words.size))
        proveSaid = ""
    }

    /** What is said beside the new words asked for, where they did not match. */
    var proveSaid by mutableStateOf("")
        private set

    /**
     * The words asked for, as typed: where they match, the device is told
     * they are written down, and forgets them (`recover-words-written`,
     * D199); then the devices to pair again. Where not, nothing is sent.
     */
    fun proveNewWords(step: SetupStep.ProveNewWords, typed: List<String>) = viewModelScope.launch {
        if (!newWordsMatch(step.back.words, step.ask, typed)) {
            proveSaid = NEW_WORDS_DO_NOT_MATCH
            return@launch
        }
        try {
            service.ask(Asks.RecoverWordsWritten())
        } catch (e: ServiceError) {
            proveSaid = e.message.orEmpty()
            return@launch
        } catch (_: java.io.IOException) {
            proveSaid = "Cardinal Contact is not running"
            return@launch
        }
        wordsProved(step.back)
    }

    /**
     * Step 5, a device the person no longer has (D296): said to the service,
     * which holds it in the account for every device of theirs; it is left
     * off the list it says.
     */
    fun noLongerHave(back: Back, device: PairAgain) = act {
        val gone = try {
            service.ask(Asks.RecoverSteps(device = device.key.bytes, had = false)).noLongerHad.map(::Id)
        } catch (e: ServiceError) {
            // Refused (a device the service no longer counts as theirs): the
            // person's word is kept here alone, as the GTK window keeps it.
            android.util.Log.i("Cardinal", "recover-steps: ${e.message}")
            emptyList()
        }
        setup = SetupStep.PairAgain(
            back.copy(pairAgain = back.pairAgain.filter { p -> p != device && gone.none { p.key.startsWith(it) } }),
        )
    }

    /** Step 5 set aside, as the person says (D296): the sequence ends without it. */
    fun setPairingAside() = act {
        service.ask(Asks.RecoverSteps(step = 5, setAside = true))
        backToStart()
    }

    fun showNewWordsAgain(back: Back) {
        setup = SetupStep.NewWords(back)
    }

    private fun wordsProved(back: Back) {
        if (back.pairAgain.isNotEmpty() || back.setAside.isNotEmpty()) {
            setup = SetupStep.PairAgain(back)
        } else {
            backToStart()
        }
    }

    /** Back to the welcome page. */
    fun recoverBack() {
        stopLooking()
        setup = SetupStep.Start
    }

    fun withSheet() {
        sheetSaid = ""
        setup = SetupStep.Sheet
    }

    /** What is said beside the sheet's fields: why it did not take. */
    var sheetSaid by mutableStateOf("")
        private set

    /**
     * The sheet's way back (hosts.md "Restore", D161): the 24 words, the
     * host's address and its key as the sheet prints them, sent as typed:
     * the service checks the key (D312), and its refusal is said here. On
     * the host's yes this phone is the person's, and goes on as any device
     * does.
     */
    fun restoreFromSheet(words: String, at: String, key: String) = viewModelScope.launch {
        sheetSaid = "Restoring…"
        try {
            service.ask(restoreAsk(words, at, key))
            sheetSaid = ""
            nameThisPhone()
            askOfOthers()
            backToStart()
        } catch (e: ServiceError) {
            sheetSaid = e.message.orEmpty()
        } catch (_: java.io.IOException) {
            sheetSaid = "Cardinal Contact is not running"
        }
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
                note = "Cardinal Contact is not running"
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
    fun saveFile(id: ConversationId, file: Attached, to: android.net.Uri?) = act {
        val app = getApplication<Application>()
        val keep = File(app.filesDir, "save-here").exists()
        val dir = File(if (keep) app.filesDir else app.cacheDir, if (keep) "saved" else "incoming")
        dir.mkdirs()
        val here = File(dir, if (keep) File(file.name).name else java.util.UUID.randomUUID().toString())
        service.ask(
            Asks.SaveAttachment(
                who = id.whoRef, group = id.groupRef, id = file.messageId.ref, index = file.index.toLong(), to = here.path,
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
    fun send(id: ConversationId, text: String, replyTo: Id? = null, editing: Id? = null) = act {
        val files = attaching
        attaching = emptyList()
        if (editing != null) {
            service.ask(Asks.EditMessage(who = id.whoRef, group = id.groupRef, id = editing.ref, text = text))
        } else {
            service.ask(saying(id, text, replyTo, files))
            // What was copied here to send, or taken for it, is in Cardinal now.
            val made = listOf(cache("outgoing"), cache("camera"))
            files.map(::File).filter { it.parentFile in made }.forEach { it.delete() }
        }
    }

    /** Sets this person's reaction to a message, or takes it away with nothing. */
    fun react(id: ConversationId, message: Id, text: String) = act {
        service.ask(Asks.React(who = id.whoRef, group = id.groupRef, id = message.ref, text = text))
    }

    fun takeBack(id: ConversationId, message: Id) = act {
        service.ask(Asks.DeleteMessage(who = id.whoRef, group = id.groupRef, id = message.ref))
    }

    /** Puts back a message this person took down in a group they own (`delete-message` `back`, D335). */
    fun putBack(id: ConversationId, message: Id) = act {
        service.ask(Asks.DeleteMessage(who = id.whoRef, group = id.groupRef, id = message.ref, back = true))
    }

    /**
     * The person's answer to "Is this your network?", for every device of
     * theirs; unanswered is a no, as the service takes it (D76).
     */
    fun answerNetwork(mine: Boolean) {
        network = network.copy(ask = false)
        act { service.ask(Asks.Network(mine = mine)) }
    }

    /** Asking routers, on every device of the person's or on this one alone (`router`). */
    fun setRouters(on: Boolean, thisDevice: Boolean) = act {
        val reply = if (thisDevice) {
            service.ask(Asks.Router(on = on, thisDevice = true))
        } else {
            service.ask(Asks.Router(on = on))
        }
        routers = routersFrom(reply)
    }

    /** Bluetooth on this phone: `off`, `open` or `always` (`bluetooth`). */
    fun setBluetooth(mode: String) = act {
        bluetooth = bluetoothFrom(service.ask(Asks.Bluetooth(mode = mode))).bridged(BluetoothBridge.trouble)
        // The radio takes a moment to come on, or to say why it cannot.
        for (i in 0 until 10) {
            val b = bluetooth
            if (b.mode == "off" || b.on || b.whyNot != null || b.error != null) break
            delay(1000)
            bluetooth = bluetoothFrom(service.ask(Asks.Bluetooth())).bridged(BluetoothBridge.trouble)
        }
    }

    /** Whether others see what this person has read, on every device of theirs (`read-markers`). */
    fun setReadMarkers(on: Boolean) = act {
        readMarkers = readMarkersFrom(service.ask(Asks.ReadMarkers(on = on))) ?: on
    }

    /** The person says yes or no to telling someone where their always-on devices are (D75). */
    fun tellWhere(id: Id, name: String, yes: Boolean) = act {
        val reply = service.ask(Asks.Contact(who = id.ref, setting = if (yes) "name-hosts" else "no-hosts"))
        namedLine(reply.named.orEmpty(), name)?.let { note = it }
    }

    /** Takes one always-on device out, for someone. */
    fun takeOut(id: Id, name: String, device: String) = act {
        val reply = service.ask(Asks.Contact(who = id.ref, setting = "no-host", host = device))
        namedLine(reply.named.orEmpty(), name, device)?.let { note = it }
    }

    fun regard(id: Id, setting: String) = act {
        service.ask(Asks.Contact(who = id.ref, setting = setting))
    }

    fun rename(id: Id, name: String) = act {
        val r = service.ask(Asks.Contact(who = id.ref, name = name))
        sameNameSaid(r.sameName)?.let { note = it }
    }

    fun refuse(id: Id, name: String) = act {
        val reply = service.ask(Asks.Contact(who = id.ref, setting = "refuse"))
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
    private suspend fun phoneKeeps(status: Records.Replies.Status) {
        val prefs = getApplication<Application>().getSharedPreferences("cardinal", 0)
        if (prefs.getBoolean("retention-chosen", false)) return
        if (status.retention != "on-demand") {
            service.ask(Asks.Retention(mode = "on-demand"))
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
        service.ask(Asks.Save(path = at, to = here.path))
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
        service.ask(Asks.Save(path = at, to = here.path))
        if (!keep && to != null) {
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(to)?.use { out -> here.inputStream().use { it.copyTo(out) } }
                here.delete()
            }
        }
        note = "Saved $name"
    }

    fun saveToMine(at: String) = act {
        service.ask(Asks.Copy(from = at, to = ""))
        note = "Saved to your files"
    }

    /** The people a file can be shared with: name, id and category. */
    suspend fun sharable(): List<Triple<String, Id, String>> {
        return sharableFrom(service.ask(Asks.Contacts()))
    }

    fun share(at: String, who: Id, name: String, text: String) = act {
        service.ask(Asks.Share(who = who.ref, paths = listOf(at), text = text))
        note = "Shared with $name"
    }

    fun renameFile(name: String, to: String) = act {
        if (to.isNotBlank() && to != name) {
            service.ask(Asks.Move(from = joined(path, name), to = joined(path, to.trim())))
        }
    }

    fun delete(name: String) = act {
        service.ask(Asks.Remove(path = joined(path, name)))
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
            e.message ?: "Cardinal Contact could not do that"
        } catch (_: java.io.IOException) {
            "Cardinal Contact is not running"
        }
        note = words
        val said = File(getApplication<Application>().filesDir, "said")
        if (said.exists()) withContext(Dispatchers.IO) { said.appendText(words + "\n") }
        load()
        return words
    }

    /** Every version of a file, the newest first (`history`). */
    suspend fun versions(at: String): List<FileVersion> =
        versionsShown(service.ask(Asks.History(path = at)).versions.map(::versionFrom))

    /**
     * Opens an earlier version without bringing it back: a copy, under the
     * file's own name, kept with the files of the conversation of those it
     * is shared with (`chat`), or else with the person's own opened.
     */
    fun openVersion(at: String, name: String, version: Long, chat: ConversationId?) = act {
        val here = versionFile(getApplication<Application>().cacheDir, chat, at, version, name)
        here.parentFile?.mkdirs()
        // Opened a little while ago, it is there still.
        if (!here.exists()) service.ask(Asks.Save(path = at, to = here.path, version = version))
        val noted = File(getApplication<Application>().filesDir, "opened")
        if (noted.exists()) noted.writeText(here.path) else toOpen = here
    }

    /** Brings an earlier version back; the one there now stays among the versions. */
    suspend fun restoreVersion(at: String, version: Long) = waited {
        service.ask(Asks.Restore(path = at, version = version))
        "Restored"
    }

    /** What was deleted from a folder, the most recent first (`deleted`); names starting with "." are left out. */
    suspend fun deletedIn(folder: String): List<DeletedFile> =
        service.ask(Asks.Deleted(path = folder)).files.map(::deletedFrom)

    /**
     * Brings back something deleted from `folder`, by its name, and by its
     * id where more than one of that name was deleted there; says where it
     * now shows, beside another of its name.
     */
    suspend fun undelete(folder: String, d: DeletedFile, listed: List<DeletedFile>) = waited {
        val at = joined(folder, d.name)
        val id = if (undeleteNeedsId(listed, d.name)) d.id.ref else null
        val reply = service.ask(Asks.Undelete(path = at, id = id))
        undeletedNote(d.name, reply.path)
    }

    fun newFolder(name: String) = act {
        if (name.isNotBlank()) service.ask(Asks.Mkdir(path = joined(path, name.trim())))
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
            service.ask(Asks.Put(from = copy.path, to = path))
            dir.deleteRecursively()
            added += 1
        }
        note = if (added == 1) "Added 1 file" else "Added $added files"
    }

    /** Puts a file of the phone's own in the folder shown, by its path. */
    fun addPath(from: String) = act {
        service.ask(Asks.Put(from = from, to = path))
        note = "Added ${File(from).name}"
    }

    /** A picture that came with a message, kept in the cache once fetched. */
    fun picture(who: ConversationId, a: Attached): File? {
        val kept = inCache.picture(who, a)
        if (kept.exists()) return kept
        cache("pictures")
        if (fetching.add(kept.path)) {
            viewModelScope.launch {
                try {
                    service.ask(
                        Asks.SaveAttachment(who = who.whoRef, group = who.groupRef, id = a.messageId.ref, index = a.index.toLong(), to = kept.path),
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

    /**
     * Makes an invitation; [meantFor], where given, is whom it is for (D110):
     * only this person sees it, and whoever uses it is their contact by
     * that name. [fromAfar] is this person's yes to a friend's device passing
     * on whoever uses it (D348): for this invitation, and never carried to
     * another.
     */
    fun makeInvitation(hostsOnly: Boolean, address: String, meantFor: String = "", fromAfar: Boolean = false) = act {
        val forWhom = meantFor.trim().ifEmpty { null }
        val made = try {
            service.ask(
                Asks.Invite(
                    hostsOnly = hostsOnly,
                    address = if (address.isNotBlank()) address.trim() else null,
                    meantFor = forWhom,
                    fromAfar = if (fromAfar) true else null,
                ),
            )
        } catch (e: ServiceError) {
            // Refused (since D316, a device on no local network or VPN, with no host): said on the page, which
            // waits for no invitation then. An invitation made before stays as it was.
            if (e.status != Records.STATUS_FAILED) throw e
            inviteRefused = invitationRefused(e.message)
            return@act
        }
        invitation = made.code
        invitationReach = invitationReach(made, fromAfar)
        invitationFor = forWhom
        inviteRefused = null
    }

    /** The app that brought this window up, by its package, as Android names it; null where it left the screen since. */
    var broughtBy: String? = null

    /** The app to go back to now, its question answered ([backTo]). */
    var goBackTo by mutableStateOf<String?>(null)
        private set

    fun wentBack() {
        goBackTo = null
        broughtBy = null
    }

    /**
     * Answers a program's question ([AppQuestionDialog]); it goes from the
     * screen at once, and the person goes back to the app that asked, where
     * that is what brought them here, unless they go on here ([stay]).
     */
    fun answerApp(answer: Asks.AppAnswer, stay: Boolean = false) {
        val asked = appQuestions.firstOrNull { it.id == answer.id }
        appQuestions = appQuestions.filter { it.id != answer.id }
        act {
            service.ask(answer)
            if (!stay && asked != null) goBackTo = backTo(asked.program, broughtBy, appQuestions)
        }
    }

    /** How the answers go that are waited for in their question's dialog, by its id. */
    var answersGoing by mutableStateOf(emptyMap<Long, Answering>())
        private set

    /** What the service said has to be answered first, of a leaving: as it was asked, and as it is asked now. */
    private var askedAgain by mutableStateOf(emptyMap<Long, Pair<Leaving, Leaving>>())

    /** What a program's `leave` asks now. */
    fun leavingAsked(q: AppQuestion): Leaving? {
        val asked = q.leaving ?: return null
        val (was, now) = askedAgain[q.id] ?: return asked
        // Someone joined it, or left it, while it was asked.
        return if (was == asked) now else asked.copy(relayed = asked.relayed.ifEmpty { now.relayed })
    }

    /**
     * Answers a program's question whose dialog stays until the service is
     * done, saying [doing] meanwhile, and why where it could not, the
     * question still waiting ([LeaveAskedDialog], [ShareDialog]).
     */
    fun answerHere(q: AppQuestion, answer: Asks.AppAnswer, doing: String) {
        if (answersGoing[q.id]?.doing != null) return
        val shown = leavingAsked(q)
        answersGoing = answersGoing + (q.id to Answering(doing))
        viewModelScope.launch {
            var wrong: String? = null
            try {
                service.ask(answer)
                appQuestions = appQuestions.filter { it.id != q.id }
                goBackTo = backTo(q.program, broughtBy, appQuestions)
            } catch (e: ServiceError) {
                val again = shown?.again(e)
                if (again != null) askedAgain = askedAgain + (q.id to (q.leaving!! to again)) else wrong = sentence(e.message.orEmpty())
            } catch (_: java.io.IOException) {
                wrong = "Cardinal Contact is not running."
            }
            answersGoing = if (wrong == null) answersGoing - q.id else answersGoing + (q.id to Answering(why = wrong))
            load()
            // Its question waits no more: said here instead.
            if (wrong != null && appQuestions.none { it.id == q.id }) note = wrong
        }
    }

    /** How keeping each copy goes, by its message, until it is kept (D368). */
    var keeping by mutableStateOf(emptyMap<Id, Keeping>())
        private set

    /** Keeps a copy: on its own, with the person's others in [into], or in a [new] one. Its card says how it goes. */
    fun keepCopy(id: ConversationId, message: Id, into: Id?, new: Boolean, from: String) {
        if (keeping[message] == Keeping.Fetching) return
        keeping = keeping + (message to Keeping.Fetching)
        viewModelScope.launch {
            val wrong = try {
                service.ask(Asks.CopyKeep(space = id.ref, message = message.ref, into = into?.ref, new = if (new) true else null))
                null
            } catch (e: ServiceError) {
                notKept(e.message.orEmpty(), from)
            } catch (_: java.io.IOException) {
                Keeping.Failed("Cardinal Contact is not running.")
            }
            // Kept, the card says so before the fetching goes from it.
            load()
            keeping = if (wrong == null) keeping - message else keeping + (message to wrong)
        }
    }

    /** What each program may have, and what the person has (D366), for Settings › Applications; null where the service cannot say. */
    var allowed by mutableStateOf<AllowedHeld?>(AllowedHeld())
        private set

    /** What the person changed there, sent one after another, and how often they did: what was asked before is not drawn after. */
    private val allowing = ArrayDeque<GivenBy>()
    private var allowingNow = false
    private var allowedChanges = 0

    private suspend fun loadAllowed() {
        val seen = allowedChanges
        val reply = try {
            service.ask(Asks.Approvals())
        } catch (_: ServiceError) {
            allowed = null
            return
        }
        val taken = try {
            service.ask(Asks.AppTaken()).taken.map(::takenFrom)
        } catch (_: ServiceError) {
            emptyList()
        }
        // Who is in each, and whether it ended: each asked about once.
        val asked = (spacesIn(reply) + taken.filter { !it.left }.map { it.space }).distinct().associateWith { spaceMembers(it) }
        val programs = programsShown(reply) { asked[it] != null }
        val now = AllowedHeld(programs, thingsOf(programs, taken) { asked[it] })
        if (seen != allowedChanges || allowingNow) return
        allowed = now
        closeGone()
    }

    /** A page over Settings › Applications whose program or thing is gone closes. */
    private fun closeGone() {
        while (true) {
            val at = screen as? AllowedPage ?: return
            if (allowed?.shows(at) == true) return
            screen = leadsBackTo(at) ?: return
        }
    }

    /** How much of a kind a program has: shown at once, and sent after what was changed before it. */
    fun allow(key: ProgramKey, application: Id, want: Want) {
        val held = allowed ?: return
        val k = held.kind(key, application) ?: return
        if (want is Want.Take && k.allowed == Allowed.ALL) note = noNewOnes(key.name, k.title)
        allowed = held.set(key, application, want)
        sendAllowed(GivenBy.Kind(key, application))
    }

    /** What a program was given one at a time, or for having been joined. */
    fun takeBack(by: GivenBy) {
        allowed = allowed?.without(by)
        sendAllowed(by)
    }

    fun takeAllBack(key: ProgramKey) {
        val p = allowed?.program(key) ?: return
        for (k in p.kinds.filter { it.allowed.any }) allow(key, k.application, Want.None)
        for (s in p.singles) takeBack(GivenBy.Single(s.id))
        note = tookAll(key.name)
    }

    private fun sendAllowed(what: GivenBy) {
        allowedChanges++
        closeGone()
        if (what !in allowing) allowing += what
        if (allowingNow) return
        allowingNow = true
        viewModelScope.launch {
            try {
                while (true) sendOne(allowing.removeFirstOrNull() ?: break)
            } finally {
                allowingNow = false
            }
            load()
        }
    }

    private suspend fun sendOne(what: GivenBy) = try {
        when (what) {
            is GivenBy.Single -> service.ask(Asks.ApprovalRevoke(id = what.id.ref))
            is GivenBy.Taken -> service.ask(Asks.AppTakenRevoke(id = what.id.ref))
            is GivenBy.Kind -> {
                val k = allowed?.kind(what.key, what.application)
                when (k?.allowed) {
                    null, Allowed.REFUSED -> {}
                    Allowed.NONE -> service.ask(Asks.ApprovalRevoke(id = k.id.ref))
                    else -> service.ask(Asks.ApprovalSet(id = k.id.ref, all = if (k.chosen == null) true else null, spaces = k.chosen?.map { it.ref }))
                }
                // Allowed after all, it has an approval, with an id of its own.
                if (k != null && k.askedNoMore && k.allowed.any) {
                    val now = AllowedHeld(programsShown(service.ask(Asks.Approvals())) { true }).kind(what.key, what.application)
                    if (now != null && !now.askedNoMore) allowed = allowed?.nowAllowed(what.key, what.application, now.id)
                }
                Unit
            }
        }
    } catch (e: ServiceError) {
        note = e.message
    } catch (_: java.io.IOException) {
        note = "Cardinal Contact is not running"
    }

    /** The question on leaving an application's space, on show. */
    var leavingSpace by mutableStateOf<LeavingSpace?>(null)
        private set

    /** Who is in an application's space of the person's, and what leaving it does; null where they are in it no more. */
    private suspend fun spaceMembers(space: Id): Records.Replies.AppMembers? = try {
        service.ask(Asks.AppMembers(space = space.ref))
    } catch (_: ServiceError) {
        null
    }

    /** Leave…, of an application's space: asks first what leaving would do. */
    fun askToLeaveSpace(space: Id, name: String) = act {
        val r = service.ask(Asks.AppMembers(space = space.ref))
        leavingSpace = LeavingSpace(space, leavingOf(name, r.members.map(::memberFrom), r.leaving))
    }

    fun stopLeavingSpace() {
        leavingSpace = null
    }

    /** The yes to it, which stays until it is done, and is asked again where the service has more to ask. */
    fun leaveSpace(admins: List<Id>) {
        val l = leavingSpace ?: return
        if (l.answering.doing != null) return
        leavingSpace = l.copy(answering = Answering(l.of.doing))
        viewModelScope.launch {
            try {
                val r = service.ask(
                    Asks.AppLeave(
                        space = l.space.ref,
                        admins = admins.map { it.ref }.ifEmpty { null },
                        anyway = if (l.of.relayed.isEmpty()) null else true,
                    ),
                )
                leavingSpace = null
                note = leftLine(l.of, r.admins)
            } catch (e: ServiceError) {
                val again = l.of.again(e)
                leavingSpace = if (again != null) l.copy(of = again) else l.copy(answering = Answering(why = sentence(e.message.orEmpty())))
            } catch (_: java.io.IOException) {
                leavingSpace = l.copy(answering = Answering(why = "Cardinal Contact is not running."))
            }
            load()
        }
    }

    /** Who is in something, on show. */
    var whoIsIn by mutableStateOf<WhoIsIn?>(null)

    fun askWhoIsIn(space: Id, name: String) = act {
        whoIsIn = WhoIsIn(name, service.ask(Asks.AppMembers(space = space.ref)).members.map(::memberFrom))
    }

    /** What the person deleted that this phone has still (D369), on its page; null where the service cannot say. */
    var deleted by mutableStateOf<List<DeletedThing>?>(emptyList())
        private set

    /** Those whose button was pressed, until the service has answered. */
    var deletedBusy by mutableStateOf(emptySet<Id>())
        private set

    /** What the person is erasing now, on show; its words are the dialog's alone. */
    var erasing by mutableStateOf<Erasing?>(null)
        private set

    private suspend fun loadDeleted(reviewing: Boolean) {
        deleted = try {
            service.ask(Asks.DeletedSpaces()).spaces.map { deletedFrom(it, reviewing) }
        } catch (_: ServiceError) {
            null
        }
    }

    private fun withDeleted(t: DeletedThing, work: suspend () -> Unit) {
        if (t.space in deletedBusy) return
        deletedBusy = deletedBusy + t.space
        act {
            try {
                work()
            } finally {
                deletedBusy = deletedBusy - t.space
            }
        }
    }

    fun bringBack(t: DeletedThing) = withDeleted(t) {
        service.ask(Asks.SpaceBringBack(space = t.space.ref))
        note = backLine(t.name)
    }

    /** One left before there were deletions. */
    fun clearAway(t: DeletedThing) = withDeleted(t) {
        service.ask(Asks.AppLeave(space = t.space.ref))
    }

    /** Erase now…: asks first, saying who stores for the person. */
    fun askToErase(t: DeletedThing) = act {
        val with = try {
            service.ask(Asks.Storing()).storing
        } catch (_: ServiceError) {
            emptyList()
        }
        erasing = Erasing(t, eraseSays(t, with))
    }

    fun stopErasing() {
        erasing = null
    }

    /** With the recovery [words], which go to the service and are kept nowhere. */
    fun erase(words: String) {
        val e = erasing ?: return
        if (e.answering.doing != null) return
        erasing = e.copy(answering = Answering(ERASING))
        viewModelScope.launch {
            try {
                service.ask(Asks.SpaceErase(space = e.of.space.ref, words = wordsTyped(words)))
                erasing = null
                note = erasedLine(e.of.name)
            } catch (why: ServiceError) {
                erasing = e.copy(answering = Answering(why = wordsRefused(why.message.orEmpty())))
            } catch (_: java.io.IOException) {
                erasing = e.copy(answering = Answering(why = "Cardinal Contact is not running."))
            }
            load()
        }
    }

    /** What the person is renaming, on show. */
    var renaming by mutableStateOf(was?.getStringArrayList(RENAMING)?.let { r -> Id.ofHex(r[0])?.let { Renaming(it, r[1], r[2] == "true") } })
        private set

    /** Rename…, of an application's space, by its id: another may have the same name. */
    fun askToRename(space: Id, name: String) = act {
        val members = service.ask(Asks.AppMembers(space = space.ref)).members.map(::memberFrom)
        renaming = Renaming(space, if (name == UNNAMED_SPACE) "" else name, others = mayLookAfter(members).isNotEmpty())
    }

    fun stopRenaming() {
        renaming = null
    }

    fun rename(name: String) {
        val r = renaming ?: return
        if (r.answering.doing != null) return
        renaming = r.copy(answering = Answering("Renaming…"))
        viewModelScope.launch {
            renaming = try {
                service.ask(Asks.AppRename(space = r.space.ref, name = name))
                null
            } catch (e: ServiceError) {
                r.copy(answering = Answering(why = sentence(e.message.orEmpty())))
            } catch (_: java.io.IOException) {
                r.copy(answering = Answering(why = "Cardinal Contact is not running."))
            }
            load()
        }
    }

    /** When [sayOnce] last said something, and what, so that the reply and the event say it once. */
    private var lastSaid: Pair<String, Long>? = null

    /** Says [words] unless they were just said: a reply and a `watch` event may both bring them. */
    private fun sayOnce(words: String) {
        val now = System.currentTimeMillis()
        val last = lastSaid
        if (last != null && last.first == words && now - last.second < SAID_ONCE_MS) return
        lastSaid = words to now
        note = words
    }

    /**
     * What `watch` tells as it happens, besides that something changed:
     * a contact reached again (D109), and a new contact (D110), whose
     * invitation was meant for another name than theirs. Heard on the
     * window's own watch ([WindowOpen]), so that one that came while no
     * window was open is kept by the service and heard when one opens. Each
     * names the person by the start of their identity, as `contacts` does:
     * a contact reached again is called what the list calls them.
     */
    fun heard(e: network.cardinal.client.wire.Typed) {
        viewModelScope.launch {
            when (e) {
                is Records.Watch.Reached -> sayOnce(reachedAgain(calledInList(people, Id(e.identity)) ?: e.name))
                is Records.Watch.NewContact -> meantForFrom(e)?.let { meantFor = it }
                // Events 4 to 7: a note, or a card until OK (6 and 7 a window MUST tell).
                else -> toldOf(e) { calledInList(people, it) }?.let { t ->
                    if (t.card) {
                        if (told.none { it.line == t.line }) told = told + toldCard(t.line)
                    } else {
                        note = t.line
                    }
                }
            }
        }
    }

    /** The person keeps the name they meant the invitation for, or takes the one they gave themselves. */
    fun meantForSeen(useTheirs: Boolean) {
        val m = meantFor ?: return
        meantFor = null
        if (useTheirs) clearName(m.who)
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

    /** Nobody at the other end is on, and the page that asked waits for someone to be ([untilSomeoneIsOn]). */
    var nobodyOn by mutableStateOf(false)
        private set

    /** The asking that may come to wait, which Stop and leaving the page end. */
    private var patient: Job? = null

    /** What [patient] is for, as [pending] calls it. */
    private var patientFor: String? = null

    /** Runs [work], which may wait for someone to be on: [pending] is [what] until it ends or [stopLooking]. */
    private fun look(what: String, work: suspend () -> Unit) {
        stopLooking()
        pending = what
        failed = failed - what
        patientFor = what
        patient = viewModelScope.launch {
            try {
                work()
            } finally {
                // Stopped, another may be under way by now: only its own is cleared.
                if (patient == coroutineContext[Job]) endLooking()
            }
            load()
        }
    }

    private fun endLooking() {
        patient = null
        nobodyOn = false
        if (pending == patientFor) pending = null
        patientFor = null
    }

    /** Stop, or the page is left. */
    fun stopLooking() {
        val job = patient ?: return
        endLooking()
        job.cancel()
    }

    /**
     * Uses an invitation. Where nobody at the other end is on (error 7) it
     * waits and asks again, while the page is open.
     */
    fun useInvitation(code: String, whom: String? = null) = look(CONNECT) {
        val req = Asks.Accept(code = code.trim(), for_ = whom?.let { Ref.Typed(it) })
        // Connect waits on the service: its button says so, and why it failed stays by the field.
        try {
            val r = untilSomeoneIsOn({ nobodyOn = true }) { service.ask(req) }
            // Done: going on to Chats is not leaving it.
            endLooking()
            if (whom != null) {
                note = whomTakenUp(whom)
            } else if (r.recoveryOf != null) {
                note = RECOVERY_TAKEN_UP
            } else if (r.again == true) {
                // Already each other's contacts (D109): nothing new is made.
                sayOnce(reachedAgain(r.name))
                show(Screen.People)
            } else {
                // Whose the name kept is, the name they give themselves, and any same name (D141).
                note = connectedLine(r.name, r.own, r.suggested, r.sameName)
                show(Screen.People)
            }
        } catch (e: ServiceError) {
            if (whom == null && asksWhom(e.message, e.status)) {
                val guarded = try {
                    guardingFrom(service.ask(Asks.Guarding())).people.map { it.name }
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
            failed = failed + (CONNECT to "Cardinal Contact isn't running. Open it again, then Connect.")
        }
    }

    /** The code on show for a contact coming back, while its page is open. */
    var helpCode by mutableStateOf<HelpCode?>(null)
        private set

    /** Outlives the window, so that a code is ended though the window closes with it on show. */
    private val afterwards = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The window is gone for good. */
    private var closed = false

    /** Makes the code [who] comes back with (`help-back`); one made before for them ends as this one is made. */
    fun showHelpCode(who: ConversationId) {
        if (pending != null) return
        pending = HELP_BACK
        failed = failed - HELP_BACK
        afterwards.launch {
            try {
                val made = helpCode(service.ask(Asks.HelpBack(who = who.id.ref)))
                // The page was left before the code came: nobody will see it, so it ends.
                if (!closed && screen is Screen.HelpBack) helpCode = made else cancelInvitation(made.id)
            } catch (e: ServiceError) {
                failed = failed + (HELP_BACK to sentence(e.message.orEmpty().ifEmpty { "No code was made. Try again." }))
            } catch (_: java.io.IOException) {
                failed = failed + (HELP_BACK to "Cardinal Contact isn't running.")
            }
            if (pending == HELP_BACK) pending = null
        }
    }

    private suspend fun cancelInvitation(id: Id) {
        // Used, or ended by itself, it is gone already; and it ends after an hour where this cannot be said.
        try {
            service.ask(Asks.CancelInvitation(id = id.ref))
        } catch (_: ServiceError) {
        } catch (_: java.io.IOException) {
        }
    }

    /** The page with the code is closed, however it is: the code ends. */
    private fun endHelp() {
        failed = failed - HELP_BACK
        val shown = helpCode ?: return
        helpCode = null
        afterwards.launch { cancelInvitation(shown.id) }
    }

    override fun onCleared() {
        closed = true
        dropWords()
        endHelp()
        super.onCleared()
    }

    /**
     * Adds the device showing [code], at the power this person chose for it
     * (`pair-type` `admin`): an admin manages their other devices too. The
     * new device shows which before it joins. [at], under Advanced, is
     * where the new device said it can be reached, for when this one cannot
     * find it (`pair-type` `at`); left empty, none is sent.
     */
    fun addDevice(code: String, admin: Boolean = false, at: String = "") {
        if (pending != null) return
        // Finding the new device takes a while: the button says it waits, and
        // why it was not added stays under the field, in the service's words.
        pending = ADD_DEVICE
        failed = failed - ADD_DEVICE
        viewModelScope.launch {
            try {
                val name = service.ask(pairTypeAsk(code, admin, at)).name
                note = if (admin) "$name is added. It can manage your other devices." else "$name is added."
            } catch (e: ServiceError) {
                failed = failed + (ADD_DEVICE to pairingTrouble(e.message))
            } catch (_: java.io.IOException) {
                failed = failed + (ADD_DEVICE to "Cardinal Contact isn't running. Open it again, then Add.")
            }
            pending = null
            load()
        }
    }

    fun beginSetup() = act {
        val begun = service.ask(Asks.SetupBegin())
        val words = begun.words
        val ask = begun.ask.map { it.toInt() }
        setup = SetupStep.Words(words, ask)
    }

    /**
     * A trial has a person of its own, and asks nothing: their words are not
     * kept, for there is nothing to come back to. On its own, so that news of
     * the service meanwhile, which looks anew, does not cut it short.
     */
    private fun beSomeone() {
        if (setup != SetupStep.Start) return
        setup = SetupStep.Check(emptyList())
        viewModelScope.launch {
            try {
                val begun = service.ask(Asks.SetupBegin())
                service.ask(Asks.SetupFinish(name = Trial.WHO, device = Trial.DEVICE, answers = begun.ask.map { begun.words[it.toInt()] }))
            } catch (_: java.io.IOException) {
                delay(500)
            } catch (_: ServiceError) {
                delay(500)
            }
            // and once more, where nothing came of it
            setup = SetupStep.Start
            load()
        }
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
        service.ask(Asks.SetupFinish(name = name.trim(), device = phoneName(), answers = answers))
    }

    /** Asks what to call this phone before it is added; the person's own name is not asked again. */
    fun nameThisDevice() {
        setup = SetupStep.NameDevice(phoneName())
    }

    /** This device was removed from the person's devices: shown in place of everything (D268). */
    var removedHere by mutableStateOf(false)
        private set

    /**
     * Pairs this removed device again as a new one (`pair-again`): the
     * service drops its keys and identity, keeping what it holds, and this
     * phone is added as any new device is, by a code typed on another.
     */
    fun pairAgain() = act {
        service.ask(Asks.PairAgain())
        removedHere = false
        nameThisDevice()
        needsSetup = true
    }

    fun joinDevices(device: String) = act {
        val name = device.trim().ifEmpty { phoneName() }
        // Kept for Show a new code, which may come after the window opened again.
        getApplication<Application>().getSharedPreferences("cardinal", 0).edit()
            .putString(PAIRING_NAME, name).apply()
        pairingLeft = null
        val shown = shownPairing(service.ask(Asks.PairShow(device = name)))
        pairingShown++
        setup = shown
        followPairing()
    }

    /**
     * The pairing failed: a new code, asked for with the name given before
     * (`pair-show` again). The failure is left, so it is cleared first
     * (`pair-stop`, D317), as the way back clears it, the following ended
     * before so that the page never takes the `idle` between for the old
     * code on show. A service before D317 keeps the failure until the new
     * code replaces it; one before D315 does not know `pair-stop`: either
     * way the new code is asked for. Refused (the device is being added
     * after all), that is said, and the page stays and is followed.
     */
    fun showNewCode() {
        if (setup !is SetupStep.Pairing) return
        pairingFollowed?.cancel()
        viewModelScope.launch {
            val refused = stopPairing()
            val now = setup as? SetupStep.Pairing ?: return@launch
            if (refused != null) {
                setup = now.copy(refused = refused)
                followPairing()
                return@launch
            }
            joinDevices(
                getApplication<Application>().getSharedPreferences("cardinal", 0).getString(PAIRING_NAME, null)
                    ?: phoneName(),
            )
        }
    }

    /** The way back from the name step: nothing was asked yet, so nothing is stopped. */
    fun leaveNaming() {
        if (setup is SetupStep.NameDevice) setup = SetupStep.Start
    }

    /** The code the person left, which a service without `pair-stop` may still show. */
    private var pairingLeft: String? = null

    /**
     * The way back from the code on show (Cancel, and the system Back;
     * D315), or from a failed pairing (Back): the following stops,
     * `pair-stop` ends the code or clears the failure (D317), and setup
     * starts again. Where the device is already being added the service
     * refuses: that is said, and the page stays and is followed. A service
     * that does not know `pair-stop` is left all the same ([stopRefused]).
     */
    fun leavePairing() {
        val step = setup as? SetupStep.Pairing ?: return
        pairingFollowed?.cancel()
        viewModelScope.launch {
            val refused = stopPairing()
            val now = setup as? SetupStep.Pairing ?: return@launch
            if (refused != null) {
                setup = now.copy(refused = refused)
                followPairing()
            } else {
                pairingLeft = step.code.ifEmpty { null }
                setup = SetupStep.Start
            }
        }
    }

    /**
     * Asks `pair-stop`: null where the page may be left (the code ended,
     * the failure cleared, a service without `pair-stop`, or none
     * answering), else the service's refusal, in [stopRefused]'s words.
     */
    private suspend fun stopPairing(): String? = try {
        service.ask(Asks.PairStop())
        null
    } catch (e: ServiceError) {
        stopRefused(e)
    } catch (_: java.io.IOException) {
        null
    }

    private var pairingFollowed: Job? = null

    /** Counts the codes shown here: a `pair-status` asked before the latest was shown is not of it. */
    private var pairingShown = 0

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
                    val of = pairingShown
                    val now = service.ask(Asks.PairStatus())
                    if (of != pairingShown) continue
                    if (now.state == Records.Replies.PairStatus.STATE_JOINED) {
                        // Joining takes a moment only: what it joined as is said once it has.
                        joinedLine(now)?.let { note = it }
                        load()
                        if (!needsSetup) break
                    }
                    val step = setup
                    if (step is SetupStep.Pairing) setup = followedPairing(step, now)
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
        myName = service.ask(Asks.Me(name = name.trim())).name
        note = SEEN_SOON
    }

    /** A service from before D371 knows of no picture, and nothing is said of one. */
    private suspend fun loadMyPicture() {
        val mine = try {
            service.ask(Asks.MyPicture())
        } catch (_: ServiceError) {
            null
        }
        hasMyPicture = mine != null
        myPicture = mine?.picture?.ifEmpty { null }
    }

    /** Opens the picture chosen, to be cut; [photo] is one just taken for this, and goes. */
    fun cutPicture(from: android.graphics.ImageDecoder.Source, photo: File? = null) {
        viewModelScope.launch {
            try {
                cutting = withContext(Dispatchers.IO) { openedPicture(from) }
            } catch (e: NotOpened) {
                say(e.message.orEmpty())
            } finally {
                photo?.delete()
            }
        }
    }

    /** Gives the square to the service, which keeps what draws it and nothing else; this app's own file of it goes. */
    fun useMyPicture(p: android.graphics.Bitmap, cut: Cut) {
        if (settingPicture) return
        settingPicture = true
        val first = myPicture == null
        val file = File(cache("outgoing"), "own-${System.currentTimeMillis()}.jpg")
        act {
            try {
                val made = withContext(Dispatchers.IO) { madePicture(p, cut)?.also(file::writeBytes) }
                if (made == null) {
                    note = CANNOT_OPEN_PICTURE
                } else {
                    service.ask(Asks.MyPicture(picture = file.path))
                    note = if (first) SEEN_SOON else SEEN_SOON_COPY
                }
                cutting = null
            } finally {
                file.delete()
                settingPicture = false
            }
        }
    }

    fun removeMyPicture() = act {
        service.ask(Asks.MyPicture(picture = ""))
        note = SEEN_SOON_COPY
    }

    /** What a list of people shows for one of them: for the person themselves, whom the service gives no picture of, their own. */
    fun pictureOf(you: Boolean, picture: String?): String? = if (you) myPicture else picture

    /** Calls someone by the name they gave themselves again. */
    fun clearName(id: Id) = act {
        service.ask(Asks.Contact(who = id.ref, name = ""))
    }

    /**
     * Sets the picture this person sees for someone: a file of the one
     * folder or on this phone; empty clears it. Only this person sees it.
     */
    fun setPicture(id: Id, from: String) = act {
        service.ask(Asks.Contact(who = id.ref, picture = from))
        if (from.isNotEmpty()) note = "Picture set"
    }

    /** A picture picked on the phone, as someone's: copied here first, for the service to read. */
    fun pictureFrom(id: Id, uri: android.net.Uri) = act {
        val app = getApplication<Application>()
        val copy = File(cache("outgoing"), "picture-${System.currentTimeMillis()}")
        withContext(Dispatchers.IO) {
            app.contentResolver.openInputStream(uri)?.use { input ->
                copy.outputStream().use { input.copyTo(it) }
            }
        }
        service.ask(Asks.Contact(who = id.ref, picture = copy.path))
        copy.delete()
        note = "Picture set"
    }

    /** A picture that came in a conversation, as the picture of whom it is with. */
    fun pictureFromMessage(who: ConversationId, a: Attached) = act {
        val kept = inCache.picture(who, a)
        if (!kept.exists()) {
            cache("pictures")
            service.ask(
                Asks.SaveAttachment(who = who.whoRef, group = who.groupRef, id = a.messageId.ref, index = a.index.toLong(), to = kept.path),
            )
        }
        service.ask(Asks.Contact(who = who.ref, picture = kept.path))
        note = "Picture set"
    }

    /** Renames one of the person's devices, this one or another, on all of them. */
    fun renameDevice(key: Id, name: String) = act {
        try {
            service.ask(Asks.DeviceRename(device = key.ref, name = name.trim()))
        } catch (e: ServiceError) {
            if (e.status == Records.STATUS_UNKNOWN_REQUEST) {
                note = UNKNOWN_HERE
            } else {
                throw e
            }
        }
    }

    /** Moves a file or folder into another folder, under the same name. */
    fun moveTo(from: String, folder: String) = act {
        val name = from.substringAfterLast('/')
        service.ask(Asks.Move(from = from, to = joined(folder, name)))
        note = "Moved $name to " + (folder.substringAfterLast('/').ifEmpty { "your files" })
    }

    /** A folder's folders, and whether it is a folder of people, for choosing where to move something. */
    suspend fun foldersIn(folder: String): Pair<List<FileEntry>, Boolean> {
        val reply = service.ask(Asks.Files(path = folder))
        return reply.files.map(::fileFrom).filter { it.folder } to placeFrom(reply.place).category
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
                        service.ask(Asks.Save(path = at, to = copy.path))
                        makeThumb(copy, f.pdf, small, 192)
                    } catch (_: Exception) {
                    } finally {
                        copy.delete()
                    }
                }
                inCache.used(small)
                if (small.exists()) android.graphics.BitmapFactory.decodeFile(small.path) else null
            }
        }
    }

    /** A picture that came with a message, small, made off the window's thread. */
    suspend fun smallPicture(kept: File): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
        val small = File(cache("thumbs"), "msg-" + kept.name + ".png")
        inCache.used(kept)
        inCache.used(small)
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
    fun openShared(who: ConversationId, fromCall: Boolean = false) = act {
        val at = sharedFolder(who)
        if (at == null) {
            note = "There is no folder shared with them yet."
            return@act
        }
        if (fromCall) callAside = true
        cameFrom = here().takeUnless { fromCall }
        cameTo = at
        screen = Screen.Files
        path = at
    }

    /**
     * The path of the folder shared with someone, or with a group by its
     * conversation's id, as the service lists each category's folders.
     */
    private suspend fun sharedFolder(who: ConversationId): String? {
        val top = service.ask(Asks.Files(path = ""))
        val categories = top.files.filter { it.category == true }.map { it.name }
        var found: String? = null
        for (c in categories) {
            for (f in service.ask(Asks.Files(path = c)).files) {
                if (conversationOf(f) == who) found = joined(c, f.name)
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
    fun shareIncoming(what: Incoming, who: Id, name: String, message: String) = act {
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
                service.ask(Asks.Say(who = who.ref, text = text, attach = copies))
            } else if (copies.isNotEmpty()) {
                val to = sharedFolder(ConversationId.with(who))
                if (to == null) {
                    note = "There is no folder shared with them yet."
                    return@act
                }
                for (c in copies) service.ask(Asks.Put(from = c, to = to))
            }
            note = "Shared with $name"
        } finally {
            dir.deleteRecursively()
        }
    }

    /** Goes to the conversation with whoever a shared folder is shared with. */
    fun openConversation(who: ConversationId) {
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
    val callConversation: ConversationId?
        get() = callGroup?.let(ConversationId::of) ?: callWho?.let { who ->
            people.firstOrNull { !it.isGroup && sameWho(who, it.id.id) }?.id ?: ConversationId.with(who)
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
const val ADD_DEVICE = "add device"
const val HELP_BACK = "help back"

/** How often, and how many times, a phone that came back asks for its own name ([AppModel]). */
private const val NAME_AGAIN_MS = 3_000L
private const val NAME_TRIES = 20
const val COME_BACK = "come back"

/** How long after the last press how many copies are wanted is sent. */
private const val WANT_SETTLED_MS = 700L
const val SETUP = "setup"

/**
 * Why a device was not added by the code typed, in the service's words, as
 * it says them, only begun with a capital and ended with a full stop: a
 * code from Cardinal 0.1 ("That is from Cardinal 0.1. Both devices need
 * Cardinal Contact.") and one whose device speaks other labels ("the device
 * showing the code speaks something this app doesn't") among them (D313).
 */
fun pairingTrouble(said: String?): String {
    val s = said.orEmpty().trim()
    if (s.isEmpty()) return "That code added no device. Check it on the new device, and try again."
    return s.replaceFirstChar { it.uppercase() }.let { if (it.endsWith('.')) it else "$it." }
}

/** Why an invitation did not connect, as a sentence that says what to do. */
fun invitationTrouble(said: String?): String {
    val s = said.orEmpty().trim()
    return when {
        s.isEmpty() -> "That didn't connect. Check what you pasted, or ask them to send it again."
        // Only the service's own word for it: any other failure, as of
        // reaching them, is said as the service says it.
        s.contains("not an invitation", ignoreCase = true) ->
            "This isn't a Cardinal invitation. Ask them to send it again."
        else -> s.replaceFirstChar { it.uppercase() }.let { if (it.endsWith('.')) it else "$it." }
    }
}

private const val RING_OFF_ASIDE = "ring-off"
