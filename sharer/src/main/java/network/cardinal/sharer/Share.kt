package network.cardinal.sharer

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.io.File

/**
 * Writes each file named in `files` ("name=contents;name=contents") to its
 * own cache and shares them with Cardinal's Share with someone, granting it
 * read, with `text` as the words that come with them, as a gallery's or a
 * browser's share does.
 */
class Share : Activity() {
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        val dir = File(cacheDir, "out").apply { mkdirs() }
        val uris = ArrayList<Uri>()
        for (pair in intent.getStringExtra("files").orEmpty().split(';').filter { it.contains('=') }) {
            val (name, contents) = pair.split('=', limit = 2)
            File(dir, name).writeText(contents + "\n")
            uris += Uri.parse("content://network.cardinal.sharer.files/$name")
        }
        val send = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
        send.type = "text/plain"
        intent.getStringExtra("text")?.let { send.putExtra(Intent.EXTRA_TEXT, it) }
        send.component = ComponentName("network.cardinal.client2", "network.cardinal.client.ShareWithSomeone")
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(send)
        finish()
    }
}
