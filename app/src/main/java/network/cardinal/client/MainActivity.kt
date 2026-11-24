package network.cardinal.client

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.floor

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()
    /** "On while Cardinal is open" is on while this is shown (`"window": true`). */
    private val shown by lazy { WindowOpen(CardinalService.socketPath(this)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash, in the window's own colour, until the first frame.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val asks = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) asks += Manifest.permission.POST_NOTIFICATIONS
        val missing = asks.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 1)
        setContent {
            Theme {
                Surface(Modifier.fillMaxSize()) {
                    Root(model)
                }
            }
            // A call shows over the lock screen, and nothing else does.
            LaunchedEffect(model.callName, model.away) {
                if (model.callName != null) overLock(true) else if (model.away == null) overLock(false)
            }
            LaunchedEffect(model.toOpen) {
                model.toOpen?.let {
                    show(it)
                    model.opened()
                }
            }
        }
        if (savedInstanceState == null) opened(intent)
    }

    override fun onStart() {
        super.onStart()
        shown.opened()
        // Permissions given in the phone's settings meanwhile.
        BluetoothBridge.running?.permissionsChanged()
        // The phone is awake: its service is told (`wake`).
        try {
            startService(Intent(this, CardinalService::class.java).setAction(CardinalService.WAKE))
        } catch (_: IllegalStateException) {
            // Not in the foreground after all: the screen coming on said it.
        }
    }

    override fun onStop() {
        shown.closed()
        if (model.callName == null) overLock(false)
        super.onStop()
    }

    /** Opens a file in the app this phone opens such files with. */
    private fun show(file: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "network.cardinal.client.files", file)
        val type = android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase()) ?: "application/octet-stream"
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(view)
        } catch (_: android.content.ActivityNotFoundException) {
            model.say("No app on this phone opens ${file.name}")
        }
    }

    private fun overLock(shown: Boolean) {
        setShowWhenLocked(shown)
        setTurnScreenOn(shown)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        opened(intent)
    }

    /**
     * A ring shows the call, Answer on it answers, a message's notification
     * opens its conversation (Call back on a missed call calls too), and a
     * `cardinal:` link fills in the invitation, leaving connecting to the
     * person.
     */
    private fun opened(intent: Intent?) {
        when (intent?.action) {
            CardinalService.RING -> overLock(true)
            CardinalService.ANSWER -> {
                overLock(true)
                model.answer()
            }
            Notices.OPEN, Notices.CALL_BACK -> {
                val id = intent.getStringExtra(Notices.CONVERSATION) ?: return
                model.show(Screen.Chat(id))
                if (intent.action == Notices.CALL_BACK) model.callBack(id)
            }
            Intent.ACTION_VIEW -> {
                val link = intent.data ?: return
                if (link.scheme == "cardinal") model.arrive(link.toString())
            }
            // Share with someone, in another app's share sheet.
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                val uris = when (intent.action) {
                    Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM))
                    else -> intent.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM).orEmpty()
                }
                // Only what the other app could hand over itself: a file of
                // its own, by a content URI. A file: path, or a URI of this
                // app's own, would be read with Cardinal's rights, and could
                // be its keys.
                val theirs = uris.filter(::handedOver)
                if (theirs.size < uris.size) model.say("Cardinal shares only what the app sharing it may hand over")
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                if (theirs.isNotEmpty() || (uris.isEmpty() && text.isNotBlank())) {
                    model.incoming = AppModel.Incoming(theirs, text)
                }
            }
        }
    }

    /**
     * Whether a URI is one the app sharing it could hand over itself: a
     * content URI of a provider that is not Cardinal's own. A `user@` before
     * the authority still reaches the provider after it, so it is looked
     * past, and the provider is asked of the system, not guessed from its
     * name.
     */
    private fun handedOver(uri: android.net.Uri): Boolean {
        if (uri.scheme != "content") return false
        val authority = uri.authority?.substringAfterLast('@') ?: return false
        if (authority.startsWith(packageName)) return false
        val owner = packageManager.resolveContentProvider(authority, 0)?.packageName
        return owner != packageName
    }

    override fun onResume() {
        super.onResume()
        model.looking = true
        model.refresh()
    }

    override fun onPause() {
        model.looking = false
        super.onPause()
    }
}

/** The phone's own colors where it has them, so this looks at home. */
@Composable
fun Theme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun Root(app: AppModel) {
    val away = app.away
    val refused = app.refused
    when {
        refused != null -> RefusedPage(app, refused)
        away != null -> Centered(away)
        app.needsSetup -> Setup(app)
        app.callName != null && !app.callAside -> CallPage(app)
        else -> Pages(app)
    }
    // What another app shared, once there is someone to share it with.
    val incoming = app.incoming
    if (incoming != null && refused == null && away == null && !app.needsSetup) {
        val what = when {
            incoming.uris.size > 1 -> "${incoming.uris.size} files"
            incoming.uris.size == 1 -> app.shownName(incoming.uris[0])
            else -> "this"
        }
        // Words that came with files (a caption, a link) are offered as the
        // message, to keep or clear; words alone are the message.
        val offered = if (incoming.uris.isEmpty()) "" else incoming.text
        ShareDialog(app, what, { app.incoming = null }, offered) { who, name, text ->
            app.incoming = null
            app.shareIncoming(incoming, who, name, text)
        }
    }
}

@Composable
fun CallPage(app: AppModel) {
    val name = app.callName ?: return
    // A group call with video: its faces (`basics/video.md#groups`).
    val groupVideo = app.callVideo?.takeIf { it.group && app.callState == "live" }
    if (groupVideo != null) return GroupCallPage(app, groupVideo, name)
    val ringing = app.callState == "ringing"
    // Held to the ear, the screen goes dark, so that a cheek presses nothing.
    val context = LocalContext.current
    val near = remember {
        val power = context.getSystemService(PowerManager::class.java)
        if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "cardinal:near")
        } else {
            null
        }
    }
    // A call with video: their newest picture, and this person's, about
    // fifteen times a second.
    val video = app.callVideo
    var theirs by remember(video) { mutableStateOf<ImageBitmap?>(null) }
    var mine by remember(video) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(video) {
        while (video != null) {
            kotlinx.coroutines.delay(66)
            video.theirs.getAndSet(null)?.let { theirs = it.asImageBitmap() }
            if (!video.showing) theirs = null
            mine = if (video.camera) video.mine.get()?.asImageBitmap() ?: mine else null
            video.trouble.getAndSet(null)?.let { app.cameraFailed(it) }
        }
    }
    val atEar = !ringing && !app.speaker && !app.cameraOn && theirs == null
    DisposableEffect(near, atEar) {
        if (atEar) near?.acquire()
        onDispose {
            if (near?.isHeld == true) near.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
        }
    }
    // Their picture fills the area it is shown in, from its centre, or shows
    // whole (with bars in the page's colour) when the person taps it.
    var whole by remember(video) { mutableStateOf(false) }
    var area by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var reticle by remember(video) { mutableStateOf<Crop?>(null) }
    LaunchedEffect(video) {
        while (video != null) {
            kotlinx.coroutines.delay(250)
            reticle = video.reticle.get()
        }
    }
    // The shape of that area, told when their video first shows and whenever
    // it changes, as when the phone turns (`basics/video.md`, Viewports).
    val showing = theirs != null
    LaunchedEffect(video, showing, area) {
        if (video != null && showing && area.width > 0 && area.height > 0) video.viewport(area.width, area.height)
    }
    // On its side, the controls over their picture fade when not touched.
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val wide = config.screenWidthDp > config.screenHeightDp
    val fading = rememberFading(fades = wide && theirs != null)
    Scaffold { inner ->
        Box(fading.watch(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))) {
            val picture = theirs
            if (picture != null) {
                Image(
                    picture,
                    "Their camera",
                    Modifier.fillMaxSize()
                        .onSizeChanged { area = it }
                        .clickable(onClickLabel = if (whole) "Fill the screen" else "Show the whole picture") {
                            // A tap that brought the controls back is only that.
                            if (!fading.tookTap()) whole = !whole
                        },
                    contentScale = if (whole) ContentScale.Fit else ContentScale.Crop,
                )
            }
            Column(
                Modifier.fillMaxSize().padding(inner).padding(if (picture != null) 12.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                if (picture == null) {
                    Avatar(name.take(1).uppercase(), 128, app.callPicture)
                    Spacer(Modifier.height(22.dp))
                    CallTitle(app, name, big = true)
                    // Nothing of theirs is sent here, or shown, until this
                    // person says so: the page asks once their camera is on,
                    // or, of a service that does not say, whenever the call
                    // can carry it.
                    val line = if (video != null) app.videoLine() else null
                    if (line != null) {
                        Spacer(Modifier.height(16.dp))
                        ShowVideoLine(line, app)
                    }
                    Spacer(Modifier.weight(1f))
                    CallButtons(app, video)
                    Spacer(Modifier.height(24.dp))
                } else {
                    // Over the picture, one compact row at the bottom, on the
                    // page's colour so that it reads; on its side it fades.
                    Spacer(Modifier.weight(1f))
                    CompactControls(app, video, name, wide, fading)
                }
            }
            // This person's camera, small on the corner of their picture as it
            // is drawn and over the page, so that turning it on moves nothing:
            // what any receiver sees of it, and in a group a reticle around
            // what every one of them does. Filling the screen, the picture's
            // corner is the screen's; shown whole, the corner of the band it
            // takes.
            mine?.let {
                val shown = theirs
                val at = if (whole && shown != null && area.width > 0 && area.height > 0) {
                    contained(shown.width, shown.height, area.width, area.height)
                } else {
                    null
                }
                if (at == null) {
                    SelfView(it, reticle, Modifier.align(Alignment.TopEnd).padding(inner).padding(16.dp))
                } else {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val top = WindowInsets.statusBars.getTop(density)
                    val (w, _) = selfViewSize(it.width, it.height, at.w, at.h, with(density) { 128.dp.toPx() }.toDouble())
                    val inset = with(density) { 12.dp.toPx() }
                    SelfView(
                        it,
                        reticle,
                        Modifier.offset {
                            androidx.compose.ui.unit.IntOffset(
                                (at.right - w - inset).toInt(),
                                maxOf(at.y + inset, top + inset.toDouble()).toInt(),
                            )
                        },
                        widthPx = w,
                    )
                }
            }
        }
    }
}

/**
 * This person's camera, a rounded card with a shadow, `widthPx` wide or the
 * usual 128 (96 upright) dp, and in a group the yellow reticle around what
 * every receiver sees.
 */
@Composable
internal fun SelfView(picture: ImageBitmap, ret: Crop?, modifier: Modifier, widthPx: Double? = null) {
    val shape = RoundedCornerShape(14.dp)
    val yellow = Color(0xFFFFD54F)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val width = widthPx?.let { with(density) { it.toFloat().toDp() } }
        ?: if (picture.width > picture.height) 128.dp else 96.dp
    Image(
        picture,
        "Your camera",
        modifier
            .width(width)
            .aspectRatio(picture.width.toFloat() / picture.height)
            .shadow(10.dp, shape)
            .clip(shape)
            .drawWithContent {
                drawContent()
                if (ret != null) {
                    val w = size.width * ret.width.toFloat()
                    val h = size.height * ret.height.toFloat()
                    drawRoundRect(
                        yellow.copy(alpha = 0.75f),
                        topLeft = Offset((size.width - w) / 2, (size.height - h) / 2),
                        size = Size(w, h),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()),
                    )
                }
            }
            .semantics { if (ret != null) stateDescription = "everyone sees the middle" },
        contentScale = ContentScale.Crop,
    )
}

/** Who the call is with, and how it stands. */
@Composable
internal fun CallTitle(app: AppModel, name: String, big: Boolean) {
    Text(name, style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge)
    if (app.ringsWithVideo) Text("Video call", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
        callLine(app.callState, app.callSeconds) +
            (app.callPeople?.takeIf { app.callState == "live" }?.let { " · $it on the call" } ?: ""),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    app.cameraTrouble?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

/** Turns the camera on, asking for it first where it is not yet allowed, or off. */
@Composable
internal fun cameraToggle(app: AppModel): () -> Unit {
    val context = LocalContext.current
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) app.setCamera(true) else app.cameraFailed("Cardinal may not use the camera, so they cannot see you.")
    }
    return {
        app.cameraTrouble = null
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        when {
            app.cameraOn -> app.setCamera(false)
            allowed -> app.setCamera(true)
            else -> camera.launch(Manifest.permission.CAMERA)
        }
    }
}

/** Shared files and the camera, then answer, mute, the speaker and the end. */
@Composable
private fun CallButtons(app: AppModel, video: CallVideo?) {
    val ringing = app.callState == "ringing"
    val live = app.callState == "live"
    val toggleCamera = cameraToggle(app)
    val who = app.callWho
    if (live && who != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedButton(onClick = { app.openShared(who, fromCall = true) }) {
                Icon(Icons.Filled.FolderShared, null)
                Spacer(Modifier.size(8.dp))
                Text("Shared files")
            }
            if (video != null) {
                OutlinedButton(onClick = toggleCamera) {
                    Icon(if (app.cameraOn) Icons.Filled.VideocamOff else Icons.Filled.Videocam, null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (app.cameraOn) "Camera off" else "Camera")
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
    // Answer takes voice alone, a ring with video too: their video comes
    // only once this person says Show video; their camera stays off.
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (ringing) {
            Button(onClick = { app.answer() }, modifier = Modifier.weight(1f).height(56.dp)) {
                Text("Answer")
            }
        }
        if (live) {
            OutlinedButton(onClick = { app.toggleMute() }, modifier = Modifier.weight(1f).height(56.dp)) {
                Text(if (app.muted) "Unmute" else "Mute")
            }
        }
        if (!ringing) {
            OutlinedButton(onClick = { app.toggleSpeaker() }, modifier = Modifier.weight(1f).height(56.dp)) {
                Text(if (app.speaker) "Speaker off" else "Speaker")
            }
        }
        Button(
            onClick = { app.endCall() },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.weight(1f).height(56.dp),
        ) {
            Text(
                when {
                    ringing -> "Decline"
                    app.callInGroup -> "Leave call"
                    else -> "End call"
                },
            )
        }
    }
}

/**
 * Data another version of Cardinal wrote: the service is not started on it
 * and nothing is changed. The phone starts the service itself, so it offers
 * to start again, says what that removes, and asks first.
 */
@Composable
fun RefusedPage(app: AppModel, store: Store) {
    var asking by remember { mutableStateOf(false) }
    val notes = remember { SnackbarHostState() }
    LaunchedEffect(app.note) {
        app.note?.let {
            notes.showSnackbar(it)
            app.clearNote()
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(notes) }) { inner ->
        Box(Modifier.fillMaxSize().padding(inner).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(refusedWords(store))
                // Starting again is offered only of an earlier version's data.
                if (store.earlier) {
                    OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(START_AGAIN)
                    }
                }
            }
        }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(START_AGAIN_ASKS) },
            text = { Text(startAgainRemoves(store)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    app.startAgain()
                }) { Text(START_AGAIN_YES, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun Centered(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Pages(app: AppModel) {
    BackHandler(enabled = app.screen !is Screen.People) { app.back() }
    val notes = remember { SnackbarHostState() }
    LaunchedEffect(app.note) {
        app.note?.let {
            notes.showSnackbar(it)
            app.clearNote()
        }
    }
    val name = app.callName
    // Quiet: it waits above the page, and asks nothing of the person.
    // Unanswered is a no, as No is. Not on Settings, which asks it too.
    val asking = app.network.ask && app.screen != Screen.Settings
    Column(Modifier.fillMaxSize()) {
        if (asking) NetworkNotice(app)
        // A call stepped aside for the rest of the app is one tap away.
        if (name != null) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    Modifier.fillMaxWidth().then(if (asking) Modifier else Modifier.statusBarsPadding())
                        .padding(start = 18.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "On a call with $name · " + callLine(app.callState, app.callSeconds),
                        Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { app.backToCall() }) { Text("Back to call") }
                }
            }
        }
        val below = if (name != null || asking) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier
        Box(Modifier.weight(1f).then(below)) {
            when (val s = app.screen) {
                Screen.People -> PeoplePage(app, notes)
                is Screen.Chat -> ChatPage(app, s.id, notes)
                is Screen.About -> AboutPage(app, s.id, notes)
                Screen.Files -> FilesPage(app, notes)
                Screen.Devices -> DevicesPage(app, notes)
                Screen.Add -> AddPage(app, notes)
                Screen.Settings -> SettingsPage(app, notes)
            }
        }
    }
    if (app.askSleep) SleepQuestion(app)
}

/**
 * Asks Android to leave Cardinal running while the phone sleeps
 * (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`): the phone's own question follows.
 */
@Composable
fun askToRunAsleep(): () -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    return {
        val intent = Intent(
            android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            android.net.Uri.parse("package:${context.packageName}"),
        )
        try {
            ask.launch(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            // A phone without the question: its battery settings, where it is chosen.
            runCatching { ask.launch(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
    }
}

/** Once, after the first call, where Android would hold Cardinal back while the phone sleeps. */
@Composable
fun SleepQuestion(app: AppModel) {
    val ask = askToRunAsleep()
    AlertDialog(
        onDismissRequest = { app.sleepAsked() },
        title = { Text(SLEEP_RING) },
        text = { Text(SLEEP_RING_WHY) },
        confirmButton = {
            TextButton(onClick = {
                app.sleepAsked()
                ask()
            }) { Text(SLEEP_RING_ALLOW) }
        },
        dismissButton = { TextButton(onClick = { app.sleepAsked() }) { Text(NOT_NOW) } },
    )
}

/** "Is this your network?", quietly above the page, where the service says to ask (D76). */
@Composable
fun NetworkNotice(app: AppModel) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(NETWORK_QUESTION, fontWeight = FontWeight.Bold)
                Text(
                    NETWORK_WHY,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { app.answerNetwork(false) }) { Text("No") }
            TextButton(onClick = { app.answerNetwork(true) }) { Text("Yes") }
        }
    }
}

/** A setting that is on or off: its words, what it means, and the switch. */
@Composable
fun SwitchRow(words: String, why: String, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(words)
            Text(why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(12.dp))
        Switch(checked = on, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * Network settings, as the service says them, and whether others see what
 * this person has read, where the service can say (`read-markers`).
 */
@Composable
fun SettingsPage(app: AppModel, notes: SnackbarHostState) {
    val n = app.network
    val r = app.routers
    Scaffold(
        topBar = { BackBar(app, "Settings") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("This network", fontWeight = FontWeight.Bold)
            // Where the phone cannot tell, it says so, and offers nothing to mark.
            Text(n.line)
            n.router?.let {
                Text(
                    "Its router: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (n.known) {
                SwitchRow(MY_NETWORK, MY_NETWORK_WHY, n.mine) { app.answerNetwork(it) }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Routers", fontWeight = FontWeight.Bold)
            SwitchRow(ASK_ROUTERS, ASK_ROUTERS_WHY, r.everywhere) { app.setRouters(it, thisDevice = false) }
            SwitchRow(THIS_DEVICE_ASKS, THIS_DEVICE_ASKS_WHY, r.thisDevice) { app.setRouters(it, thisDevice = true) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Messages", fontWeight = FontWeight.Bold)
            app.readMarkers?.let { on ->
                SwitchRow(READ_MARKERS, READ_MARKERS_OFF, on) { app.setReadMarkers(it) }
            }
            SwitchRow(QUIET_MESSAGES, QUIET_MESSAGES_WHY, app.quietMessages) { app.quietMessages(it) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Bluetooth", fontWeight = FontWeight.Bold)
            // Two switches, three states: off; on while Cardinal is open; on
            // while it is closed too (D74). Turning either on asks for the
            // phone's permissions first, where they are not given.
            val b = app.bluetooth
            val context = LocalContext.current
            var asked by remember { mutableStateOf<String?>(null) }
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
                val mode = asked
                asked = null
                // The radio's driver says again where it stands, now that it may.
                BluetoothBridge.running?.permissionsChanged()
                if (mode == null) return@rememberLauncherForActivityResult
                if (granted.values.all { it }) app.setBluetooth(mode) else app.say(BLUETOOTH_REFUSED)
            }
            val choose = { mode: String ->
                if (mode != "off" && !hasBluetoothPermissions(context)) {
                    asked = mode
                    ask.launch(bluetoothPermissions())
                } else {
                    app.setBluetooth(mode)
                }
            }
            // A radio too old for Cardinal leaves the switch off, and it cannot be turned on.
            SwitchRow(BLUETOOTH, BLUETOOTH_WHY, b.nearby, enabled = !b.tooOld) { choose(bluetoothMode(it, b.closedToo)) }
            if (b.nearby) {
                SwitchRow(BLUETOOTH_CLOSED, BLUETOOTH_CLOSED_WHY, b.closedToo) { choose(bluetoothMode(true, it)) }
            }
            b.line?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            app.usage?.let { used ->
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Storage(app, used)
            }
            // Whom this person hosts and who hosts them (D87).
            if (app.hostings != null) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                HostingList(app)
            }
            // Whether a call rings while the phone sleeps (D86), and asking the phone to let it.
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Calls", fontWeight = FontWeight.Bold)
            Text(sleepLine(app.sleepAllowed))
            if (!app.sleepAllowed) {
                val ask = askToRunAsleep()
                OutlinedButton(onClick = ask, modifier = Modifier.fillMaxWidth()) { Text(SLEEP_RING) }
                Text(SLEEP_RING_WHY, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // A call fills the screen over the lock screen only where Android lets it (from Android 14).
            if (!app.fullScreenAllowed) {
                Text(FULL_SCREEN_NOT_ALLOWED)
                val context = LocalContext.current
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT")
                                .setData(android.net.Uri.parse("package:${context.packageName}")),
                        )
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(FULL_SCREEN_ALLOW) }
            }
        }
    }
}

/**
 * What each space costs on this phone, and how long its history is kept
 * (D85). Emptying reaches this phone's service alone, and says so: the app
 * cannot reach the person's other devices' services.
 */
@Composable
fun Storage(app: AppModel, used: List<SpaceUsage>) {
    val quiet = MaterialTheme.typography.bodySmall
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Text("Storage", fontWeight = FontWeight.Bold)
    for (u in used) {
        Column {
            Text(u.name)
            Text(usageLine(u), style = quiet, color = dim)
        }
    }
    Text(keepLine(app.keepOld), style = quiet)
    var days by remember { mutableStateOf(KEEP_DAYS_SUGGESTED) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = days,
            onValueChange = { days = it.filter(Char::isDigit).take(5) },
            modifier = Modifier.weight(1f),
            label = { Text("$KEEP_HISTORY (days)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Button(onClick = { keepDays(days)?.let(app::keepHistory) }, enabled = keepDays(days) != null) { Text("Keep") }
    }
    Text(KEEP_HISTORY_WHY, style = quiet, color = dim)
    OutlinedButton(onClick = { app.keepHistory("forever") }) { Text(KEEP_ALL) }
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("$EMPTY_NOW?") },
            text = { Text(EMPTY_NOW_WHY) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    app.emptyHistory(null)
                }) { Text("Empty") }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text("Cancel") } },
        )
    }
    OutlinedButton(onClick = { asking = true }) { Text(EMPTY_NOW) }
    app.emptied?.let { Text(it, style = quiet) }
}

@Composable
fun MainBar(app: AppModel) {
    NavigationBar {
        NavigationBarItem(
            selected = app.screen is Screen.People,
            onClick = { app.show(Screen.People) },
            icon = { Icon(Icons.Filled.Person, null) },
            label = { Text("People") },
        )
        NavigationBarItem(
            selected = app.screen is Screen.Files,
            onClick = { app.show(Screen.Files) },
            icon = { Icon(Icons.Filled.Folder, null) },
            label = { Text("Files") },
        )
        NavigationBarItem(
            selected = app.screen is Screen.Devices,
            onClick = { app.show(Screen.Devices) },
            icon = { Icon(Icons.Filled.Computer, null) },
            label = { Text("Devices") },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeoplePage(app: AppModel, notes: SnackbarHostState) {
    var making by remember { mutableStateOf(false) }
    if (making) {
        PickPeople(app, "New group", "Make group", named = true, one = false, app.trusted(),
            onDone = { name, who -> app.newGroup(name, who) }, onCancel = { making = false })
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("People") },
                actions = {
                    IconButton(onClick = { making = true }) {
                        Icon(Icons.Filled.Groups, "New group")
                    }
                    IconButton(onClick = { app.show(Screen.Settings) }) {
                        Icon(Icons.Filled.Settings, "Settings")
                    }
                },
            )
        },
        bottomBar = { MainBar(app) },
        snackbarHost = { SnackbarHost(notes) },
        floatingActionButton = {
            FloatingActionButton(onClick = { app.show(Screen.Add) }) {
                Icon(Icons.Filled.Add, "Add someone")
            }
        },
    ) { inner ->
        if (app.people.isEmpty() && app.waiting.isEmpty() && app.notSaved == null) {
            Box(Modifier.padding(inner)) { Centered("Add someone to start talking.") }
        }
        LazyColumn(contentPadding = inner) {
            app.notSaved?.let { said ->
                item(key = "not saved") {
                    Text(
                        said,
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (app.keptChanges.isNotEmpty()) item(key = "kept changes") { KeptChangesCard(app, app.keptChanges) }
            items(app.newDevices, key = { "new " + it.key }) { d -> NewDeviceCard(app, d) }
            items(app.waiting, key = { it.line }) { w ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (line in w.lines) Text(line)
                        // The first answer is the one suggested. Long ones go one to a line.
                        val answers: @Composable (Modifier) -> Unit = { each ->
                            w.answers.forEachIndexed { i, a ->
                                if (i == 0) {
                                    Button(onClick = { app.answer(w, a) }, modifier = each) { Text(a.words) }
                                } else {
                                    OutlinedButton(onClick = { app.answer(w, a) }, modifier = each) { Text(a.words) }
                                }
                            }
                        }
                        if (w.answers.size > 2) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { answers(Modifier.fillMaxWidth()) }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { answers(Modifier) }
                        }
                    }
                }
            }
            items(app.people, key = { it.id }) { person ->
                ListItem(
                    modifier = Modifier.clickable { app.show(Screen.Chat(person.id)) },
                    leadingContent = { Avatar(person.initial, picture = person.picture) },
                    headlineContent = {
                        Text(person.name, fontWeight = FontWeight.Bold, maxLines = 1)
                    },
                    supportingContent = {
                        // A group that ended here says so before what was last written.
                        val line = if (person.open) person.preview else "Ended · " + person.preview
                        Text(line, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    trailingContent = {
                        if (person.unread > 0) Badge(person.unread)
                    },
                )
            }
        }
    }
}

/**
 * After a recovery, the group changes the person's old devices confirmed
 * before they lost them, which stand (D84): each with what undo does, and an
 * Undo where it can; Dismiss clears exactly those shown.
 */
@Composable
fun KeptChangesCard(app: AppModel, kept: List<KeptChange>) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(KEPT_CHANGES_HEADING, fontWeight = FontWeight.Bold)
            for (k in kept) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(keptChangeLine(k))
                    if (k.undone) {
                        Text(KEPT_UNDONE, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(
                            k.undo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (k.canUndo) {
                            var undoing by remember(k.to) { mutableStateOf(false) }
                            OutlinedButton(enabled = !undoing, onClick = {
                                undoing = true
                                app.undoKept(k)
                            }) { Text(KEPT_UNDO) }
                        }
                    }
                }
            }
            TextButton(onClick = { app.keptSeen(kept) }) { Text(KEPT_DISMISS) }
        }
    }
}

/**
 * An always-on device that is new: which of the person's groups to share
 * it with, each to tick, asked once. A group it already names itself in,
 * where everyone else is the person's contact (D75), comes ticked; unticked,
 * Share stops it there.
 */
@Composable
fun NewDeviceCard(app: AppModel, device: AlwaysOn) {
    val groups = app.people.filter { it.isGroup }
    // What the person ticked or unticked; the rest as the service says it is shared.
    var choices by remember(device.key) { mutableStateOf(emptyMap<String, Boolean>()) }
    // With no group there is nothing to ask.
    if (groups.isEmpty()) {
        LaunchedEffect(device.key) { app.shareNewDevice(device, emptyList()) }
        return
    }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(newDeviceQuestion(device.name))
            for (g in groups) {
                Check(g.name, deviceTicked(choices[g.id], g.reach)) { on -> choices = choices + (g.id to on) }
            }
            Text(
                NEW_DEVICE_SEEN,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val changes = groups.mapNotNull { g ->
                        deviceShare(g.reach, deviceTicked(choices[g.id], g.reach))?.let { g to it }
                    }
                    app.shareNewDevice(device, changes)
                }) { Text(SHARE) }
                OutlinedButton(onClick = { app.shareNewDevice(device, emptyList()) }) { Text(NOT_NOW) }
            }
        }
    }
}

/** Someone's picture: the one this person set for them, where there is one here, else their initial. */
@Composable
fun Avatar(initial: String, size: Int = 48, picture: String? = null) {
    val shown by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, picture) {
        value = picture?.let { p ->
            withContext(Dispatchers.IO) { File(p).takeIf { it.isFile }?.let { shrunk(it, 512)?.asImageBitmap() } }
        }
    }
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val pic = shown
        if (pic != null) {
            Image(
                pic,
                null,
                Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        } else {
            Text(initial, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun Badge(count: Int) {
    Box(
        Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            count.toString(),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackBar(
    app: AppModel,
    title: String,
    subtitle: String? = null,
    face: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (face != null) {
                face()
                Spacer(Modifier.width(10.dp))
            }
            Column {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            }
        },
        navigationIcon = {
            IconButton(onClick = { app.back() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
            }
        },
        actions = { actions() },
    )
}

@Composable
fun ChatPage(app: AppModel, id: String, notes: SnackbarHostState) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    var draft by remember(id) { mutableStateOf("") }
    var replying by remember(id) { mutableStateOf<Message?>(null) }
    var editing by remember(id) { mutableStateOf<Message?>(null) }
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
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "network.cardinal.client.files", f)
        try {
            camera.launch(uri)
        } catch (_: android.content.ActivityNotFoundException) {
            app.say("No app on this phone takes photos")
        }
    }
    // A camera that is declared needs saying yes to before another app may use it for this one.
    val cameraYes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes ->
        if (yes) takePhoto() else app.say("Cardinal may not use the camera. You can allow it in Settings.")
    }
    var adding by remember { mutableStateOf(false) }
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
    Scaffold(
        topBar = {
            val line = if (person.isGroup) person.standing else "${person.standing} · ${person.connection}"
            Column {
                BackBar(app, person.name, line, face = { Avatar(person.initial, 36, person.picture) }) {
                    if (!person.isGroup) {
                        IconButton(onClick = { app.openShared(id) }) {
                            Icon(Icons.Filled.FolderShared, "Files shared with ${person.name}")
                        }
                    }
                    // A group that ended here is kept to read, and nothing more.
                    if (person.open) {
                        IconButton(onClick = { app.call(person) }) {
                            Icon(Icons.Filled.Call, if (person.isGroup) "Call everyone" else "Call ${person.name}")
                        }
                    }
                    IconButton(onClick = { app.show(Screen.About(id)) }) {
                        Icon(Icons.Filled.Info, "About ${person.name}")
                    }
                }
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
                // A group anyone can read says so, where it is written in.
                if (person.public) {
                    Text(
                        publicLine(person.name),
                        Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (person.isGroup) GroupMoves(app, person)
            }
        },
        snackbarHost = { SnackbarHost(notes) },
        bottomBar = {
            // A group that ended here has nothing to write in; a reader is
            // told, in place of the field, that they can read and not write.
            if (!person.open) {
                Spacer(Modifier.navigationBarsPadding())
                return@Scaffold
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
                return@Scaffold
            }
            // Opaque, so nothing of the conversation shows through.
            Column(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                val doing = editing?.let { "Editing your message" }
                    ?: replying?.let { "Replying to: " + it.text.take(60) }
                if (doing != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            doing,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            if (editing != null) draft = ""
                            replying = null
                            editing = null
                        }) {
                            Icon(Icons.Filled.Close, "Stop")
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
                            style = MaterialTheme.typography.labelMedium,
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
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box {
                        IconButton(onClick = { adding = true }) {
                            Icon(Icons.Filled.Add, "Add a photo or file")
                        }
                        DropdownMenu(expanded = adding, onDismissRequest = { adding = false }) {
                            // A test names the file here, since it cannot work the picker.
                            val named = File(context.filesDir, "pick")
                            if (canTakePhoto) {
                                DropdownMenuItem(
                                    text = { Text("Take a photo") },
                                    leadingIcon = { Icon(Icons.Filled.PhotoCamera, null) },
                                    onClick = {
                                        adding = false
                                        if (needsCameraYes(context)) {
                                            cameraYes.launch(Manifest.permission.CAMERA)
                                        } else {
                                            takePhoto()
                                        }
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
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f).focusRequester(field),
                        placeholder = { Text("Message ${person.name}") },
                        shape = RoundedCornerShape(24.dp),
                        // Taller to six lines, then it scrolls, keeping
                        // where one writes in view.
                        maxLines = 6,
                    )
                    FilledIconButton(
                        onClick = {
                            if (draft.isNotBlank() || app.attaching.isNotEmpty()) {
                                app.send(id, draft.trim(), replying?.id, editing?.id)
                                draft = ""
                                replying = null
                                editing = null
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send")
                    }
                }
            }
        },
    ) { inner ->
        // Hosting offers between the two stand among the messages, at the offer.
        val cards = if (person.isGroup) emptyList() else cardsWith(app.hostCards, id)
        if (app.messages.isEmpty() && cards.isEmpty()) {
            Box(Modifier.padding(inner)) { Centered("No messages yet") }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
        ) {
            items(chatItems(app.messages, cards).asReversed(), key = { it.key }) { item ->
                if (item is ChatItem.Card) {
                    OfferCard(app, item.c)
                    return@items
                }
                val m = (item as ChatItem.Said).m
                Bubble(
                    m,
                    person.name,
                    app.messages,
                    onReact = { text -> app.react(id, m.id, text) },
                    onReply = {
                        editing = null
                        replying = m
                        field.requestFocus()
                    },
                    onEdit = {
                        replying = null
                        editing = m
                        draft = m.text
                        field.requestFocus()
                    },
                    onTakeBack = { app.takeBack(id, m.id) },
                    pictureFor = if (person.isGroup) null else person.name,
                    onUsePicture = { file -> app.pictureFromMessage(id, file) },
                    // Read to redraw when a picture arrives.
                    picture = { a -> app.picturesHere.let { app.picture(id, a) } },
                    small = { kept -> app.smallPicture(kept) },
                    onOpen = { app.openLocal(it) },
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
}

/**
 * Under a group's name, quietly, in the service's terms: that it ended here
 * and why, or who moved it on and what that changed, with OK once seen;
 * changes of this person's that did not take; what was not posted again;
 * and what waits to be posted again, with Post again.
 */
@Composable
fun GroupMoves(app: AppModel, group: Person) {
    val quiet = MaterialTheme.typography.bodySmall
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val moved = movedLine(group.name, group.moves)
    for (line in quietLines(group.name, group.moves)) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(line, Modifier.weight(1f), style = quiet, color = dim)
            if (line == moved) {
                // A move another of the person's devices made is kept by their OK; any other is only seen.
                // The OK names the moves drawn here, and only those.
                val shown = movesShown(group.moves)
                TextButton(onClick = {
                    if (shown.isNotEmpty()) app.confirmMove(group.id, shown) else app.movedSeen(group.id)
                }) { Text(MOVED_SEEN) }
            }
        }
    }
    heldBackLine(group.name, group.moves)?.let { line ->
        Row(Modifier.padding(horizontal = 18.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(line, Modifier.weight(1f), style = quiet)
            var posting by remember(group.id, group.moves.heldBack) { mutableStateOf(false) }
            OutlinedButton(enabled = !posting, onClick = {
                posting = true
                app.postAgain(group.id)
            }) { Text(POST_AGAIN) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(
    m: Message,
    name: String,
    all: List<Message>,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onTakeBack: () -> Unit,
    onSave: (Attached) -> Unit,
    picture: (Attached) -> File? = { null },
    onOpen: (File) -> Unit = {},
    small: suspend (File) -> android.graphics.Bitmap? = { null },
    /** With one person: whom a picture here could be the picture of. */
    pictureFor: String? = null,
    onUsePicture: (Attached) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    var acting by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val before = all.getOrNull(all.indexOfFirst { it.id == m.id } - 1)
        if (m.from != null && (before == null || before.mine || before.from != m.from)) {
            Text(
                m.from,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceVariant,
            )
        }
        m.replyTo?.let { to ->
            val original = all.firstOrNull { it.id == to }
            Text(
                replyingTo(original, original?.from ?: name),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            if (m.text.isNotEmpty() || m.files.isEmpty()) Text(
                m.text,
                color = if (m.mine) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (m.mine) colors.primary else colors.surfaceVariant)
                    .combinedClickable(onClick = {}, onLongClick = { acting = true })
                    .padding(horizontal = 13.dp, vertical = 9.dp),
            )
            DropdownMenu(expanded = acting, onDismissRequest = { acting = false }) {
                MessageActions(m, close = { acting = false }, onReact, onReply, onEdit, onTakeBack)
            }
        }
        for (file in m.files) {
            // A picture this phone holds is shown instead of its name.
            val kept = if (file.picture) picture(file) else null
            val shown by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, kept?.path) {
                value = kept?.let { small(it)?.asImageBitmap() }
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
                            .combinedClickable(onClick = { onOpen(kept) }, onLongClick = { pictureMenu = true }),
                    )
                    DropdownMenu(expanded = pictureMenu, onDismissRequest = { pictureMenu = false }) {
                        DropdownMenuItem(text = { Text("Open") }, onClick = {
                            pictureMenu = false
                            onOpen(kept)
                        })
                        DropdownMenuItem(text = { Text("Save…") }, onClick = {
                            pictureMenu = false
                            onSave(file)
                        })
                        if (pictureFor != null) {
                            DropdownMenuItem(text = { Text("Use as picture for $pictureFor") }, onClick = {
                                pictureMenu = false
                                onUsePicture(file)
                            })
                        }
                        HorizontalDivider()
                        MessageActions(m, close = { pictureMenu = false }, onReact, onReply, onEdit, onTakeBack)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.AttachFile, null, Modifier.size(18.dp))
                    Text(file.line, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { onSave(file) }) { Text("Save") }
                }
            }
        }
        if (m.reactions.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in m.reactions) {
                    val words = if (r.count > 1) "${r.text} ${r.count}" else r.text
                    // Taking one's own back, or giving the same.
                    FilterChip(
                        selected = r.mine,
                        onClick = { onReact(if (r.mine) "" else r.text) },
                        label = { Text(words) },
                    )
                }
            }
        }
        Text(
            messageLine(m, name),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/** What can be done with a message: react, answer it, copy it, and change or take back one's own. */
@Composable
fun MessageActions(
    m: Message,
    close: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onTakeBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    Row {
        for (e in REACTIONS) {
            TextButton(onClick = {
                close()
                onReact(e)
            }) { Text(e) }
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
    if (m.mine) {
        DropdownMenuItem(text = { Text("Edit") }, onClick = {
            close()
            onEdit()
        })
        DropdownMenuItem(
            text = { Text("Delete for both of you", color = MaterialTheme.colorScheme.error) },
            onClick = {
                close()
                onTakeBack()
            },
        )
    }
}

/** Whether this phone has a camera and an app to take a photo with it. */
fun hasCamera(context: android.content.Context): Boolean =
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) &&
        Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(context.packageManager) != null

/**
 * Whether the camera must be allowed first: an app that declares the camera
 * (the QR scanner does) may hand a photo to the camera app only once allowed.
 */
fun needsCameraYes(context: android.content.Context): Boolean {
    val declared = try {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions?.contains(Manifest.permission.CAMERA) == true
    } catch (_: Exception) {
        false
    }
    return declared && context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
}

@Composable
fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.size(12.dp))
        Text(label)
    }
}

@Composable
fun Check(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.size(12.dp))
        Text(label)
    }
}

@Composable
fun AboutPage(app: AppModel, id: String, notes: SnackbarHostState) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    if (person.isGroup) return GroupPage(app, person, notes)
    var asking by remember { mutableStateOf(false) }
    var typed by remember(id) { mutableStateOf(person.name) }
    var was by remember(id) { mutableStateOf(person.name) }
    LaunchedEffect(person.name) {
        // A new name fills the field, unless the person is changing it.
        if (typed == was) typed = person.name
        was = person.name
    }
    Scaffold(
        topBar = { BackBar(app, "About ${person.name}") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("What you call them") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { app.rename(id, typed) }),
                )
                Button(onClick = { app.rename(id, typed) }) { Text("Rename") }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("How your devices reach them", fontWeight = FontWeight.Bold)
            app.reachNow?.let { Text(it) }
            app.neighbour?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Choice("Directly, if they trust you too", person.trusted) {
                if (!person.trusted) app.regard(id, "trust")
            }
            Choice(
                "Through always-on devices only. They do not learn where your devices are.",
                !person.trusted,
            ) {
                if (person.trusted) app.regard(id, "hosts-only")
            }
            Check("Let nothing reach you through them. You still see what they write.", !person.introductions) {
                app.regard(id, if (it) "no-introductions" else "introductions")
            }
            Text(
                "These choices stay on your own devices. ${person.name} is told nothing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            if (app.met.isNotEmpty()) {
                Text(app.met, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            var introducing by remember { mutableStateOf(false) }
            OutlinedButton(onClick = { introducing = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Introduce to…")
            }
            if (introducing) {
                PickPeople(app, "Introduce ${person.name} to…", "Introduce", named = false, one = true,
                    app.trusted(setOf(person.name)),
                    onDone = { _, to -> to.firstOrNull()?.let { app.introduce(person.name, it) } },
                    onCancel = { introducing = false })
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            if (asking) {
                Text(
                    "This ends everything with ${person.name} and hides them. They are not " +
                        "told. What you already shared stays shared.",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { app.refuse(id, person.name) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.weight(1f),
                    ) { Text("Refuse") }
                    OutlinedButton(onClick = { asking = false }, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                }
            } else {
                OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Refuse ${person.name}")
                }
            }
            // What they are called, as they say it, and their picture: below the
            // rest, so that the rest stays where it was.
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            person.theirNameLine?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (person.own) {
                OutlinedButton(onClick = { app.clearName(id) }) { Text("Clear name") }
            }
            Text("Their picture", fontWeight = FontWeight.Bold)
            val pickPicture = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                if (uri != null) app.pictureFrom(id, uri)
            }
            val context = LocalContext.current
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(person.initial, 64, person.picture)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = {
                        // A file named in `pick-picture` stands in for the picker, for tests.
                        val stand = File(context.filesDir, "pick-picture")
                        if (stand.exists()) app.setPicture(id, stand.readText().trim()) else pickPicture.launch("image/*")
                    }) { Text("Set picture…") }
                    if (person.picture != null) {
                        OutlinedButton(onClick = { app.setPicture(id, "") }) { Text("Clear picture") }
                    }
                }
            }
            Text(
                "Only you see the name and picture you choose for them.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Last, so that nothing above moves when it is shown: only where the
            // service says what they are told, and there is something to tell.
            if (showsHosts(person, app.haveAlwaysOn)) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Your always-on devices", fontWeight = FontWeight.Bold)
                Check(tellWhere(person.name), tellsWhere(person.reach)) { app.tellWhere(id, person.name, it) }
                Text(
                    TELL_WHERE_WHY,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for (device in person.reach.named) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(device, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(
                            onClick = { app.takeOut(id, person.name, device) },
                            modifier = Modifier.semantics { contentDescription = "Take $device out" },
                        ) { Text("Take out") }
                    }
                }
                if (person.reach.saidNo) {
                    Text(
                        SAID_NO,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Hosting them, or being hosted by them (D87): last, as it is asked for apart.
            app.hostings?.let { all ->
                if (person.trusted || all.mineOf(person.id) != null || all.theirsOf(person.id) != null) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    HostSection(app, person)
                }
            }
        }
    }
}

/**
 * Who is in a group, and what this person may do about it. What the service
 * says of anything done here is shown, as when nobody can be taken out.
 */
@Composable
fun GroupPage(app: AppModel, group: Person, notes: SnackbarHostState) {
    var adding by remember { mutableStateOf(false) }
    if (adding) {
        val inside = app.members.map { it.name }.toSet()
        PickPeople(app, "Add people to ${group.name}", "Add people", named = false, one = false,
            app.trusted(inside), onDone = { _, who -> app.addPeople(group.id, who) }, onCancel = { adding = false })
    }
    Scaffold(
        topBar = { BackBar(app, "About ${group.name}") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (group.public) {
                Text(publicLine(group.name), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Members", fontWeight = FontWeight.Bold)
            // What this person may do about each is what their role is in it,
            // and nothing in a group that ended for them.
            val mine = app.myRole
            for (m in app.members) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(m.name.take(1).uppercase(), 32, m.picture)
                    Spacer(Modifier.width(10.dp))
                    Text(memberLabel(m), Modifier.weight(1f))
                    if (!m.you && !m.contact && group.open) {
                        TextButton(onClick = { app.askToMeet(group.id, m.shown ?: m.name) }) { Text("Ask to meet") }
                    }
                    val roles = if (m.you) emptyList() else rolesOffered(mine, m.role)
                    val out = mayTakeOut(mine, m.role, m.you)
                    if (out || roles.isNotEmpty()) MemberMenu(app, group, m, out, roles)
                }
            }
            // Beneath them, who was taken out when it moved on, and who has left.
            for (line in listOfNotNull(app.takenOutOfGroup, app.leftTheGroup)) {
                Text(
                    line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (group.admin && group.open) {
                OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add people") }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            // The same choice as when joining, later, shown only where there is an
            // always-on device to share. The service says what is shared.
            // Shown too where it is shared or waits, so that it can be stopped.
            if (group.reach.canShare || group.reach.shared || group.reach.waiting) {
                // A yes that waits is still the person's yes.
                Check(SHARE_HERE, group.reach.shared || group.reach.waiting) { app.shareHere(group.id, it) }
                if (group.reach.waiting) {
                    Text(
                        waitingLine(group.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
            }
            if (group.open) {
                Button(
                    onClick = { app.leaveGroup(group.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Leave group") }
            }
        }
    }
}

/**
 * What this person may do about one member of a group: take them out of
 * it, or change their role, each asked first, saying what it does.
 */
@Composable
fun MemberMenu(app: AppModel, group: Person, m: Member, out: Boolean, roles: List<String>) {
    var open by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<String?>(null) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "What to do about ${m.name}") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (roles.isNotEmpty()) {
                DropdownMenuItem(text = { Text(CHANGE_ROLE_ITEM) }, onClick = {
                    open = false
                    asking = "role"
                })
            }
            if (out) {
                DropdownMenuItem(text = { Text(TAKE_OUT_ITEM) }, onClick = {
                    open = false
                    asking = "out"
                })
            }
        }
    }
    when (asking) {
        "out" -> AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(takeOutTitle(m.name, group.name)) },
            text = { Text(takeOutSays(m.name, group.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = null
                        app.takeOutOfGroup(group.id, group.name, m.name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(TAKE_OUT) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
        )
        "role" -> {
            var picked by remember(m.name, m.role) { mutableStateOf(m.role) }
            AlertDialog(
                onDismissRequest = { asking = null },
                title = { Text(roleTitle(m.name, group.name)) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(roleAsks(m.name, group.name))
                        for ((role, called, what) in ROLES.filter { it.first in roles }) {
                            Choice("$called: $what", picked == role) { picked = role }
                        }
                        if ("reader" in roles) {
                            Text(
                                LOWER_ROLE_SAYS,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = picked != m.role,
                        onClick = {
                            asking = null
                            app.changeRole(group.id, group.name, m.name, picked)
                        },
                    ) { Text(CHANGE_ROLE) }
                },
                dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
            )
        }
    }
}

/**
 * Picks people: with a name above them for a new group, or just one person.
 * `onDone` has the name and the people chosen, by what this person calls them.
 */
@Composable
fun PickPeople(
    app: AppModel,
    title: String,
    action: String,
    named: Boolean,
    one: Boolean,
    people: List<Person>,
    onDone: (String, List<String>) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (named) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    Spacer(Modifier.size(8.dp))
                    Text("Who is in it", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                for (p in people) {
                    if (one) {
                        Choice(p.name, p.name in chosen) { chosen = setOf(p.name) }
                    } else {
                        Check(p.name, p.name in chosen) { chosen = if (it) chosen + p.name else chosen - p.name }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = chosen.isNotEmpty() && (!named || name.isNotBlank()),
                onClick = {
                    onCancel()
                    onDone(name, chosen.toList())
                },
            ) { Text(action) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilesPage(app: AppModel, notes: SnackbarHostState) {
    val (title, line) = app.place.heading(app.path)
    var acting by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<FileEntry?>(null) }
    var deleting by remember { mutableStateOf<FileEntry?>(null) }
    var sharing by remember { mutableStateOf<FileEntry?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    var savingAs by remember { mutableStateOf<String?>(null) }
    // One of this person's own pictures, as whose picture is asked.
    var picturing by remember { mutableStateOf<String?>(null) }
    picturing?.let { at ->
        val people = app.people.filter { !it.isGroup }
        PickPeople(app, "Use as picture for…", "Use", named = false, one = true, people,
            onDone = { _, chosen ->
                picturing = null
                chosen.firstOrNull()?.let { n -> people.firstOrNull { it.name == n }?.let { app.setPicture(it.id, at) } }
            },
            onCancel = { picturing = null })
    }
    // The search is of the folder shown, and starts again in another.
    var search by remember(app.path) { mutableStateOf("") }
    val context = LocalContext.current
    val adding = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) app.addFrom(uris)
    }
    val saveTo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        savingAs?.let { at -> if (uri != null) app.saveAs(at, at.substringAfterLast('/'), uri) }
        savingAs = null
    }
    val actions: @Composable () -> Unit = {
        val with = app.place.who
        if (app.place.shared && with != null) {
            IconButton(onClick = { app.openConversation(with) }) {
                Icon(Icons.AutoMirrored.Filled.Chat, "Open conversation with ${app.place.name}")
            }
        }
        Box {
            IconButton(onClick = { sorting = true }) { Icon(Icons.AutoMirrored.Filled.Sort, "Sort by") }
            DropdownMenu(expanded = sorting, onDismissRequest = { sorting = false }) {
                for (by in Sort.entries) {
                    DropdownMenuItem(
                        text = { Text(by.word) },
                        leadingIcon = { RadioButton(selected = app.sort == by, onClick = null) },
                        onClick = {
                            sorting = false
                            app.sort = by
                        },
                    )
                }
            }
        }
        // A folder of people holds nothing else.
        if (!app.place.category) {
            IconButton(onClick = {
                // A test names a file here, since it cannot work the picker.
                val named = File(context.filesDir, "pick")
                if (named.exists()) app.addPath(named.readText().trim()) else adding.launch("*/*")
            }) { Icon(Icons.Filled.UploadFile, "Add files") }
            IconButton(onClick = { naming = true }) { Icon(Icons.Filled.CreateNewFolder, "New folder") }
        }
    }
    val shown = shownFiles(app.files, app.sort, search)
    Scaffold(
        topBar = {
            if (app.path.isEmpty()) TitleBar("Files", actions) else BackBar(app, title, line, actions)
        },
        bottomBar = { MainBar(app) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            if (app.path.isEmpty()) {
                item {
                    Text(
                        line,
                        Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (app.files.size > 1 || search.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        placeholder = { Text("Search this folder") },
                        shape = RoundedCornerShape(24.dp),
                    )
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (search.isBlank()) "Nothing here yet" else "Nothing here has that in its name",
                        Modifier.padding(18.dp),
                    )
                }
            }
            items(shown, key = { it.name }) { f ->
                val at = joined(app.path, f.name)
                val movable = !f.category && f.who == null
                ListItem(
                    modifier = Modifier.combinedClickable(
                        onClick = { app.open(f) },
                        onLongClick = { if (movable) acting = f.name },
                        onLongClickLabel = "What to do with ${f.name}",
                    ),
                    leadingContent = { FileIcon(app, at, f) },
                    headlineContent = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        val facts = listOfNotNull(
                            f.time?.takeIf { !f.folder }?.let { whenSaid(it) },
                            f.size?.takeIf { !f.folder }?.let(::sizeWord),
                        )
                        val lines = listOfNotNull(
                            facts.takeIf { it.isNotEmpty() }?.joinToString(" · "),
                            f.addedBy?.let { "Added by $it" },
                        )
                        if (lines.isNotEmpty()) Text(lines.joinToString("\n"))
                    },
                    trailingContent = if (!movable) null else {
                        {
                            Box {
                                IconButton(onClick = { acting = f.name }) {
                                    Icon(Icons.Filled.MoreVert, "What to do with ${f.name}")
                                }
                                DropdownMenu(expanded = acting == f.name, onDismissRequest = { acting = null }) {
                                    val item: @Composable (String, () -> Unit) -> Unit = { words, then ->
                                        DropdownMenuItem(text = { Text(words) }, onClick = {
                                            acting = null
                                            then()
                                        })
                                    }
                                    item("Open") { app.open(f) }
                                    if (!f.folder) {
                                        item("Save a copy…") {
                                            if (File(context.filesDir, "save-here").exists()) {
                                                app.saveAs(at, f.name, null)
                                            } else {
                                                savingAs = at
                                                saveTo.launch(f.name)
                                            }
                                        }
                                    }
                                    if (app.place.shared) item("Save to my files") { app.saveToMine(at) }
                                    if (!f.folder && isPicture(f.name)) {
                                        val place = app.place
                                        val whose = place.who
                                        if (place.shared && whose != null && place.name != null) {
                                            item("Use as picture for ${place.name}") { app.setPicture(whose, at) }
                                        } else if (!place.shared && !place.category) {
                                            item("Use as picture for…") { picturing = at }
                                        }
                                    }
                                    item("Share with…") { sharing = f }
                                    item("Move to…") { moving = at }
                                    item("Rename") { renaming = f }
                                    item("Delete") { deleting = f }
                                }
                            }
                        }
                    },
                )
            }
        }
    }
    if (naming) {
        NameDialog("New folder", "", "Make", { naming = false }) {
            naming = false
            app.newFolder(it)
        }
    }
    renaming?.let { f ->
        NameDialog("Rename", f.name, "Rename", { renaming = null }) {
            renaming = null
            app.renameFile(f.name, it)
        }
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${f.name}?") },
            text = {
                Text(
                    if (app.place.shared) "It goes for ${app.place.name} too." else "It goes from all your devices.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    app.delete(f.name)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
    sharing?.let { f ->
        ShareDialog(app, f.name, { sharing = null }) { who, name, text ->
            sharing = null
            app.share(joined(app.path, f.name), who, name, text)
        }
    }
    moving?.let { from ->
        MoveDialog(app, from, { moving = null }) { folder ->
            moving = null
            app.moveTo(from, folder)
        }
    }
}

/** A file's small picture where the phone holds one, or else what kind of thing it is. */
@Composable
fun FileIcon(app: AppModel, at: String, f: FileEntry) {
    val small by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, at, f.size, f.time) {
        value = if (f.picture || f.pdf) app.thumbnail(at, f)?.asImageBitmap() else null
    }
    val pic = small
    if (pic != null) {
        Image(
            pic,
            null,
            Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
    } else {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(
                when {
                    f.category -> Icons.Filled.Groups
                    f.who != null -> Icons.Filled.Person
                    f.folder -> Icons.Filled.Folder
                    f.picture -> Icons.Filled.Image
                    f.pdf -> Icons.Filled.PictureAsPdf
                    else -> Icons.Filled.Description
                },
                null,
            )
        }
    }
}

/** Picks a folder to move something into, going down through the folders. */
@Composable
fun MoveDialog(app: AppModel, from: String, dismiss: () -> Unit, done: (String) -> Unit) {
    val name = from.substringAfterLast('/')
    var folder by remember { mutableStateOf(from.substringBeforeLast('/', "")) }
    var inside by remember { mutableStateOf(emptyList<FileEntry>()) }
    var people by remember { mutableStateOf(false) }
    LaunchedEffect(folder) {
        try {
            val (found, category) = app.foldersIn(folder)
            inside = found.filter { val at = joined(folder, it.name); at != from && !at.startsWith("$from/") }
            people = category
        } catch (_: Exception) {
            inside = emptyList()
        }
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Move $name") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { folder = folder.substringBeforeLast('/', "") },
                        enabled = folder.isNotEmpty(),
                    ) { Icon(Icons.Filled.ArrowUpward, "Up one folder") }
                    Text(
                        if (folder.isEmpty()) "Files" else "Files › " + folder.replace("/", " › "),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    if (inside.isEmpty()) item { Text("No folders here", Modifier.padding(12.dp)) }
                    items(inside, key = { it.name }) { f ->
                        ListItem(
                            modifier = Modifier.clickable { folder = joined(folder, f.name) },
                            leadingContent = {
                                Icon(
                                    when {
                                        f.category -> Icons.Filled.Groups
                                        f.who != null -> Icons.Filled.Person
                                        else -> Icons.Filled.Folder
                                    },
                                    null,
                                )
                            },
                            headlineContent = { Text(f.name) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { done(folder) }, enabled = !people && canMove(from, folder)) { Text("Move here") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/** Asks for a name, with the one it has chosen, so that typing replaces it. */
@Composable
fun NameDialog(title: String, initial: String, button: String, dismiss: () -> Unit, done: (String) -> Unit) {
    var name by remember {
        mutableStateOf(
            androidx.compose.ui.text.input.TextFieldValue(
                initial,
                androidx.compose.ui.text.TextRange(0, initial.length),
            ),
        )
    }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { field.requestFocus() }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(title) },
                modifier = Modifier.focusRequester(field),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.text.isNotBlank()) done(name.text) }),
            )
        },
        confirmButton = { TextButton(onClick = { if (name.text.isNotBlank()) done(name.text) }) { Text(button) } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/**
 * Picks someone to share a file with, and a message if one is wanted: a
 * file shared without one is in the folder shared with them, and not in the
 * conversation.
 */
@Composable
fun ShareDialog(
    app: AppModel,
    name: String,
    dismiss: () -> Unit,
    offered: String = "",
    done: (String, String, String) -> Unit,
) {
    var people by remember { mutableStateOf(emptyList<Triple<String, String, String>>()) }
    var search by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var text by remember { mutableStateOf(offered) }
    LaunchedEffect(Unit) {
        people = try {
            app.sharable()
        } catch (_: Exception) {
            emptyList()
        }
    }
    val several = people.map { it.third }.distinct().size > 1
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Share $name") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    label = { Text("Search people") },
                )
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    val shown = people.filter { search.isBlank() || it.first.contains(search.trim(), ignoreCase = true) }
                    items(shown, key = { it.second }) { p ->
                        ListItem(
                            modifier = Modifier.selectable(selected = chosen == p, onClick = { chosen = p }),
                            leadingContent = { RadioButton(selected = chosen == p, onClick = null) },
                            headlineContent = { Text(p.first) },
                            // With more than one category, each person says where they are.
                            supportingContent = if (several) ({ Text(p.third) }) else null,
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("A message, if you like") },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { chosen?.let { done(it.second, it.first, text) } }, enabled = chosen != null) {
                Text("Share")
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

/** A picture kept on the phone, small enough to show. */
fun shrunk(file: File, most: Int = 1024): android.graphics.Bitmap? {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(file.path, bounds)
    var scale = 1
    while (bounds.outWidth / scale > most || bounds.outHeight / scale > most) scale *= 2
    return android.graphics.BitmapFactory.decodeFile(
        file.path,
        android.graphics.BitmapFactory.Options().apply { inSampleSize = scale },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleBar(title: String, actions: @Composable () -> Unit = {}) {
    TopAppBar(title = { Text(title) }, actions = { actions() })
}

@Composable
fun DevicesPage(app: AppModel, notes: SnackbarHostState) {
    app.shownInvitation?.let { InvitationDialog(it) { app.shownInvitation = null } }
    var code by remember { mutableStateOf("") }
    var admin by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Device?>(null) }
    var changingMe by remember { mutableStateOf(false) }
    if (changingMe) {
        NameDialog("Your name", app.myName, "Change", { changingMe = false }) {
            changingMe = false
            if (it.isNotBlank() && it.trim() != app.myName) app.setMe(it)
        }
    }
    renaming?.let { d ->
        NameDialog("Rename device", d.name, "Rename", { renaming = null }) {
            renaming = null
            if (it.trim() != d.name) app.renameDevice(d.key, it)
        }
    }
    Scaffold(
        topBar = {
            TitleBar("Your devices") {
                IconButton(onClick = { app.show(Screen.Settings) }) { Icon(Icons.Filled.Settings, "Settings") }
            }
        },
        bottomBar = { MainBar(app) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Person, null) },
                    headlineContent = { Text("Your name: ${app.myName}") },
                    supportingContent = {
                        Text("The name the people you invite see, on all your devices. Each of them can call you something else.")
                    },
                    trailingContent = {
                        IconButton(onClick = { changingMe = true }) { Icon(Icons.Filled.Edit, "Change your name") }
                    },
                )
            }
            item {
                Text(
                    app.copies,
                    Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (app.mine != null) item { Guardians(app) }
            items(app.devices, key = { it.key.ifEmpty { it.name } }) { d ->
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Computer, null) },
                    headlineContent = { Text(d.name) },
                    supportingContent = {
                        Column {
                            Text(d.note)
                            // It speaks a Cardinal this one cannot read; said plainly, gone once they sync.
                            d.unreadable?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (d.online) "Online" else "Offline")
                            IconButton(onClick = { renaming = d }) { Icon(Icons.Filled.Edit, "Rename ${d.name}") }
                        }
                    },
                )
            }
            item {
                Column(
                    Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Add a device", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Code shown on the new device") },
                    )
                    // The power it joins at is chosen here, by the device that types the code.
                    SwitchRow(ADD_AS_ADMIN, ADD_AS_ADMIN_WHY, admin) { admin = it }
                    Button(
                        onClick = {
                            if (code.isNotBlank()) {
                                app.addDevice(code, admin)
                                code = ""
                                admin = false
                            }
                        },
                    ) { Text("Add") }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AddPage(app: AppModel, notes: SnackbarHostState) {
    var hostsOnly by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var showingQr by remember { mutableStateOf(false) }
    val qrPlace = remember { BringIntoViewRequester() }
    val context = LocalContext.current
    LaunchedEffect(app.arrived) {
        app.arrived?.let {
            code = it
            app.tookArrived()
        }
    }
    LaunchedEffect(showingQr) {
        if (showingQr) qrPlace.bringIntoView()
    }
    val scan = rememberLauncherForActivityResult(ScanContract()) { read ->
        read.contents?.let { app.useInvitation(it) }
    }
    app.askingWhom?.let { (invitation, guarded) -> WhomDialog(app, invitation, guarded) { app.askingWhom = null } }
    Scaffold(
        topBar = { BackBar(app, "Add someone") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        Column(
            Modifier.padding(inner).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "There are no usernames here. You meet by passing an invitation.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Use an invitation", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Paste what they sent you") },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (code.isNotBlank()) {
                            app.useInvitation(code)
                            code = ""
                        }
                    },
                ) { Text("Connect") }
                OutlinedButton(
                    onClick = {
                        scan.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setPrompt("Point the camera at the QR code they are showing you")
                                .setBeepEnabled(false)
                                .setOrientationLocked(false),
                        )
                    },
                ) { Text("Scan a QR code") }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Invite someone", fontWeight = FontWeight.Bold)
            Check("Reach them through always-on devices only", hostsOnly) { hostsOnly = it }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Where they can reach this device") },
                placeholder = { Text("203.0.113.9:7171") },
                supportingText = { Text("Left empty, your always-on device answers, or this one on this network if you have none.") },
            )
            Button(onClick = { app.makeInvitation(hostsOnly, address) }) { Text("Make an invitation") }
            app.invitation?.let { made ->
                Text(made, fontFamily = FontFamily.Monospace)
                Text("Send it the way you would send a house key: whoever uses it becomes your contact.")
                Text(
                    INVITATION_LASTS,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clip = context.getSystemService(ClipboardManager::class.java)
                            clip.setPrimaryClip(ClipData.newPlainText("Invitation", made))
                        },
                    ) { Text("Copy") }
                    OutlinedButton(onClick = { showingQr = !showingQr }) { Text(qrButton(showingQr)) }
                }
                if (showingQr) QrCode(remember(made) { Qr.of(made) }, Modifier.bringIntoViewRequester(qrPlace))
            }
        }
    }
}

/** A QR code, dark on light whatever the theme, with the border scanners need. */
@Composable
fun QrCode(qr: Qr, modifier: Modifier = Modifier) {
    Canvas(modifier.size(260.dp).semantics { contentDescription = "The invitation as a QR code" }) {
        // Whole pixels a square, so that no edge blurs.
        val square = floor(size.minDimension / qr.side)
        drawRect(Color.White, size = Size(square * qr.side, square * qr.side))
        for (y in 0 until qr.width) {
            for (x in 0 until qr.width) {
                if (qr.isDark(x, y)) {
                    val at = Offset((x + Qr.QUIET) * square, (y + Qr.QUIET) * square)
                    drawRect(Color.Black, topLeft = at, size = Size(square, square))
                }
            }
        }
    }
}

@Composable
fun Setup(app: AppModel) {
    val notes = remember { SnackbarHostState() }
    LaunchedEffect(app.note) {
        app.note?.let {
            notes.showSnackbar(it)
            app.clearNote()
        }
    }
    app.shownInvitation?.let { InvitationDialog(it) { app.shownInvitation = null } }
    var name by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    Scaffold(snackbarHost = { SnackbarHost(notes) }) { inner ->
        Column(
            Modifier.padding(inner).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            when (val step = app.setup) {
                SetupStep.Start -> {
                    Text("Welcome to Cardinal", style = MaterialTheme.typography.headlineMedium)
                    Text("There is no account. Your name and your files stay on your own devices.")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("What should people call you?") },
                    )
                    Button(onClick = { app.beginSetup() }, modifier = Modifier.fillMaxWidth()) {
                        Text("This is my first device")
                    }
                    OutlinedButton(onClick = { app.nameThisDevice() }, modifier = Modifier.fillMaxWidth()) {
                        Text("I already use Cardinal on another device")
                    }
                    TextButton(onClick = { app.lostDevices() }, modifier = Modifier.fillMaxWidth()) {
                        Text(LOST)
                    }
                }
                SetupStep.Recover, is SetupStep.Reading, is SetupStep.NewWords, is SetupStep.PairAgain ->
                    RecoverySteps(app, step)
                is SetupStep.Words -> {
                    Text("Write these 24 words down", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "They are the only way back in if you lose all your devices, and anyone " +
                            "who has them can become you. They will not be shown again.",
                    )
                    step.words.chunked(2).forEachIndexed { row, pair ->
                        Row {
                            pair.forEachIndexed { col, word ->
                                Text(
                                    "${row * 2 + col + 1}. $word",
                                    Modifier.weight(1f),
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                    Button(onClick = { app.wordsWritten(step.ask) }, modifier = Modifier.fillMaxWidth()) {
                        Text("I have written them down")
                    }
                }
                is SetupStep.Check -> {
                    Text("Check your words", style = MaterialTheme.typography.headlineMedium)
                    OutlinedTextField(
                        value = first,
                        onValueChange = { first = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Word number ${step.ask[0] + 1}") },
                    )
                    OutlinedTextField(
                        value = second,
                        onValueChange = { second = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Word number ${step.ask[1] + 1}") },
                    )
                    Button(
                        onClick = { app.finishSetup(name, first, second) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Finish") }
                }
                is SetupStep.NameDevice -> {
                    var device by remember(step) { mutableStateOf(step.offered) }
                    Text("Add this device", style = MaterialTheme.typography.headlineMedium)
                    OutlinedTextField(
                        value = device,
                        onValueChange = { device = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("What should your devices call this one?") },
                        singleLine = true,
                    )
                    Button(onClick = { app.joinDevices(device) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Show the code")
                    }
                }
                is SetupStep.Pairing -> {
                    Text("Add this device", style = MaterialTheme.typography.headlineMedium)
                    if (step.code.isNotEmpty()) {
                        Text("On a device you already use, go to Your devices and type this code.")
                        Text(
                            step.code,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    // The power the typing device chose, before this one joins.
                    step.said?.let { Text(it, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}


