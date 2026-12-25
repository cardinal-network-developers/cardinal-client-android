package network.cardinal.client.look

import android.text.StaticLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** More than this many going at once do so without a fade. */
private const val FADES = 14
private val MOVE = tween<Float>(200, easing = FastOutSlowInEasing)

/**
 * The one composable everything of a look is drawn with: a box, with those in
 * it each in its place. `line` is the thing it belongs to, and `beside` is whether
 * its list has others beside it; `going`, that it is on its way out; `under`, the box it is in.
 */
@Composable
fun Bx(n: Node, s: Stage, line: Node? = null, beside: Boolean = false, going: Modifier? = null, under: Node? = null) {
    val density = LocalDensity.current.density
    val own = if (n.lifts != null) n else line
    val gone = going(n, s)
    val wide = s.words.wide(n.at.w - n.pad[1] - n.pad[3])
    val laid = if (n.kind == "Words") remember(n.body.toString(), wide, density) { s.words.lay(n.body, wide, n.links) } else null
    Layout(
        content = {
            for (k in n.boxes) key(k.key) {
                if (k.kind == "Tick" && k.taps != null) Thumb { Bx(k, s, own, n.grid, under = n) } else Bx(k, s, own, n.grid, under = n)
            }
            gone?.let { (all, part) ->
                for (k in all) key("gone ${k.key}") {
                    Bx(k, s, going = Modifier.offset { k.at.offset(density) }.graphicsLayer { alpha = part.value }.clearAndSetSemantics {})
                }
            }
            if (n.lifts != null && s.menu == n.lifts) Menu(n, n.lifts, s)
        },
        modifier = (going ?: Modifier.placed(n, beside, s))
            .graphicsLayer { if (n.fade < 1) alpha = n.fade }
            .drawBehind { if (n.lift) shadow(n) }
            .then(if (n.corner > 0) Modifier.clip(RoundedCornerShape(n.corner.dp)) else Modifier)
            .drawWithContent { drawBox(n, s, laid) }
            .then(if (n.links.isEmpty() || laid == null) Modifier else Modifier.links(n, laid, s))
            .then(if (n.kind == "Tick" && under.does(n)) Modifier else Modifier.said(n, s, own, LocalHapticFeedback.current)),
    ) { all, _ ->
        val placed = all.map { it.measure(Constraints()) }
        layout((n.at.w * density).roundToInt(), (n.at.h * density).roundToInt()) { placed.forEach { it.place(0, 0) } }
    }
}

/** A tick in a band that is tapped for the same is a mark, and no more. */
private fun Node?.does(n: Node) = this != null && band && tap.toString() == n.tap.toString()

/** A tick is small, and a thumb is not: it is tapped from round it too, as Android has it. */
@Composable
private fun Thumb(tick: @Composable () -> Unit) {
    val exact = LocalViewConfiguration.current
    CompositionLocalProvider(LocalViewConfiguration provides ((exact as? Exact)?.usual ?: exact), tick)
}

/** All else is tapped where it is, and so leaves the ticks their room; words above each other would lie over one another. */
class Exact(val usual: ViewConfiguration) : ViewConfiguration by usual {
    override val minimumTouchTargetSize get() = DpSize.Zero
}

fun Place.offset(density: Float) = IntOffset((x * density).roundToInt(), (y * density).roundToInt())

// ---- Moving to its place ----

/** Those that were in a box and are not now, and how much of them is still seen. */
@Composable
private fun going(n: Node, s: Stage): Pair<List<Node>, Animatable<Float, *>>? {
    val had = remember { arrayOf(n) }
    val gone = remember(n) {
        val now = n.boxes.mapTo(HashSet()) { it.key }
        val all = if (s.moving) had[0].boxes.filter { it.key !in now && (it.thing == null || it.thing != s.swiped) } else emptyList()
        had[0] = n
        if (all.isEmpty() || all.size > FADES) null else all to Animatable(1f)
    } ?: return null
    LaunchedEffect(gone) { gone.second.animateTo(0f, MOVE) }
    return gone.takeIf { it.second.value > 0 }
}

/** Where it stands in its box; on its way there if it stood elsewhere, and coming up if it is new. */
private fun Modifier.placed(n: Node, beside: Boolean, s: Stage) = composed {
    val density = LocalDensity.current.density
    var off by remember { mutableFloatStateOf(0f) }
    val aside = remember { Animatable(0f) }
    val was = remember { arrayOfNulls<Place>(1) }
    // none for one that is new, which comes up where it is
    val from = remember { arrayOf(Offset.Zero) }
    val then = was[0]
    was[0] = n.at
    val moved = s.moving && (then == null || then.x != n.at.x || then.y != n.at.y)
    if (moved) {
        from[0] = if (then == null) Offset.Zero else Offset((then.x - n.at.x) * density, (then.y - n.at.y) * density) + from[0] * off
        off = 1f
    }
    LaunchedEffect(n.at.x, n.at.y) { if (off > 0) animate(1f, 0f, animationSpec = MOVE) { now, _ -> off = now } }
    val held = s.held?.takeIf { it.thing == n.lifts }
    var way = Modifier.offset { n.at.offset(density) }
    // a hand resting where a row is ticked is to do nothing else; an order of one's own is moved about in also by who may only read
    if (n.lifts != null && (s.change || n.moves) && !n.hasBand) way = way.hands(n, beside, s, aside)
    way.zIndex(if (held != null) 1f else 0f)
        .graphicsLayer {
            val by = if (held != null) s.drawn(held) + Offset((held.stood.x - n.at.x) * density, (held.stood.y - n.at.y) * density) else from[0] * off
            translationX = by.x + aside.value
            translationY = by.y
            alpha = if (from[0] == Offset.Zero) 1 - off else 1f
        }
        .drawBehind { if (held != null) inHand(s) }
}

// ---- The hands ----

private suspend fun AwaitPointerEventScope.next(id: PointerId, pass: PointerEventPass): PointerInputChange? =
    awaitPointerEvent(pass).changes.firstOrNull { it.id == id }?.takeIf { it.pressed }

/** A line drawn aside is deleted; one held can be moved, and one held and let go of has more to choose from. */
private fun Modifier.hands(n: Node, grid: Boolean, s: Stage, aside: Animatable<Float, *>) = composed {
    val now by rememberUpdatedState(n)
    val feel = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val here = remember { arrayOfNulls<LayoutCoordinates>(1) }
    onGloballyPositioned { here[0] = it }.pointerInput(n.lifts, grid) {
        val at = { c: PointerInputChange -> here[0]?.takeIf { it.isAttached }?.localToRoot(c.position) ?: c.position }
        awaitEachGesture {
            val down = awaitFirstDown(false, PointerEventPass.Initial)
            val from = at(down)
            // of lines within lines the innermost is told last, and has it
            s.hand = here
            var sideways = false
            val still = try {
                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val c = next(down.id, PointerEventPass.Main) ?: break
                        val far = at(c) - from
                        // what is tapped takes the finger as it is put down, and the page as it turns
                        val taken = c.isConsumed && c.previousPressed
                        if (far.getDistance() < viewConfiguration.touchSlop && !taken) continue
                        sideways = !taken && s.change && now.group == null && !grid && !s.work && abs(far.x) > 1.5f * abs(far.y) && s.hand === here
                        if (sideways) c.consume()
                        break
                    }
                }
                false
            } catch (_: PointerEventTimeoutCancellationException) {
                s.hand === here
            }
            val thing = now.lifts ?: return@awaitEachGesture
            if (sideways) {
                var far = 0f
                while (true) {
                    val c = next(down.id, PointerEventPass.Initial) ?: break
                    c.consume()
                    far = at(c).x - from.x
                    scope.launch { aside.snapTo(far) }
                }
                if (abs(far) > size.width * 0.35f) {
                    s.swiped = thing
                    s.delete(thing)
                } else {
                    scope.launch { aside.animateTo(0f, MOVE) }
                }
            } else if (still) {
                feel.performHapticFeedback(HapticFeedbackType.LongPress)
                try {
                    while (true) {
                        // seen before those in it, which so do not take it for a tap
                        val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        c.consume()
                        if (!c.pressed) break
                        s.finger = at(c)
                        if (s.held == null && now.moves && (s.finger - from).getDistance() > viewConfiguration.touchSlop) {
                            s.look.ask("Lift", thing)
                            s.held = Held(thing, now.at, grid, from, s.page.value)
                        }
                        s.hold()
                    }
                } finally {
                    if (s.held != null) s.drop() else s.menu = thing
                }
            }
        }
    }
}

@Composable
private fun Menu(n: Node, id: String, s: Stage) {
    val can = remember(id) { s.look.ask("Steps", id) as org.json.JSONArray }
    DropdownMenu(true, { s.menu = null }) {
        if (n.moves && can.getBoolean(0)) DropdownMenuItem({ Text("Move up") }, { s.menu = null; s.step(id, -1) })
        if (n.moves && can.getBoolean(1)) DropdownMenuItem({ Text("Move down") }, { s.menu = null; s.step(id, 1) })
        if (n.group != null || !s.change) return@DropdownMenu
        DropdownMenuItem({ Text("Change…") }, { s.menu = null; s.open(id) })
        DropdownMenuItem({ Text("Delete") }, { s.menu = null; s.delete(id) })
    }
}

// ---- For a tap, and for a screen reader ----

/** A tap on a link in some words opens it; one beside it is as any other on them. */
private fun Modifier.links(n: Node, laid: StaticLayout, s: Stage) = pointerInput(n, laid) {
    val at = { p: Offset ->
        val (x, y) = p.x - n.pad[3] * density to p.y - n.pad[0] * density
        val line = laid.getLineForVertical(y.toInt())
        val on = y >= 0 && y < laid.height && x >= laid.getLineLeft(line) && x < laid.getLineRight(line)
        // the letter it is on, and not the gap it is nearest to
        val gap = laid.getOffsetForHorizontal(line, x)
        val letter = if (laid.getPrimaryHorizontal(gap) > x) gap - 1 else gap
        n.links.firstOrNull { on && letter >= it.from && letter < it.to }
    }
    awaitEachGesture {
        val down = awaitFirstDown(false, PointerEventPass.Initial)
        val link = at(down.position) ?: return@awaitEachGesture
        while (true) {
            val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (c.isConsumed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
            if (c.pressed) continue
            // held on longer, it is for more about the line
            if (c.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) return@awaitEachGesture
            c.consume()
            s.follow(link.opens)
            return@awaitEachGesture
        }
    }
}

private fun Modifier.said(n: Node, s: Stage, line: Node?, feel: HapticFeedback): Modifier {
    // felt, by whoever looks at their needles
    val tap = { if (s.tap(n) && n.band) feel.performHapticFeedback(HapticFeedbackType.LongPress) }
    val more: SemanticsPropertyReceiver.() -> Unit = {
        val id = line?.lifts
        val open = n.links.map { l -> CustomAccessibilityAction("Open ${n.body.getString("text").substring(l.from, l.to)}") { s.follow(l.opens); true } }
        if (id != null && (s.change || line.moves)) {
            val step = { by: Int -> { s.step(id, by); true } }
            val all = open.toMutableList()
            if (s.change && line.group == null) all += listOf(
                CustomAccessibilityAction("Change") { s.open(id); true },
                CustomAccessibilityAction("Delete") { s.delete(id); true },
            )
            if (line.moves) all += listOf(CustomAccessibilityAction("Move up", step(-1)), CustomAccessibilityAction("Move down", step(1)))
            customActions = all
        } else if (open.isNotEmpty()) {
            customActions = open
        }
    }
    val own: SemanticsPropertyReceiver.() -> Unit = {
        if (n.kind == "Words") text = AnnotatedString(n.body.getString("text")) else if (n.kind != "Box" && n.says.isNotEmpty()) contentDescription = n.says
        if (n.kind == "Picture") s.look.away[n.body.getString("file")]?.let { contentDescription = "${n.says} ${it.ifEmpty { LOOKING }}".trim() }
        if (n.kind == "Picture" || n.kind == "Faces") role = Role.Image
    }
    if (n.taps == "Tick") {
        val on = !n.tap!!.getJSONObject("Tick").getBoolean("on") != (s.ticked == n.tap.toString())
        return toggleable(on, role = Role.Checkbox) { tap() }.semantics { contentDescription = n.says; more() }
    }
    if (n.tap != null) {
        val does = when (n.taps) {
            "Change" -> if (n.kind == "Picture" && n.body.getString("file") in s.look.away) AGAIN else "change"
            "Open" -> "open"
            "Do" -> null
            "Pick" -> if (n.tap.getJSONObject("Pick").isNull("group")) "show all" else "show only these"
            "Narrow" -> if (n.tap.getJSONObject("Narrow").isNull("to")) "show all" else "show only these"
            else -> null
        }
        val arrow = n.boxes.firstOrNull { it.kind == "Arrow" }
        return clickable(onClickLabel = does, role = if (does == "change") null else Role.Button) { tap() }.semantics {
            if (n.says.isNotEmpty()) contentDescription = n.says
            own()
            if (arrow != null && n.taps in listOf("Fold", "Choose")) stateDescription = if (arrow.body.getBoolean("open")) "open" else "closed"
            more()
        }
    }
    // the words of a line are read as one, but for those that are tapped by themselves
    if (n.thing != null && n.reads()) return semantics(mergeDescendants = true) { more() }
    return if (n.kind == "Box") this else semantics { own(); if (n.links.isNotEmpty() || line?.group != null) more() }
}
