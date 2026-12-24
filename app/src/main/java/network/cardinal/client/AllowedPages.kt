package network.cardinal.client

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The pages of Settings › Applications, whose words and choices are
 * Allowed.kt's. On a tablet a page is no wider than its rows can be read
 * across, so that a switch stays beside what it turns on.
 */

const val LEAVE_IT = "Leave…"
const val DELETE_IT = "Delete…"
const val RENAME_IT = "Rename…"

/** One page of Settings › Applications, that first one included. */
@Composable
fun AllowedScreen(app: AppModel, at: Screen, notes: SnackbarHostState) {
    val held = app.allowed ?: AllowedHeld()
    val page = at as? AllowedPage
    // Its subject is gone, or not there yet: the page closes, or fills.
    if (page != null && !held.shows(page)) return Scaffold(topBar = { BackBar(app, "") }) { Box(Modifier.padding(it)) }
    val title = when (page) {
        is Screen.OfProgram -> page.key.name
        // Of which program, its question says.
        is Screen.OfKind -> held.kind(page.key, page.application)!!.title
        is Screen.Things -> page.kind
        is Screen.OneThing -> held.thing(page.space)!!.name
        null -> partTitle((at as Screen.Part).part)
    }
    Scaffold(
        topBar = { BackBar(app, title) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Box(Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(bottom = 24.dp)) {
                when (page) {
                    is Screen.OfProgram -> ProgramPage(app, held.program(page.key)!!)
                    is Screen.OfKind -> KindPage(app, page.key, held.kind(page.key, page.application)!!)
                    is Screen.Things -> for (t in held.things.filter { it.kind == page.kind }) {
                        Line(t.name, thingLine(t), Modifier.clickable { app.show(Screen.OneThing(t.space, page.kind)) }) { Onward() }
                    }
                    is Screen.OneThing -> ThingPage(app, held, held.thing(page.space)!!)
                    null -> if (at == Screen.Part(SettingsPart.DELETED)) DeletedPage(app) else FirstPage(app)
                }
            }
        }
    }
}

/** A row's words, a quiet line under them, what is before them and what is at their end. */
@Composable
private fun Line(
    title: String,
    under: String? = null,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    before: (@Composable () -> Unit)? = null,
    end: (@Composable () -> Unit)? = null,
) = ListItem(
    modifier = modifier,
    leadingContent = before,
    headlineContent = { Text(title, color = color) },
    supportingContent = under?.let { { Text(it) } },
    trailingContent = end,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
)

/** At the end of a row that opens a page: a word or a number, and the chevron. */
@Composable
private fun Onward(word: String? = null) = Row(verticalAlignment = Alignment.CenterVertically) {
    if (word != null) Text(word, Modifier.padding(end = 8.dp), style = MaterialTheme.typography.bodyMedium)
    Icon(Icons.Filled.ChevronRight, null)
}

@Composable
private fun Over(title: String) = Text(
    title,
    Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

/** A sentence that is needed to decide something on its page. */
@Composable
private fun Says(words: String, modifier: Modifier = Modifier) = Text(
    words,
    modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Between() = HorizontalDivider(Modifier.padding(vertical = 8.dp))

@Composable
private fun ColumnScope.FirstPage(app: AppModel) {
    val held = app.allowed ?: return Says("This phone cannot say which programs may see your things.")
    if (held.programs.isEmpty()) Says(NONE_YET) else Over(ALLOWED_TITLE)
    for (p in held.programs) {
        Line(
            p.key.name, held.programLine(p), Modifier.clickable { app.show(Screen.OfProgram(p.key)) },
            before = { ProgramIcon(p.key.program.takeIf { p.thisDevice }) },
        ) { Onward() }
    }
    if (held.things.isNotEmpty()) Over(THINGS_TITLE)
    for ((kind, n) in held.kinds()) Line(kind, modifier = Modifier.clickable { app.show(Screen.Things(kind)) }) { Onward("$n") }
    app.deleted?.let { all ->
        if (held.programs.isNotEmpty() || held.things.isNotEmpty()) Between()
        Line(RECENTLY_DELETED, modifier = Modifier.clickable { app.show(Screen.Part(SettingsPart.DELETED)) }) {
            Onward(all.size.takeIf { it > 0 }?.toString())
        }
    }
}

/** The icon the phone has for a program of another app, where this app may see it. */
@Composable
private fun ProgramIcon(program: String?) {
    val context = LocalContext.current
    val icon by produceState<Drawable?>(null, program) {
        value = program?.let(::packageOf)?.let { pkg ->
            withContext(Dispatchers.IO) { runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull() }
        }
    }
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        when (val i = icon) {
            null -> Icon(Icons.Filled.Apps, null)
            else -> Image(i.toBitmap(120, 120).asImageBitmap(), null, Modifier.size(40.dp))
        }
    }
}

/** A program: how much it has of each kind, and one way to take everything back. */
@Composable
private fun ColumnScope.ProgramPage(app: AppModel, p: ProgramShown) {
    for (k in p.kinds) {
        Line(k.title, mayLine(k.change).takeIf { k.allowed.any }, Modifier.clickable { app.show(Screen.OfKind(p.key, k.application)) }) {
            Onward(k.allowed.word)
        }
    }
    for (s in p.singles) {
        Line(s.name, mayLine(s.change).takeIf { s.space != null }) {
            TakeBack("$TAKE_BACK ${s.name} from ${p.key.name}") { app.takeBack(GivenBy.Single(s.id)) }
        }
    }
    Between()
    if (p.any) {
        Line(TAKE_ALL, modifier = Modifier.clickable { app.takeAllBack(p.key) }, color = MaterialTheme.colorScheme.error)
    }
    var more by rememberSaveable { mutableStateOf(false) }
    Line("Details", modifier = Modifier.clickable { more = !more }) {
        Icon(if (more) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (more) "Close" else "Open")
    }
    if (more) {
        val context = LocalContext.current
        SelectionContainer {
            Column {
                Says(p.key.on)
                Says(programShown(p.key.program) { appLabel(context, it) })
            }
        }
    }
}

@Composable
private fun TakeBack(says: String, does: () -> Unit) =
    TextButton(onClick = does, modifier = Modifier.semantics { contentDescription = says }) { Text(TAKE_BACK) }

/** How much of one kind a program has: the one question of its page. */
@Composable
private fun ColumnScope.KindPage(app: AppModel, key: ProgramKey, k: KindAllowed) {
    Says(asksHowMuch(key.name, k))
    for ((words, want, on) in listOf(
        Triple(ALLOW_ALL, Want.All, k.allowed == Allowed.ALL),
        Triple(ALLOW_SOME, Want.Some, k.allowed == Allowed.SOME),
        Triple(ALLOW_NONE, Want.None, !k.allowed.any),
    )) {
        Line(
            words, modifier = Modifier.selectable(on, role = Role.RadioButton) { if (!on) app.allow(key, k.application, want) },
            before = { RadioButton(on, null) },
        )
    }
    kindSays(k)?.let {
        Between()
        Says(it)
    }
    if (k.allowed == Allowed.SOME) for (t in k.things) {
        Line(
            t.name, modifier = Modifier.toggleable(t.on, role = Role.Checkbox) { app.allow(key, k.application, giveOrTake(it, t.space)) },
            before = { Checkbox(t.on, null) },
        )
    }
}

/** One thing: who is in it, which programs may see it, and Rename… and Leave…, or Delete… where nobody else is in it. */
@Composable
private fun ColumnScope.ThingPage(app: AppModel, held: AllowedHeld, t: Thing) {
    if (t.ended) Says(ENDED_HERE)
    Over(WHO_IS_IN_IT)
    if (mayLookAfter(t.members).isEmpty()) Line(ONLY_YOU)
    else for (m in t.members.filter { !it.left && !it.takenOut }) MemberLine(app, m)
    Over(MAY_SEE_IT)
    val may = held.maySee(t)
    if (may.isEmpty()) Line(NO_PROGRAM)
    for (m in may) when (val by = m.by) {
        is GivenBy.Kind -> Line(
            m.name, m.under,
            Modifier.toggleable(m.on, role = Role.Switch) { app.allow(by.key, by.application, giveOrTake(it, t.space)) },
        ) { Switch(m.on, null) }
        else -> Line(m.name, m.under) { TakeBack("$TAKE_BACK ${t.name} from ${m.name}") { app.takeBack(by) } }
    }
    Between()
    Line(RENAME_IT, modifier = Modifier.clickable { app.askToRename(t.space, t.name) })
    Line(
        if (t.alone) DELETE_IT else LEAVE_IT,
        modifier = Modifier.clickable { app.askToLeaveSpace(t.space, t.name) }, color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun MemberLine(app: AppModel, m: Member) = ListItem(
    leadingContent = { Avatar(m.name.take(1).uppercase(), 40, app.pictureOf(m.you, m.picture)) },
    headlineContent = { Text(memberLabel(m)) },
    // A name another shares (D141), and someone contested or frozen (D276).
    supportingContent = listOfNotNull(m.sameName, m.untrusted).takeIf { it.isNotEmpty() }?.let {
        { Text(it.joinToString("\n"), color = MaterialTheme.colorScheme.error) }
    },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
)
