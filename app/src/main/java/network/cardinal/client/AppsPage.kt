package network.cardinal.client

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import network.cardinal.client.look.AppIcon
import network.cardinal.client.look.Around
import network.cardinal.client.look.Say
import network.cardinal.client.look.ImportPage
import network.cardinal.client.look.SpacePage
import network.cardinal.client.look.Stage
import network.cardinal.client.look.homeIcon
import network.cardinal.client.look.map
import network.cardinal.client.look.words
import org.json.JSONArray
import org.json.JSONObject

/*
 * Apps (D372, `clients.md`): the spaces of applications, opened by Cardinal
 * itself. The page they are listed on, and what the rest of the window does
 * for one that is open; how one is drawn is `look/`.
 */

const val APPS_SAYS = "Lists and more, for you alone or with people you know. Start with one of these."

/** Said while a space just joined is not here yet. */
fun onItsWay(name: String, from: String?) =
    if (from == null) opensSoon(name) else "“$name” is coming from $from. It opens here as soon as it arrives."

fun opensSoon(name: String) = "“$name” opens here as soon as it arrives."

/** Apps: the open one over the whole window, or the list, with Chats and Files beside it. */
@Composable
fun AppsPage(app: AppModel, notes: SnackbarHostState, strip: Boolean) {
    val s = Stage.of(LocalContext.current)
    LaunchedEffect(Unit) { s.comeBack() }
    val start = s.start
    when {
        s.bringing && !s.trial -> ImportPage(s)
        start == null || s.trial -> SpacePage(s, around(app), strip)
        else -> Tabs(app) { AppsList(app, s, start, notes) }
    }
    // over what is laid out meanwhile
    if (!Trial.ready) {
        LaunchedEffect(Unit) { Trial.fill(s) }
        Surface(Modifier.fillMaxSize()) { Centered(GETTING_READY) }
    }
}

@Composable
private fun around(app: AppModel): Around {
    val context = LocalContext.current
    val id = { hex: String -> Id.ofHex(hex) }
    return Around(
        leave = { space, name -> id(space)?.let { app.askToLeaveSpace(it, name) } },
        rename = { space, name -> id(space)?.let { app.askToRename(it, name) } },
        people = { space, name -> id(space)?.let { app.askWhoIsIn(it, name) } },
        pin = if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) ({ pin(context, it) }) else null,
    )
}

/** Asks for an icon of its own on the home screen, which the phone puts there once the person says so. */
private fun pin(context: Context, screen: JSONObject) {
    val (id, name) = screen.getString("space") to screen.getString("name")
    val open = Intent(context, MainActivity::class.java).setAction(OPEN_SPACE).putExtra(SPACE, id)
    val icon = IconCompat.createWithAdaptiveBitmap(homeIcon(screen.getJSONObject("icon")))
    ShortcutManagerCompat.requestPinShortcut(
        context, ShortcutInfoCompat.Builder(context, id).setShortLabel(name).setIcon(icon).setIntent(open).build(), null,
    )
}

/** What an icon of a space's own opens, and by what. */
const val OPEN_SPACE = "network.cardinal.client.OPEN_SPACE"
const val SPACE = "space"

/**
 * The looks picked in the app for lists, from before Cardinal opened lists
 * itself, which it hands over as it steps aside. Any app can send this: all
 * that comes of it is which of the looks that come with Cardinal a list has here.
 */
fun handedLooks(context: Context, intent: Intent) {
    val looks = intent.getStringExtra("looks").orEmpty()
    intent.removeExtra("looks")
    if (looks.isEmpty() || looks.length > 64 * 1024) return
    val kept = context.filesDir.resolve("looks")
    runCatching {
        kept.mkdirs()
        kept.resolve("from-lists").writeText(looks)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppsList(app: AppModel, s: Stage, start: JSONObject, notes: SnackbarHostState) {
    LaunchedEffect(Unit) { s.shown() }
    val messages = remember { SnackbarHostState() }
    Say(s, messages)
    var starting by remember { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    val places = start.getJSONArray("places").map { getJSONObject(it) }
    val apps = start.getJSONArray("apps").map { getJSONObject(it) }
    val until = start.words("until")
    Scaffold(
        topBar = { TopAppBar(title = { Text(if (Trial.ON) NAME else "Apps") }) },
        snackbarHost = {
            SnackbarHost(notes)
            SnackbarHost(messages)
        },
        floatingActionButton = {
            if (places.isNotEmpty() && until == null) FloatingActionButton({ starting = true }) { Icon(Icons.Filled.Add, "New") }
        },
    ) { inner ->
        if (until != null) {
            Column(
                Modifier.padding(inner).fillMaxSize().padding(32.dp),
                Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text(until, textAlign = TextAlign.Center)
                TextButton({ s.close() }) { Text("See the others") }
            }
            return@Scaffold
        }
        Column(Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
            s.desk?.let { AppRow(it.getJSONObject("icon"), "Pages for ${it.getString("name")}", "They are not in it yet. Go on with it here.", lines = 2) { s.bringing = true } }
            // what friends share waits here as well as in Chats, for this is where it will be
            app.waiting.filter { it.offersSpace }.forEach { RequestRow(app, it) }
            for (p in places) {
                val name = p.getString("name")
                AppRow(p.getJSONObject("icon"), name, p.getString("under")) { s.go(p.getString("id"), opensSoon(name)) }
            }
            if (places.isEmpty() && start.getBoolean("known")) {
                Text(APPS_SAYS, Modifier.padding(16.dp, 4.dp, 16.dp, 12.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                Kinds(apps) { naming = apps[it].getString("name") }
            }
        }
    }
    if (starting) {
        AlertDialog(
            onDismissRequest = { starting = false },
            title = { Text("New") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Kinds(apps) { starting = false; naming = apps[it].getString("name") } } },
            confirmButton = { TextButton({ starting = false }) { Text("Cancel") } },
        )
    }
    // there again with the app, it waits for what there is to start
    apps.indexOfFirst { it.getString("name") == naming }.takeIf { it >= 0 }
        ?.let { i -> Naming(naming!!, { naming = null }) { s.look.ask("New", JSONArray(listOf(i, it))) } }
}

/** The applications a new one can be of, each with its sentence. */
@Composable
private fun Kinds(apps: List<JSONObject>, picked: (Int) -> Unit) = apps.forEachIndexed { i, a ->
    AppRow(a.getJSONObject("icon"), a.getString("name"), a.getString("sentence"), lines = 3) { picked(i) }
}

/** A line for a space or for an application, with its icon. */
@Composable
fun AppRow(icon: JSONObject, name: String, under: String, lines: Int = 1, onClick: () -> Unit) = ListItem(
    modifier = Modifier.clickable(onClick = onClick),
    leadingContent = { AppIcon(icon) },
    headlineContent = { Text(name) },
    supportingContent = if (under.isEmpty()) null else ({ Text(under, maxLines = lines, overflow = TextOverflow.Ellipsis) }),
    trailingContent = if (lines == 1) ({ Icon(Icons.Filled.ChevronRight, null) }) else null,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
)

/** The name of a new one, which is what it is until the person says otherwise. */
@Composable
private fun Naming(kind: String, close: () -> Unit, start: (String) -> Unit) {
    var name by rememberTypedOver { kind }
    val go = { if (name.text.isNotBlank()) { close(); start(name.text.trim()) } }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("New: $kind") },
        text = {
            val here = remember { FocusRequester() }
            LaunchedEffect(Unit) { here.requestFocus() }
            OutlinedTextField(
                name, { name = it.copy(text = nameTyped(it.text)) }, Modifier.fillMaxWidth().focusRequester(here),
                label = { Text("Name") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { go() },
            )
        },
        confirmButton = { TextButton(go, enabled = name.text.isNotBlank()) { Text("Start it") } },
        dismissButton = { TextButton(close) { Text("Cancel") } },
    )
}

/** On the page of someone: what is shared with them, to open. */
@Composable
fun SharedApps(app: AppModel, id: ConversationId) {
    val s = Stage.of(LocalContext.current)
    LaunchedEffect(id) { s.wake() }
    for (p in s.with(id.id.hex)) {
        val name = p.getString("name")
        AppRow(p.getJSONObject("icon"), name, p.getString("under")) { app.openSpace(p.getString("id"), opensSoon(name)) }
    }
}

/** Who is in something of the person's, on show. */
data class WhoIsIn(val name: String, val members: List<Member>)

@Composable
fun WhoIsInDialog(w: WhoIsIn, close: () -> Unit) = AlertDialog(
    onDismissRequest = close,
    title = { Text("Who is in ${w.name}") },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
            for (m in w.members.filter { !it.left && !it.takenOut }) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Avatar(m.name.take(1).uppercase(), 32, m.picture, seed = m.id)
                    Column {
                        Text(if (m.you) "You" else m.name, color = MaterialTheme.colorScheme.onSurface)
                        mayLine(m.role)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    },
    confirmButton = { TextButton(close) { Text("Close") } },
)

/** What somebody may do with it, by their role. */
fun mayLine(role: String): String? = when (role) {
    "owner", "admin" -> "Looks after it"
    "writer", "member" -> "Can see and change it"
    "reader" -> "Can see it"
    else -> null
}
