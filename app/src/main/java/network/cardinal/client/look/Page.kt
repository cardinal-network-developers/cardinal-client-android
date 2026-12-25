package network.cardinal.client.look

import android.app.Activity
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONObject

/** What the rest of the window does for an open space: it is asked there, as for every space. */
class Around(
    val leave: (space: String, name: String) -> Unit,
    val rename: (space: String, name: String) -> Unit,
    val people: (space: String, name: String) -> Unit,
    /** An icon of its own on the home screen: none where this phone has no place for one. */
    val pin: ((screen: JSONObject) -> Unit)?,
    /** Where Back leads to from it, in words, and going there once nothing is open. */
    val to: String,
    val out: () -> Unit,
)

/** One space on the screen: what its look draws, and round it a bar, a button and what is said. [strip]: something of the window's stands above it. */
@Composable
fun SpacePage(s: Stage, around: Around, strip: Boolean) {
    val d = LocalDensity.current
    s.words.density = d.density
    val screen = s.screen
    val messages = remember { SnackbarHostState() }
    Say(s, messages)
    Dressed(s) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).stirred(s)) {
            val top = if (strip) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val room = Room(maxWidth.value.toInt(), maxHeight.value.toInt(), (top + BAR).value.toInt(), d.density, d.fontScale, isSystemInDarkTheme())
            LaunchedEffect(room) { s.room = room }
            val tree = s.tree
            if (screen != null && tree != null) {
                key(s.opened) { Page(s, screen, tree) }
                Chrome(s, screen, around)
            }
            val foot = Modifier.align(Alignment.BottomCenter).imePadding().navigationBarsPadding()
            SnackbarHost(messages, foot)
            val up by animateDpAsState(if (messages.currentSnackbarData != null) 68.dp else 0.dp)
            if (s.trial) OnTrial(s, Modifier.align(Alignment.BottomCenter))
            else if (screen != null) Waits(screen, foot.padding(bottom = up))
            // where a hand rests and ticks, it is in the menu
            screen?.optJSONObject("add")?.takeIf { !s.work }?.let { New(s, screen, it, foot.padding(bottom = up)) }
        }
        s.sheet?.let { Sheet(it, s) }
        s.lap?.let { WhichTime(it, s) }
        s.looking?.let { Large(it, s) }
        if (s.work) Awake(s.stirs)
    }
    BackHandler { if (s.finding != null) s.find(null) else s.back(around.out) }
}

/** Says at the foot of the window what is to be said, once the person is there to read it. */
@Composable
fun Say(s: Stage, messages: SnackbarHostState) {
    val seen by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    LaunchedEffect(s.said, seen.isAtLeast(Lifecycle.State.RESUMED)) {
        val it = s.said?.takeIf { seen.isAtLeast(Lifecycle.State.RESUMED) } ?: return@LaunchedEffect
        val did = messages.showSnackbar(it.words, if (it.undo) "Undo" else null, duration = if (it.undo) SnackbarDuration.Long else SnackbarDuration.Short)
        if (s.said === it) s.said = null
        if (did == SnackbarResult.ActionPerformed) s.act(s.look.ask("Undo"))
    }
}

/** The look's colours and voices, for all that is not drawn by it: the sheet, the menus and the messages. */
@Composable
private fun Dressed(s: Stage, content: @Composable () -> Unit) {
    val t = s.screen?.getJSONObject("theme") ?: return content()
    val paper = s.screen!!.paint("paper")
    val dark = t.getBoolean("dark")
    val base = if (dark) darkColorScheme() else lightColorScheme()
    // what is over a dark page is told from it by being lighter
    val over = if (dark) t.paint("card").compositeOver(paper) else paper
    val color = base.copy(
        primary = t.paint("strong"), onPrimary = t.paint("on_strong"), background = paper, onBackground = t.paint("ink"),
        surface = paper, onSurface = t.paint("ink"), onSurfaceVariant = t.paint("soft"), surfaceContainer = over, surfaceContainerHigh = over,
        outlineVariant = t.paint("hair"), secondaryContainer = t.paint("tint"), onSecondaryContainer = t.paint("accent"),
        inverseSurface = t.paint("ink"), inverseOnSurface = paper, inversePrimary = paper,
    )
    val d = LocalDensity.current
    fun style(name: String) = s.words.style(Font(t.getJSONObject(name)), Color.Unspecified, d)
    val body = style("body")
    val voices = Typography(titleLarge = style("title"), bodyLarge = body, bodyMedium = body, labelLarge = body, bodySmall = style("small"))
    MaterialTheme(color, Shapes(small = RoundedCornerShape(t.f("corner").coerceAtMost(14f).dp)), voices, content)
}

/** The screen of the look, and turning it. */
@Composable
private fun Page(s: Stage, screen: JSONObject, tree: Node) {
    val page = s.page
    val usual = LocalViewConfiguration.current
    val exact = remember(usual) { Exact(usual) }
    val come = remember { Animatable(0f) }
    LaunchedEffect(Unit) { come.animateTo(1f) }
    LaunchedEffect(page) { snapshotFlow { page.value }.collect { s.turned() } }
    val foot = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (screen.isNull("add")) 32.dp else 96.dp
    Column(Modifier.fillMaxSize().imePadding().graphicsLayer { alpha = come.value }.verticalScroll(page)) {
        Spacer(Modifier.height(screen.getInt("down").dp))
        CompositionLocalProvider(LocalViewConfiguration provides exact) { Bx(tree, s) }
        Spacer(Modifier.height(foot))
    }
    // the page turns under one held at its edge
    val high = with(LocalDensity.current) { (s.room?.height ?: 0).dp.toPx() }
    val edge = with(LocalDensity.current) { 90.dp.toPx() }
    if (s.held != null) LaunchedEffect(Unit) {
        while (true) withFrameNanos {
            val (y, was) = s.finger.y to page.value
            page.dispatchRawDelta(if (y < edge) (y - edge) / 8 else if (y > high - edge) (y - high + edge) / 8 else 0f)
            if (page.value != was) s.hold()
        }
    }
}

private val BAR = 48.dp

/** What the phone writes over the top of the page is dark on a light one; and as the window had it, once this is gone. */
@Composable
private fun Bars(dark: Boolean) {
    val window = (LocalContext.current as? Activity)?.window ?: return
    val bars = remember(window) { WindowCompat.getInsetsController(window, window.decorView) }
    val was = remember { bars.isAppearanceLightStatusBars }
    LaunchedEffect(dark) { bars.isAppearanceLightStatusBars = dark }
    DisposableEffect(Unit) { onDispose { bars.isAppearanceLightStatusBars = was } }
}

@Composable
private fun Chrome(s: Stage, screen: JSONObject, around: Around) {
    val theme = screen.getJSONObject("theme")
    val solid = s.page.value > 4 * LocalDensity.current.density || s.finding != null
    val corners = screen.getJSONArray("corners").map { Color(getLong(it).toInt()) }
    val (start, end) = if (solid) theme.paint("soft") to theme.paint("soft") else corners[0] to corners[1]
    val small = s.words.style(Font(theme.getJSONObject("small")), start, LocalDensity.current)
    Bars(start.luminance() < 0.4f)
    var more by remember { mutableStateOf(false) }
    Column(if (solid) Modifier.background(screen.paint("paper")) else Modifier) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(BAR).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            val find = s.finding
            if (find == null) {
                // where it goes
                val to = if (s.trial && s.opened == s.first) "Not kept yet" else if (s.opened == null) around.to else screen.words("up") ?: screen.getString("name")
                Box(Modifier.weight(1f)) {
                    Row(
                        Modifier.clickable(onClickLabel = "go back", role = Role.Button) { s.back(around.out) }.height(BAR).padding(horizontal = 12.dp),
                        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(20.dp), start)
                        Text(to, fontWeight = FontWeight.SemiBold, style = small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (find != null) {
                val here = remember { FocusRequester() }
                BasicTextField(
                    find, { s.find(it) },
                    Modifier.weight(1f).padding(start = 10.dp).background(theme.paint("tint"), CircleShape).padding(16.dp, 8.dp).focusRequester(here).semantics { contentDescription = "Look for a word" },
                    singleLine = true, textStyle = small.copy(theme.paint("ink")), cursorBrush = SolidColor(theme.paint("accent")),
                    decorationBox = { inner ->
                        if (find.isEmpty()) Text("Look for a word", Modifier.clearAndSetSemantics {}, theme.paint("soft"), style = small)
                        inner()
                    },
                )
                LaunchedEffect(Unit) { here.requestFocus() }
                IconButton({ s.find(null) }) { Icon(Icons.Default.Close, "Stop looking", tint = end) }
            } else {
                val opened = s.opened
                if (opened == null) IconButton({ s.find("") }) { Icon(Icons.Default.Search, "Look for a word", tint = end) }
                else if (s.change) IconButton({ s.open(opened) }) { Icon(Icons.Default.Edit, "Change", tint = end) }
            }
            if (!s.trial) Box {
                IconButton({ more = true }) { Icon(Icons.Default.MoreVert, "More", tint = end) }
                DropdownMenu(more, { more = false }) { More(s, screen, around) { more = false } }
            }
        }
        if (solid) HorizontalDivider()
    }
}

/** The menu: each only where there is something to clear, to undo, to send, and so on. */
@Composable
private fun More(s: Stage, screen: JSONObject, around: Around, close: () -> Unit) {
    fun can(what: String) = screen.getBoolean(what)
    val opened = s.opened
    val (space, name) = screen.words("whole") to screen.getString("name")
    if (s.change && screen.getInt("finished") > 0) Item("Clear finished", close) { s.act(s.look.ask("Clear")) }
    if (can("undo")) Item("Undo", close) { s.act(s.look.ask("Undo")) }
    if (s.work && !screen.isNull("add")) Item("${screen.getString("new")}…", close) { s.open(null) }
    if (s.change && can("ticked")) Item("Start again", close) { s.act(s.look.ask("Afresh")) }
    if (s.change && s.work && can("whole_of_it")) Item("Another one", close) { s.look.ask("Another") }
    if (opened != null && s.change) Item("Delete this", close) { s.delete(opened) }
    if (can("bring")) Item("Bring in from a PDF or photos…", close) { s.bring() }
    if (opened == null && s.change) Item("Share…", close) { s.look.ask("Share") }
    if (can("send")) Item("Send someone a copy…", close) { s.look.ask("Send") }
    if (opened == null) {
        Item("Make my own copy", close) { s.look.ask("Copy") }
        if (space != null) {
            if (can("people")) Item("Who is in it", close) { around.people(space, name) }
            HorizontalDivider()
            around.pin?.let { Item("Put it on the home screen", close) { it(screen) } }
            Item("Rename…", close) { around.rename(space, name) }
            if (can("leave")) Item(if (can("alone")) "Delete it…" else "Leave it…", close) {
                s.look.ask("Leaving")
                around.leave(space, name)
            }
        }
    }
    val sorts = screen.getJSONArray("sorts").map { getJSONArray(it) }
    if (sorts.isNotEmpty()) Part("Sort")
    for (by in sorts) Item(by.getString(0), close, by.getBoolean(1)) { s.act(s.look.ask("SortBy", by.getInt(2))) }
    if (can("arranged")) Item("Start again from the list order", close) { s.act(s.look.ask("AsListed")) }
    val looks = screen.getJSONArray("looks").map { getJSONArray(it) }
    if (looks.isEmpty()) return
    Part("Look")
    looks.forEachIndexed { i, look ->
        Item(look.getString(0), close, look.getBoolean(1)) { s.act(s.look.ask("Wear", i)) }
    }
    if (opened == null && can("everyone")) {
        HorizontalDivider()
        Item("Use this look for everyone", close) {
            s.look.ask("WearAll")
            s.say("Everyone sees it this way now, unless they picked a look of their own.")
        }
    }
}

/** Some of the menu that belong together, under what they are. */
@Composable
private fun Part(words: String) {
    HorizontalDivider()
    Text(words, Modifier.padding(12.dp, 10.dp, 12.dp, 2.dp).semantics { heading() }, MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Item(words: String, close: () -> Unit, now: Boolean? = null, does: () -> Unit) = DropdownMenuItem(
    { Text(words) }, { close(); does() },
    now?.let { Modifier.semantics { selected = it } } ?: Modifier,
    trailingIcon = if (now == true) ({ Icon(Icons.Default.Check, null) }) else null,
)

/** Whom a change has not reached yet: at the foot, beside the button for a new one, where nothing moves as it comes and goes. */
@Composable
private fun Waits(screen: JSONObject, m: Modifier) {
    val whom = screen.getString("waits").ifEmpty { return }
    val at = screen.optJSONObject("add")?.getString("at")
    val theme = screen.getJSONObject("theme")
    // clear of the button: over it where that is as wide as the page
    val room = if (at == "Bar") PaddingValues(18.dp, 18.dp, 18.dp, 86.dp) else if (at == "Left") PaddingValues(92.dp, 18.dp, 18.dp, 26.dp) else PaddingValues(18.dp, 18.dp, 92.dp, 26.dp)
    Box(m.fillMaxWidth().padding(room), if (at == "Left") Alignment.CenterEnd else Alignment.CenterStart) {
        Row(
            Modifier.background(screen.paint("paper"), CircleShape).background(theme.paint("tint"), CircleShape).padding(14.dp, 9.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Schedule, null, Modifier.size(16.dp), theme.paint("soft"))
            Text(whom, color = theme.paint("ink"), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The button for a new one, where the look has it. */
@Composable
private fun New(s: Stage, screen: JSONObject, add: JSONObject, m: Modifier) {
    val at = add.getString("at")
    val shape = RoundedCornerShape(add.f("corner").dp)
    val side = if (at == "Left") Alignment.CenterStart else Alignment.CenterEnd
    Box(m.fillMaxWidth().padding(18.dp, 18.dp), side) {
        FloatingActionButton(
            { s.open(null) },
            // a thin line of the paper, for where it stands on its own colour
            (if (at == "Bar") Modifier.fillMaxWidth() else Modifier).border(1.dp, screen.paint("paper").copy(alpha = 0.35f), shape),
            shape, add.paint("fill"), add.paint("ink"),
        ) { Icon(Icons.Default.Add, screen.getString("new")) }
    }
}

/** An application's icon: a tile of its colour, and what stands on it. */
@Composable
fun AppIcon(icon: JSONObject, size: Dp = 40.dp) {
    val path = remember(icon.getString("glyph")) { glyph(icon) }
    Canvas(Modifier.size(size)) {
        val one = this.size.width / 48
        drawRoundRect(icon.paint("fill"), cornerRadius = CornerRadius(11 * one))
        // as the library's own picture of it
        withTransform({ scale(one, one, Offset.Zero); translate(9f, 9f); scale(1.25f, 1.25f, Offset.Zero) }) {
            drawPath(path, icon.paint("ink"), style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun glyph(icon: JSONObject) = PathParser().parsePathString(icon.getString("glyph")).toPath()

/** It for the home screen, which gives it its own shape: the middle two thirds are sure to be seen. */
fun homeIcon(icon: JSONObject): Bitmap {
    val all = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
    val on = android.graphics.Canvas(all)
    on.drawColor(icon.paint("fill").toArgb())
    on.translate(132f, 132f)
    on.scale(7f, 7f)
    on.drawPath(glyph(icon).asAndroidPath(), android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = icon.paint("ink").toArgb()
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1.8f
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    })
    return all
}
