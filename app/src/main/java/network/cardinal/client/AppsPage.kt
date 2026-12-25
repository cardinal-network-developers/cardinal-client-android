package network.cardinal.client

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import network.cardinal.client.look.ImportPage
import network.cardinal.client.look.Say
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
        to = app.outOfApp(),
        out = app::leaveApp,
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
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    val kinds = start.getJSONArray("kinds").map { getJSONObject(it) }
    val until = start.words("until")
    Scaffold(
        topBar = { TopAppBar(title = { Text(if (Trial.ON) NAME else "Apps") }) },
        snackbarHost = {
            SnackbarHost(notes)
            SnackbarHost(messages)
        },
    ) { inner ->
        if (until != null) {
            Column(
                Modifier.padding(inner).fillMaxSize().padding(32.dp),
                Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text(until, textAlign = TextAlign.Center)
                TextButton({ app.stayInApps(); s.close() }) { Text("See the others") }
            }
            return@Scaffold
        }
        Column(Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            s.desk?.let { AppRow(it.getJSONObject("icon"), "Pages for ${it.getString("name")}", "They are not in it yet. Go on with it here.", lines = 2) { s.bringing = true } }
            // what friends share waits here as well as in Chats, for this is where it will be
            app.waiting.filter { it.offersSpace }.forEach { RequestRow(app, it) }
            if (!start.getBoolean("known")) return@Column
            if (start.getBoolean("none")) Text(APPS_SAYS, Modifier.padding(16.dp, 4.dp, 16.dp, 12.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            for (k in kinds) Kind(k, { naming = k.getString("key") }) { id, name -> app.stayInApps(); s.go(id, opensSoon(name)) }
        }
    }
    // there again with the app, it waits for what there is to start
    kinds.firstOrNull { it.getString("key") == naming }?.let { k ->
        Naming(k.getString("name"), { naming = null }) { app.stayInApps(); s.look.ask("New", JSONArray(listOf(k.getString("key"), it))) }
    }
}

/** An application, once, with the way to begin a new one; and below it the spaces of it. */
@Composable
private fun Kind(k: JSONObject, new: () -> Unit, open: (id: String, name: String) -> Unit) = Card(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    val color = MaterialTheme.colorScheme
    val places = k.getJSONArray("places").map { getJSONObject(it) }
    Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp, 12.dp, 12.dp), Arrangement.spacedBy(AFTER_ICON), Alignment.CenterVertically) {
        AppIcon(k.getJSONObject("icon"))
        Column(Modifier.weight(1f)) {
            Text(k.getString("name"), Modifier.semantics { heading() }, color.onSurface, style = MaterialTheme.typography.titleMedium, maxLines = 8, overflow = TextOverflow.Ellipsis)
            k.words("says")?.takeIf { it.isNotEmpty() }?.let { Text(it, color = color.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 8, overflow = TextOverflow.Ellipsis) }
        }
        k.words("new")?.let { words -> FilledTonalButton(new) { Text("New", Modifier.clearAndSetSemantics { contentDescription = words }, softWrap = false) } }
    }
    for (p in places) {
        HorizontalDivider(Modifier.padding(start = UNDER), color = color.outlineVariant)
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open(p.getString("id"), p.getString("name")) }.heightIn(min = 56.dp).padding(UNDER, 8.dp, 16.dp, 8.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(p.getString("name"), color = color.onSurface, style = MaterialTheme.typography.bodyLarge, maxLines = 8, overflow = TextOverflow.Ellipsis)
                Text(p.getString("under"), color = color.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = color.onSurfaceVariant)
        }
    }
}

private val AFTER_ICON = 16.dp

/** Where an application's name begins, after its icon: its spaces stand below that. */
private val UNDER = 16.dp + 40.dp + AFTER_ICON

/** A line for a space, or for pages on their way into one, with its icon. */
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
