package network.cardinal.sharer

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

/**
 * Stands for the app of an AI: takes files and words from the share sheet,
 * says what it was given, and gives back the answer the test put in its
 * `files/answer.txt`, by the clipboard or by sharing it with Cardinal.
 */
class Ai : Activity() {
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        @Suppress("DEPRECATION")
        val given = when (intent.action) {
            Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            else -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        }
        val files = given.map { u ->
            runCatching { contentResolver.openInputStream(u)!!.use { it.readBytes() } }.fold({ "${contentResolver.getType(u)} ${it.size}" }, { "not readable" })
        }
        val words = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val answer = { File(filesDir, "answer.txt").readText() }
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 300, 40, 40) }
        page.addView(TextView(this).apply { text = "Given ${files.size}: ${files.joinToString()}; words ${words.length}, ${words.lineSequence().first()}" })
        page.addView(Button(this).apply {
            text = "Copy it"
            isAllCaps = false
            setOnClickListener { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("answer", answer())) }
        })
        page.addView(Button(this).apply {
            text = "Share it"
            isAllCaps = false
            setOnClickListener {
                startActivity(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, answer())
                        .setComponent(ComponentName("network.cardinal.client2", "network.cardinal.client.ShareWithSomeone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        })
        setContentView(page)
    }
}
