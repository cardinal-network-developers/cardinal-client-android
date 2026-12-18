package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.NotAsDeclared
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Records.BridgeAsks
import network.cardinal.client.wire.Records.BridgeSays
import network.cardinal.client.wire.Typed
import network.cardinal.client.wire.Wire
import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertisingSet
import android.bluetooth.le.AdvertisingSetCallback
import android.bluetooth.le.AdvertisingSetParameters
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The service UUID under which Cardinal devices advertise (`carriers/ble.md`). */
val CARDINAL_UUID: UUID = UUID.fromString("9aff7475-3349-47e9-9d08-96d65641b52f")

/** The permissions Bluetooth needs on this phone. */
fun bluetoothPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= 31) {
    arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
    )
} else {
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
}

fun hasBluetoothPermissions(context: Context): Boolean =
    bluetoothPermissions().all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }


/**
 * The bridge's messages on its socket: records declared with the
 * interface's (`Records.BridgeSays`, `Records.BridgeAsks`), each with its
 * length before it, four bytes, most significant first, since the socket
 * is a stream (the service's `ble/bridge.rs`).
 */
object BridgeWire {
    /** A message with its length before it. */
    fun framed(message: Typed): ByteArray {
        val m = Wire.encode(message)
        require(m.size <= Records.MAX_BRIDGE_MESSAGE) { "a message of ${m.size} bytes" }
        return java.nio.ByteBuffer.allocate(4 + m.size).putInt(m.size).put(m).array()
    }

    /**
     * What the service says next; null where the connection ended. What is
     * not one of its messages is [Malformed].
     */
    fun receive(input: InputStream): Typed? {
        val data = DataInputStream(input)
        val message = try {
            val n = data.readInt()
            if (n < 0 || n > Records.MAX_BRIDGE_MESSAGE) throw Malformed("a message of ${n.toUInt()} bytes")
            ByteArray(n).also(data::readFully)
        } catch (_: EOFException) {
            return null
        }
        return Wire.read(message, BridgeAsks.KINDS) ?: throw NotAsDeclared("a message that is not the service's")
    }

    /** The six bytes of an address as Android writes it, `AA:BB:CC:DD:EE:FF`. */
    fun address(text: String): ByteArray {
        val bytes = text.split(':').map { it.toInt(16).toByte() }.toByteArray()
        require(bytes.size == 6) { "$text is no address" }
        return bytes
    }

    /** An address as Android reads it. */
    fun address(bytes: ByteArray): String = bytes.joinToString(":") { "%02X".format(it) }
}

/** Why the bridge is not worked with: the service speaks another, or does not answer. */
class BridgeDiffers(message: String? = null) : IOException(message)

/**
 * The phone's Bluetooth, driven by the Cardinal service: the service is a
 * program of its own and cannot reach Android's Bluetooth, so this, in the
 * app, advertises, scans and opens L2CAP channels when it asks, over a
 * local socket ([BridgeWire]; the service's `ble/bridge.rs` says how it
 * goes). Each channel is a connection of its own to that socket, its bytes
 * copied both ways.
 *
 * The app and the service are of one build, and say so first: one of
 * another version is not worked with. Why is then said in Settings
 * ([trouble]), and it is tried again every [TRY_AGAIN_MS], since an update
 * may be about to put it right.
 *
 * Channels are insecure: no Bluetooth pairing. The link session over them
 * is what proves who is at the other end and what encrypts.
 *
 * When the phone's Bluetooth goes away under it (turned off, or its stack
 * restarted after a crash, which takes the listening channel, the scan and
 * the advertisement with it), the control connection ends, and the service
 * starts the radio again on the next one: otherwise it would go on
 * advertising a PSM nothing listens on, and see nobody.
 */
@SuppressLint("MissingPermission")
class BluetoothBridge(private val context: Context, private val path: String, private val scope: CoroutineScope) {
    private val adapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter
    @Volatile private var out: OutputStream? = null
    /** The control connection now, for [restart]. */
    @Volatile private var controlSocket: LocalSocket? = null
    @Volatile private var server: BluetoothServerSocket? = null
    private val advertising = mutableListOf<AdvertisingSetCallback>()
    private var scanning: ScanCallback? = null
    /**
     * Devices seen, by address: a random address is connected as it was
     * seen. At most [SEEN_MAX], the one seen longest ago going first.
     */
    private val seen = object : java.util.LinkedHashMap<String, BluetoothDevice>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BluetoothDevice>?) = size > SEEN_MAX
    }
    private var stateReceiver: BroadcastReceiver? = null

    fun start() {
        running = this
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                tellState()
                val now = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                if (now == BluetoothAdapter.STATE_TURNING_OFF || now == BluetoothAdapter.STATE_OFF) restart()
            }
        }
        context.registerReceiver(receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        stateReceiver = receiver
        scope.launch(Dispatchers.IO) {
            var unanswered = 0
            while (isActive) {
                var wait = 2000L
                try {
                    control { unanswered = 0 }
                } catch (e: BridgeDiffers) {
                    // Once, it may be the service starting again.
                    unanswered += 1
                    if (e.message != null || unanswered > 1) {
                        Log.w(TAG, "the bridge: ${e.message ?: "the service did not answer"}")
                        trouble = BLUETOOTH_DIFFERENT
                        wait = TRY_AGAIN_MS
                    }
                } catch (_: IOException) {
                }
                stopAll()
                delay(wait)
            }
        }
    }

    fun stop() {
        if (running === this) running = null
        stateReceiver?.let { runCatching { context.unregisterReceiver(it) } }
        stopAll()
    }

    private fun state(): BridgeSays.State {
        val why = when {
            adapter == null -> "this phone has no Bluetooth"
            !hasBluetoothPermissions(context) -> "Cardinal Contact may not use Bluetooth: allow it in the app's permissions"
            !adapter.isEnabled -> "Bluetooth is off on this phone"
            adapter.bluetoothLeAdvertiser == null -> "this phone cannot advertise over Bluetooth Low Energy"
            else -> null
        }
        // Whether the radio sends LE extended advertisements: one that does
        // not is too old for Cardinal, which the service says (`too_old`).
        val extended = why == null && runCatching { adapter!!.isLeExtendedAdvertisingSupported }.getOrDefault(false)
        return BridgeSays.State(extended, why)
    }

    private fun tellState() = say(state())

    /**
     * Ends the control connection, so that the service starts over on the
     * next: what it set up went with the phone's Bluetooth.
     */
    private fun restart() {
        val s = controlSocket ?: return
        runCatching { s.shutdownInput() }
        runCatching { s.shutdownOutput() }
        runCatching { s.close() }
    }

    /** Permissions were asked for, or may have changed: Android says nothing of it. */
    fun permissionsChanged() = scope.launch(Dispatchers.IO) { tellState() }

    companion object {
        /** The bridge the service in this process runs, for the window to tell of permissions. */
        @Volatile var running: BluetoothBridge? = null

        /** Why the bridge is not worked with, for Settings to say; null where it is. */
        @Volatile var trouble: String? = null

        private const val TAG = "CardinalBluetooth"

        /** How long the service may take to say it speaks this bridge. */
        private const val ANSWER_WITHIN_MS = 10_000

        /** How long until a bridge not worked with is tried again. */
        private const val TRY_AGAIN_MS = 10_000L
    }

    @Synchronized
    private fun say(m: Typed) {
        try {
            out?.write(BridgeWire.framed(m))
            out?.flush()
        } catch (_: IOException) {
        }
    }

    private fun connectSocket(): LocalSocket {
        val s = LocalSocket()
        s.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
        return s
    }

    /** The control connection: the service asks, this does. [accepted] once the service speaks this bridge. */
    private fun control(accepted: () -> Unit) {
        connectSocket().use { socket ->
            // The first message says this is the connection that drives the radio, and which bridge it speaks.
            socket.soTimeout = ANSWER_WITHIN_MS
            socket.outputStream.write(BridgeWire.framed(BridgeSays.Control(Records.BRIDGE_VERSION)))
            socket.outputStream.flush()
            val input = socket.inputStream
            val first = try {
                BridgeWire.receive(input)
            } catch (e: Malformed) {
                throw BridgeDiffers("the service's first message: ${e.message}")
            } catch (_: IOException) {
                // It took too long, or went away.
                null
            }
            when (first) {
                is BridgeAsks.Accepted -> if (first.version != Records.BRIDGE_VERSION) {
                    throw BridgeDiffers("the service speaks version ${first.version}, not ${Records.BRIDGE_VERSION}")
                }
                is BridgeAsks.Refused -> throw BridgeDiffers("the service, of version ${first.version}: ${first.why}")
                // A service from before this bridge says nothing this app can read.
                null -> throw BridgeDiffers()
                else -> throw BridgeDiffers("the service began with $first")
            }
            accepted()
            trouble = null
            socket.soTimeout = 0
            controlSocket = socket
            out = socket.outputStream
            tellState()
            try {
                while (true) {
                    val m = try {
                        BridgeWire.receive(input) ?: break
                    } catch (e: Malformed) {
                        throw BridgeDiffers("the service said: ${e.message}")
                    }
                    asked(m)
                }
            } finally {
                out = null
                controlSocket = null
            }
        }
    }

    /** Does what the service asks; what cannot be done is said so, where there is a way to say it. */
    private fun asked(m: Typed) {
        fun attempt(failed: ((String) -> Typed)? = null, work: (BluetoothAdapter) -> Unit) {
            try {
                work(adapter ?: throw IllegalStateException("no Bluetooth"))
            } catch (e: Exception) {
                failed?.let { say(it(e.toString())) }
            }
        }
        when (m) {
            is BridgeAsks.Listen -> attempt({ BridgeSays.ListenFailed(it) }) { listen(it) }
            is BridgeAsks.Unlisten -> closeServer()
            is BridgeAsks.Advertise -> attempt({ BridgeSays.AdvertiseFailed(it) }) { advertise(it, m.data) }
            is BridgeAsks.Unadvertise -> attempt { unadvertise(it) }
            is BridgeAsks.Scan -> attempt({ BridgeSays.ScanFailed(it) }) { scan(it) }
            is BridgeAsks.Unscan -> attempt { unscan(it) }
            is BridgeAsks.Connect -> attempt({ BridgeSays.ConnectFailed(m.id, it) }) {
                require(m.psm in 1..0xffff) { "${m.psm} is no PSM" }
                connect(it, m.id, BridgeWire.address(m.addr), m.random, m.psm.toInt())
            }
            else -> throw BridgeDiffers("the service said $m once it was under way")
        }
    }

    /** Closes the listening channel: forgotten first, so its accept knows it was this. */
    private fun closeServer() {
        val s = server
        server = null
        runCatching { s?.close() }
    }

    private fun listen(a: BluetoothAdapter) {
        closeServer()
        val s = try {
            a.listenUsingInsecureL2capChannel()
        } catch (e: Exception) {
            say(BridgeSays.ListenFailed(e.toString()))
            return
        }
        server = s
        say(BridgeSays.Listening(s.psm.toLong()))
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                val ch = try {
                    s.accept()
                } catch (_: IOException) {
                    // Not closed here: the phone's Bluetooth closed it.
                    if (server === s) restart()
                    break
                }
                bridge(ch, BridgeSays.Incoming(BridgeWire.address(ch.remoteDevice.address), true))
            }
        }
    }

    private fun connect(a: BluetoothAdapter, id: Long, addr: String, random: Boolean, psm: Int) {
        scope.launch(Dispatchers.IO) {
            try {
                val device = synchronized(seen) { seen[addr] } ?: if (Build.VERSION.SDK_INT >= 33) {
                    a.getRemoteLeDevice(addr, if (random) BluetoothDevice.ADDRESS_TYPE_RANDOM else BluetoothDevice.ADDRESS_TYPE_PUBLIC)
                } else {
                    a.getRemoteDevice(addr)
                }
                val ch = device.createInsecureL2capChannel(psm)
                ch.connect()
                bridge(ch, BridgeSays.Channel(id))
            } catch (e: Exception) {
                say(BridgeSays.ConnectFailed(id, e.toString()))
            }
        }
    }

    /** Copies a channel to a connection of its own to the service, both ways. */
    private fun bridge(ch: BluetoothSocket, head: Typed) {
        val s = try {
            connectSocket().also {
                it.outputStream.write(BridgeWire.framed(head))
                it.outputStream.flush()
            }
        } catch (e: IOException) {
            runCatching { ch.close() }
            return
        }
        fun pump(from: InputStream, to: OutputStream) = scope.launch(Dispatchers.IO) {
            val buf = ByteArray(4096)
            try {
                while (true) {
                    val n = from.read(buf)
                    if (n < 0) break
                    to.write(buf, 0, n)
                    to.flush()
                }
            } catch (_: IOException) {
            }
            runCatching { ch.close() }
            runCatching { s.close() }
        }
        pump(ch.inputStream, s.outputStream)
        pump(s.inputStream, ch.outputStream)
    }

    /** One extended advertisement with every tag in it: there is no legacy form. */
    private fun advertise(a: BluetoothAdapter, data: ByteArray) {
        unadvertise(a)
        val advertiser = a.bluetoothLeAdvertiser ?: return
        val uuid = ParcelUuid(CARDINAL_UUID)
        fun callback() = object : AdvertisingSetCallback() {
            override fun onAdvertisingSetStarted(set: AdvertisingSet?, txPower: Int, status: Int) {
                if (status != ADVERTISE_SUCCESS) {
                    say(BridgeSays.AdvertiseFailed("status $status"))
                }
            }
        }
        if (!a.isLeExtendedAdvertisingSupported) {
            say(BridgeSays.AdvertiseFailed("this phone's Bluetooth sends no extended advertisements"))
            return
        }
        val params = AdvertisingSetParameters.Builder()
            .setLegacyMode(false)
            .setConnectable(true)
            .setScannable(false)
            .setInterval(AdvertisingSetParameters.INTERVAL_LOW)
            .setTxPowerLevel(AdvertisingSetParameters.TX_POWER_MEDIUM)
            .build()
        val ad = AdvertiseData.Builder().addServiceUuid(uuid).addServiceData(uuid, data).build()
        val cb = callback()
        advertiser.startAdvertisingSet(params, ad, null, null, null, cb)
        advertising += cb
    }

    private fun unadvertise(a: BluetoothAdapter) {
        val all = advertising.toList()
        advertising.clear()
        all.forEach { cb -> runCatching { a.bluetoothLeAdvertiser?.stopAdvertisingSet(cb) } }
    }

    private fun scan(a: BluetoothAdapter) {
        unscan(a)
        val scanner = a.bluetoothLeScanner ?: return
        val uuid = ParcelUuid(CARDINAL_UUID)
        val filter = ScanFilter.Builder().setServiceUuid(uuid).build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            // Extended advertisements are seen only with legacy scanning off.
            .setLegacy(false)
            .setPhy(ScanSettings.PHY_LE_ALL_SUPPORTED)
            .build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val data = result.scanRecord?.getServiceData(uuid) ?: return
                val addr = result.device.address
                synchronized(seen) { seen[addr] = result.device }
                say(BridgeSays.Seen(BridgeWire.address(addr), data, true))
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) = results.forEach { onScanResult(0, it) }

            // The service hears why, says so, and asks for a scan again.
            override fun onScanFailed(errorCode: Int) {
                scanning = null
                say(BridgeSays.ScanFailed(scanError(errorCode)))
            }
        }
        scanner.startScan(listOf(filter), settings, callback)
        scanning = callback
    }

    private fun unscan(a: BluetoothAdapter) {
        val cb = scanning ?: return
        scanning = null
        runCatching { a.bluetoothLeScanner?.stopScan(cb) }
    }

    private fun stopAll() {
        out = null
        closeServer()
        adapter?.let {
            unadvertise(it)
            unscan(it)
        }
    }
}

/** The most devices seen kept for connecting to. */
private const val SEEN_MAX = 300

/** Why a scan failed, in words. */
fun scanError(code: Int): String = when (code) {
    ScanCallback.SCAN_FAILED_ALREADY_STARTED -> "a scan was already running"
    ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "the phone would not register the scan"
    ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED -> "this phone cannot scan this way"
    ScanCallback.SCAN_FAILED_INTERNAL_ERROR -> "the phone's Bluetooth failed"
    5 -> "the phone's Bluetooth has no room for another scan"
    6 -> "the phone scanned too often; it lets it again in a while"
    else -> "error $code"
}

/**
 * Tells the service a window is open, for as long as it is: Bluetooth set
 * to "while Cardinal is open" is on while one is (`watch` with `window`).
 *
 * It is also where the window hears what `watch` tells as it happens (a
 * contact reached again, a new contact): the service keeps one that came
 * while no window watched with `window`, and sends it to the next one
 * after the reply, so what came while the app was closed is shown when it
 * opens, as it would have been then. Each is given to [heard], on the
 * thread that reads it.
 */
class WindowOpen(private val path: String, private val heard: (Typed) -> Unit = {}) {
    @Volatile private var socket: LocalSocket? = null
    @Volatile private var open = false

    fun opened() {
        if (open) return
        open = true
        Thread {
            while (open) {
                try {
                    val s = ServiceLink.connect(path)
                    socket = s
                    if (!open) {
                        s.close()
                        break
                    }
                    val watch = Asks.Watch(window = true)
                    ServiceLink.send(s, Wire.encode(watch))
                    ServiceLink.replyTo(watch, ServiceLink.receive(s) ?: throw IOException("no answer"))
                    while (true) {
                        val message = ServiceLink.receive(s) ?: break
                        when (val event = Wire.read(message, Records.Watch.KINDS)) {
                            is Records.Watch.Changed, null -> {}
                            else -> heard(event)
                        }
                    }
                } catch (_: IOException) {
                } catch (_: ServiceError) {
                }
                if (open) Thread.sleep(1000)
            }
        }.start()
    }

    fun closed() {
        open = false
        // Closing alone neither wakes the read under way nor lets the
        // connection go: shut it down first, so the service sees it end.
        socket?.let { s ->
            runCatching { s.shutdownOutput() }
            runCatching { s.shutdownInput() }
            runCatching { s.close() }
        }
        socket = null
    }
}
