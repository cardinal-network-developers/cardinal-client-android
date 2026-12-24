package network.cardinal.client.look

import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay

/*
 * For what is worked through with the hands full: a pattern beside whoever
 * knits it. The screen stays on, a page is looked at by itself, and which
 * time round it is, is asked.
 */

/** The longest row there is does not take so long, in milliseconds; whoever has gone away is spared the battery. */
private const val AWAY = 45 * 60_000L

/** The screen stays on, for a while after each stir. */
@Composable
fun Awake(stirs: Int) {
    val view = LocalView.current
    LaunchedEffect(stirs) {
        view.keepScreenOn = true
        delay(AWAY)
        view.keepScreenOn = false
    }
    DisposableEffect(view) { onDispose { view.keepScreenOn = false } }
}

/** A finger anywhere shows that somebody is there. */
fun Modifier.stirred(s: Stage) = pointerInput(s) {
    awaitEachGesture {
        awaitFirstDown(false, PointerEventPass.Initial)
        s.stirs++
    }
}

/** Which time round it is, of one that goes round: only the person can say. */
@Composable
fun WhichTime(l: Lap, s: Stage) {
    var n by remember(l) { mutableLongStateOf(l.lap) }
    AlertDialog(
        onDismissRequest = { s.lap = null },
        title = { Text("Which time is this?") },
        text = {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton({ n-- }, Modifier.size(56.dp), enabled = n > 1) { Icon(Icons.Default.Remove, "One less") }
                    Text("$n", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleLarge)
                    FilledTonalIconButton({ n++ }, Modifier.size(56.dp), enabled = n < 9999) { Icon(Icons.Default.Add, "One more") }
                }
                Text("It is done over and over" + (l.laps?.let { ", about $it times in all." } ?: "."), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton({ s.here(l, n) }) { Text("I am here") } },
        dismissButton = { TextButton({ s.lap = null }) { Text("Cancel") } },
    )
}

/** The most a page is made larger. */
private const val MOST = 8f

/** A picture by itself, as large as the screen: two fingers make it larger, and it is as it was left when it is opened again. */
@Composable
fun Large(file: String, s: Stage) {
    val z = s.zoom(file)
    Dialog({ s.looking = null }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        if (s.work) Awake(s.stirs)
        // nothing of what is under it is seen at its edges
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            window?.setDimAmount(1f)
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).stirred(s), Alignment.Center) {
            val (w, h) = constraints.maxWidth.toFloat() to constraints.maxHeight.toFloat()
            val picture = s.look.large?.takeIf { it.first == file }?.second ?: s.look.pictures[file]
            val away = s.look.away[file].orEmpty()
            if (picture == null && away.isNotEmpty()) {
                Column(Modifier.widthIn(max = 420.dp).padding(24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
                    Text(away, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Color.White, textAlign = TextAlign.Center)
                    FilledTonalButton({ s.look.again(file) }) { Text(AGAIN) }
                }
            } else if (picture == null) CircularProgressIndicator() else {
                val part = minOf(w / picture.width, h / picture.height)
                // no further aside than its own edge
                fun set(by: Float, off: Offset) {
                    z.by = by.coerceIn(1f, MOST)
                    val x = ((picture.width * part * z.by - w) / 2).coerceAtLeast(0f)
                    val y = ((picture.height * part * z.by - h) / 2).coerceAtLeast(0f)
                    z.off = Offset(off.x.coerceIn(-x, x), off.y.coerceIn(-y, y))
                }
                // about the place the fingers are at
                fun about(at: Offset, by: Float, pan: Offset) {
                    val from = at - Offset(w / 2, h / 2)
                    val now = (z.by * by).coerceIn(1f, MOST)
                    set(now, from + pan - (from - z.off) * (now / z.by))
                }
                Image(
                    picture, "The page. Two fingers make it larger.",
                    Modifier.fillMaxSize()
                        .pointerInput(picture) { detectTransformGestures { at, pan, by, _ -> about(at, by, pan) } }
                        .pointerInput(picture) { detectTapGestures(onDoubleTap = { if (z.by > 1f) set(1f, Offset.Zero) else about(it, 3f, Offset.Zero) }) }
                        .graphicsLayer {
                            scaleX = z.by
                            scaleY = z.by
                            translationX = z.off.x
                            translationY = z.off.y
                        },
                    contentScale = ContentScale.Fit, filterQuality = FilterQuality.High,
                )
            }
            Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
                IconButton({ s.looking = null }, Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape)) { Icon(Icons.Default.Close, "Close", tint = Color.White) }
            }
        }
    }
}
