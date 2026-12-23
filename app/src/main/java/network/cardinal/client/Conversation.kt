package network.cardinal.client

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.flow.first
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * A conversation: day lines, messages in runs with the time and status
 * inside each run's last bubble, quotes and files inside the bubble,
 * reactions on its corner, and the hosting cards where `hosting` places
 * them. What is read takes the conversation text size, which a pinch with
 * two fingers changes ([TextSize]).
 */

/** Who someone is in a conversation's top bar: online, or not now. */
fun presenceLine(p: Person): String = when {
    // Moved on to a group this app cannot read (D112), in D132's words.
    !p.open && cannotFollow(p.moves.ended.orEmpty()) -> "This app can't follow it"
    !p.open -> "Ended"
    p.isGroup -> peopleWord(p.members)
    p.connected -> "Online"
    else -> "Not connected"
}

/** What the bar over a conversation gives up to its menu where the name would have no room. */
enum class BarButton { DETAILS, VIDEO }

/**
 * Which buttons go into the menu, of a page [width] dp wide, so that a
 * short name can be read beside the rest: Details first, then Video. Call
 * always stays. What is not the name's: Back, the picture, the edges, and 48
 * dp for each button.
 */
fun intoMenu(width: Int, fontScale: Float, calls: Boolean): Set<BarButton> {
    val out = mutableSetOf<BarButton>()
    fun room() = width - 48 - 46 - 16 - 48 * ((if (calls) 4 else 2) - out.size)
    if (room() < NAME_ROOM * fontScale) out += BarButton.DETAILS
    if (calls && room() < NAME_ROOM * fontScale) out += BarButton.VIDEO
    return out
}

/** In dp at the usual text size: a name of six letters or so. */
private const val NAME_ROOM = 72

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatPage(app: AppModel, id: ConversationId, notes: SnackbarHostState) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    // What is written stays: through a turn of the phone, a change of theme
    // or text size, and leaving the conversation for another.
    var draft by rememberSaveable(id) { mutableStateOf(app.draftOf(id)) }
    var replyingId by rememberSaveable(id) { mutableStateOf<Id?>(null) }
    var editingId by rememberSaveable(id) { mutableStateOf<Id?>(null) }
    val replying = replyingId?.let { r -> app.messages.firstOrNull { it.id == r } }
    val editing = editingId?.let { e -> app.messages.firstOrNull { it.id == e } }
    val setDraft = { text: String ->
        draft = text
        if (editingId == null) app.keepDraft(id, text)
    }
    val field = remember { FocusRequester() }
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) app.attachFrom(uri)
    }
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) app.attachFrom(uri)
    }
    // The phone's own camera app takes the photo, into a file of this app's.
    var photo by remember { mutableStateOf<File?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val f = photo
        if (taken && f != null && f.length() > 0) app.addFile(f.path) else f?.delete()
        photo = null
    }
    val takePhoto = {
        val f = app.photoFile()
        photo = f
        val uri = androidx.core.content.FileProvider.getUriForFile(context, CardinalDocuments.filesAuthority(context), f)
        try {
            camera.launch(uri)
        } catch (_: android.content.ActivityNotFoundException) {
            app.say("No app on this phone takes photos")
        }
    }
    // A camera that is declared needs saying yes to before another app may use it for this one.
    val cameraYes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes ->
        if (yes) takePhoto() else app.say("Cardinal Contact may not use the camera. You can allow it in Settings.")
    }
    // A video call asks for the camera first, where it is not yet allowed.
    val videoYes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes ->
        app.call(person, video = yes)
    }
    val videoCall = {
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) app.call(person, video = true) else videoYes.launch(Manifest.permission.CAMERA)
    }
    var adding by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var sizing by remember { mutableStateOf(false) }
    val canTakePhoto = remember { hasCamera(context) }
    var saving by remember { mutableStateOf<Attached?>(null) }
    val saveTo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val file = saving
        if (uri != null && file != null) app.saveFile(id, file, uri)
        saving = null
    }
    LaunchedEffect(id) { app.sendNoFiles() }
    // Newest first, laid out from the bottom: what is at the bottom of the
    // view stays there when the view gets shorter or taller (the keyboard,
    // the box written in growing a line, a picture arriving), and scrolling
    // chooses what is at the bottom.
    val list = rememberLazyListState()
    var had by remember(id) { mutableStateOf(app.messages.size) }
    var newest by remember(id) { mutableStateOf(app.messages.lastOrNull()?.id) }
    LaunchedEffect(app.messages.size) {
        val new = app.messages.size - had
        had = app.messages.size
        // Earlier messages shown above are nothing new.
        val came = app.messages.lastOrNull()?.id != newest
        newest = app.messages.lastOrNull()?.id
        // At the end, or one's own: the end is shown. Reading further up,
        // the place is kept.
        val atEnd = list.firstVisibleItemIndex <= maxOf(new, 0)
        if (new > 0 && came && (atEnd || app.messages.last().mine)) list.animateScrollToItem(0)
    }
    // The text size: live while pinching, kept when the fingers lift.
    val fontScale = LocalDensity.current.fontScale
    var live by remember { mutableStateOf<Float?>(null) }
    val scale = clampText(live ?: app.chatScale, fontScale)
    var pillUntil by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val narrow = fontScale >= 1.5f
    // Beside the list of chats, what is left of it.
    val width = LocalConfiguration.current.screenWidthDp.let { if (it >= TWO_PANES_DP) it - CHATS_PANE_DP else it }
    val inMenu = intoMenu(width, fontScale, person.open)
    val videoWords = if (person.isGroup) "Video call everyone" else "Video call ${person.name}"
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(person.initial, 36, person.picture, seed = person.id.id)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.semantics(mergeDescendants = true) {}) {
                                Text(listLead(person), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                // At very large text, the name alone.
                                if (!narrow) {
                                    Text(
                                        if (person.isGroup && person.open) {
                                            pluralStringResource(R.plurals.people, person.members, person.members)
                                        } else {
                                            presenceLine(person)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        // Online, Not connected: said when it changes.
                                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = { BackButton(app) },
                    actions = {
                        // A group that ended here is kept to read, and nothing more.
                        if (person.open) {
                            IconButton(onClick = { app.call(person) }) {
                                Icon(Icons.Filled.Call, if (person.isGroup) "Call everyone" else "Call ${person.name}")
                            }
                            if (BarButton.VIDEO !in inMenu) IconButton(onClick = videoCall) { Icon(Icons.Filled.Videocam, videoWords) }
                        }
                        if (BarButton.DETAILS !in inMenu) {
                            IconButton(onClick = { app.show(Screen.About(id)) }) {
                                Icon(Icons.Filled.Info, stringResource(R.string.details_for, person.name))
                            }
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options)) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                if (BarButton.VIDEO in inMenu) {
                                    DropdownMenuItem(
                                        text = { Text(videoWords) },
                                        leadingIcon = { Icon(Icons.Filled.Videocam, null) },
                                        onClick = {
                                            menu = false
                                            videoCall()
                                        },
                                    )
                                }
                                if (BarButton.DETAILS in inMenu) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.details_for, person.name)) },
                                        leadingIcon = { Icon(Icons.Filled.Info, null) },
                                        onClick = {
                                            menu = false
                                            app.show(Screen.About(id))
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.text_size_menu)) },
                                    leadingIcon = { Icon(Icons.Filled.TextFields, null) },
                                    onClick = {
                                        menu = false
                                        sizing = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.files_shared_with, person.name)) },
                                    leadingIcon = { Icon(Icons.Filled.FolderShared, null) },
                                    onClick = {
                                        menu = false
                                        app.openShared(id)
                                    },
                                )
                            }
                        }
                    },
                )
                ChatLines(app, person)
                OfflineLine()
            }
        },
        snackbarHost = { SnackbarHost(notes) },
        bottomBar = {
            CompositionLocalProvider(LocalChatScale provides scale) {
                Composer(
                    app, person, draft, setDraft, replying, editing, field,
                    stop = {
                        if (editingId != null) draft = app.draftOf(id)
                        replyingId = null
                        editingId = null
                    },
                    send = {
                        app.send(id, draft.trim(), replyingId, editingId)
                        draft = ""
                        app.keepDraft(id, "")
                        replyingId = null
                        editingId = null
                    },
                    attach = { adding = true },
                    attachMenu = {
                        DropdownMenu(expanded = adding, onDismissRequest = { adding = false }) {
                            // A test names the file here, since it cannot work the picker.
                            val named = File(context.filesDir, "pick")
                            if (canTakePhoto) {
                                DropdownMenuItem(
                                    text = { Text("Take a photo") },
                                    leadingIcon = { Icon(Icons.Filled.PhotoCamera, null) },
                                    onClick = {
                                        adding = false
                                        if (needsCameraYes(context)) cameraYes.launch(Manifest.permission.CAMERA) else takePhoto()
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Photo or video") },
                                leadingIcon = { Icon(Icons.Filled.Image, null) },
                                onClick = {
                                    adding = false
                                    if (named.exists()) {
                                        app.addFile(named.readText().trim())
                                    } else {
                                        pickMedia.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                        )
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("File") },
                                leadingIcon = { Icon(Icons.Filled.AttachFile, null) },
                                onClick = {
                                    adding = false
                                    if (named.exists()) app.addFile(named.readText().trim()) else pick.launch("*/*")
                                },
                            )
                        }
                    },
                )
            }
        },
    ) { inner ->
        // Hosting offers between the two stand among the messages, where `hosting` places them.
        val cards = if (person.isGroup) emptyList() else cardsWith(app.hostCards, id.id)
        val rows = remember(app.messages, cards, app.parts) { withParts(timeline(chatItems(app.messages, cards)), app.parts) }
        var anchor by remember { mutableStateOf<Anchor?>(null) }
        // Where each row is in the list's box, as last placed: what a pinch anchors on.
        val placed = remember { mutableMapOf<Any, Pair<Float, Int>>() }
        val box = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
        // Which way a scroll moves the rows, learnt from the first correction.
        val way = remember { floatArrayOf(-1f) }
        // Once the rows are laid out at a new size, the list is moved back by
        // what the anchored row moved: once per layout, so nothing is counted twice.
        LaunchedEffect(scale) {
            val a = anchor ?: return@LaunchedEffect
            val y = placedAfterLayout(list, placed, a.key) ?: return@LaunchedEffect
            val moved = y - a.top
            if (kotlin.math.abs(moved) < 1f) return@LaunchedEffect
            list.scrollBy(way[0] * moved)
            val again = placedAfterLayout(list, placed, a.key) ?: return@LaunchedEffect
            if (kotlin.math.abs(again - a.top) > kotlin.math.abs(moved)) {
                way[0] = -way[0]
                list.scrollBy(way[0] * (again - a.top))
            }
        }
        Box(
            Modifier.fillMaxSize().padding(inner)
                .onGloballyPositioned { box[0] = it }
                .pointerInput(fontScale) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var pinching = false
                    var value = clampText(app.chatScale, fontScale)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            if (!pinching) {
                                pinching = true
                                // Between the fingers: every one down, the newest too.
                                val down = event.changes.filter { it.pressed }
                                anchor = anchorAt(placed, down.sumOf { it.position.y.toDouble() }.toFloat() / down.size)
                            }
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) {
                                val next = clampText(value * zoom, fontScale)
                                // A light tick on passing the phone's own size.
                                if ((value < 1f) != (next < 1f)) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                value = next
                                live = next
                                pillUntil = Long.MAX_VALUE
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (pinching) {
                        val kept = snapText(value, fontScale)
                        live = kept
                        app.keepChatScale(kept)
                        view.announceForAccessibility("Conversation text ${percentOf(kept)}%")
                        pillUntil = System.currentTimeMillis() + 3000
                        scope.launch {
                            delay(150)
                            live = null
                            delay(200)
                            anchor = null
                        }
                    }
                }
            },
        ) {
            if (rows.isEmpty()) Centered("No messages yet")
            CompositionLocalProvider(LocalChatScale provides scale) {
                LazyColumn(
                    state = list,
                    // On a wide screen, a column of a readable width, in the middle.
                    modifier = Modifier.fillMaxHeight().widthIn(max = 720.dp).fillMaxWidth().align(Alignment.Center),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    items(rows.asReversed(), key = { it.key }) { row ->
                        // Through a pinch, the message under the fingers stays under them:
                        // each time it is placed, the list is moved back by what it moved.
                        Box(Modifier.onGloballyPositioned { c ->
                            box[0]?.takeIf { it.isAttached }?.let { b ->
                                placed[row.key] = b.localPositionOf(c, androidx.compose.ui.geometry.Offset.Zero).y to c.size.height
                            }
                        }) {
                        when (row) {
                            is Row.Day -> DayLine(row.label)
                            is Row.Card -> HostingCard(app, row.c)
                            is Row.Part -> PartLine(row.d)
                            is Row.Said -> MessageRow(
                                app, id, person, row,
                                onReply = {
                                    editingId = null
                                    replyingId = row.m.id
                                    field.requestFocus()
                                },
                                onEdit = {
                                    replyingId = null
                                    editingId = row.m.id
                                    draft = row.m.text
                                    field.requestFocus()
                                },
                                onSave = { file ->
                                    if (File(context.filesDir, "save-here").exists()) {
                                        app.saveFile(id, file, null)
                                    } else {
                                        saving = file
                                        saveTo.launch(file.name)
                                    }
                                },
                            )
                        }
                        }
                    }
                    // Laid out from the bottom, so this is above the oldest shown.
                    if (app.earlier) {
                        item(key = "earlier") {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                TextButton(onClick = { app.showEarlier() }) { Text(EARLIER_MESSAGES) }
                            }
                        }
                    }
                }
            }
            // "Text size 130% · Reset", while pinching and three seconds after.
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(pillUntil) {
                while (pillUntil > System.currentTimeMillis()) {
                    now = System.currentTimeMillis()
                    delay(250)
                }
                now = System.currentTimeMillis()
            }
            if (pillUntil > now) {
                TextSizePill(scale, fontScale, Modifier.align(Alignment.TopCenter).padding(top = 8.dp)) {
                    live = null
                    app.keepChatScale(1f)
                    pillUntil = System.currentTimeMillis() + 3000
                }
            }
        }
    }
    if (sizing) {
        ModalBottomSheet(onDismissRequest = { sizing = false }) {
            TextSizeChooser(app, Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp))
        }
    }
}

/** The row a pinch keeps in place: its key, and where its top was on the screen. */
data class Anchor(val key: Any, val top: Float)

/** Where the row [key] is on the screen once the list has been laid out again. */
suspend fun placedAfterLayout(list: LazyListState, placed: Map<Any, Pair<Float, Int>>, key: Any): Float? {
    val was = list.layoutInfo
    kotlinx.coroutines.withTimeoutOrNull(500) {
        androidx.compose.runtime.snapshotFlow { list.layoutInfo }.first { it !== was }
    }
    // The placement after that layout, which records where each row is.
    androidx.compose.runtime.withFrameNanos { }
    return placed[key]?.first
}

/** The row under [y] on the screen, from where each was last placed. */
fun anchorAt(placed: Map<Any, Pair<Float, Int>>, y: Float): Anchor? {
    val hit = placed.entries.firstOrNull { (_, at) -> y >= at.first && y < at.first + at.second }
        ?: placed.entries.minByOrNull { (_, at) -> kotlin.math.abs(at.first - y) } ?: return null
    return Anchor(hit.key, hit.value.first)
}

/** The pill a pinch shows: the size, Largest at the cap, and Reset. */
@Composable
fun TextSizePill(v: Float, fontScale: Float, modifier: Modifier, reset: () -> Unit) {
    Surface(
        modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 4.dp,
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(textSizeLine(v, fontScale), style = MaterialTheme.typography.labelLarge)
            TextButton(
                onClick = reset,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.inversePrimary),
            ) { Text("Reset") }
        }
    }
}

/**
 * Text size in conversations, without a pinch: a slider on the same stops,
 * a preview, Match the phone, and the tip that a pinch does the same.
 */
@Composable
fun TextSizeChooser(app: AppModel, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    val top = largestText(fontScale)
    val stops = TEXT_STOPS.filter { it <= top + 0.001f }.let { if (it.last() < top - 0.001f) it + top else it }
    val v = clampText(app.chatScale, fontScale)
    val at = stops.indexOfFirst { kotlin.math.abs(it - snapText(v, fontScale)) < 0.001f }.coerceAtLeast(0)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Text size in conversations", style = MaterialTheme.typography.titleMedium)
        CompositionLocalProvider(LocalChatScale provides v) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp)
                    .clearAndSetSemantics { },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PreviewBubble("Are we still on for Sunday?", mine = false)
                PreviewBubble("Yes! See you at ten.", mine = true)
            }
        }
        Slider(
            value = at.toFloat(),
            onValueChange = { app.keepChatScale(stops[it.toInt().coerceIn(0, stops.lastIndex)]) },
            valueRange = 0f..stops.lastIndex.toFloat(),
            steps = (stops.size - 2).coerceAtLeast(0),
            modifier = Modifier.semantics {
                contentDescription = "Text size in conversations"
                stateDescription = "${percentOf(v)}%"
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                textSizeLine(v, fontScale),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { app.keepChatScale(1f) }, enabled = percentOf(v) != 100) {
                Text("Match the phone (100%)")
            }
        }
        Text(
            "Pinch with two fingers in any conversation to change this.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewBubble(text: String, mine: Boolean) {
    val bubble = bubbleColors(mine)
    Box(Modifier.fillMaxWidth(0.8f).wrapContentWidth(if (mine) Alignment.End else Alignment.Start)
        .let { if (mine) it else it }) {
        Text(
            text,
            Modifier.clip(RoundedCornerShape(18.dp)).background(bubble.first)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            color = bubble.second,
            style = chat(MaterialTheme.typography.bodyLarge),
        )
    }
}

/** Under the top bar, quietly: recovered, unreadable, and a group's moves. */
@Composable
private fun ChatLines(app: AppModel, person: Person) {
    // Their guardians gave them back who they are: said quietly, under their name.
    // Guardians new to this device when the recovery came are a warning, not quiet.
    app.recovered?.takeIf { !person.isGroup }?.let {
        Text(
            it.text,
            Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (it.warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // Their device speaks a Cardinal this one cannot read: the service's sentence, plainly.
    app.unreadable?.takeIf { !person.isGroup }?.let {
        Text(
            it,
            Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    // What the service says of someone contested or frozen, and a device met through that was removed (D199).
    val warnings = if (person.isGroup) emptyList() else listOfNotNull(untrustedLine(person.untrusted), app.metRemoved)
    for (line in warnings) {
        Text(
            line,
            Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (person.isGroup) {
        GroupMoves(app, person)
        GroupTrustNotes(app, person)
    }
}

/**
 * Under a group's name: its members who can no longer be trusted, with Take
 * them out for its owner, asked first; who moved it here and can no longer
 * be trusted; what it carried that the person's devices could not check;
 * and how many people the person refused are in it.
 */
@Composable
private fun GroupTrustNotes(app: AppModel, group: Person) {
    val quiet = MaterialTheme.typography.bodySmall
    var asking by remember(group.id) { mutableStateOf<FrozenShown?>(null) }
    asking?.let { f ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text("Take ${f.name} out of ${group.name}?") },
            text = { Text("${noLongerTrusted(f.name)}. Until they are taken out, whoever holds their devices can still write here.") },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    app.takeOutFrozen(group.id, group.name, f)
                }) { Text(TAKE_THEM_OUT) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
        )
    }
    if (group.open) {
        for (f in group.trust.frozen) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    for (line in frozenLines(f)) Text(line, style = quiet, color = MaterialTheme.colorScheme.error)
                }
                if (offersTakeThemOut(app.myRole, f)) TextButton(onClick = { asking = f }) { Text(TAKE_THEM_OUT) }
            }
        }
    }
    for (line in groupTrustLines(group.name, group.trust, group.open)) {
        Text(line, Modifier.padding(horizontal = 18.dp, vertical = 2.dp), style = quiet, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Where a message is written: a reply or an edit above it, the files going with it, the field and Send. */
@Composable
private fun Composer(
    app: AppModel,
    person: Person,
    draft: String,
    setDraft: (String) -> Unit,
    replying: Message?,
    editing: Message?,
    field: FocusRequester,
    stop: () -> Unit,
    send: () -> Unit,
    attach: () -> Unit,
    attachMenu: @Composable () -> Unit,
) {
    // A group that ended here has nothing to write in; a reader is
    // told, in place of the field, that they can read and not write.
    if (!person.open) {
        Spacer(Modifier.navigationBarsPadding())
        return
    }
    if (person.isGroup && app.myRole == "reader") {
        Text(
            readerLine(person.name),
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    // Opaque, so nothing of the conversation shows through.
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Whom nothing connects this person with, quietly, above where they write (D89).
        if (person.isGroup) {
            for (line in noRouteLines(app.members, person.name)) {
                Text(
                    line,
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val doing = editing?.let { "Editing your message" }
            ?: replying?.let { "Replying to: " + it.text.take(60) }
        if (doing != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    doing,
                    style = chat(MaterialTheme.typography.labelMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = stop) {
                    Icon(Icons.Filled.Close, if (editing != null) "Stop editing" else "Stop replying")
                }
            }
        }
        if (app.attaching.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Sending with your message: " + app.attaching.joinToString(", ") { File(it).name },
                    style = chat(MaterialTheme.typography.labelMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { app.sendNoFiles() }) {
                    Icon(Icons.Filled.Close, "Send no files")
                }
            }
        }
        val canSend = draft.isNotBlank() || app.attaching.isNotEmpty()
        Row(
            Modifier.widthIn(max = 736.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = setDraft,
                modifier = Modifier.weight(1f).focusRequester(field),
                placeholder = { Text("Message ${person.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                textStyle = chat(MaterialTheme.typography.bodyLarge),
                shape = RoundedCornerShape(24.dp),
                // The attach button flat inside the field, at its start.
                leadingIcon = {
                    Box {
                        IconButton(onClick = attach) { Icon(Icons.Filled.Add, "Add a photo or file") }
                        attachMenu()
                    }
                },
                // Taller to six lines, then it scrolls, keeping
                // where one writes in view.
                maxLines = 6,
            )
            FilledIconButton(onClick = send, enabled = canSend, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send")
            }
        }
    }
}

/** A day's line, centred. */
@Composable
private fun DayLine(label: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .semantics { heading() },
            style = chat(MaterialTheme.typography.labelMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** My bubble's colours and theirs: the accent with its on-accent text, the raised surface with onSurface. */
@Composable
fun bubbleColors(mine: Boolean): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return if (mine) LocalMine.current.let { it.first to it.second } else c.surfaceContainerHighest to c.onSurface
}

/** One message, in its run: who wrote it (first, in a group), the bubble, its reactions. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    app: AppModel,
    id: ConversationId,
    person: Person,
    row: Row.Said,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onSave: (Attached) -> Unit,
) {
    val m = row.m
    if (m.takenDown) return TakenDownRow(app, id, m)
    val colors = MaterialTheme.colorScheme
    val (bg, fg) = bubbleColors(m.mine)
    var acting by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var takingDown by remember { mutableStateOf(false) }
    val mayTakeDown = mayTakeDown(m, person.isGroup, app.myRole)
    val clipboard = LocalClipboardManager.current
    val name = person.name
    val original = m.replyTo?.let { to -> app.messages.firstOrNull { it.id == to } }
    val quote = m.replyTo?.let { replyingTo(original, original?.from ?: name) }
    val scale = LocalChatScale.current
    val sender = (if (person.isGroup) writerName(m, app.members) else null) ?: name
    val copySaid = m.copy?.takeIf { !m.mine }?.let { copyCardSaid(it, app.keeping[m.id], app.openers[it.application] != null, sender) }
    val actions = buildList {
        add(CustomAccessibilityAction("Reply") { onReply(); true })
        add(CustomAccessibilityAction("React") { acting = true; true })
        if (m.text.isNotEmpty()) add(CustomAccessibilityAction("Copy") { clipboard.setText(AnnotatedString(m.text)); true })
        for (f in m.files) add(CustomAccessibilityAction("Save ${f.name}") { onSave(f); true })
        if (m.mine) {
            add(CustomAccessibilityAction("Edit") { onEdit(); true })
            add(CustomAccessibilityAction("Delete for everyone") { deleting = true; true })
        }
        if (mayTakeDown) add(CustomAccessibilityAction(TAKE_DOWN) { takingDown = true; true })
    }
    Column(
        Modifier.fillMaxWidth().padding(top = if (row.first) 8.dp else 2.dp, bottom = if (m.reactions.isEmpty()) 0.dp else 14.dp),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start,
    ) {
        val writer = if (person.isGroup) writerName(m, app.members) else m.from
        if (writer != null && row.first) {
            Text(
                writer,
                Modifier.padding(start = 12.dp, bottom = 2.dp).clearAndSetSemantics { },
                style = chat(MaterialTheme.typography.labelMedium),
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceVariant,
            )
        }
        // At most 80% of the column, 88% at large text: never a fixed width.
        Box(
            Modifier.fillMaxWidth(if (scale * LocalDensity.current.fontScale > 1.5f) 0.88f else 0.8f)
                .wrapContentWidth(if (m.mine) Alignment.End else Alignment.Start),
        ) {
            val big = 18.dp
            val small = 4.dp
            val shape = if (m.mine) {
                RoundedCornerShape(big, if (row.first) big else small, if (row.last) big else small, big)
            } else {
                RoundedCornerShape(if (row.first) big else small, big, big, if (row.last) big else small)
            }
            Column(
                Modifier.clip(shape).background(bg)
                    .semantics(mergeDescendants = true) {
                        contentDescription = listOfNotNull(messageSaid(m, name, quote), copySaid).joinToString(" ")
                        customActions = actions
                        onLongClick("Message actions") { acting = true; true }
                    }
                    .pointerInput(m.id) { detectTapGestures(onLongPress = { acting = true }) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (quote != null) Quote(quote, m.mine)
                if (m.text.isNotEmpty() && m.copy?.says(m.text) != true) {
                    Text(m.text, color = fg, style = chat(MaterialTheme.typography.bodyLarge))
                }
                m.copy?.let { CopyCard(app, id, m, it, sender, fg) }
                for (file in m.files) FileInBubble(app, id, person, m, file, fg, onSave, open = { acting = true })
                // Put in a group by someone on a state this person's devices could not check (clients.md).
                if (m.carried) Text(carriedLine(person.trust.carriedBy), color = fg, style = MaterialTheme.typography.bodySmall)
                // What a removed device wrote, marked in place, never hidden (D212, D230).
                setAsideMark(m, m.from ?: name)?.let {
                    Text(it, color = fg, style = MaterialTheme.typography.bodySmall, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                }
                // D281: one of the person's own awaiting review may be marked Not me from here, for the review's keep.
                if (awaitsReview(m)) {
                    val on = app.notMe[m.id] == id
                    Row(
                        Modifier.toggleable(on, role = androidx.compose.ui.semantics.Role.Checkbox) { app.markNotMe(m.id, id, it) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(checked = on, onCheckedChange = null)
                        Text(NOT_ME, color = fg, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Meta(m, name, row.last, fg)
            }
            DropdownMenu(expanded = acting, onDismissRequest = { acting = false }) {
                MessageActions(m, close = { acting = false }, onReact = { app.react(id, m.id, it) },
                    onReply, onEdit, onDelete = { deleting = true }, onSave, onTakeDown = if (mayTakeDown) ({ takingDown = true }) else null)
            }
            if (m.reactions.isNotEmpty()) {
                Row(
                    Modifier.align(if (m.mine) Alignment.BottomStart else Alignment.BottomEnd)
                        .offset(y = 16.dp).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (r in m.reactions) ReactionPill(r) { app.react(id, m.id, if (r.mine) "" else r.text) }
                }
            }
        }
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete for everyone?") },
            text = {
                Text(
                    if (person.isGroup) "It goes from this conversation for everyone in ${person.name}. They see that a message was deleted."
                    else "It goes from this conversation for $name too. They see that a message was deleted.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = false
                        app.takeBack(id, m.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
        )
    }
    if (takingDown) {
        AlertDialog(
            onDismissRequest = { takingDown = false },
            title = { Text("$TAKE_DOWN?") },
            text = { Text(takeDownSays(writerName(m, app.members) ?: "whoever wrote it", person.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        takingDown = false
                        app.takeBack(id, m.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { takingDown = false }) { Text("Cancel") } },
        )
    }
}

/** Where a message the group's owner took down stood (D335): a quiet line, and Put back for the owner. */
@Composable
private fun TakenDownRow(app: AppModel, id: ConversationId, m: Message) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            takenDownLine(m, app.members, app.myRole, app.people.firstOrNull { it.id == id }?.moves?.moved?.change?.handedTo != null),
            Modifier.padding(horizontal = 12.dp),
            style = chat(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (app.myRole == "owner") TextButton(onClick = { app.putBack(id, m.id) }) { Text(PUT_BACK) }
    }
}

/** The message a reply answers, inside the bubble, with an accent bar. */
@Composable
private fun Quote(quote: String, mine: Boolean) {
    val (bg, fg) = bubbleColors(mine)
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(fg.copy(alpha = 0.08f).compositeOn(bg))
            .heightIn(min = 24.dp).clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).heightIn(min = 24.dp).background(fg.copy(alpha = 0.7f)))
        Text(
            quote,
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = fg,
            style = chat(MaterialTheme.typography.bodySmall),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Color.compositeOn(under: Color): Color {
    val a = alpha
    return Color(
        red * a + under.red * (1 - a),
        green * a + under.green * (1 - a),
        blue * a + under.blue * (1 - a),
        1f,
    )
}

/** The time, Edited, and the status, small at the bubble's bottom end: on a run's last bubble, or one that waits. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Meta(m: Message, name: String, last: Boolean, fg: Color) {
    val waiting = m.mine && m.state == "waiting"
    if (!last && !waiting && !m.edited) return
    // Said already in the message's own description.
    Row(
        Modifier.align(Alignment.End).clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val dim = fg.copy(alpha = 0.78f)
        val style = chat(MaterialTheme.typography.labelSmall)
        val words = listOfNotNull(
            if (m.edited) "Edited" else null,
            if (last) m.time?.let(::clockOf) else null,
            if (waiting) "Waiting for $name" else null,
        )
        if (words.isNotEmpty()) Text(words.joinToString(" · "), color = dim, style = style)
        if (m.mine && !waiting && (last || m.state == null)) {
            val icon = when (m.state) {
                "read" -> Icons.Filled.DoneAll
                null -> Icons.Filled.Schedule
                else -> Icons.Filled.Done
            }
            val size = with(LocalDensity.current) { (style.fontSize * 1.2f).toDp() }
            Icon(icon, statusWord(m, name), Modifier.size(size), tint = dim)
        }
    }
}

/** A reaction, on the bubble's corner: tap to give the same, or take one's own back. */
@Composable
private fun ReactionPill(r: Reactions, toggle: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = toggle,
        shape = CircleShape,
        color = if (r.mine) c.secondaryContainer else c.surfaceContainerLow,
        contentColor = if (r.mine) c.onSecondaryContainer else c.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.surface),
        modifier = Modifier.semantics {
            contentDescription = (if (r.count > 1) "${r.text} ${r.count}" else r.text) +
                if (r.mine) ", yours. Take it back" else ". Give the same"
        },
    ) {
        Text(
            if (r.count > 1) "${r.text} ${r.count}" else r.text,
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = chat(MaterialTheme.typography.labelMedium),
        )
    }
}

/** A file inside the bubble: a picture this phone holds, or a tile with its name and size. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileInBubble(
    app: AppModel,
    id: ConversationId,
    person: Person,
    m: Message,
    file: Attached,
    fg: Color,
    onSave: (Attached) -> Unit,
    open: () -> Unit,
) {
    // A picture this phone holds is shown instead of its name; read to redraw when one arrives.
    val kept = if (file.picture) app.picturesHere.let { app.picture(id, file) } else null
    val shown by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, kept?.path) {
        value = kept?.let { app.smallPicture(it)?.asImageBitmap() }
    }
    val pic = shown
    if (kept != null && pic != null) {
        var pictureMenu by remember { mutableStateOf(false) }
        Box {
            Image(
                pic,
                file.name,
                Modifier.widthIn(max = 260.dp).heightIn(max = 220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = { app.openLocal(kept) },
                        onClickLabel = "Open",
                        onLongClick = { pictureMenu = true },
                        onLongClickLabel = "What to do with ${file.name}",
                    ),
                contentScale = ContentScale.Fit,
            )
            DropdownMenu(expanded = pictureMenu, onDismissRequest = { pictureMenu = false }) {
                DropdownMenuItem(text = { Text("Open") }, onClick = {
                    pictureMenu = false
                    app.openLocal(kept)
                })
                DropdownMenuItem(text = { Text("Save…") }, onClick = {
                    pictureMenu = false
                    onSave(file)
                })
                if (!person.isGroup) {
                    DropdownMenuItem(text = { Text("Use as picture for ${person.name}") }, onClick = {
                        pictureMenu = false
                        app.pictureFromMessage(id, file)
                    })
                }
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Message actions") }, onClick = {
                    pictureMenu = false
                    open()
                })
            }
        }
    } else {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).background(fg.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.InsertDriveFile, null, tint = fg)
            Column {
                Text(file.name, color = fg, style = chat(MaterialTheme.typography.bodyMedium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                file.size?.let { Text(sizeWord(it), color = fg.copy(alpha = 0.78f), style = chat(MaterialTheme.typography.labelSmall)) }
            }
        }
    }
}

/** What can be done with a message: react, answer it, copy it, save its files, and change or delete one's own. */
@Composable
fun MessageActions(
    m: Message,
    close: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Attached) -> Unit,
    onTakeDown: (() -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    Row {
        for (e in REACTIONS) {
            TextButton(onClick = {
                close()
                onReact(e)
            }, modifier = Modifier.semantics { contentDescription = "React $e" }) { Text(e) }
        }
    }
    DropdownMenuItem(text = { Text("Reply") }, onClick = {
        close()
        onReply()
    })
    if (m.text.isNotEmpty()) {
        DropdownMenuItem(text = { Text("Copy") }, onClick = {
            close()
            clipboard.setText(AnnotatedString(m.text))
        })
    }
    for (f in m.files) {
        DropdownMenuItem(text = { Text(if (m.files.size > 1) "Save ${f.name}" else "Save") }, onClick = {
            close()
            onSave(f)
        })
    }
    if (m.mine) {
        DropdownMenuItem(text = { Text("Edit") }, onClick = {
            close()
            onEdit()
        })
        DropdownMenuItem(
            text = { Text("Delete for everyone…", color = MaterialTheme.colorScheme.error) },
            onClick = {
                close()
                onDelete()
            },
        )
    }
    if (onTakeDown != null) {
        DropdownMenuItem(
            text = { Text("$TAKE_DOWN…", color = MaterialTheme.colorScheme.error) },
            onClick = {
                close()
                onTakeDown()
            },
        )
    }
}

/**
 * A hosting offer where it stands among the messages: the newest offer to
 * this person a card with Accept, Decline and More info; everything else a
 * centred system line with its time, which opens More info.
 */
@Composable
fun HostingCard(app: AppModel, c: HostCard) {
    if (c.things != null) return ThingsCard(app, c, c.things)
    var more by remember(c.key) { mutableStateOf(false) }
    val hosted = app.hostings?.history?.firstOrNull { it.mine == c.mine && sameWho(it.who, c.who) && it.offeredAt == c.offeredAt }
    if (c.live) {
        val accepting = "accept ${c.who}"
        val declining = "decline ${c.who}"
        val busy = app.pending
        OfferCard(Icons.Outlined.Inbox, cardLine(c), trouble = app.failed[accepting] ?: app.failed[declining]) {
            Button(
                onClick = { app.hostAccept(c.who) },
                enabled = busy == null,
                modifier = Modifier.semantics { contentDescription = "Accept ${c.name}'s offer" },
            ) {
                if (busy == accepting) Spinner() else Text("Accept")
            }
            OutlinedButton(
                onClick = { app.hostEnd(c.who, "decline") },
                enabled = busy == null,
                modifier = Modifier.semantics { contentDescription = "Decline ${c.name}'s offer" },
            ) {
                if (busy == declining) Spinner() else Text("Decline")
            }
            TextButton(onClick = { more = true }) { Text("More info") }
        }
    } else {
        SystemLine(cardSystemLine(c), if (hosted != null) ({ more = true }) else null)
    }
    if (more && hosted != null) HostingInfo(app, c, hosted) { more = false }
}

/** An offer to keep a copy of this person's things (D331), with what they are told before a yes; what became of one, a line, which leads to it while it stands. */
@Composable
private fun ThingsCard(app: AppModel, c: HostCard, t: Things) {
    if (c.live) {
        OfferCard(
            Icons.Filled.FolderShared, cardLine(c), t.sees,
            trouble = app.failed["store-accept ${c.who}"] ?: app.failed["store-decline ${c.who}"],
        ) { CopyAnswer(app, c.who, c.name) }
    } else {
        val id = (app.screen as? Screen.Chat)?.id
        val stands = c.newest && (c.state == CardState.ACCEPTED || c.state == CardState.OFFERED)
        SystemLine(cardSystemLine(c), if (stands && id != null) ({ app.show(Screen.Keeping(id)) }) else null)
    }
}

/** An offer to answer, among the messages: what it is, what goes with it, its answers, and why one was not taken. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun OfferCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    line: String,
    says: String? = null,
    trouble: String?,
    answers: @Composable () -> Unit,
) {
    val on = MaterialTheme.colorScheme.onSecondaryContainer
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, null, tint = on)
                Text(
                    line,
                    style = chat(MaterialTheme.typography.bodyLarge),
                    color = on,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            says?.let { Text(it, style = chat(MaterialTheme.typography.bodyMedium), color = on) }
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) { answers() }
            trouble?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** What became of an offer, among the messages. */
@Composable
private fun SystemLine(line: String, open: (() -> Unit)?) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            line,
            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(8.dp))
                .clickable(enabled = open != null, onClickLabel = "More info") { open?.invoke() }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            style = chat(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Spinner() {
    CircularProgressIndicator(
        Modifier.size(18.dp).semantics { contentDescription = "Waiting" },
        strokeWidth = 2.dp,
        color = androidx.compose.material3.LocalContentColor.current,
    )
}

/** Where a moved conversation's parts meet: what changed, and the earlier part's cut (D225). */
@Composable
private fun PartLine(d: PartDivider) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.HorizontalDivider()
        Text(d.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        d.cut?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
