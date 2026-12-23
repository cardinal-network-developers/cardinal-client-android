package network.cardinal.program

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import kotlin.concurrent.thread

/**
 * For tests only: the test app with a window, as an app a person uses has.
 * Started with an `ask` ([Ask]), it asks Cardinal, brings Cardinal's window
 * up where that asks something of the person (applications.md), and shows
 * what it was told.
 */
class Screen : Activity() {
    private lateinit var told: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        told = TextView(this).apply { text = NOTHING }
        setContentView(told)
        if (savedInstanceState == null) asked(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        asked(intent)
    }

    private fun asked(intent: Intent) {
        val args = intent.extras ?: return
        if (args.getString("ask") == null) return
        told.text = "Asking Cardinal"
        thread {
            val out = Bundle()
            try {
                Asking(applicationContext, args) { runOnUiThread(::bringCardinalUp) }.ask(out)
            } catch (e: Exception) {
                out.putString("error", "${e.javaClass.simpleName}: ${e.message}")
            }
            val said = out.keySet().sorted().filter { it != "program" }.joinToString("\n") { "$it=${out.getString(it)}" }
            runOnUiThread { told.text = "Cardinal said\n$said" }
        }
    }

    private fun bringCardinalUp() {
        told.postDelayed({
            packageManager.getLaunchIntentForPackage("network.cardinal.client2")?.let(::startActivity)
        }, 400)
    }

    private companion object {
        const val NOTHING = "Nothing asked"
    }
}
