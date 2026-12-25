package network.cardinal.client

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.compose.LifecycleStartEffect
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

/** Apps: the open one over the whole window, or the page [at] which it was opened from. */
@Composable
fun AppsPage(app: AppModel, at: AppsPlace, notes: SnackbarHostState, strip: Boolean, kept: @Composable (Screen, @Composable () -> Unit) -> Unit) {
    val s = Stage.of(LocalContext.current)
    LaunchedEffect(Unit) { s.comeBack() }
    val start = s.start
    when {
        s.bringing && !s.trial -> ImportPage(s)
        start == null || s.trial -> SpacePage(s, around(app), strip)
        at == Screen.Apps || at is Screen.OfApp && at.with == null -> Tabs(app) { kept(at) { AppsList(app, s, at, start, notes) } }
        else -> kept(at) { AppsList(app, s, at, start, notes) }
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
private fun AppsList(app: AppModel, s: Stage, at: AppsPlace, start: JSONObject, notes: SnackbarHostState) {
    LaunchedEffect(Unit) { s.shown() }
    val messages = remember { SnackbarHostState() }
    Say(s, messages)
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    // here, so that they are kept while a space is waited for
    val words = rememberSaveable { mutableStateOf("") }
    val turned = rememberScrollState()
    val list = rememberLazyListState()
    val until = start.words("until")
    val whom = when (at) {
        is Screen.AppsWith -> at.id
        is Screen.OfApp -> at.with
        Screen.Apps -> null
    }
    val name = whom?.let { id -> app.people.firstOrNull { it.id == id }?.name ?: "them" }
    Scaffold(
        topBar = {
            when {
                at is Screen.OfApp -> BackBar(app, at.name, name?.let { "With $it" })
                name != null -> BackBar(app, "Apps with $name")
                else -> TopAppBar(title = { Text(if (Trial.ON) NAME else "Apps") })
            }
        },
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
        val open = { id: String, called: String -> app.stayInApps(); s.go(id, opensSoon(called)) }
        val around = Modifier.padding(inner).fillMaxSize()
        when (at) {
            is Screen.OfApp -> OneApp(app, s, at, whom, name, start, words, list, around, { naming = it }, open)
            else -> Every(app, s, whom, name, start, turned, around, { naming = it }, open)
        }
    }
    // there again with the app, it waits for what there is to start
    naming?.let { key -> remember(start, key) { s.one(key, null, "") }?.takeIf { it.words("new") != null } }?.let { k ->
        Naming(k.getString("name"), { naming = null }) { app.stayInApps(); s.look.ask("New", JSONArray(listOf(k.getString("key"), it))) }
    }
}

/** Every application, or those that something is shared with somebody of, each with a few of its spaces. */
@Composable
private fun Every(
    app: AppModel, s: Stage, whom: ConversationId?, name: String?, start: JSONObject, turned: ScrollState, around: Modifier, new: (String) -> Unit,
    open: (id: String, name: String) -> Unit,
) {
    // which few stand there is settled as the page comes on the screen, also when the person comes back to the app
    var comes by remember { mutableIntStateOf(0) }
    LifecycleStartEffect(Unit) { comes++; onStopOrDispose {} }
    remember(comes, whom) { s.begin(whom?.id?.hex) }
    var folds by remember { mutableIntStateOf(0) }
    val all = remember(start, comes, whom, folds) { s.kinds() }
    val kinds = all.getJSONArray("kinds").map { getJSONObject(it) }
    val programs = all.getJSONArray("programs").map { getJSONObject(it) }
    val color = MaterialTheme.colorScheme
    val go = { k: JSONObject -> app.show(Screen.OfApp(k.getString("key"), k.getString("name"), whom)) }
    val fold: (String, Boolean) -> Unit = { key, away -> s.fold(key, away); folds++ }
    Column(around.verticalScroll(turned).padding(bottom = 24.dp)) {
        if (name == null) {
            s.desk?.let { AppRow(it.getJSONObject("icon"), "Pages for ${it.getString("name")}", "They are not in it yet. Go on with it here.") { s.bringing = true } }
            // what friends share waits here as well as in Chats, for this is where it will be
            app.waiting.filter { it.offersSpace }.forEach { RequestRow(app, it) }
        }
        if (!start.getBoolean("known")) return@Column
        val says = when {
            name == null -> APPS_SAYS.takeIf { start.getBoolean("none") }
            kinds.isEmpty() && programs.isEmpty() -> "Nothing is shared with $name now."
            else -> "What you share with $name."
        }
        if (says != null) Text(says, Modifier.padding(16.dp, 4.dp, 16.dp, 12.dp), color.onSurfaceVariant)
        for (k in kinds) key(k.getString("key")) {
            Kind(k, if (name == null) new else null, { go(k) }, { fold(k.getString("key"), !k.getBoolean("folded")) }, open)
        }
        if (programs.isNotEmpty()) Programs(all.getJSONObject("others"), programs, go, fold)
    }
}

@Composable
private fun AppCard(content: @Composable ColumnScope.() -> Unit) = Card(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), content = content,
)

/** An application, once, which leads to its own page; and below it the few of its spaces that stand here. */
@Composable
private fun Kind(k: JSONObject, new: ((String) -> Unit)?, all: () -> Unit, fold: () -> Unit, open: (id: String, name: String) -> Unit) = AppCard {
    val color = MaterialTheme.colorScheme
    // beside large words there is no room for a button
    val beside = LocalDensity.current.fontScale < 1.3f
    Row(Modifier.fillMaxWidth().padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClick = all).heightIn(min = 64.dp).padding(16.dp, 12.dp, 8.dp, 12.dp),
            Arrangement.spacedBy(AFTER_ICON), Alignment.CenterVertically,
        ) {
            AppIcon(k.getJSONObject("icon"))
            NameOf(k)
        }
        if (beside) NewOne(k, new)
        if (k.getBoolean("folds")) Fold(k.getString("name"), k.getBoolean("folded"), fold) else Spacer(Modifier.size(8.dp))
    }
    if (!beside) NewOne(k, new, Modifier.padding(start = UNDER, bottom = 8.dp))
    if (k.getBoolean("folded")) return@AppCard
    for (p in k.getJSONArray("places").map { getJSONObject(it) }) {
        HorizontalDivider(Modifier.padding(start = UNDER), color = color.outlineVariant)
        PlaceRow(p, UNDER, open)
    }
    k.words("rest")?.let { rest ->
        val name = k.getString("name")
        HorizontalDivider(Modifier.padding(start = UNDER), color = color.outlineVariant)
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = all).heightIn(min = 56.dp).padding(UNDER, 8.dp, 16.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text(rest, Modifier.weight(1f).clearAndSetSemantics { contentDescription = "$rest: $name" }, color.primary, style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Filled.ChevronRight, null, tint = color.onSurfaceVariant)
        }
    }
}

/** What an application is called, and what is said of it. */
@Composable
private fun RowScope.NameOf(k: JSONObject) = Column(Modifier.weight(1f)) {
    val color = MaterialTheme.colorScheme
    Text(k.getString("name"), Modifier.semantics { heading() }, color.onSurface, style = MaterialTheme.typography.titleMedium, maxLines = 8, overflow = TextOverflow.Ellipsis)
    k.words("says")?.takeIf { it.isNotEmpty() }?.let { Text(it, color = color.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 8, overflow = TextOverflow.Ellipsis) }
}

/** The way to begin a new one, where there is one here. */
@Composable
private fun NewOne(k: JSONObject, new: ((String) -> Unit)?, modifier: Modifier = Modifier) {
    val words = k.words("new") ?: return
    if (new != null) FilledTonalButton({ new(k.getString("key")) }, modifier) { Text("New", Modifier.clearAndSetSemantics { contentDescription = words }, softWrap = false) }
}

/** The arrow that folds the lines below a heading away. */
@Composable
private fun Fold(name: String, folded: Boolean, turn: () -> Unit) = IconButton(turn) {
    Icon(if (folded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp, if (folded) "Unfold: $name" else "Fold: $name", tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** What other programs keep, under one heading: each application by its name, and how many of it there are. */
@Composable
private fun Programs(head: JSONObject, all: List<JSONObject>, go: (JSONObject) -> Unit, fold: (String, Boolean) -> Unit) = AppCard {
    val color = MaterialTheme.colorScheme
    val folded = head.getBoolean("folded")
    val turn = { fold(head.getString("key"), !folded) }
    Row(Modifier.fillMaxWidth().clickable(onClick = turn).padding(16.dp, 8.dp, 4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(head.getString("name"), Modifier.semantics { heading() }, color.onSurface, style = MaterialTheme.typography.titleMedium)
            if (!folded) Text(head.getString("says"), color = color.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Fold(head.getString("name"), folded, turn)
    }
    if (!folded) for (k in all) {
        HorizontalDivider(Modifier.padding(start = UNDER), color = color.outlineVariant)
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { go(k) }.clearAndSetSemantics {
                contentDescription = k.getString("counted")
                role = Role.Button
                onClick { go(k); true }
            }.heightIn(min = 56.dp).padding(16.dp, 8.dp),
            Arrangement.spacedBy(AFTER_ICON), Alignment.CenterVertically,
        ) {
            AppIcon(k.getJSONObject("icon"))
            NameOf(k)
            Text("${k.getInt("many")}", color = color.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.Filled.ChevronRight, null, tint = color.onSurfaceVariant)
        }
    }
}

/** A line for a space, below its application. */
@Composable
private fun PlaceRow(p: JSONObject, from: Dp, open: (id: String, name: String) -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.Button) { open(p.getString("id"), p.getString("name")) }.heightIn(min = 56.dp).padding(from, 8.dp, 16.dp, 8.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    val color = MaterialTheme.colorScheme
    Column(Modifier.weight(1f)) {
        Text(p.getString("name"), color = color.onSurface, style = MaterialTheme.typography.bodyLarge, maxLines = 8, overflow = TextOverflow.Ellipsis)
        Text(p.getString("under"), color = color.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Icon(Icons.Filled.ChevronRight, null, tint = color.onSurfaceVariant)
}

/** An application's own page: all its spaces, or those somebody is in, and a field to look for one where there are many. */
@Composable
private fun OneApp(
    app: AppModel, s: Stage, at: Screen.OfApp, whom: ConversationId?, name: String?, start: JSONObject, looked: MutableState<String>, list: LazyListState,
    around: Modifier, new: (String) -> Unit, open: (id: String, name: String) -> Unit,
) {
    val words = looked.value
    // whatever is looked for, or no longer, it begins at the top
    val look = { it: String -> looked.value = it; list.requestScrollToItem(0) }
    val k = remember(start, at, words) { s.one(at.key, whom?.id?.hex, words) }
    if (k == null) {
        // the last of an application that came with it is gone
        if (start.getBoolean("known")) LaunchedEffect(Unit) { app.back() }
        return
    }
    val color = MaterialTheme.colorScheme
    val places = k.getJSONArray("places").map { getJSONObject(it) }
    Column(around) {
        if (k.getBoolean("seeks")) OutlinedTextField(
            words, look, Modifier.fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 8.dp), placeholder = { Text("Look for a name") }, singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = if (words.isEmpty()) null else ({ IconButton({ look("") }) { Icon(Icons.Filled.Close, "Clear") } }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), shape = CircleShape,
        )
        // the last of them comes out from under the keyboard
        val keys = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        LazyColumn(Modifier.weight(1f), list, PaddingValues(bottom = 24.dp + keys)) {
            // what is found has the room there is
            if (words.isEmpty()) item("head") {
                Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 16.dp, 16.dp), Arrangement.spacedBy(AFTER_ICON)) {
                    AppIcon(k.getJSONObject("icon"), 56.dp)
                    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                        for (line in listOfNotNull(k.words("says"), k.words("kept"), name?.let { "What you share with $it." })) Text(line, color = color.onSurfaceVariant)
                        NewOne(k, if (whom == null) new else null)
                    }
                }
            }
            items(places, { it.getString("id") }) { p ->
                HorizontalDivider(Modifier.padding(start = 16.dp), color = color.outlineVariant)
                PlaceRow(p, 16.dp, open)
            }
            if (places.isEmpty()) item("none") {
                Text(if (k.getBoolean("none")) "None yet." else "None of them has that name.", Modifier.padding(16.dp), color.onSurfaceVariant)
            }
        }
    }
}

private val AFTER_ICON = 16.dp

/** Where an application's name begins, after its icon: its spaces stand below that. */
private val UNDER = 16.dp + 40.dp + AFTER_ICON

/** A line for pages on their way into a space, with its icon. */
@Composable
private fun AppRow(icon: JSONObject, name: String, under: String, onClick: () -> Unit) = ListItem(
    modifier = Modifier.clickable(onClick = onClick),
    leadingContent = { AppIcon(icon) },
    headlineContent = { Text(name) },
    supportingContent = { Text(under, maxLines = 2, overflow = TextOverflow.Ellipsis) },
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

/** Whether something of an application is shared with somebody. */
@Composable
fun sharesApps(id: ConversationId): Boolean {
    val s = Stage.of(LocalContext.current)
    LaunchedEffect(id) { s.wake() }
    return s.with(id.id.hex)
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
