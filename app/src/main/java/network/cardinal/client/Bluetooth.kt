package network.cardinal.client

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
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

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
 * The phone's Bluetooth, driven by the Cardinal service: the service is a
 * program of its own and cannot reach Android's Bluetooth, so this, in the
 * app, advertises, scans and opens L2CAP channels when it asks, over a
 * local socket (the protocol is in the service's `ble/bridge.rs`). Each
 * channel is a connection of its own to that socket, its bytes copied
 * both ways.
 *
 * Channels are insecure: no Bluetooth pairing. The link session over them
 * is what proves who is at the other end and what encrypts.
 */
@SuppressLint("MissingPermission")
class BluetoothBridge(private val context: Context, private val path: String, private val scope: CoroutineScope) {
    private val adapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter
    @Volatile private var out: OutputStream? = null
    private var server: BluetoothServerSocket? = null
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
            override fun onReceive(c: Context, i: Intent) = tellState()
        }
        context.registerReceiver(receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        stateReceiver = receiver
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    control()
                } catch (_: java.io.IOException) {
                }
                stopAll()
                delay(2000)
            }
        }
    }

    fun stop() {
        if (running === this) running = null
        stateReceiver?.let { runCatching { context.unregisterReceiver(it) } }
        stopAll()
    }

    private fun state(): JSONObject {
        val why = when {
            adapter == null -> "this phone has no Bluetooth"
            !hasBluetoothPermissions(context) -> "Cardinal may not use Bluetooth: allow it in the app's permissions"
            !adapter.isEnabled -> "Bluetooth is off on this phone"
            adapter.bluetoothLeAdvertiser == null -> "this phone cannot advertise over Bluetooth Low Energy"
            else -> null
        }
        return JSONObject().put("op", "state").put("available", why == null).put("why", why ?: "")
    }

    private fun tellState() = say(state())

    /** Permissions were asked for, or may have changed: Android says nothing of it. */
    fun permissionsChanged() = scope.launch(Dispatchers.IO) { tellState() }

    companion object {
        /** The bridge the service in this process runs, for the window to tell of permissions. */
        @Volatile var running: BluetoothBridge? = null
    }

    @Synchronized
    private fun say(v: JSONObject) {
        try {
            out?.write((v.toString() + "\n").toByteArray())
            out?.flush()
        } catch (_: java.io.IOException) {
        }
    }

    private fun connectSocket(): LocalSocket {
        val s = LocalSocket()
        s.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
        return s
    }

    /** The control connection: the service asks, this does. */
    private fun control() {
        connectSocket().use { socket ->
            out = socket.outputStream
            // The first line says this is the connection that drives the radio.
            say(JSONObject().put("control", true))
            tellState()
            val lines = BufferedReader(InputStreamReader(socket.inputStream))
            while (true) {
                val line = lines.readLine() ?: break
                val v = runCatching { JSONObject(line) }.getOrNull() ?: continue
                runCatching { asked(v) }.onFailure { e ->
                    if (v.optString("op") == "connect") {
                        say(JSONObject().put("op", "connect-failed").put("id", v.optLong("id")).put("error", e.toString()))
                    }
                }
            }
            out = null
        }
    }

    private fun asked(v: JSONObject) {
        val a = adapter ?: throw IllegalStateException("no Bluetooth")
        when (v.optString("op")) {
            "listen" -> listen(a)
            "unlisten" -> { runCatching { server?.close() }; server = null }
            "advertise" -> advertise(a, unhex(v.getString("data")), unhex(v.optString("legacy")))
            "unadvertise" -> unadvertise(a)
            "scan" -> scan(a)
            "unscan" -> unscan(a)
            "connect" -> connect(a, v.getLong("id"), v.getString("addr"), v.optBoolean("random", true), v.getInt("psm"))
        }
    }

    private fun listen(a: BluetoothAdapter) {
        runCatching { server?.close() }
        val s = try {
            a.listenUsingInsecureL2capChannel()
        } catch (e: Exception) {
            say(JSONObject().put("op", "listen-failed").put("error", e.toString()))
            return
        }
        server = s
        say(JSONObject().put("op", "listening").put("psm", s.psm))
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                val ch = try {
                    s.accept()
                } catch (_: java.io.IOException) {
                    break
                }
                val head = JSONObject().put("incoming", true).put("addr", ch.remoteDevice.address).put("random", true)
                bridge(ch, head)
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
                bridge(ch, JSONObject().put("channel", id))
            } catch (e: Exception) {
                say(JSONObject().put("op", "connect-failed").put("id", id).put("error", e.toString()))
            }
        }
    }

    /** Copies a channel to a connection of its own to the service, both ways. */
    private fun bridge(ch: BluetoothSocket, head: JSONObject) {
        val s = try {
            connectSocket()
        } catch (e: java.io.IOException) {
            runCatching { ch.close() }
            return
        }
        s.outputStream.write((head.toString() + "\n").toByteArray())
        s.outputStream.flush()
        fun pump(from: InputStream, to: OutputStream) = scope.launch(Dispatchers.IO) {
            val buf = ByteArray(4096)
            try {
                while (true) {
                    val n = from.read(buf)
                    if (n < 0) break
                    to.write(buf, 0, n)
                    to.flush()
                }
            } catch (_: java.io.IOException) {
            }
            runCatching { ch.close() }
            runCatching { s.close() }
        }
        pump(ch.inputStream, s.outputStream)
        pump(s.inputStream, ch.outputStream)
    }

    private fun advertise(a: BluetoothAdapter, data: ByteArray, legacy: ByteArray) {
        unadvertise(a)
        val advertiser = a.bluetoothLeAdvertiser ?: return
        val uuid = ParcelUuid(CARDINAL_UUID)
        fun callback() = object : AdvertisingSetCallback() {
            override fun onAdvertisingSetStarted(set: AdvertisingSet?, txPower: Int, status: Int) {
                if (status != ADVERTISE_SUCCESS) {
                    say(JSONObject().put("op", "advertise-failed").put("error", "status $status"))
                }
            }
        }
        if (a.isLeExtendedAdvertisingSupported) {
            // One extended advertisement with every tag in it.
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
        // A legacy one too, where the phone has room for a second set, for
        // phones that see no extended advertisement: the UUID, and one short
        // tag in the scan response.
        if (legacy.isNotEmpty()) {
            val params = AdvertisingSetParameters.Builder()
                .setLegacyMode(true)
                .setConnectable(true)
                .setScannable(true)
                .setInterval(AdvertisingSetParameters.INTERVAL_LOW)
                .setTxPowerLevel(AdvertisingSetParameters.TX_POWER_MEDIUM)
                .build()
            val ad = AdvertiseData.Builder().addServiceUuid(uuid).build()
            val response = AdvertiseData.Builder().addServiceData(uuid, legacy).build()
            val cb = callback()
            runCatching { advertiser.startAdvertisingSet(params, ad, response, null, null, cb) }
                .onSuccess { advertising += cb }
        }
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
                say(
                    JSONObject().put("op", "seen").put("addr", addr).put("random", true)
                        .put("data", hex(data)),
                )
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) = results.forEach { onScanResult(0, it) }

            // The service hears why, says so, and asks for a scan again.
            override fun onScanFailed(errorCode: Int) {
                scanning = null
                say(JSONObject().put("op", "scan-failed").put("error", scanError(errorCode)))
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
        runCatching { server?.close() }
        server = null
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
 */
class WindowOpen(private val path: String) {
    @Volatile private var socket: LocalSocket? = null
    @Volatile private var open = false

    fun opened() {
        if (open) return
        open = true
        Thread {
            while (open) {
                try {
                    val s = LocalSocket()
                    s.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
                    socket = s
                    if (!open) {
                        s.close()
                        break
                    }
                    s.outputStream.write("{\"cmd\":\"watch\",\"window\":true}\n".toByteArray())
                    s.outputStream.flush()
                    // News is not needed here: the connection is what counts.
                    while (s.inputStream.read(ByteArray(512)) >= 0) {
                    }
                } catch (_: java.io.IOException) {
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
