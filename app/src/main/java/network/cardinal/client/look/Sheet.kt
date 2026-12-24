package network.cardinal.client.look

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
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
    // why it was not taken, which is said until something is changed
    var refused by remember { mutableStateOf(false) }
    LaunchedEffect(title, now.toMap()) {
        if (refused) said = ""
        refused = false
    }
    val first = remember { FocusRequester() }
    // what it is called is written, or one of its choices, or there is nothing of the kind
    val called = kind.words("called")
    val picks = kind.optJSONArray("choices")?.takeIf { it.length() > 0 }
    val written = called != null && picks == null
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
            not != null -> {
                said = not
                refused = true
            }
            thing != null -> { s.act(answer); close() }
            else -> {
                said = s.act(answer, quiet = true)
                // the next one is likely to go in the same place, and by the same person
                lines.filter { it.isNull("groups") && it.getString("type") !in listOf("member", "day") }.forEach { now[it.getLong("key")] = "" }
                title = ""
                if (written) first.requestFocus()
            }
        }
    }
    val enter = { keep(false) }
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

    if (written) Field(called!!, title, { title = it }, MaterialTheme.typography.titleLarge, called.upper() + "…", enter, Modifier.focusRequester(first))
    if (picks != null) Choice(picks, kind.getString("title"), title) { title = it }
    // of one there is already all is seen, with no keyboard over half of it, until something is tapped
    LaunchedEffect(Unit) { if (thing == null && written) first.requestFocus() }
    // the name of something finished offers it again
    val again = if (thing != null || !written || title.isBlank()) null else s.look.ask("Again", "kind" to kind.getLong("kind"), "within" to what.getString("within"), "text" to title) as? JSONArray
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
        val typed = l.getString("type") in listOf("text", "integer") && l.getJSONArray("choices").length() == 0
        HorizontalDivider(Modifier.padding(top = 9.dp))
        Row(Modifier.padding(top = 9.dp).heightIn(38.dp), Arrangement.spacedBy(12.dp)) {
            // its name leads into it too, which a screen reader has no need of
            val name = if (typed) Modifier.pointerInput(Unit) { detectTapGestures { here.requestFocus() } } else Modifier
            Text(l.getString("name").upper(), name.width(broad).heightIn(38.dp).padding(top = 2.dp), soft, style = small)
            when (l.getString("type")) {
                "member" -> {
                    val all = what.getJSONArray("members").map { getJSONObject(it) }
                    Chips(all.map { it.getString("name") }, all.indexOfFirst { it.getString("id") == now[key] }) { i -> now[key] = all[i].getString("id").takeIf { it != now[key] }.orEmpty() }
                }
                "file" -> Paper(now[key].orEmpty(), l.words("file"), s) { now[key] = it }
                "day" -> Day(now[key].orEmpty()) { now[key] = it }
                "time" -> Time(now[key].orEmpty()) { now[key] = it }
                "boolean" -> Switch(now[key] == "yes", { now[key] = if (it) "yes" else "no" }, Modifier.semantics { contentDescription = l.getString("name").upper() })
                else -> if (l.getJSONArray("choices").length() > 0) Choice(l.getJSONArray("choices"), l.getString("text"), now[key].orEmpty()) { now[key] = it } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        Button({ keep(false) }, shape = MaterialTheme.shapes.small) {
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

/** One of so many texts, or none; [was] is offered too where it is none of them, as another program may have written it. */
@Composable
private fun Choice(choices: JSONArray, was: String, now: String, set: (String) -> Unit) {
    val all = choices.map { getString(it) }.let { if (was.isEmpty() || was in it) it else it + was }
    Chips(all, all.indexOf(now)) { set(if (all[it] == now) "" else all[it]) }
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

private const val ADDING = "Adding it…"

/** What a file the person chose is: a picture goes without its name, which says nothing to anybody and may hold a day. */
private class Chosen(val name: String?, val media: String?)

/** Copies what was chosen, which may be nowhere on the phone yet, and makes it ready; what is wrong with it is thrown. */
private fun Context.take(uri: Uri, to: File): Chosen {
    contentResolver.openInputStream(uri)!!.use { from -> to.outputStream().use(from::copyTo) }
    val media = contentResolver.getType(uri)?.takeIf { it != "application/octet-stream" }
    if (media?.startsWith("image/") == true || Pages.isPicture(to)) {
        Pages(this).chosen(to)
        return Chosen(null, null)
    }
    val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    return Chosen(name ?: "File", media)
}

/** A picture or another file of the phone's; [had] is what the one there is called, where it is no picture. */
@Composable
private fun Paper(now: String, had: String?, s: Stage, set: (String) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(had) }
    // that one is on its way, or could not be had
    var words by remember { mutableStateOf<String?>(null) }
    val main = rememberCoroutineScope()
    val took = { it: Uri? ->
        if (it != null) {
            words = ADDING
            val copy = File(context.cacheDir, "chosen")
            thread {
                val got = runCatching { context.take(it, copy) }
                main.launch {
                    val c = got.getOrNull()
                    if (c == null) {
                        copy.delete()
                        words = "It could not be read"
                    } else s.put(copy.path, c.name, c.media) { file ->
                        copy.delete()
                        words = if (file == null) "It could not be added" else null
                        if (file != null) {
                            name = c.name
                            set(file)
                        }
                    }
                }
            }
        }
    }
    val picture = rememberLauncherForActivityResult(PickVisualMedia()) { took(it) }
    val file = rememberLauncherForActivityResult(OpenDocument()) { took(it) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val said = words ?: if (now.isEmpty()) null else name ?: "A picture"
        said?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, maxLines = 2) }
        if (words != ADDING) {
            Chips((if (now.isEmpty()) listOf("Choose a picture…", "Choose a file…") else listOf("Another picture…", "Another file…", "None")), -1) {
                when (it) {
                    0 -> picture.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                    1 -> file.launch(arrayOf("*/*"))
                    else -> { words = null; set("") }
                }
            }
        }
    }
}

private val DAYS = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)

/** A day of the phone's own calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendar(now: LocalDate, set: (LocalDate) -> Unit, close: () -> Unit) {
    // it has its days in UTC
    val state = rememberDatePickerState(now.toEpochDay() * DAY)
    DatePickerDialog(close, {
        TextButton({ state.selectedDateMillis?.let { set(LocalDate.ofEpochDay(it.floorDiv(DAY))) }; close() }) { Text("Choose") }
    }, dismissButton = { TextButton(close) { Text("Cancel") } }) { DatePicker(state) }
}

private const val DAY = 86_400_000L

@Composable
private fun Day(now: String, set: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val day = now.toLongOrNull()?.let(LocalDate::ofEpochDay)
    Chips(listOf(day?.format(DAYS) ?: "Choose a day…") + if (day == null) emptyList() else listOf("No day"), -1) { if (it == 0) open = true else set("") }
    if (open) Calendar(day ?: LocalDate.now(), { set("${it.toEpochDay()}") }) { open = false }
}

/** A day and an hour, which begin at now as soon as they are asked for. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Time(now: String, set: (String) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf<Int?>(null) }
    val at = now.toLongOrNull()?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
    if (at == null) return Chips(listOf("Now", "Choose a day and time…"), -1) {
        set("${System.currentTimeMillis()}")
        if (it == 1) open = 0
    }
    val put = { to: ZonedDateTime -> if (to != at) set("${to.toInstant().toEpochMilli()}") }
    Chips(listOf(at.format(DAYS), DateFormat.getTimeFormat(context).format(Date(at.toInstant().toEpochMilli())), "No time"), -1) {
        if (it == 2) set("") else open = it
    }
    if (open == 0) Calendar(at.toLocalDate(), { put(at.with(it)) }) { open = null }
    if (open == 1) {
        val state = rememberTimePickerState(at.hour, at.minute, DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { open = null },
            text = { Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Alignment.Center) { TimePicker(state) } },
            confirmButton = {
                TextButton({
                    if (state.hour != at.hour || state.minute != at.minute) put(at.with(LocalTime.of(state.hour, state.minute)))
                    open = null
                }) { Text("Choose") }
            },
            dismissButton = { TextButton({ open = null }) { Text("Cancel") } },
        )
    }
}
