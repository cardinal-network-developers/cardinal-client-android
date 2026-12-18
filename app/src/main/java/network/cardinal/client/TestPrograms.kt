package network.cardinal.client

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.FileObserver
import java.io.File

/**
 * For tests, in a debuggable build only: a program of the application
 * interface run by the app itself, so that the service can name it.
 *
 * The service names a program by the file its process runs
 * (`/proc/<pid>/exe`). On Android it can read that only of a process of
 * the app's own: one started through `run-as` is in another SELinux domain,
 * and the service refuses it ("it cannot be told"), as it would any other
 * app's. A drive writes `test-program` in the app's folder: its first line
 * names a library of the app's own (`libcalendar_a.so`, put in `jniLibs`
 * by the drive's build only), each line after it one argument. The app
 * runs it against the service's application socket, and writes what it
 * said, and `exit N`, to `test-program.out`. A build without such a
 * library runs nothing.
 */
object TestPrograms {
    private const val ASKED = "test-program"
    private const val SAID = "test-program.out"
    private val NAME = Regex("^lib[a-z_]+\\.so$")
    private var watching: FileObserver? = null

    fun watch(context: Context) {
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0 || watching != null) return
        val dir = context.filesDir
        val app = context.applicationContext
        watching = object : FileObserver(dir, CLOSE_WRITE or MOVED_TO) {
            override fun onEvent(event: Int, path: String?) {
                if (path == ASKED) run(app, File(dir, ASKED))
            }
        }.also { it.startWatching() }
        File(dir, ASKED).takeIf { it.exists() }?.let { run(app, it) }
    }

    private fun run(context: Context, asked: File) {
        val lines = runCatching { asked.readLines() }.getOrNull() ?: return
        asked.delete()
        val name = lines.firstOrNull()?.trim().orEmpty()
        val out = File(context.filesDir, SAID)
        val lib = File(context.applicationInfo.nativeLibraryDir, name)
        if (!NAME.matches(name) || name == "libcardinald2.so" || !lib.exists()) {
            out.writeText("no program $name\nexit 127\n")
            return
        }
        Thread {
            val p = ProcessBuilder(listOf(lib.path) + lines.drop(1))
                .redirectErrorStream(true)
                .redirectOutput(out)
            p.environment()["CARDINAL2_APP_SOCKET"] = File(context.filesDir, "s-apps").path
            val code = runCatching { p.start().waitFor() }.getOrDefault(126)
            out.appendText("\nexit $code\n")
        }.start()
    }
}
