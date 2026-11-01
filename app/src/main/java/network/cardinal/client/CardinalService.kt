package network.cardinal.client

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import java.io.File

/**
 * Keeps the Cardinal service running. It is the same program every platform
 * runs, unpacked by Android as a library because that is the one place an app
 * may run a program from.
 */
class CardinalService : Service() {
    private var process: Process? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        foreground()
        if (process?.isAlive != true) {
            process = launch()
        }
        return START_STICKY
    }

    private fun foreground() {
        val channel = NotificationChannel(CHANNEL, "Cardinal", NotificationManager.IMPORTANCE_MIN)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val note = Notification.Builder(this, CHANNEL)
            .setContentTitle("Cardinal is running")
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .build()
        startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    private fun launch(): Process {
        val program = File(applicationInfo.nativeLibraryDir, "libcardinald.so").path
        val home = File(filesDir, "cardinal")
        home.mkdirs()
        val builder = ProcessBuilder(program, "--no-discovery")
        builder.environment()["CARDINAL_HOME"] = home.path
        builder.environment()["CARDINAL_SOCKET"] = socketPath(this)
        builder.environment()["HOME"] = filesDir.path
        builder.environment()["CARDINAL_LOG"] = "info,cardinald=debug"
        builder.redirectErrorStream(true)
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(File(filesDir, "service.log")))
        return builder.start()
    }

    override fun onDestroy() {
        process?.destroy()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "service"

        fun socketPath(context: Context): String = File(context.filesDir, "s").path
    }
}
