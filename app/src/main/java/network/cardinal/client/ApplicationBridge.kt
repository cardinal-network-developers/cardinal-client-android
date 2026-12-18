package network.cardinal.client

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.os.Binder
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.util.Log
import java.io.FileDescriptor
import java.io.IOException
import java.security.MessageDigest
import network.cardinal.apps.IApplicationInterface

/**
 * Other apps' programs on this phone, and the service's application
 * interface (`apps.md#the-application-interface`; for an app's developer,
 * `applications.md` in this repository).
 *
 * The service's sockets are in this app's own folder, which no other app
 * can reach, and the service could not tell another app's process from its
 * name anyway. So a program of another app binds to this service
 * ([ACTION]) and calls [IApplicationInterface.connect]; this app learns
 * who calls from Android ([Binder.getCallingUid]), names it by its package
 * and the SHA-256 of its signing certificate ([AppBridge.programName]),
 * and hands the service one end of a new `SOCK_SEQPACKET` pair with that
 * name over the service's bridge (`CARDINAL2_APP_BRIDGE`,
 * [AppBridge.handOver]). The program gets the other end: a connection to
 * the application interface, as its own, on which `hello` says
 * `isolated`, since Android keeps it from Cardinal's files. The name is
 * what the person's approvals are kept under, on every device of theirs,
 * so it never changes for a program while its package and certificate do
 * not.
 */
class ApplicationBridge : Service() {
    private val binder = object : IApplicationInterface.Stub() {
        override fun connect(): ParcelFileDescriptor {
            val uid = Binder.getCallingUid()
            // Android lets this app see an app that binds to it.
            val name = AppBridge.programName(packageManager.getPackagesForUid(uid)?.toList().orEmpty()) { signers(it) }
            return connection(name)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = if (intent?.action == ACTION) binder else null

    /** The signing certificates `pkg` is signed with now, as Android gives them: none where it gives none. */
    private fun signers(pkg: String): List<ByteArray> = try {
        val info = packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        val signing = info.signingInfo ?: return emptyList()
        // Of a certificate rotated, the one it is signed with now: the
        // program is asked about again under its new name.
        signing.apkContentsSigners.map { it.toByteArray() }
    } catch (_: PackageManager.NameNotFoundException) {
        emptyList()
    }

    /**
     * A connection to the application interface for [name]. Where the
     * service is not there, it is started, and waited for a while: an app
     * may bind before Cardinal has run since the phone started.
     */
    private fun connection(name: String): ParcelFileDescriptor {
        val path = CardinalService.appBridgePath(this)
        var last: IOException? = null
        for (attempt in 0 until TRIES) {
            try {
                return AppBridge.handOver(path, name)
            } catch (e: Malformed) {
                Log.w(TAG, "the bridge answered something else: ${e.message}")
                throw IllegalStateException("Cardinal Contact's service answered something else: ${e.message}")
            } catch (e: IOException) {
                last = e
            }
            if (attempt == 0) startCardinal()
            Thread.sleep(WAIT_MS)
        }
        Log.i(TAG, "no connection for $name: ${last?.message}")
        throw IllegalStateException(NOT_RUNNING)
    }

    private fun startCardinal() {
        try {
            startForegroundService(Intent(this, CardinalService::class.java))
        } catch (e: RuntimeException) {
            // Android may not let an app in the background start one.
            Log.i(TAG, "could not start Cardinal: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "CardinalApps"

        /** What a program binds with, to this app's package (the 2 line's: `network.cardinal.client2`). */
        const val ACTION = "network.cardinal.apps.APPLICATION_INTERFACE"

        /** What a program is told where the service does not come. */
        const val NOT_RUNNING = "Cardinal Contact is not running on this phone: open it, and try again."

        private const val TRIES = 20
        private const val WAIT_MS = 500L
    }
}

/**
 * Naming a program of another app, and handing its connection to the
 * service over the bridge ([ApplicationBridge]): nothing here is of a
 * service of Android's, so it is tested on the computer.
 */
object AppBridge {
    /** The most bytes of a message on the bridge (the service's `bridge::MOST`). */
    const val BRIDGE_MOST = 4096

    /** The most bytes of a program's name as the bridge takes it (`MOST_PLATFORM_NAME`). */
    const val MOST_NAME = 512

    /**
     * How the service is to name a program of another app: its package,
     * a space, and the SHA-256 of its signing certificate in hex, small
     * letters (`apps.md#approvals`: "an Android package and its signing
     * certificate"). [packages] are those Android says run as the
     * caller's user, and [signers] the certificates one is signed with.
     * Refused, with why, as a [SecurityException]: no package; more than
     * one (apps sharing a user, `sharedUserId`, which one name could not
     * tell apart, nor keep the same if one of them went); or a package
     * not signed by exactly one certificate.
     */
    fun programName(packages: List<String>, signers: (String) -> List<ByteArray>): String {
        val pkg = when (packages.size) {
            0 -> throw SecurityException("Cardinal Contact cannot tell which app is asking.")
            1 -> packages[0]
            else -> throw SecurityException(
                "Cardinal Contact cannot tell apart the apps that share this user (${packages.sorted().joinToString(", ")}).",
            )
        }
        val certificates = signers(pkg)
        if (certificates.size != 1) {
            throw SecurityException("$pkg is signed by ${certificates.size} certificates; Cardinal Contact names an app by one.")
        }
        val name = "$pkg ${MessageDigest.getInstance("SHA-256").digest(certificates[0]).toHex()}"
        if (name.toByteArray().size > MOST_NAME || name.any { it.isISOControl() }) {
            throw SecurityException("Cardinal Contact cannot name $pkg.")
        }
        return name
    }

    /** What this app says on the bridge: `{1: program}`, with one end of the pair beside it. */
    fun bridgeMessage(program: String): ByteArray = Base.encode(Record().with(1L, program))

    /**
     * What the service answered on the bridge: `{0: 0}`, or `{0: error,
     * 1: why}`, which is an [IllegalStateException] with why, for the
     * program. What is not one of those is [Malformed].
     */
    fun bridgeAnswer(msg: ByteArray) {
        val r = Base.decodeRecord(msg)
        val code = r[0L] as? Long ?: throw Malformed("the bridge's answer has no number")
        if (code == 0L) return
        val why = r[1L] as? String ?: "error $code"
        throw IllegalStateException("Cardinal Contact would not take the connection: $why")
    }

    /**
     * Makes a connected pair, gives the service one end over the bridge
     * at [path] named [program], and answers the other end, once the
     * service took it. Not on the main thread: it waits on the service.
     * An [IOException] where the bridge is not there or broke.
     */
    fun handOver(path: String, program: String): ParcelFileDescriptor {
        val ours = FileDescriptor()
        val theirs = FileDescriptor()
        try {
            Os.socketpair(OsConstants.AF_UNIX, OsConstants.SOCK_SEQPACKET, 0, ours, theirs)
        } catch (e: ErrnoException) {
            throw IllegalStateException("Cardinal Contact could not make a connection: ${e.message}")
        }
        try {
            val said = LocalSocket(LocalSocket.SOCKET_SEQPACKET).use { s ->
                s.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
                s.soTimeout = ANSWER_MS
                s.setFileDescriptorsForSend(arrayOf(ours))
                s.outputStream.write(bridgeMessage(program))
                s.setFileDescriptorsForSend(null)
                val buf = ByteArray(BRIDGE_MOST + 1)
                val n = s.inputStream.read(buf)
                if (n < 0) throw IOException("the service closed the bridge")
                if (n > BRIDGE_MOST) throw Malformed("a message larger than $BRIDGE_MOST bytes")
                buf.copyOf(n)
            }
            bridgeAnswer(said)
            return ParcelFileDescriptor.dup(theirs)
        } finally {
            runCatching { Os.close(ours) }
            runCatching { Os.close(theirs) }
        }
    }

    /** How long the service has to answer on the bridge. */
    private const val ANSWER_MS = 10_000
}
