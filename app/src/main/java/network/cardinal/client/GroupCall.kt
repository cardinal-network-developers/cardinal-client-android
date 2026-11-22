package network.cardinal.client

import android.os.PowerManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * A group call with video (`basics/video.md#groups`): the faces of those on
 * it, laid out by who speaks, each asked for the size it is drawn at; up to
 * four on a phone, small at most on a metered link. A face is named from the
 * call's `voices`, with their picture until their video comes. Tapping a face
 * pins it, always large, until tapped again. This person's camera sits on the
 * corner of the large face, or in a grid the lowest right, with the reticle.
 */
@Composable
fun GroupCallPage(app: AppModel, video: CallVideo, name: String) {
    var layout by remember(video) { mutableStateOf<Layout?>(null) }
    var faces by remember(video) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    var mine by remember(video) { mutableStateOf<ImageBitmap?>(null) }
    var reticle by remember(video) { mutableStateOf<Crop?>(null) }
    var room by remember { mutableStateOf(IntSize.Zero) }
    var roomAt by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val density = LocalDensity.current
    val gap = with(density) { 6.dp.toPx() }.toDouble()
    LaunchedEffect(video) {
        while (true) {
            kotlinx.coroutines.delay(66)
            val r = room
            if (r.width > 1 && r.height > 1) {
                val ceiling = if (video.metered) Level.SMALL else Level.LARGE
                val l = video.faces.layout(
                    r.width.toDouble(), r.height.toDouble(), PHONE_FACES, ceiling, System.nanoTime() / 1_000_000, gap,
                )
                video.levels.set(l.levels())
                // The shape the largest face is drawn at is the viewport said.
                l.largest()?.let { video.viewport(it.rect.w.roundToInt(), it.rect.h.roundToInt()) }
                if (l != layout) layout = l
            }
            // The newest picture of each; those no longer on the call go.
            val shown = layout?.tiles?.map { it.voice }?.toSet().orEmpty()
            var fresh: MutableMap<String, ImageBitmap>? = null
            for (voice in video.pictures.keys.toList()) {
                val b = video.pictures.remove(voice) ?: continue
                (fresh ?: HashMap(faces).also { fresh = it })[voice] = b.asImageBitmap()
            }
            if (faces.keys.any { it !in shown }) {
                (fresh ?: HashMap(faces).also { fresh = it }).keys.retainAll(shown)
            }
            fresh?.let { faces = it }
            mine = if (video.camera) video.mine.get()?.asImageBitmap() ?: mine else null
            reticle = video.reticle.get()
            video.trouble.getAndSet(null)?.let { app.cameraFailed(it) }
        }
    }
    // Held to the ear with nothing to see, the screen goes dark.
    val context = LocalContext.current
    val near = remember {
        val power = context.getSystemService(PowerManager::class.java)
        if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "cardinal:near")
        } else {
            null
        }
    }
    val atEar = !app.speaker && !app.cameraOn && faces.isEmpty()
    DisposableEffect(near, atEar) {
        if (atEar) near?.acquire()
        onDispose {
            if (near?.isHeld == true) near.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
        }
    }

    Scaffold { inner ->
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(inner)) {
            val wide = maxWidth > maxHeight
            val roomModifier = Modifier
                .onGloballyPositioned {
                    room = it.size
                    roomAt = it.positionInWindow()
                }
            val drawRoom = @Composable { m: Modifier ->
                Box(m.then(roomModifier)) {
                    FacesRoom(app, video, layout, faces, mine, reticle, name, roomAt)
                }
            }
            // The faces take the room; the call's words and buttons sit below
            // them upright, beside them on its side.
            if (wide) {
                Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    drawRoom(Modifier.weight(1f).fillMaxHeight())
                    GroupControls(app, video, name, Modifier.width(330.dp).align(Alignment.CenterVertically))
                }
            } else {
                Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    drawRoom(Modifier.weight(1f).fillMaxWidth())
                    GroupControls(app, video, name, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** The faces where the layout puts them, and this person's camera on the corner one. */
@Composable
private fun FacesRoom(
    app: AppModel,
    video: CallVideo,
    layout: Layout?,
    faces: Map<String, ImageBitmap>,
    mine: ImageBitmap?,
    reticle: Crop?,
    name: String,
    roomAt: androidx.compose.ui.geometry.Offset,
) {
    val density = LocalDensity.current
    val tiles = layout?.tiles.orEmpty()
    if (tiles.isEmpty()) {
        // Nobody heard from yet: the group, as before video.
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Avatar(name.take(1).uppercase(), 112, app.callPicture)
            Spacer(Modifier.height(12.dp))
            Text("Waiting to hear from the others", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    for (tile in tiles) {
        key(tile.voice) {
            Face(app, video, tile, faces[tile.voice])
        }
    }
    val report = JSONObject()
    val corner = layout?.corner()
    if (mine != null && corner != null) {
        val (w, h) = selfViewSize(mine.width, mine.height, corner.rect.w, corner.rect.h, with(density) { 128.dp.toPx() }.toDouble())
        val inset = with(density) { 8.dp.toPx() }.toDouble()
        val x = corner.rect.right - w - inset
        val y = corner.rect.y + inset
        SelfView(mine, reticle, Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }, widthPx = w)
        report.put("self_view", JSONArray(listOf(x.roundToInt(), y.roundToInt(), w.roundToInt(), h.roundToInt())))
            .put("on", corner.voice).put("reticle", reticle != null)
    }
    // For a test: how the faces are drawn, in the window's pixels.
    if (layout != null) {
        val all = JSONArray()
        for (t in tiles) {
            all.put(
                JSONObject().put("voice", t.voice).put("level", t.level).put("pinned", t.pinned)
                    .put("rect", JSONArray(listOf(t.rect.x, t.rect.y, t.rect.w, t.rect.h).map { it.roundToInt() }))
                    .put("name", app.callVoices[t.voice]?.shown ?: JSONObject.NULL)
                    .put("picture", faces[t.voice]?.let { JSONArray(listOf(it.width, it.height)) } ?: JSONObject.NULL),
            )
        }
        report.put("mode", layout.mode.name).put("faces", all).put("hidden", JSONArray(layout.hidden))
            .put("at", JSONArray(listOf(roomAt.x.roundToInt(), roomAt.y.roundToInt())))
        video.drawn.set(report)
    }
}

/** One face: their newest picture filling it, or their picture or initial until it comes; named, and pinned by a tap. */
@Composable
private fun Face(app: AppModel, video: CallVideo, tile: Tile, picture: ImageBitmap?) {
    val density = LocalDensity.current
    val who = app.callVoices[tile.voice]
    val label = who?.shown.orEmpty()
    val shape = RoundedCornerShape(12.dp)
    val w = with(density) { tile.rect.w.toFloat().toDp() }
    val h = with(density) { tile.rect.h.toFloat().toDp() }
    Box(
        Modifier
            .offset { IntOffset(tile.rect.x.roundToInt(), tile.rect.y.roundToInt()) }
            .size(w, h)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClickLabel = if (tile.pinned) "Let them go" else "Keep them large") { video.faces.pin(tile.voice) }
            .semantics(mergeDescendants = true) {
                contentDescription = "Face of " + label.ifEmpty { "someone on the call" }
                stateDescription = if (tile.pinned) "pinned" else if (tile.level == Level.LARGE) "large" else "small"
            },
    ) {
        if (picture != null) {
            // Their picture fills the face, from its centre.
            Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            val side = minOf(tile.rect.w, tile.rect.h) / 2.2
            Box(Modifier.align(Alignment.Center)) {
                Avatar(label.take(1).uppercase().ifEmpty { "?" }, with(density) { side.toFloat().toDp() }.value.toInt().coerceIn(32, 112), who?.picture)
            }
        }
        if (label.isNotEmpty()) {
            Surface(
                Modifier.align(Alignment.BottomStart).padding(6.dp).widthIn(max = w * 0.8f),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    label,
                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = if (tile.level == Level.LARGE && tile.rect.w > 600) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (tile.pinned) {
            Surface(
                Modifier.align(Alignment.TopStart).padding(6.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    "Pinned",
                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** The call's name and state, then the camera, the speaker, mute and leave. */
@Composable
private fun GroupControls(app: AppModel, video: CallVideo, name: String, modifier: Modifier) {
    val toggleCamera = cameraToggle(app)
    // Narrow beside the faces on its side: the words keep their room.
    val tight = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)
    Surface(modifier, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CallTitle(app, name, big = false)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = toggleCamera, modifier = Modifier.weight(1f).height(48.dp), contentPadding = tight) {
                    Icon(if (app.cameraOn) Icons.Filled.VideocamOff else Icons.Filled.Videocam, null)
                    Spacer(Modifier.size(6.dp))
                    Text(if (app.cameraOn) "Camera off" else "Camera", maxLines = 1)
                }
                OutlinedButton(onClick = { app.toggleSpeaker() }, modifier = Modifier.weight(1f).height(48.dp), contentPadding = tight) {
                    Text(if (app.speaker) "Speaker off" else "Speaker", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { app.toggleMute() }, modifier = Modifier.weight(1f).height(48.dp), contentPadding = tight) {
                    Text(if (app.muted) "Unmute" else "Mute", maxLines = 1)
                }
                Button(
                    onClick = { app.endCall() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = tight,
                ) {
                    Text("Leave call", maxLines = 1)
                }
            }
        }
    }
}
