package network.cardinal.client

import network.cardinal.client.wire.Typed
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Ref
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Keeps the Cardinal service running. It is the same program every platform
 * runs, unpacked by Android as a library because that is the one place an app
 * may run a program from.
 *
 * It also rings: a call can come while no window is open or the screen is off,
 * so this, and not the window, watches for one.
 */
class CardinalService : Service() {
    private var process: Process? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watching = false
    private var bluetooth: BluetoothBridge? = null
    @Volatile private var ringing: String? = null

    /** The call ringing here, until it is answered or ends: one that ends unanswered was missed. */
    @Volatile private var rang: Records.Call? = null

    /** The group that rang, as it is shown, for its missed call's words; null between two. */
    @Volatile private var rangShown: String? = null
    private var onCall = false

    /** What this person hears while a call of theirs rings. */
    private val ringback by lazy { Ringback(this) }
    private var networks: ConnectivityManager.NetworkCallback? = null

    /** Hears every network, VPNs too, for [sayInterfaceKinds]. */
    private var kinds: ConnectivityManager.NetworkCallback? = null
    private var power: BroadcastReceiver? = null
    @Volatile private var plugged = false
    @Volatile private var metered = true
    private val conditions = Conditions()
    /**
     * Where the phone's conditions are said: a connection kept open while
     * this service runs, since what is said lapses when the connection it
     * was said on closes (D291).
     */
    private val held by lazy { HeldLink.at(socketPath(this)) }
    private var screen: BroadcastReceiver? = null
    private val nudges = Nudges()
    private val nudged = Channel<Unit>(Channel.CONFLATED)
    /**
     * Held while the service runs on Wi-Fi: without it Android drops the
     * multicast that finds devices on the same network (`hosts.md#local-discovery`).
     */
    private val multicast by lazy {
        applicationContext.getSystemService(android.net.wifi.WifiManager::class.java)
            ?.createMulticastLock("cardinal:discovery")
            ?.apply { setReferenceCounted(false) }
    }
    private val awake by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "cardinal:looking")
            .apply { setReferenceCounted(false) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == DECLINE) {
            Notices.declined = rang?.id?.let(::Id)
            scope.launch { runCatching { ServiceLink(socketPath(this@CardinalService)).ask(Asks.CallEnd()) } }
            return START_STICKY
        }
        foreground(onCall)
        if (process?.isAlive != true) {
            // Said before it starts, so the service never offers a carrier's address it took for a local network's.
            sayInterfaceKinds()
            process = launch()
        }
        if (!watching) {
            watching = true
            scope.launch { watchCalls() }
            scope.launch { watchMessages() }
            scope.launch { tell() }
            // A trial has nobody to look for.
            if (!Trial.ON) {
                TestPrograms.watch(this)
                watchNetwork()
                watchKinds()
                watchPower()
                watchWaking()
                bluetooth = BluetoothBridge(this, bridgePath(this), scope).also { it.start() }
                nowAndThen()
            }
        }
        when (intent?.action) {
            LOOK -> lookAgain("now and then")
            // The window opened.
            WAKE -> woke("the app opened")
        }
        return START_STICKY
    }

    /**
     * A phone asleep runs no timers, so when it moves between networks, off
     * the home Wi-Fi say, nothing in the service notices that the people it
     * was in touch with are now out of reach. Android tells the app instead;
     * the phone is then kept awake long enough to find them again, through
     * their always-on devices where it must.
     */
    private fun watchNetwork() {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = lookAgain("a network came")
            override fun onLost(network: Network) {
                onWifi(false)
                lookAgain("a network went")
            }
            override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) =
                lookAgain("the network changed")
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                onWifi(capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
                val now = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                metered = now
                tellConditions()
            }
        }
        val connectivity = getSystemService(ConnectivityManager::class.java)
        metered = connectivity.isActiveNetworkMetered
        connectivity.registerDefaultNetworkCallback(callback)
        networks = callback
    }

    /**
     * Tells the service which of the phone's interfaces are a mobile
     * carrier's and which a VPN's ([InterfaceKinds]), which it cannot tell
     * by their names alone: so it offers neither a carrier's address
     * (`eth0` on the emulator) nor a VPN's before a local network's (D316).
     * The file is written whole, from every network Android lists, VPN
     * tested first: a VPN over mobile data carries both transports. An
     * interface Android lists no more keeps what it last said of it
     * ([InterfaceKinds.next]).
     */
    private fun sayInterfaceKinds() {
        val connectivity = getSystemService(ConnectivityManager::class.java) ?: return
        synchronized(InterfaceKinds) {
            runCatching {
                // Deprecated since API 31 for the callbacks, which this does not replace: what is listed now, whole.
                @Suppress("DEPRECATION")
                val all = connectivity.allNetworks
                val seen = all.mapNotNull { n ->
                    val caps = connectivity.getNetworkCapabilities(n) ?: return@mapNotNull null
                    InterfaceKinds.Seen(
                        connectivity.getLinkProperties(n)?.interfaceName,
                        vpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
                        cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                    )
                }
                val file = File(filesDir, InterfaceKinds.FILE)
                val previous = if (file.isFile) file.readText() else ""
                InterfaceKinds.write(filesDir, InterfaceKinds.next(previous, seen))
            }
        }
    }

    /**
     * Writes [sayInterfaceKinds] again whenever any network comes, goes or
     * changes: not the default network's callback, which never hears of
     * mobile data while Wi-Fi is on, and a request that takes VPNs too.
     * Mobile data that comes up while Wi-Fi is on is in the background
     * unless some app asks for it, and Android tells only an app that
     * holds CHANGE_NETWORK_STATE of such a network.
     */
    private fun watchKinds() {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = sayInterfaceKinds()
            override fun onLost(network: Network) = sayInterfaceKinds()
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = sayInterfaceKinds()
            override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) = sayInterfaceKinds()
        }
        val request = NetworkRequest.Builder()
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        runCatching { getSystemService(ConnectivityManager::class.java).registerNetworkCallback(request, callback) }
            .onSuccess { kinds = callback }
    }

    /** Takes the multicast lock on Wi-Fi, and lets it go off it. */
    private fun onWifi(wifi: Boolean) {
        val lock = multicast ?: return
        runCatching { if (wifi && !lock.isHeld) lock.acquire() else if (!wifi && lock.isHeld) lock.release() }
    }

    /**
     * Whether the phone is on its charger. Plugged in and on a network that
     * is not metered, it helps others: it carries its groups' calls and
     * relays for this person's devices, which costs it battery and data
     * otherwise.
     */
    private fun watchPower() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                plugged = intent.action == Intent.ACTION_POWER_CONNECTED
                tellConditions()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        power = receiver
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        plugged = (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
    }

    /**
     * Tells the service, which cannot see the phone's power or network
     * itself, when either changes: so the phone [helps others](hosts.md#devices-that-help)
     * only while charging on a network that is not metered.
     */
    private fun tellConditions() {
        scope.launch {
            synchronized(conditions) {
                if (!conditions.toTell(plugged, metered)) return@launch
            }
            val p = plugged
            val m = metered
            val ok = runCatching {
                withContext(Dispatchers.IO) { held.ask(Asks.Conditions(pluggedIn = p, metered = m)) }
            }.isSuccess
            if (ok) synchronized(conditions) { conditions.told(p, m) }
        }
    }

    /**
     * When the phone wakes: the screen comes on, or Android leaves its idle
     * for a while (its maintenance window, as far as an app can see one).
     */
    private fun watchWaking() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_ON -> woke("the screen came on")
                    PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED ->
                        if (!getSystemService(PowerManager::class.java).isDeviceIdleMode) woke("the phone left its idle")
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
        }
        // System broadcasts: not exported is enough to hear them.
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        screen = receiver
    }

    private fun woke(why: String) {
        awake.acquire(LOOKING_FOR)
        synchronized(nudges) { nudges.wake(SystemClock.elapsedRealtime(), why) }
        nudged.trySend(Unit)
    }

    /**
     * Says what [nudges] holds, once each burst has settled, and no more
     * often than it allows: it waits, and does not poll.
     */
    private suspend fun tell() {
        for (x in nudged) {
            while (true) {
                val wait = synchronized(nudges) { nudges.dueIn(SystemClock.elapsedRealtime()) } ?: break
                if (wait > 0) delay(wait)
                val said = synchronized(nudges) { nudges.take(SystemClock.elapsedRealtime()) } ?: continue
                val asked = if (said.cmd == Nudges.WAKE) Asks.Wake() else Asks.NetworkChanged(why = said.why)
                val ok = try {
                    ServiceLink(socketPath(this@CardinalService)).ask(asked)
                    true
                } catch (_: java.io.IOException) {
                    false
                } catch (_: ServiceError) {
                    // A service that does not know `wake` yet hears what a network change says.
                    if (said.cmd == Nudges.WAKE) runCatching {
                        ServiceLink(socketPath(this@CardinalService)).ask(Asks.NetworkChanged(why = said.why))
                    }
                    true
                }
                // The service is away: said again when it is back (watchCalls).
                if (!ok) {
                    synchronized(nudges) { nudges.unsaid(said, SystemClock.elapsedRealtime()) }
                    break
                }
            }
        }
    }

    /**
     * And now and then anyway, which Android allows even in its deepest
     * sleep: a connection can die with no change to see, as when a carrier
     * forgets the phone's address.
     */
    private fun nowAndThen() {
        val look = PendingIntent.getService(
            this, 4, Intent(this, CardinalService::class.java).setAction(LOOK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + LOOK_EVERY,
            look,
        )
    }

    private fun lookAgain(why: String) {
        awake.acquire(LOOKING_FOR)
        synchronized(nudges) { nudges.networkChanged(SystemClock.elapsedRealtime(), why) }
        nudged.trySend(Unit)
        if (why == "now and then") nowAndThen()
    }

    /**
     * Running, and while on a call, using the microphone: Android lets a
     * service hear only when it has said so.
     */
    private fun foreground(calling: Boolean) {
        val channel = NotificationChannel(CHANNEL, NAME, NotificationManager.IMPORTANCE_MIN)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        Notices.channel(this)
        callsChannel(this)
        val note = Notification.Builder(this, CHANNEL)
            .setContentTitle("$NAME is running")
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .build()
        // dataSync stops after six hours a day from Android 15.
        var types = if (Build.VERSION.SDK_INT >= 34) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        }
        if (calling && Build.VERSION.SDK_INT >= 30) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        // On Android 10 and 11 a Bluetooth scan goes on in the background
        // only for a service of the location type, with location allowed.
        val location = Build.VERSION.SDK_INT <= 30 &&
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (location) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        try {
            startForeground(1, note, types)
        } catch (e: RuntimeException) {
            // Android lets a service start hearing, or locating, only while
            // the person is using the app. Without it the call still carries
            // their voice while the window is open, and Bluetooth scans while
            // it is.
            val without = types and ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE.inv() and
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION.inv()
            if (calling || location) startForeground(1, note, without)
        }
    }

    private suspend fun watchCalls() {
        val link = ServiceLink(socketPath(this))
        link.news().collect { alive ->
            // A service just started knows nothing of power or network yet,
            // and what could not be said to it while it was away is said now.
            if (!alive) synchronized(conditions) { conditions.forget() }
            if (alive) {
                tellConditions()
                nudged.trySend(Unit)
            }
            val reply = if (alive) runCatching { link.ask(Asks.Call()) }.getOrNull() else null
            val call = reply?.call
            val state = call?.state
            val who = call?.name
            missedOrNot(call, state, reply?.ended)
            // A copy on another of the person's devices (a service before 0.1.18 has none).
            if (alive) runCatching { Notices.clip(this, link.ask(Asks.Clip())) }
            if (state == Records.Call.STATE_RINGING && who != null && call != null) {
                val (title, text) = ringWords(link, call, who)
                ring(title, text)
            } else {
                stopRinging()
            }
            val calling = state == Records.Call.STATE_LIVE || state == Records.Call.STATE_CALLING
            if (calling != onCall) {
                onCall = calling
                foreground(calling)
            }
            ringback.set(state == Records.Call.STATE_CALLING)
        }
    }

    /**
     * New messages, told of as notifications ([Notices]). The service says
     * only that something changed; news that comes while the last look is
     * under way is looked at once, after it.
     */
    private suspend fun watchMessages() {
        val poke = Channel<Unit>(Channel.CONFLATED)
        scope.launch {
            for (x in poke) {
                try {
                    Notices.look(this@CardinalService)
                } catch (_: java.io.IOException) {
                } catch (_: ServiceError) {
                }
                delay(300)
            }
        }
        ServiceLink(socketPath(this)).news().collect { alive ->
            if (alive) poke.trySend(Unit) else Notices.forget()
        }
    }

    /**
     * A call that rang here and then ended, or gave way to another, without
     * being answered here, was missed, unless it was declined here, or the
     * service says ([ended]) it was answered or declined on another of the
     * person's devices. (A service from before 0.1.18 does not say.)
     */
    private fun missedOrNot(call: Records.Call?, state: String?, ended: Records.CallEnded?) {
        if (state == Records.Call.STATE_RINGING) {
            rang = call
            return
        }
        val was = rang ?: return
        rang = null
        val id = Id(was.id)
        if (state == Records.Call.STATE_LIVE && call?.id.contentEquals(was.id)) return
        if (Notices.declined == id) return
        if (takenElsewhere(id, ended?.id?.let(::Id), ended?.how)) return
        Notices.missed(this, was, rangShown)
    }

    /**
     * What a ring's notification says: who, and how. In a group, that it is
     * a group call and who is calling, where the service says; a group made
     * for a call is named by its members as this person names them.
     */
    private suspend fun ringWords(link: ServiceLink, call: Records.Call, name: String): Pair<String, String> {
        rangShown = null
        val now = callNowFrom(call)
        val group = call.group ?: return name to "Is calling you"
        val caller = now.callerName
        val title = if (now.forCall) {
            runCatching {
                callGroupShown(
                    link.ask(Asks.GroupMembers(group = Ref.Id(group))).members.map(::memberFrom),
                )
            }.getOrNull() ?: name
        } else {
            name
        }
        rangShown = title
        return ringNotice(caller, title)
    }

    /** Rings as a phone call does: over the lock screen, turning it on, until answered. */
    private fun ring(who: String, text: String = "Is calling you") {
        if (ringing == who + "\u0000" + text) return
        ringing = who + "\u0000" + text
        val notes = getSystemService(NotificationManager::class.java)
        callsChannel(this)
        val open = activity(RING, 1)
        val answer = activity(ANSWER, 2)
        val decline = PendingIntent.getService(
            this, 3, Intent(this, CardinalService::class.java).setAction(DECLINE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = Notification.Builder(this, CALLS)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(who)
            .setContentText(text)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
        if (Build.VERSION.SDK_INT >= 31) {
            // The call style shows this name over the text: the group, and
            // the text says it is a group call and who is calling.
            val person = android.app.Person.Builder().setName(who).setImportant(true).build()
            builder.setStyle(Notification.CallStyle.forIncomingCall(person, decline, answer))
        } else {
            builder.addAction(Notification.Action.Builder(null, "Decline", decline).build())
            builder.addAction(Notification.Action.Builder(null, "Answer", answer).build())
        }
        val note = builder.build()
        note.flags = note.flags or Notification.FLAG_INSISTENT
        notes.notify(RINGING, note)
        main.postDelayed(light, LIT_AFTER)
    }

    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    /**
     * The window a ring opens turns the screen on. Where it has not, as on
     * a phone that does not let a call fill the screen, this does, until the
     * ringing stops: a ring nobody sees looks like no call at all.
     */
    private val light = Runnable {
        val power = getSystemService(PowerManager::class.java)
        if (ringing != null && !power.isInteractive) runCatching { lit.acquire(LIT_FOR) }
    }

    @Suppress("DEPRECATION")
    private val lit by lazy {
        getSystemService(PowerManager::class.java).newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
            "cardinal:ring",
        ).apply { setReferenceCounted(false) }
    }

    private fun stopRinging() {
        if (ringing == null) return
        ringing = null
        main.removeCallbacks(light)
        runCatching { if (lit.isHeld) lit.release() }
        getSystemService(NotificationManager::class.java).cancel(RINGING)
    }

    private fun activity(action: String, code: Int): PendingIntent = PendingIntent.getActivity(
        this, code,
        Intent(this, MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * Starts the service. On data another version wrote it stops at once,
     * having changed nothing, and the window asks its program why.
     */
    private fun launch(): Process {
        Trial.settings(this)
        val builder = program(this)
        // Where other apps' programs are handed over (ApplicationBridge.kt).
        builder.environment()["CARDINAL2_APP_BRIDGE"] = appBridgePath(this)
        // The device's key for its secrets, from the Android Keystore, on
        // standard input (D147). Where the Keystore gives none, the service
        // keeps them as files and says so.
        val key = DeviceKey.line(this)
        if (key != null) builder.environment()["CARDINAL2_SECRETS"] = "stdin"
        builder.redirectErrorStream(true)
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(File(filesDir, "service.log")))
        val started = builder.start()
        try {
            started.outputStream.use { if (key != null) it.write(key.toByteArray()) }
        } catch (_: java.io.IOException) {
            // It stopped at once; why is in its log, which the window reads.
        }
        return started
    }

    override fun onDestroy() {
        networks?.let { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(it) }
        kinds?.let { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(it) }
        power?.let { unregisterReceiver(it) }
        screen?.let { unregisterReceiver(it) }
        if (awake.isHeld) awake.release()
        onWifi(false)
        bluetooth?.stop()
        scope.cancel()
        stopRinging()
        ringback.set(false)
        process?.destroy()
        runCatching { held.close() }
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "service"
        private const val CALLS = "calls"
        private const val RINGING = 2

        /** How long a ring's window has to turn the screen on, and how long it stays on at most: a call rings 45 s. */
        private const val LIT_AFTER = 1_500L
        private const val LIT_FOR = 50_000L

        /**
         * How a call rings. Made as the service starts, not at the first
         * call, so that the phone's settings show it before one comes.
         */
        private fun callsChannel(context: Context) {
            val tone = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CALLS, "Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE), tone)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 1000, 1000)
                },
            )
        }

        /** What in the phone's settings keeps a call from ringing here, if anything does. */
        fun ringOff(context: Context): RingOff? {
            val notes = context.getSystemService(NotificationManager::class.java)
            val calls = notes.getNotificationChannel(CALLS)
            return ringOffOf(notes.areNotificationsEnabled(), calls?.importance, calls == null || calls.sound != null)
        }

        /** The phone's settings where [off] is put right. */
        fun ringSettings(context: Context, off: RingOff): Intent {
            val at = if (off == RingOff.EVERYTHING) {
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            } else {
                Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, CALLS)
            }
            return at.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

        /** Opens the window on a call that is ringing. */
        const val RING = "network.cardinal.client.RING"

        /** Opens the window and answers. */
        const val ANSWER = "network.cardinal.client.ANSWER"
        private const val DECLINE = "network.cardinal.client.DECLINE"
        private const val LOOK = "network.cardinal.client.LOOK"

        /** The window opened: the phone is awake, and its service is told. */
        const val WAKE = "network.cardinal.client.WAKE"

        /** How long the phone stays awake to find people again: checks take 11 s. */
        private const val LOOKING_FOR = 45_000L

        /** How often the phone looks anyway. */
        private const val LOOK_EVERY = 15 * 60_000L

        fun socketPath(context: Context): String = File(context.filesDir, "s").path

        /**
         * Where the service takes connections of other apps' programs, which
         * this app names ([ApplicationBridge]): its application interface's
         * bridge (`CARDINAL2_APP_BRIDGE`).
         */
        fun appBridgePath(context: Context): String = File(context.filesDir, "a").path

        /** Where the service listens for this app's Bluetooth (`BluetoothBridge`). */
        fun bridgePath(context: Context): String = File(context.filesDir, "b").path

        /** The service's program, with where its data is, and what it is asked. */
        private fun program(context: Context, vararg asked: String): ProcessBuilder {
            // The 2 line's service program (`cardinald2`), named by the node's
            // `cardinal_update::DAEMON_BIN`, as a library Android unpacks.
            val program = File(context.applicationInfo.nativeLibraryDir, "libcardinald2.so").path
            val home = File(context.filesDir, "cardinal")
            home.mkdirs()
            val builder = ProcessBuilder(program, *asked)
            // The 2 line reads `CARDINAL2_*` alone (the node's paths.rs).
            builder.environment()["CARDINAL2_HOME"] = home.path
            builder.environment()["CARDINAL2_SOCKET"] = socketPath(context)
            builder.environment()["CARDINAL2_BLE_BRIDGE"] = bridgePath(context)
            builder.environment()["HOME"] = context.filesDir.path
            builder.environment()["CARDINAL2_LOG"] = "info,cardinald=debug"
            // Which interfaces are a carrier's or a VPN's, as Android says (sayInterfaceKinds, D316).
            builder.environment()[InterfaceKinds.VARIABLE] = File(context.filesDir, InterfaceKinds.FILE).path
            // For tests: a `test-router` file names the router the service
            // is to see (a hardware address), and a router asked is on
            // loopback, where nothing answers, so no real one is asked.
            val router = File(context.filesDir, "test-router")
            if (router.exists()) {
                builder.environment()["CARDINAL2_TEST_ROUTER_MAC"] = router.readText().trim()
                builder.environment()["CARDINAL2_TEST_GATEWAY"] = "127.0.0.1:9"
            }
            // And `test-environment`: a line for each of the service's own
            // settings for tests, NAME=value, such as how soon copies are counted.
            val tests = File(context.filesDir, "test-environment")
            if (tests.exists()) {
                for (line in tests.readLines()) {
                    val (name, value) = line.split('=', limit = 2).takeIf { it.size == 2 } ?: continue
                    if (name.startsWith("CARDINAL2_TEST_")) builder.environment()[name] = value.trim()
                }
            }
            return builder
        }

        /**
         * What the program answers to `--store` or `--clear`: one record in
         * the base encoding, numbered as a reply is ([ServiceLink.programSaid]), and nothing
         * is started. A phone has no `cardinal` command, so the program
         * itself says what data it would start on, and clears it. Its no is
         * a [ServiceError], with why. Nothing where it could not be asked,
         * or said something else. Not to be called on the main thread: it
         * counts what is there.
         */
        private fun says(context: Context, option: String): Result<Typed>? = try {
            val asked = program(context, option).redirectError(ProcessBuilder.Redirect.to(File("/dev/null"))).start()
            val said = asked.inputStream.use { it.readBytes() }
            asked.waitFor()
            try {
                Result.success(ServiceLink.programSaid(option, said))
            } catch (e: ServiceError) {
                Result.failure(e)
            }
        } catch (_: java.io.IOException) {
            // Malformed too: what it said was not one record.
            null
        }

        /** The last thing the service's program said before it stopped, or nothing. */
        fun lastSaid(context: Context): String = try {
            val log = File(context.filesDir, "service.log")
            java.io.RandomAccessFile(log, "r").use { f ->
                val from = maxOf(0L, f.length() - 2048)
                f.seek(from)
                val tail = ByteArray((f.length() - from).toInt())
                f.readFully(tail)
                String(tail).trim().lines().lastOrNull().orEmpty()
            }
        } catch (_: java.io.IOException) {
            ""
        }

        /** What data the service would start on, or nothing if its program cannot say. */
        fun store(context: Context): Store? = (says(context, "--store")?.getOrNull() as Records.Program.Store?)?.let(::storeFrom)

        /**
         * Removes what the service wrote, so that the phone can be set up
         * again. Nothing when done, or why it was not, in the program's words.
         */
        fun clear(context: Context): String? {
            val said = says(context, "--clear") ?: return "Cardinal Contact's data could not be removed."
            return if (said.isSuccess) null
            else said.exceptionOrNull()?.message?.takeIf { it.isNotEmpty() } ?: "Cardinal Contact's data could not be removed."
        }
    }
}
