package network.cardinal.client

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.roundToInt

// A person's own picture (D371): the words, how a square is cut of a
// picture and how small it is made, as the Linux client has them, and
// Settings' part of it.

const val YOUR_PICTURE = "Your picture"
const val CHOOSE_PICTURE = "Choose a picture"
const val TAKE_PHOTO = "Take a photo"
const val CHANGE_PICTURE = "Change"
const val REMOVE_PICTURE = "Remove"

/** Beneath the name and the picture. */
const val WHO_SEES_YOU = "Your contacts see your name and picture, unless they picked others for you. " +
    "Nobody else does, but for the name on an invitation or in a group."

/** After a changed name, or a first picture: no old one is out there. */
const val SEEN_SOON = "Your contacts will see it soon."

/** After a picture changed or taken away. */
const val SEEN_SOON_COPY = "$SEEN_SOON They may keep a copy of the old picture."
const val CUT_HOW = "Drag the picture to move it."
const val CUT_SIZE = "Size"
const val CUT_TURN = "Turn"
const val CUT_USE = "Use"
const val CANNOT_OPEN_PICTURE = "This picture cannot be opened."
const val PICTURE_TOO_LARGE = "This picture is too large to open."

const val USE_THIS_PICTURE = "Use this picture"
const val USE_THEIRS_AGAIN = "Use theirs again"

/** What taking the person's picture for a contact away is called: theirs shows again only where they give one. */
fun pictureAway(theirs: Boolean): String = if (theirs) USE_THEIRS_AGAIN else "Remove picture"

/** Whose picture a contact's is, above it, where the service says. */
fun pictureOf(name: String, picture: Boolean, own: Boolean?): String? = when {
    !picture || own == null -> null
    own -> "Your picture for $name"
    else -> "Their picture"
}

/**
 * Whether a picture is opened at all, by what it says of itself before it
 * is: one that says it is larger than any picture is, is not. What is
 * opened is read no larger than it is shown.
 */
fun mayOpen(width: Int, height: Int): Boolean =
    width > 0 && height > 0 && width.toLong() * height <= 200_000_000L

/** What the service takes of a person's own picture (`basics/card.md`). */
const val MOST_PICTURE_BYTES = 16 * 1024

// The sides it is tried at, the largest first, and the quality below which a
// smaller one looks better: a face is best with every point it can have, but
// what has more in it than a face shows blocks before it shows a want of
// points. The last is taken at whatever quality fits.
private val SIDES = listOf(512, 448, 384, 320, 256)
private const val WORST = 55
private const val BEST = 92

/** The largest of these a square of [side] looks well at in what the service takes; [encode] gives it at a side and a quality. */
fun smallestPicture(side: Int, encode: (Int, Int) -> ByteArray?): ByteArray? {
    val last = minOf(SIDES.last(), maxOf(side, 1))
    var sides = SIDES.filter { it <= side }
    // One a little smaller than a step is not made smaller than it is.
    if (side < SIDES.first() && side !in sides) sides = listOf(maxOf(side, 1)) + sides
    return sides.firstNotNullOfOrNull { s ->
        fun fits(q: Int) = encode(s, q)?.takeIf { it.size <= MOST_PICTURE_BYTES }
        var low = if (s <= last) 1 else WORST
        var high = BEST + 1
        var best = fits(low)
        while (best != null && high - low > 1) {
            val q = low + (high - low) / 2
            val at = fits(q)
            if (at == null) high = q else { low = q; best = at }
        }
        best
    }
}

/**
 * The square cut of a picture: its middle and its side, in the picture's own
 * points. It never leaves the picture.
 */
data class Cut(val w: Double, val h: Double, val x: Double, val y: Double, val side: Double) {
    private val most get() = minOf(w, h)

    /** How many times nearer than the whole it can come: a tenth of the picture, but no fewer points than make a face on a list. */
    val nearest: Double get() = (most / FEWEST).coerceIn(1.0, 10.0)
    val nearer: Double get() = most / side

    private fun within(): Cut {
        val s = side.coerceIn(most / nearest, most)
        return copy(side = s, x = x.coerceIn(s / 2, w - s / 2), y = y.coerceIn(s / 2, h - s / 2))
    }

    /** So many times nearer than the whole, about its middle. */
    fun at(nearer: Double) = copy(side = most / maxOf(nearer, 1.0)).within()

    /** The picture moved under it, by parts of its side: to the right shows more of its left. */
    fun moved(dx: Double, dy: Double) = copy(x = x - dx * side, y = y - dy * side).within()

    /** The picture turned a quarter to the right, the same part in it. */
    fun turned() = Cut(h, w, h - y, x, side).within()

    /** In whole points: its left, its top and its side. */
    fun square(): Triple<Int, Int, Int> {
        val s = side.roundToInt().coerceIn(1, most.toInt())
        fun at(mid: Double, most: Double) = (mid - side / 2).roundToInt().coerceIn(0, most.toInt() - s)
        return Triple(at(x, w), at(y, h), s)
    }

    companion object {
        private const val FEWEST = 96.0

        /** As large as the picture lets it be, in its middle. */
        fun of(w: Int, h: Int) = Cut(w.toDouble(), h.toDouble(), w / 2.0, h / 2.0, minOf(w, h).toDouble())
    }
}

/** How large a picture is held while it is cut: its square is at most 512 points, and a tenth of the picture may be all that is wanted. */
private const val HELD = 3072

/** Why a picture is not opened, to be said. */
class NotOpened(why: String) : Exception(why)

/** A picture as it is to be seen: upright, on white where it is see-through, and no larger than it needs to be. */
fun openedPicture(from: ImageDecoder.Source): Bitmap {
    val p = try {
        ImageDecoder.decodeBitmap(from) { d, info, _ ->
            if (!mayOpen(info.size.width, info.size.height)) throw NotOpened(PICTURE_TOO_LARGE)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            d.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB))
            var scale = 1
            while (maxOf(info.size.width, info.size.height) / scale > HELD) scale++
            d.setTargetSampleSize(scale)
        }
    } catch (e: java.io.IOException) {
        throw NotOpened(CANNOT_OPEN_PICTURE)
    } catch (e: SecurityException) {
        throw NotOpened(CANNOT_OPEN_PICTURE)
    }
    if (!p.hasAlpha()) return p
    val white = Bitmap.createBitmap(p.width, p.height, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(white).apply {
        drawColor(android.graphics.Color.WHITE)
        drawBitmap(p, 0f, 0f, null)
    }
    return white
}

/** The square as the service takes it. */
fun madePicture(p: Bitmap, cut: Cut): ByteArray? {
    val (x, y, side) = cut.square()
    val square = Bitmap.createBitmap(p, x, y, side, side)
    var scaled: Bitmap? = null
    return smallestPicture(side) { s, q ->
        val at = scaled?.takeIf { it.width == s } ?: smaller(square, s).also { scaled = it }
        java.io.ByteArrayOutputStream().takeIf { at.compress(Bitmap.CompressFormat.JPEG, q, it) }?.toByteArray()
    }
}

/** By halves first: one step takes only the points nearest, and leaves the rest out. */
private fun smaller(p: Bitmap, side: Int): Bitmap {
    var now = p
    while (now.width / 2 >= side) now = Bitmap.createScaledBitmap(now, now.width / 2, now.width / 2, true)
    return if (now.width == side) now else Bitmap.createScaledBitmap(now, side, side, true)
}

/** Beneath the name in Settings: the person's own picture, with what changes it, and who sees both. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YourPicture(app: AppModel) {
    val context = LocalContext.current
    app.cutting?.let { CutPicture(app, it) }
    if (!app.hasMyPicture) return
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) app.cutPicture(ImageDecoder.createSource(context.contentResolver, uri))
    }
    val choose = {
        // A file named in `pick-picture` stands in for the picker, for tests.
        val stand = File(context.filesDir, "pick-picture")
        if (stand.exists()) app.cutPicture(ImageDecoder.createSource(File(stand.readText().trim()))) else pick.launch("image/*")
    }
    // The phone's own camera app takes the photo, into a file of this app's,
    // which goes once it is read. It may put the app away meanwhile.
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val f = photo?.let(::File)
        photo = null
        if (taken && f != null && f.length() > 0) app.cutPicture(ImageDecoder.createSource(f), f) else f?.delete()
    }
    val takePhoto = {
        val f = app.photoFile()
        photo = f.path
        val uri = androidx.core.content.FileProvider.getUriForFile(context, CardinalDocuments.filesAuthority(context), f)
        try {
            camera.launch(uri)
        } catch (_: android.content.ActivityNotFoundException) {
            app.say("No app on this phone takes photos")
        }
    }
    // As in a chat: a camera that is declared needs saying yes to before another app may use it for this one.
    val cameraYes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes ->
        if (yes) takePhoto() else app.say("Cardinal Contact may not use the camera. You can allow it in Settings.")
    }
    val photograph = { if (needsCameraYes(context)) cameraYes.launch(android.Manifest.permission.CAMERA) else takePhoto() }
    val canTakePhoto = remember { hasCamera(context) }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (app.myPicture == null) {
                OutlinedButton(onClick = choose) { Text(CHOOSE_PICTURE) }
                if (canTakePhoto) OutlinedButton(onClick = photograph) { Text(TAKE_PHOTO) }
            } else {
                var from by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { if (canTakePhoto) from = true else choose() },
                        modifier = Modifier.semantics { contentDescription = "Change your picture" },
                    ) { Text(CHANGE_PICTURE) }
                    DropdownMenu(expanded = from, onDismissRequest = { from = false }) {
                        DropdownMenuItem({ Text(CHOOSE_PICTURE) }, onClick = { from = false; choose() })
                        DropdownMenuItem({ Text(TAKE_PHOTO) }, onClick = { from = false; photograph() })
                    }
                }
                OutlinedButton(
                    onClick = { app.removeMyPicture() },
                    modifier = Modifier.semantics { contentDescription = "Remove your picture" },
                ) { Text(REMOVE_PICTURE) }
            }
        }
        Quiet(WHO_SEES_YOU)
    }
}

/** Cuts a square of the picture chosen: dragged, sized with two fingers or the slider, turned. */
@Composable
private fun CutPicture(app: AppModel, chosen: Bitmap) {
    var picture by remember(chosen) { mutableStateOf(chosen) }
    var cut by remember(chosen) { mutableStateOf(Cut.of(chosen.width, chosen.height)) }
    val shown = remember(picture) { picture.asImageBitmap() }
    AlertDialog(
        onDismissRequest = { if (!app.settingPicture) app.cutting = null },
        title = { Text(YOUR_PICTURE) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Quiet(CUT_HOW)
                Canvas(
                    Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f).clipToBounds()
                        .semantics {
                            contentDescription = "Your picture, cut"
                            fun move(words: String, x: Double, y: Double) =
                                CustomAccessibilityAction(words) { cut = cut.moved(x, y); true }
                            customActions = listOf(
                                move("Move left", -0.1, 0.0), move("Move right", 0.1, 0.0),
                                move("Move up", 0.0, -0.1), move("Move down", 0.0, 0.1),
                            )
                        }
                        .pointerInput(picture) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                cut = cut.at(cut.nearer * zoom).moved(pan.x / size.width.toDouble(), pan.y / size.width.toDouble())
                            }
                        },
                ) {
                    val (x, y, side) = cut.square()
                    val across = size.minDimension
                    drawImage(
                        shown,
                        srcOffset = IntOffset(x, y),
                        srcSize = IntSize(side, side),
                        dstSize = IntSize(across.roundToInt(), across.roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                    // Lightly shaded, what the round face leaves out.
                    val round = Rect(Offset(1f, 1f), androidx.compose.ui.geometry.Size(across - 2, across - 2))
                    val rest = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, across, across))
                        addOval(round)
                    }
                    drawPath(rest, Color.Black.copy(alpha = 0.5f))
                    drawOval(Color.White.copy(alpha = 0.9f), round.topLeft, round.size, style = Stroke(2.dp.toPx()))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(CUT_SIZE)
                    Slider(
                        value = cut.nearer.toFloat(),
                        onValueChange = { cut = cut.at(it.toDouble()) },
                        modifier = Modifier.weight(1f).semantics { contentDescription = CUT_SIZE },
                        enabled = cut.nearest > 1.0,
                        valueRange = 1f..maxOf(cut.nearest.toFloat(), 1.01f),
                    )
                    TextButton(onClick = {
                        picture = turnedRight(picture)
                        cut = cut.turned()
                    }) { Text(CUT_TURN) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { app.useMyPicture(picture, cut) }, enabled = !app.settingPicture) { Text(CUT_USE) }
        },
        dismissButton = {
            TextButton(onClick = { app.cutting = null }, enabled = !app.settingPicture) { Text("Cancel") }
        },
    )
}

private fun turnedRight(p: Bitmap): Bitmap =
    Bitmap.createBitmap(p, 0, 0, p.width, p.height, android.graphics.Matrix().apply { postRotate(90f) }, true)
