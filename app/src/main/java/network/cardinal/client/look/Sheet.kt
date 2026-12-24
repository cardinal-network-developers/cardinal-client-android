package network.cardinal.client.look

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.TimeZone
import kotlin.concurrent.thread
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Of recovery words typed into something of an application's. */
private const val WORDS = "These look like your 24 recovery words"
private const val WORDS_SAYS = "Whoever has them can become you. Cardinal never asks for them here."

fun String.upper() = replaceFirstChar { it.titlecase() }

/**
 * The sheet a thing is made or changed on, from its kind's fields, in the
 * look's own colours and voices. What it is called is written large; the rest
 * are quiet lines under it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(what: JSONObject, s: Stage) {
    val kinds = what.getJSONArray("kinds").map { getJSONObject(it) }
    var kind by remember { mutableStateOf(kinds[0]) }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close = { scope.launch { state.hide() }.invokeOnCompletion { s.sheet = null } }
    ModalBottomSheet({ s.sheet = null }, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, dragHandle = null) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp)) {
            // one of these, out of pages: with nothing typed
            if (what.isNull("thing") && s.screen?.optBoolean("bring") == true) {
                OutlinedButton({ close(); s.bring() }, Modifier.fillMaxWidth()) { Text("Bring in from a PDF or photos") }
                Spacer(Modifier.height(16.dp))
            }
            if (kinds.size > 1) Chips(kinds.map { it.getString("name").upper() }, kinds.indexOf(kind)) { kind = kinds[it] }
            key(kind) { Lines(what, kind, s) { close() } }
        }
    }
}

@Composable
private fun Lines(what: JSONObject, kind: JSONObject, s: Stage, close: () -> Unit) {
    val small = MaterialTheme.typography.bodySmall
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val thing = what.words("thing")
    val lines = kind.getJSONArray("lines").map { getJSONObject(it) }
    val now = remember { mutableStateMapOf<Long, String>().apply { lines.forEach { put(it.getLong("key"), it.getString("text")) } } }
    var title by remember { mutableStateOf(kind.getString("title")) }
    var said by remember { mutableStateOf("") }
    val first = remember { FocusRequester() }
    // the lines that look like the person's recovery words, and none for what it is called
    var words by remember { mutableStateOf<List<Long?>>(emptyList()) }
    val keep: (Boolean) -> Unit = { sure ->
        val fields = JSONArray(now.map { (k, v) -> JSONArray(listOf(k, v)) })
        val answer = s.look.ask(
            "Keep", "thing" to thing, "kind" to kind.getLong("kind"), "within" to what.getString("within"),
            "title" to title, "fields" to fields, "now" to System.currentTimeMillis(), "sure" to sure,
        ) as? JSONObject
        val not = answer?.words("not")
        words = answer?.optJSONArray("words")?.map { if (isNull(it)) null else getLong(it) }.orEmpty()
        when {
            words.isNotEmpty() -> {}
            not != null -> said = not
            thing != null -> { s.act(answer); close() }
            else -> {
                said = s.act(answer, quiet = true)
                // the next one is likely to go in the same place, and by the same person
                lines.filter { it.isNull("groups") && it.getString("type") !in listOf("member", "time") }.forEach { now[it.getLong("key")] = "" }
                title = ""
                first.requestFocus()
            }
        }
    }
    val enter = { if (title.isNotBlank()) keep(false) }
    if (words.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { words = emptyList() },
            title = { Text(WORDS, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold) },
            text = { Text(WORDS_SAYS) },
            confirmButton = {
                TextButton({
                    words.forEach { if (it == null) title = "" else now[it] = "" }
                    words = emptyList()
                }) { Text("Take them out") }
            },
            dismissButton = { TextButton({ words = emptyList(); keep(true) }) { Text("Keep them", color = soft) } },
        )
    }

    Field(kind.getString("called"), title, { title = it }, MaterialTheme.typography.titleLarge, kind.getString("called").upper() + "…", enter, Modifier.focusRequester(first))
    // of one there is already all is seen, with no keyboard over half of it, until something is tapped
    LaunchedEffect(Unit) { if (thing == null) first.requestFocus() }
    // the name of something finished offers it again
    val again = if (thing != null || title.isBlank()) null else s.look.ask("Again", "kind" to kind.getLong("kind"), "within" to what.getString("within"), "text" to title) as? JSONArray
    again?.map { getJSONObject(it) }?.take(4)?.forEach { a ->
        Row(
            Modifier.fillMaxWidth().clickable { said = s.act(s.look.ask("Once", a), quiet = true); title = "" }.heightIn(48.dp),
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            Text("↩", color = soft)
            Text(a.getString("title"), Modifier.weight(1f, false), maxLines = 1)
            Text("again", color = soft, style = small)
        }
    }
    // room for a line's name grows as its words do, which large ones do less, so that none breaks within one
    val broad = 76.dp * with(LocalDensity.current) { 12.sp.toDp() / 12.dp }.coerceIn(1f, 1.6f)
    lines.forEach { l ->
        val key = l.getLong("key")
        val here = remember { FocusRequester() }
        val written = l.getString("type") in listOf("text", "integer")
        HorizontalDivider(Modifier.padding(top = 9.dp))
        Row(Modifier.padding(top = 9.dp).heightIn(38.dp), Arrangement.spacedBy(12.dp)) {
            // its name leads into it too, which a screen reader has no need of
            val name = if (written) Modifier.pointerInput(Unit) { detectTapGestures { here.requestFocus() } } else Modifier
            Text(l.getString("name").upper(), name.width(broad).heightIn(38.dp).padding(top = 2.dp), soft, style = small)
            when (l.getString("type")) {
                "member" -> {
                    val all = what.getJSONArray("members").map { getJSONObject(it) }
                    Chips(all.map { it.getString("name") }, all.indexOfFirst { it.getString("id") == now[key] }) { i -> now[key] = all[i].getString("id").takeIf { it != now[key] }.orEmpty() }
                }
                "file" -> Photo(now[key].orEmpty(), s) { now[key] = it }
                "time" -> Day(now[key].orEmpty()) { now[key] = it }
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val groups = l.optJSONArray("groups")?.map { getString(it) }
                    val number = l.getString("type") == "integer"
                    Field(l.getString("name"), now[key].orEmpty(), { now[key] = it }, MaterialTheme.typography.bodyLarge, if (groups == null) "" else "Choose or write one", enter, Modifier.focusRequester(here), number)
                    if (!groups.isNullOrEmpty()) Chips(groups, groups.indexOf(now[key])) { now[key] = if (now[key] == groups[it]) "" else groups[it] }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        if (thing != null) TextButton({ close(); s.delete(thing) }) { Text("Delete", color = soft, style = small) }
        Text(said, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, soft, style = small, maxLines = 2)
        TextButton(close) { Text(if (thing == null) "Done" else "Cancel", color = soft, style = small) }
        Button({ keep(false) }, enabled = title.isNotBlank(), shape = MaterialTheme.shapes.small) {
            Text(if (thing == null) "Add" else "Save", fontWeight = FontWeight.SemiBold)
        }
    }
}

/** A place to write, with a hint while it is empty. */
@Composable
private fun Field(
    name: String, text: String, set: (String) -> Unit, style: TextStyle, hint: String, enter: () -> Unit,
    m: Modifier = Modifier, number: Boolean = false,
) {
    val color = MaterialTheme.colorScheme
    var at by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    if (at.text != text) at = TextFieldValue(text, TextRange(text.length))
    BasicTextField(
        at,
        {
            if ('\n' in it.text) enter() else {
                at = it
                set(it.text)
            }
        },
        m.fillMaxWidth().semantics { contentDescription = name.upper() },
        textStyle = style.copy(color.onBackground),
        cursorBrush = SolidColor(color.primary),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, keyboardType = if (number) KeyboardType.Number else KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions { enter() },
        decorationBox = { inner ->
            Box {
                if (text.isEmpty()) Text(hint, Modifier.clearAndSetSemantics {}, color.onSurfaceVariant, style = style, maxLines = 1)
                inner()
            }
        },
    )
}

/** A few to choose from: tapped rather than written. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(all: List<String>, chosen: Int, choose: (Int) -> Unit) {
    val color = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        all.forEachIndexed { i, name ->
            val on = i == chosen
            Text(
                name,
                Modifier.clip(CircleShape).background(if (on) color.primary else color.secondaryContainer)
                    .selectable(on, role = Role.RadioButton) { choose(i) }.padding(12.dp, 7.dp),
                if (on) color.onPrimary else color.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private const val NOT_READ = "It could not be read"
private const val NOT_ADDED = "It could not be added"

/** A picture of the phone's, which is copied: what is chosen may be nowhere on it yet. */
@Composable
private fun Photo(now: String, s: Stage, set: (String) -> Unit) {
    val context = LocalContext.current
    var words by remember { mutableStateOf<String?>(null) }
    val main = rememberCoroutineScope()
    val choose = rememberLauncherForActivityResult(PickVisualMedia()) { it: Uri? ->
        if (it == null) return@rememberLauncherForActivityResult
        words = "Adding it…"
        val copy = File(context.cacheDir, "chosen")
        thread {
            val got = runCatching {
                context.contentResolver.openInputStream(it)!!.use { from -> copy.outputStream().use(from::copyTo) }
                Pages(context).chosen(copy)
            }
            main.launch {
                if (got.isFailure) {
                    copy.delete()
                    words = NOT_READ
                } else s.put(copy.path) { file ->
                    copy.delete()
                    if (file != null) set(file)
                    words = if (file == null) NOT_ADDED else "Chosen. Another…"
                }
            }
        }
    }
    val said = words.takeIf { now.isNotEmpty() || it == "Adding it…" || it == NOT_READ || it == NOT_ADDED }
    Chips(listOf(said ?: if (now.isEmpty()) "Choose a picture…" else "Choose another…") + if (now.isEmpty()) emptyList() else listOf("No picture"), -1) {
        if (it == 0) choose.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) else set("")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Day(now: String, set: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val zone = TimeZone.getDefault()
    val ms = now.toLongOrNull()
    Chips(listOf(ms?.let { DateFormat.getDateInstance(DateFormat.LONG).format(Date(it)) } ?: "Choose a day…") + if (ms == null) emptyList() else listOf("No day"), -1) { if (it == 0) open = true else set("") }
    if (!open) return
    // the picker has its days in UTC
    val state = rememberDatePickerState(ms?.let { it + zone.getOffset(it) })
    DatePickerDialog({ open = false }, { TextButton({ state.selectedDateMillis?.let { set("${it - zone.getOffset(it)}") }; open = false }) { Text("Choose") } }) { DatePicker(state) }
}
