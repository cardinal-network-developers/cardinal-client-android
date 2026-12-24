package network.cardinal.client.look

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import network.cardinal.client.CardinalDocuments
import network.cardinal.client.NAME
import network.cardinal.client.Trial
import network.cardinal.client.hasCamera
import org.json.JSONArray
import org.json.JSONObject

private const val WHO_SEES = "What you give it goes to whoever makes that AI. Cardinal sends nothing."

/** What a person says is copied, so that the next step is plain. */
private const val COPIED = "Copied. Give it to the AI with your pages, and come back here with its answer."

/**
 * Pages into a space with the help of an AI the person has (`basics/import.md`):
 * the pages, a text to copy, and its answer. Every step is kept, for the
 * person goes to another app on the way, and this one may be stopped then.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportPage(s: Stage) {
    val d = s.desk ?: return
    val messages = remember { SnackbarHostState() }
    Say(s, messages)
    BackHandler { s.aside() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bring in from a PDF or photos") },
                navigationIcon = { IconButton({ s.aside() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back. It is kept as it is now.") } },
            )
        },
        snackbarHost = { SnackbarHost(messages) },
    ) { inner ->
        val scroll = rememberScrollState()
        val came = d.optJSONObject("came")
        val wrong = d.optJSONObject("wrong")
        // what came is looked at first
        val key = came?.toString() ?: wrong?.toString()
        var seen by rememberSaveable { mutableStateOf(key) }
        LaunchedEffect(key) {
            if (key != seen) scroll.animateScrollTo(0)
            seen = key
        }
        Box(Modifier.padding(inner).fillMaxSize().imePadding(), Alignment.TopCenter) {
            Column(Modifier.verticalScroll(scroll).widthIn(max = 680.dp).fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 40.dp), Arrangement.spacedBy(16.dp)) {
                if (Trial.ON) Text("This part is not finished. Try it if you like, and look closely at what comes of it.", color = MaterialTheme.colorScheme.error)
                if (!d.isNull("done")) return@Column Putting(d.getJSONArray("done"), d.getString("name"))
                if (d.getBoolean("half")) Text(
                    "Cardinal was stopped while this was being put in ${d.getString("name")}. Look there first: some of it may be there already.",
                    color = MaterialTheme.colorScheme.error,
                )
                if (came != null) Came(s, d, came)
                if (wrong != null) Wrong(s, wrong)
                val steps = if (came == null && wrong == null) 1 else 0
                ThePages(s, d, steps)
                TheText(s, d, steps)
                TheAnswer(s, came?.words("go_on") != null, steps)
                TextButton({ s.giveUp() }, Modifier.align(Alignment.CenterHorizontally)) { Text("Stop, and keep none of it") }
            }
        }
    }
}

/** It is on its way in: the window may be left meanwhile. */
@Composable
private fun Putting(done: JSONArray, name: String) {
    val (at, of) = done.getInt(0) to done.getInt(1)
    Text("Putting it in $name", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
    if (of > 0) LinearProgressIndicator({ at / of.toFloat() }, Modifier.fillMaxWidth()) else LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
private fun Part(title: String, content: @Composable () -> Unit) = Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

private fun titled(step: Int, n: Int, title: String) = if (step == 0) title else "$n. $title"

@Composable
private fun Soft(words: String) = Text(words, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Buttons(content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }

// ---- The pages ----

@Composable
private fun ThePages(s: Stage, d: JSONObject, steps: Int) {
    val context = LocalContext.current
    val pages = d.getJSONArray("pages").map { getString(it) }
    // in place of those there are, or beside them
    var afresh by rememberSaveable { mutableStateOf(false) }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { s.pages(listOf(it), afresh) } }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(d.getInt("most"))) { s.pages(it, afresh) }
    var shot by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val f = shot?.let(::File)
        if (taken && f != null) s.pages(listOf(Uri.fromFile(f)), afresh)
    }
    val take = {
        val f = context.cacheDir.resolve("camera").apply { mkdirs() }.resolve("page-${System.currentTimeMillis()}.jpg")
        shot = f.path
        runCatching { camera.launch(FileProvider.getUriForFile(context, CardinalDocuments.filesAuthority(context), f)) }
            .onFailure { s.say("No app on this device takes photos") }
    }
    // a camera that is declared needs saying yes to before another app may use it for this one
    val mayTake = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes ->
        if (yes) take() else s.say("$NAME may not use the camera. You can allow it in Settings.")
    }
    Part(titled(steps, 1, "Your pages")) {
        if (pages.isEmpty()) Soft("A PDF, or photos of the pages, in their order. They stay with what comes of them, so that each row can be checked on its page.")
        else {
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { pages.forEachIndexed { i, p -> Thumb(p, i + 1) } }
            Text(if (pages.size == 1) "1 page" else "${pages.size} pages")
        }
        if (s.making) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Soft("Getting them ready")
        } else Buttons {
            val more = pages.isNotEmpty()
            Pick(if (more) "Another PDF" else "Choose a PDF", more) { afresh = more; pdf.launch(arrayOf("application/pdf")) }
            Pick(if (more) "More photos" else "Choose photos", more) { afresh = false; photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            if (remember { hasCamera(context) }) Pick("Take a photo", more) { afresh = false; mayTake.launch(Manifest.permission.CAMERA) }
            if (more) TextButton({ s.noPages() }) { Text("Take these away") }
        }
    }
}

@Composable
private fun Pick(words: String, quiet: Boolean, does: () -> Unit) = if (quiet) OutlinedButton(does) { Text(words) } else FilledTonalButton(does) { Text(words) }

@Composable
private fun Thumb(path: String, n: Int) {
    val picture by produceState<ImageBitmap?>(null, path, File(path).lastModified()) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(File(path))) { d, info, _ ->
                    val part = 360f / info.size.height
                    d.setTargetSize((info.size.width * part).toInt().coerceAtLeast(1), 360)
                }.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(Modifier.height(120.dp).widthIn(min = 60.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))) {
        picture?.let { Image(it, "Page $n", Modifier.height(120.dp), contentScale = ContentScale.FillHeight) }
        Surface(Modifier.align(Alignment.BottomEnd).padding(4.dp), CircleShape, MaterialTheme.colorScheme.surface) { Text("$n", Modifier.padding(6.dp, 1.dp), style = MaterialTheme.typography.labelSmall) }
    }
}

// ---- The text to give an AI ----

@Composable
private fun TheText(s: Stage, d: JSONObject, steps: Int) {
    val context = LocalContext.current
    var note by rememberSaveable { mutableStateOf(d.getString("note")) }
    Part(titled(steps, 2, "Ask any AI you use")) {
        OutlinedTextField(
            note, { note = it.take(500); s.note(note) }, Modifier.fillMaxWidth(),
            label = { Text("What should it know?") }, supportingText = { Text("Such as the size you make") }, maxLines = 4,
        )
        Soft("Copy the text, and give it to the AI together with your pages. $WHO_SEES")
        Buttons {
            Button({ copy(context, s.question()); s.say(COPIED) }) { Text("Copy the text") }
            OutlinedButton({ hand(context, s, d) }) { Text("Send it to an app…") }
        }
    }
}

private fun copy(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("For the AI", text))
}

/** The pages and the text, by Android's share sheet: and the text copied as well, for an app that takes only one of them. */
private fun hand(context: Context, s: Stage, d: JSONObject) {
    val text = s.question()
    copy(context, text)
    val pdf = File(d.getString("source")).takeIf { it.exists() }
    val files = pdf?.let { listOf(it) } ?: d.getJSONArray("pages").map { File(getString(it)) }
    val uris = ArrayList(files.map { FileProvider.getUriForFile(context, CardinalDocuments.filesAuthority(context), it) })
    val send = Intent(if (uris.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, text)
        .setType(if (uris.isEmpty()) "text/plain" else if (pdf != null) "application/pdf" else "image/jpeg").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (uris.size > 1) send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris) else uris.firstOrNull()?.let { send.putExtra(Intent.EXTRA_STREAM, it) }
    // the sheet hands on the right to read what is named here
    if (uris.isNotEmpty()) send.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
    // this app is no AI, and would bring them here once more
    val not = arrayOf(android.content.ComponentName(context, "network.cardinal.client.MainActivity"))
    runCatching { context.startActivity(Intent.createChooser(send, "Send it to").putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, not)) }
        .onFailure { s.say("No app on this device takes it. The text is copied.") }
}

// ---- Its answer ----

@Composable
private fun TheAnswer(s: Stage, more: Boolean, steps: Int) {
    val context = LocalContext.current
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(s::file) }
    Part(if (more) "The rest of the answer" else if (steps == 0) "Another answer" else titled(steps, 3, "Bring its answer here")) {
        Soft("In the AI's app, copy its whole answer. Then come back.")
        Buttons {
            Button({
                val text = context.getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                if (text.isNullOrBlank()) s.say("Nothing is copied yet.") else s.given(text)
            }) { Text(if (more) "Paste the rest" else "Paste the answer") }
            OutlinedButton({ file.launch(arrayOf("*/*")) }) { Text("Open a file it made") }
        }
    }
}

@Composable
private fun Wrong(s: Stage, w: JSONObject) {
    val context = LocalContext.current
    Part("That cannot be used yet") {
        Text(w.getString("why"))
        val mend = w.getString("mend")
        if (mend.isNotEmpty()) Tell(context, s, "You can have the AI put it right: paste this to it.", mend)
    }
}

/** Something for the AI, to copy. */
@Composable
private fun Tell(context: Context, s: Stage, why: String, text: String) {
    Text(why)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(8.dp)) {
        Text(text, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodySmall)
    }
    OutlinedButton({ copy(context, text); s.say("Copied. Paste it to the AI, and bring what it answers here.") }) { Text("Copy this") }
}

@Composable
private fun Came(s: Stage, d: JSONObject, c: JSONObject) {
    val context = LocalContext.current
    fun all(what: String) = c.getJSONArray(what).map { getString(it) }
    val goOn = c.words("go_on")
    Part(if (goOn == null) "This is what came" else "The answer stops before its end") {
        for (l in all("summary")) Text(l, fontWeight = FontWeight.SemiBold)
        if (goOn != null) Tell(context, s, "What there is so far is kept. To have the rest, paste this to the AI.", goOn)
        Told("What repeats", all("repeats"))
        Told("The AI is not sure of this", all("unsure"))
        Told("Look at this on the page", all("odd"))
        Told("Not taken in", all("passed"))
        Told("Missing", all("missing"))
        c.words("again")?.takeIf { goOn == null }?.let { again ->
            var open by rememberSaveable { mutableStateOf(false) }
            if (open) Tell(context, s, "The AI can look again. Paste this to it.", again)
            else TextButton({ open = true }) { Text("Have the AI look again") }
        }
        if (goOn == null) {
            To(s, d)
            Buttons {
                Button({ s.keep() }) { Text("Keep it in ${d.getString("name")}") }
                OutlinedButton({ s.tryOn(true) }) { Text("See how it looks") }
            }
        }
    }
}

@Composable
private fun Told(what: String, all: List<String>) {
    if (all.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(what, Modifier.semantics { heading() }, MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        // the first are enough to see what it is
        var whole by rememberSaveable(what) { mutableStateOf(false) }
        for (l in if (whole || all.size <= SOME + 1) all else all.take(SOME)) Text(l, style = MaterialTheme.typography.bodyMedium)
        if (!whole && all.size > SOME + 1) TextButton({ whole = true }) { Text("And ${all.size - SOME} more") }
    }
}

private const val SOME = 6

/** Where it goes, where there is more than one place for it. */
@Composable
private fun To(s: Stage, d: JSONObject) {
    val fits = d.getJSONArray("fits").map { getJSONObject(it) }
    if (fits.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    val now = d.words("to")
    Box {
        Row(Modifier.clickable(onClickLabel = "choose where it goes") { open = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (now == null) "It goes into a new one, ${d.getString("name")}" else "It goes into ${d.getString("name")}")
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(open, { open = false }) {
            for (p in fits) {
                val (id, name) = p.getString("id") to p.getString("name")
                DropdownMenuItem({ Text(name) }, { open = false; s.goal(id, name) }, trailingIcon = if (id == now) ({ Icon(Icons.Default.Check, null) }) else null)
            }
            DropdownMenuItem({ Text("A new one") }, { open = false; s.goal(null, fresh(d.getString("app"), fits.map { it.getString("name") })) })
        }
    }
}

/** A name none of them has yet. */
private fun fresh(name: String, there: List<String>) = generateSequence(1) { it + 1 }.map { if (it == 1) name else "$name $it" }.first { it !in there }

/** Under how it will look: that it is not kept yet, and the way on. */
@Composable
fun OnTrial(s: Stage, m: Modifier) {
    val d = s.desk ?: return
    Surface(m.fillMaxWidth(), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSurface, shadowElevation = 8.dp) {
        Column(Modifier.padding(16.dp, 10.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            Text("So it will look. It is not kept yet.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton({ s.tryOn(false) }) { Text("Back") }
                Button({ s.keep() }) { Text("Keep it in ${d.getString("name")}") }
            }
        }
    }
}
