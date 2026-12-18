package network.cardinal.client

import network.cardinal.client.wire.Asks
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * "Copy to your devices" in Android's share sheet: text shared from any app
 * goes on the clipboard the person's devices share (basics/clipboard.md).
 * Android lets no app read the clipboard from behind, so this is how the
 * phone sends; it shows nothing but a short word, and is gone.
 */
class ShareToDevices : Activity() {
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        val text = intent?.takeIf { it.action == Intent.ACTION_SEND }?.getStringExtra(Intent.EXTRA_TEXT)
        if (text.isNullOrEmpty()) {
            finish()
            return
        }
        val app = applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val said = try {
                val reply = ServiceLink(CardinalService.socketPath(app)).ask(Asks.ClipCopy(text = text))
                when (val n = reply.devices.toInt()) {
                    0 -> "None of your other devices is online"
                    1 -> "Copied to your other device"
                    else -> "Copied to your $n other devices"
                }
            } catch (e: Exception) {
                e.message ?: "Cardinal Contact could not copy it"
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(app, said, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
