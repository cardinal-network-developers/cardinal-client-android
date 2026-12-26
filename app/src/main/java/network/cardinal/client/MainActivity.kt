package network.cardinal.client

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import network.cardinal.client.look.Stage
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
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
import androidx.compose.ui.semantics.liveRegion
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
    /**
     * "On while Cardinal is open" is on while this is shown (`"window": true`),
     * and what `watch` tells as it happens is heard here.
     */
    private val shown by lazy { WindowOpen(CardinalService.socketPath(this), model::heard) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash, in the window's own colour, until the first frame.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val asks = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) asks += Manifest.permission.POST_NOTIFICATIONS
        val missing = asks.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty() && !Trial.ON) requestPermissions(missing.toTypedArray(), 1)
        setContent {
            Theme {
                Surface(Modifier.fillMaxSize()) {
                    Root(model)
                }
            }
            // A call shows over the lock screen, and nothing else does.
            // While a ring's call is still being looked up there is none to
            // show yet: taken back then, the screen would stay dark.
            LaunchedEffect(model.callName, model.away, model.ringComing) {
                if (model.callName != null) overLock(true)
                else if (model.away == null && !model.ringComing) overLock(false)
            }
            LaunchedEffect(model.goBackTo) {
                model.goBackTo?.let {
                    model.wentBack()
                    goBack(it)
                }
            }
            LaunchedEffect(model.toOpen) {
                model.toOpen?.let {
                    show(it)
                    model.opened()
                }
            }
        }
        // back from another app, to pages that wait for their answer: the
        // phone may have stopped this one meanwhile
        if ((savedInstanceState == null || !Stage.made) && Stage.waits(this) && model.screen is Screen.People) model.show(Screen.Apps)
        if (savedInstanceState == null) opened(intent)
        ContextCompat.registerReceiver(
            this, screenOff, android.content.IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onDestroy() {
        unregisterReceiver(screenOff)
        super.onDestroy()
    }

    /** Between onResume and onPause. */
    private var resumed = false

    /**
     * The screen going off ends looking at once. Android may pause the
     * window only later, or not at all where no lock screen comes: a message
     * that comes meanwhile is told of and left unread.
     */
    private val screenOff = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) model.looking = false
        }
    }

    /**
     * The window still resumed with the screen on again, looking starts with
     * the person's touch: the screen may have come on for a notification,
     * with nobody there.
     */
    override fun onUserInteraction() {
        super.onUserInteraction()
        if (resumed && !model.looking && Notices.screenOn(this)) {
            model.looking = true
            model.refresh()
        }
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
        model.keepDrafts()
        // Gone from the screen: whoever brought this window up no longer did.
        // Not where it is only drawn anew, as when the phone is turned.
        if (!isChangingConfigurations) model.broughtBy = null
        if (model.callName == null && !model.ringComing) overLock(false)
        super.onStop()
    }

    /** Opens a file in the app this phone opens such files with. */
    private fun show(file: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(this, CardinalDocuments.filesAuthority(this), file)
        val type = android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase()) ?: "application/octet-stream"
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(view)
        } catch (_: android.content.ActivityNotFoundException) {
            model.say("No app on this phone opens ${file.name}")
        }
    }

    /** Back to the app that asked, as its icon would open it. One that has none is not gone back to. */
    private fun goBack(pkg: String) {
        if (!resumed) return
        val back = packageManager.getLaunchIntentForPackage(pkg) ?: return
        runCatching { startActivity(back) }
    }

    private fun overLock(shown: Boolean) {
        setShowWhenLocked(shown)
        // A `window-stays-dark` file in the app's folder makes this phone one
        // whose window does not turn the screen on, for a test of what does then.
        setTurnScreenOn(shown && !File(filesDir, "window-stays-dark").exists())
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
        // The app that brought this window up, as Android names it: the one
        // to go back to once its question is answered, and no other (goBack).
        model.broughtBy = referrer?.takeIf { it.scheme == "android-app" }?.host
        when (intent?.action) {
            Notices.OPEN_CHATS -> model.show(Screen.People)
            OPEN_SPACE -> {
                handedLooks(this, intent)
                intent.getStringExtra(SPACE)?.let { model.openSpace(it, "It opens here as soon as it is found.", from = null) } ?: model.show(Screen.Apps)
            }
            CardinalService.RING -> {
                overLock(true)
                model.ringHere()
            }
            CardinalService.ANSWER -> {
                overLock(true)
                model.answer()
            }
            Notices.OPEN, Notices.CALL_BACK -> {
                val id = intent.getStringExtra(Notices.CONVERSATION)?.let(ConversationId::ofKey) ?: return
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
                if (theirs.size < uris.size) model.say("Cardinal Contact shares only what the app sharing it may hand over")
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                // what an AI answered, which goes to the pages it is of
                if (uris.isEmpty() && "[cardinal:" in text) {
                    model.show(Screen.Apps)
                    Stage.of(this).sent(text)
                    return
                }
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

    /** Leaving the app on a video call: the call goes on in a small window. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (model.callName != null && model.callState == "live" && model.videoShowing && !model.callAside) {
            runCatching {
                enterPictureInPictureMode(
                    android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(9, 16)).build(),
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(inPip: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(inPip, newConfig)
        model.pip = inPip
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        // Resumed as the screen comes on for a notification, nobody is
        // looking yet: the person's touch says they are (onUserInteraction).
        model.looking = Notices.screenOn(this) && !Notices.litForNotice()
        model.refresh()
    }

    override fun onPause() {
        resumed = false
        model.looking = false
        super.onPause()
    }
}

/** My bubble's colour and its text: the accent and its on-accent role. */
val LocalMine = androidx.compose.runtime.staticCompositionLocalOf { Color(0xFF6750A4) to Color.White }

/**
 * The phone's own colours where it has them (dynamic colour), so this looks
 * at home; elsewhere a scheme from Cardinal red. Red is never my bubble, as
 * red reads as an error: without dynamic colour my bubble is the secondary.
 */
@Composable
fun Theme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dynamic = Build.VERSION.SDK_INT >= 31
    val colors = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        dark -> CARDINAL_DARK
        else -> CARDINAL_LIGHT
    }
    val mine = if (dynamic) colors.primary to colors.onPrimary else colors.secondary to colors.onSecondary
    androidx.compose.runtime.CompositionLocalProvider(LocalMine provides mine) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

/** From the Cardinal red seed (#B3261E), for phones without dynamic colour. */
val CARDINAL_LIGHT = lightColorScheme(
    primary = Color(0xFFA23C33), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5), onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF775651), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD5), onSecondaryContainer = Color(0xFF2C1512),
    tertiary = Color(0xFF705C2E), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFCDFA6), onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFFFF8F7), onBackground = Color(0xFF231918),
    surface = Color(0xFFFFF8F7), onSurface = Color(0xFF231918),
    surfaceVariant = Color(0xFFF5DDDA), onSurfaceVariant = Color(0xFF534341),
    outline = Color(0xFF857371), outlineVariant = Color(0xFFD8C2BE),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF0EE),
    surfaceContainer = Color(0xFFFCEAE7), surfaceContainerHigh = Color(0xFFF6E4E2),
    surfaceContainerHighest = Color(0xFFF1DEDC),
)

val CARDINAL_DARK = darkColorScheme(
    primary = Color(0xFFFFB4AA), onPrimary = Color(0xFF690003),
    primaryContainer = Color(0xFF82261E), onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFE7BDB6), onSecondary = Color(0xFF442925),
    secondaryContainer = Color(0xFF5D3F3B), onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFFDFC38C), onTertiary = Color(0xFF3E2E04),
    tertiaryContainer = Color(0xFF574419), onTertiaryContainer = Color(0xFFFCDFA6),
    background = Color(0xFF1A1110), onBackground = Color(0xFFF1DEDC),
    surface = Color(0xFF1A1110), onSurface = Color(0xFFF1DEDC),
    surfaceVariant = Color(0xFF534341), onSurfaceVariant = Color(0xFFD8C2BE),
    outline = Color(0xFFA08C89), outlineVariant = Color(0xFF534341),
    surfaceContainerLowest = Color(0xFF140C0B), surfaceContainerLow = Color(0xFF231918),
    surfaceContainer = Color(0xFF271D1C), surfaceContainerHigh = Color(0xFF322826),
    surfaceContainerHighest = Color(0xFF3D3231),
)

@Composable
fun Root(app: AppModel) {
    // Where Chats is scrolled to: here, so that it is the same place after a
    // conversation, or a call over everything.
    val chats = rememberLazyListState()
    val places = rememberSaveableStateHolder()
    val away = app.away
    val refused = app.refused
    when {
        refused != null -> RefusedPage(app, refused)
        away != null -> Centered(away)
        app.removedHere && !app.needsSetup -> RemovedPage(app)
        Trial.ON && app.needsSetup -> Centered(GETTING_READY)
        app.needsSetup -> Setup(app)
        app.callName != null && !app.callAside -> CallPage(app)
        // What a page keeps is kept too while the service is still starting.
        else -> places.SaveableStateProvider("pages") { Pages(app, chats, places) }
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
    app.callName ?: return
    // A group call that rings is headed by who is calling, where the service says.
    val name = app.ring?.heading ?: app.callName ?: return
    val ring = app.ring
    val picture = if (ring?.caller != null) ring.callerPicture else app.callPicture
    // Back steps aside to the conversation, with the "On a call" strip; the call goes on.
    BackHandler { app.stepAside() }
    // A group call with video: its faces (`basics/video.md#groups`).
    CallSheets(app)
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
    // Out of the app, a video call goes on in a small window: their picture alone.
    LaunchedEffect(theirs != null) { app.videoShowing = theirs != null }
    if (app.pip) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            theirs?.let { Image(it, "Their camera", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                ?: Text(name, Modifier.align(Alignment.Center), color = Color.White)
        }
        return
    }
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
                // Nothing of theirs is sent here, or shown, until this
                // person says so: the page asks once their camera is on,
                // or, of a service that does not say, whenever the call
                // can carry it.
                val line = if (picture == null && video != null) app.videoLine() else null
                if (picture == null && wide) {
                    // On its side the screen is short: who the call is with on
                    // the left, the buttons, with their words, on the right.
                    Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(name.take(1).uppercase(), 96, picture, seed = app.callConversation?.id)
                            Spacer(Modifier.height(12.dp))
                            CallTitle(app, name, big = false)
                            RingLines(app)
                            if (line != null) {
                                Spacer(Modifier.height(12.dp))
                                ShowVideoLine(line, app)
                            }
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CallButtons(app, video)
                        }
                    }
                } else if (picture == null) {
                    Spacer(Modifier.weight(1f))
                    Avatar(name.take(1).uppercase(), 128, picture, seed = app.callConversation?.id)
                    Spacer(Modifier.height(22.dp))
                    CallTitle(app, name, big = true)
                    RingLines(app)
                    if (line != null) {
                        Spacer(Modifier.height(16.dp))
                        ShowVideoLine(line, app)
                    }
                    Spacer(Modifier.weight(1f))
                    CallButtons(app, video)
                    Spacer(Modifier.height(24.dp))
                } else {
                    Spacer(Modifier.weight(1f))
                    // Over the picture, one compact row at the bottom, dark
                    // with light words so that it reads; on its side it fades.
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
    Text(
        name,
        style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
    )
    Text(
        // Announced when the call's state changes, not with each second.
        modifier = Modifier.semantics {
            liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
            contentDescription = when (app.callState) {
                "ringing" -> "Ringing"
                "live" -> "On the call"
                "" -> "Call ended"
                else -> "Calling"
            }
        },
        text = (app.ring?.takeIf { app.callState == "ringing" }?.let { ringLines(it).first() } ?: callLine(app.callState, app.callSeconds)) +
            (app.callPeople?.takeIf { app.callState == "live" }?.let { " · " + pluralStringResource(R.plurals.on_the_call, it, it) } ?: ""),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    app.cameraTrouble?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

/**
 * Under the name of a group call that rings: who is calling, who else is
 * in it, who looks after it, and that answering adds this person to it,
 * with the question about their always-on device where the service asks.
 */
@Composable
internal fun RingLines(app: AppModel) {
    val r = app.ring ?: return
    Spacer(Modifier.height(8.dp))
    for (line in ringLines(r).drop(1)) {
        Text(
            line,
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** Turns the camera on, asking for it first where it is not yet allowed, or off. */
@Composable
internal fun cameraToggle(app: AppModel): () -> Unit {
    val context = LocalContext.current
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) app.setCamera(true) else app.cameraFailed("Cardinal Contact may not use the camera, so they cannot see you.")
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

/**
 * The call's buttons, one style for every call: round icons with their
 * words under them, Mute · Camera · Speaker · End call, the end in red and
 * set apart; ringing, Decline and Answer. Above them, Shared files and the
 * conversation, which the call steps aside to.
 */
@Composable
private fun CallButtons(app: AppModel, video: CallVideo?) {
    val ringing = app.callState == "ringing"
    val live = app.callState == "live"
    val toggleCamera = cameraToggle(app)
    // Whose folder the call's files are: the person's, or the group's.
    val who = app.callGroup?.let(ConversationId::of) ?: app.callWho?.let(ConversationId::with)
    // At very large text the words alone fit; they shrink to one line, never wrap.
    val roomy = androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.5f
    if (ringing && ringAnswers(app.ring).size > 1) {
        // Answering joins a group, and the service asks about the
        // always-on device first: its two answers, and Decline.
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((words, reach) in ringAnswers(app.ring)) {
                Button(onClick = { app.answerRing(reach) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(words) }
            }
            OutlinedButton(
                onClick = { app.endCall() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Decline") }
        }
        return
    }
    if (live) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            if (who != null) {
                OutlinedButton(onClick = { app.openShared(who, fromCall = true) }, modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp)) {
                    if (roomy) {
                        Icon(Icons.Filled.FolderShared, null)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text("Shared files", style = capped(MaterialTheme.typography.labelLarge, 1.5f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(onClick = { app.stepAside() }, modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp)) {
                if (roomy) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null)
                    Spacer(Modifier.size(8.dp))
                }
                Text("Messages", style = capped(MaterialTheme.typography.labelLarge, 1.5f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        // Add people between two; the group's people on a group call.
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { openCallPeople(app) }, modifier = Modifier.heightIn(min = 48.dp)) {
            if (roomy) {
                Icon(if (app.callInGroup) Icons.Filled.Group else Icons.Filled.PersonAdd, null)
                Spacer(Modifier.size(8.dp))
            }
            Text(callPeopleWords(app), style = capped(MaterialTheme.typography.labelLarge, 1.5f), maxLines = 1)
        }
        Spacer(Modifier.height(24.dp))
    }
    // Answer takes voice alone, a ring with video too: their video comes
    // only once this person says Show video; their camera stays off.
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
    ) {
        val each = Modifier.weight(1f)
        if (ringing) {
            LabelledButton(Icons.Filled.CallEnd, "Decline", each, danger = true) { app.endCall() }
            LabelledButton(Icons.Filled.Call, "Answer", each, primary = true) { app.answerRing(null) }
            return@Row
        }
        if (live) {
            LabelledSwitch(CallSwitch.MUTE, app.muted, each) { app.toggleMute() }
            // Always there: a call that cannot carry video says so, greyed.
            LabelledSwitch(CallSwitch.CAMERA, app.cameraOn, each, enabled = video != null, why = VOICE_ONLY, onClick = toggleCamera)
        }
        LabelledSwitch(CallSwitch.SPEAKER, app.speaker, each) { app.toggleSpeaker() }
        Spacer(Modifier.width(8.dp))
        LabelledButton(Icons.Filled.CallEnd, if (app.callInGroup) "Leave call" else "End call", each, danger = true) { app.endCall() }
    }
}

/**
 * A call control's words grow with the phone's text size up to `most` times,
 * then stay: at the largest sizes they shrink to fit one line under their
 * button rather than wrap or lose the words.
 */
@Composable
private fun capped(style: androidx.compose.ui.text.TextStyle, most: Float = 1.3f): androidx.compose.ui.text.TextStyle {
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    if (scale <= most) return style
    return style.copy(fontSize = style.fontSize * (most / scale))
}

/** Why Camera is greyed on a call that cannot carry video. */
const val VOICE_ONLY = "This call is voice only"

/** Mute, Camera or Speaker, as [CallSwitch] says. */
@Composable
private fun LabelledSwitch(
    s: CallSwitch,
    on: Boolean,
    modifier: Modifier,
    enabled: Boolean = true,
    why: String? = null,
    onClick: () -> Unit,
) = LabelledButton(s.icon(on), s.word, modifier, on = on, enabled = enabled, why = why, onClick = onClick)

/**
 * A round call button, 64 dp, with its words under it on one line; the
 * state shown by icon and words. Greyed, it says why to a screen reader.
 */
@Composable
private fun LabelledButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    words: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    primary: Boolean = false,
    on: Boolean? = null,
    enabled: Boolean = true,
    why: String? = null,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val (bg, fg) = when {
        !enabled -> c.onSurface.copy(alpha = 0.12f) to c.onSurface.copy(alpha = 0.38f)
        danger -> c.error to c.onError
        primary -> c.primary to c.onPrimary
        on == true -> c.inverseSurface to c.inverseOnSurface
        else -> c.secondaryContainer to c.onSecondaryContainer
    }
    Column(
        modifier.widthIn(min = 64.dp).clickable(enabled = enabled, role = if (on == null) Role.Button else Role.Switch, onClick = onClick)
            // One thing to a screen reader: the name, and whether it is on.
            .clearAndSetSemantics {
                contentDescription = words
                on?.let { toggleableState = androidx.compose.ui.state.ToggleableState(it) }
                if (!enabled && why != null) stateDescription = why
            }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            words,
            style = capped(MaterialTheme.typography.labelMedium),
            color = if (enabled) Color.Unspecified else c.onSurfaceVariant,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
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

/** Chats is one page, alone or beside another. */
private const val CHATS = "chats"

@Composable
fun Pages(app: AppModel, chats: LazyListState, places: SaveableStateHolder) {
    // Settings, one of its parts, Devices and Details are where they were
    // scrolled to when Back leads to them again, and at their top when they
    // are opened anew.
    var held by rememberSaveable { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(app.screen) {
        val way = app.wayBack().map { it.toString() }
        (held - way.toSet()).forEach(places::removeState)
        held = way
    }
    val keptPage: @Composable (Screen, @Composable () -> Unit) -> Unit = { at, page ->
        places.SaveableStateProvider(at.toString()) { page() }
    }
    BackHandler(enabled = app.screen !is Screen.People && !Trial.ON) { app.back() }
    val notes = remember { SnackbarHostState() }
    LaunchedEffect(app.note) {
        app.note?.let {
            notes.showSnackbar(it)
            app.clearNote()
        }
    }
    val name = app.callName
    val asking = false
    Column(Modifier.fillMaxSize()) {
        // A call stepped aside for the rest of the app is one tap away.
        if (name != null) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding()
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
            // From 840 dp wide (a tablet, or a phone on its side), Chats
            // stays on the left, beside the rail, and the conversation, its
            // Details or Connection open on the right.
            val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= TWO_PANES_DP
            val s = app.screen
            if (wide && (s is Screen.People || s is Screen.Chat || s is Screen.About || s is Screen.Connection)) {
                val listNotes = remember { SnackbarHostState() }
                val chosen = (s as? Screen.Chat)?.id ?: (s as? Screen.About)?.id ?: (s as? Screen.Connection)?.id
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(CHATS_PANE_DP.dp).fillMaxHeight()) { Tabs(app) { places.SaveableStateProvider(CHATS) { ChatsPage(app, listNotes, chats, chosen) } } }
                    androidx.compose.material3.VerticalDivider()
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        when (s) {
                            is Screen.Chat -> ChatPage(app, s.id, notes)
                            is Screen.About -> keptPage(s) { DetailsPage(app, s.id, notes) }
                            is Screen.Connection -> ConnectionPage(app, s.id, notes)
                            else -> NoChatChosen()
                        }
                    }
                }
            } else when (s) {
                Screen.People -> Tabs(app) { places.SaveableStateProvider(CHATS) { ChatsPage(app, notes, chats) } }
                is Screen.Chat -> ChatPage(app, s.id, notes)
                is Screen.About -> keptPage(s) { DetailsPage(app, s.id, notes) }
                is Screen.Connection -> ConnectionPage(app, s.id, notes)
                Screen.Files -> Tabs(app) { FilesPage(app, notes) }
                is AppsPlace -> AppsPage(app, s, notes, strip = name != null, keptPage)
                Screen.Devices -> keptPage(s) { DevicesPage(app, notes) }
                is Screen.HelpBack -> HelpBackPage(app, s.id, notes)
                is Screen.Keeping -> KeepingPage(app, s.id, notes)
                is Screen.Add -> if (s.invite) InvitePage(app, notes) else UseInvitationPage(app, notes)
                Screen.Settings -> keptPage(s) { SettingsPage(app, notes) }
                is Screen.Part -> keptPage(s) { SettingsPartPage(app, s.part, notes) }
                is AllowedPage -> keptPage(s) { AllowedScreen(app, s, notes) }
                Screen.Review -> ReviewPage(app, notes)
                Screen.ReachPeople -> ReachPeoplePage(app, notes)
                Screen.OtherDevices -> OtherDevicesPage(app, notes)
                Screen.Seen -> PeopleSeenPage(app, notes)
            }
        }
    }
    if (app.askSleep) SleepQuestion(app)
    NamesSheet(app)
    // A program waits on its question, the oldest first.
    app.appQuestions.firstOrNull()?.let { AppQuestionDialog(app, it) }
    app.leavingSpace?.let { LeaveSpaceQuestion(app, it) }
    app.renaming?.let { RenameDialog(app, it) }
    app.whoIsIn?.let { WhoIsInDialog(it) { app.whoIsIn = null } }
    app.erasing?.let { EraseDialog(app, it) }
    app.meantFor?.let { m ->
        AlertDialog(
            onDismissRequest = { app.meantForSeen(useTheirs = false) },
            text = { Text(meantForLine(m)) },
            confirmButton = { TextButton(onClick = { app.meantForSeen(useTheirs = false) }) { Text(KEEP_MEANT_NAME) } },
            dismissButton = { TextButton(onClick = { app.meantForSeen(useTheirs = true) }) { Text(useTheirName(m)) } },
        )
    }
}

/** From this width Chats and a conversation sit side by side. */
const val TWO_PANES_DP = 840
const val CHATS_PANE_DP = 440

/** The right-hand pane before a chat is chosen. */
@Composable
private fun NoChatChosen() {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.AutoMirrored.Filled.Chat, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text("Choose a chat", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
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

/** Once, when there is someone who can call, where Android would hold Cardinal back while the phone sleeps. */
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


/** A setting that is on or off: its words, what it means, and the switch. */
@Composable
fun SwitchRow(words: String, why: String, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange)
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
 * The group changes a device the person lost made, which stand (D84, D334):
 * each with what undo does, and an Undo where it can; OK clears exactly
 * those shown.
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
            TextButton(onClick = { app.keptSeen(kept) }) { Text(KEPT_SEEN) }
        }
    }
}

/**
 * Whom a device the person lost added to their groups, who stay (D338):
 * each with Take them out, asked first, where this person may; OK clears
 * exactly those shown.
 */
@Composable
fun KeptMembersCard(app: AppModel, kept: List<KeptMember>) {
    var asking by remember { mutableStateOf<KeptMember?>(null) }
    asking?.let { m ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(takeOutTitle(m.member, m.group)) },
            text = { Text(takeOutSays(m.member, m.group)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    app.takeOutOfGroup(ConversationId.of(m.space), m.group, m.member, m.who)
                }) { Text(TAKE_OUT) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
        )
    }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in kept) {
                Text(keptMemberLine(m))
                if (m.mine) OutlinedButton(onClick = { asking = m }) { Text(TAKE_THEM_OUT) }
            }
            TextButton(onClick = { app.keptMembersSeen(kept) }) { Text(KEPT_SEEN) }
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
    var choices by remember(device.key) { mutableStateOf(emptyMap<ConversationId, Boolean>()) }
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
fun Avatar(initial: String, size: Int = 48, picture: String? = null, seed: Id? = null, group: Boolean = false) {
    val shown by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, picture) {
        value = picture?.let { p ->
            withContext(Dispatchers.IO) { File(p).takeIf { it.isFile }?.let { shrunk(it, 512)?.asImageBitmap() } }
        }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.size(size.dp).semantics { }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().clip(CircleShape)
                .background(seed?.let { avatarColour(it) } ?: MaterialTheme.colorScheme.secondaryContainer),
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
                // In dp, not sp: the initial fits its circle at any text size.
                Text(
                    initial,
                    fontWeight = FontWeight.Bold,
                    color = if (seed != null) AVATAR_TEXT else MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = with(density) { (size * 0.42f).dp.toSp() },
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
        if (group) {
            Box(
                Modifier.align(Alignment.BottomEnd).size((size * 0.38f).dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface).padding(1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Groups, null, Modifier.fillMaxSize(), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The 8 avatar colours every client uses, and the dark text on them. */
val AVATAR_COLOURS = listOf(0xFF83B6EC, 0xFF7AD9F1, 0xFF8DE6B1, 0xFFF8E359, 0xFFFFCB62, 0xFFF78773, 0xFFE973AB, 0xFFCB9361)
val AVATAR_TEXT = Color(0xFF1E1E1E)

/** Which of the 8: the first 4 bytes of the id, big-endian, mod 8. */
fun avatarIndex(id: Id): Int {
    var n = 0L
    for (b in id.bytes.take(4)) n = (n shl 8) or (b.toLong() and 0xff)
    return (n % 8).toInt()
}

fun avatarColour(id: Id) = Color(AVATAR_COLOURS[avatarIndex(id)])

@Composable
fun Badge(count: Int) {
    val said = pluralStringResource(R.plurals.unread, count, count)
    Box(
        Modifier.heightIn(min = 24.dp).widthIn(min = 24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 6.dp)
            .clearAndSetSemantics { contentDescription = said },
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            }
        },
        navigationIcon = { BackButton(app) },
        actions = { actions() },
    )
}

@Composable
fun BackButton(app: AppModel) {
    IconButton(onClick = { app.back() }) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
    }
}

/**
 * Under a group's name, quietly, in the service's terms: that it ended here
 * and why, or who moved it on and what that changed, with OK once seen;
 * changes of this person's that did not take; what was not carried and
 * cannot be sent again; and what was not carried, with Send again.
 */
@Composable
fun GroupMoves(app: AppModel, group: Person) {
    val quiet = MaterialTheme.typography.bodySmall
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val moved = movedLine(group.name, group.moves)
    // A hand-on another of the person's devices made is kept by their Yes; any other move is only seen.
    // The Yes names the moves drawn here, and only those.
    val asked = movesShown(group.moves)
    var notYou by remember(group.id) { mutableStateOf(false) }
    if (notYou) {
        AlertDialog(
            onDismissRequest = { notYou = false },
            title = { Text(notYouTitle(group.moves.moved?.device)) },
            text = { Text(NOT_YOU_SAYS) },
            confirmButton = {
                TextButton(onClick = {
                    notYou = false
                    app.show(Screen.Devices)
                }) { Text(TO_YOUR_DEVICES) }
            },
            dismissButton = { TextButton(onClick = { notYou = false }) { Text("Cancel") } },
        )
    }
    for (line in quietLines(group.name, group.moves)) {
        val fell = group.moves.fell.firstOrNull { it.line == line }
        val answers: @Composable () -> Unit = {
            when {
                line == moved && asked.isNotEmpty() -> {
                    TextButton(onClick = { app.confirmMove(group.id, asked) }) { Text(YES) }
                    TextButton(onClick = { notYou = true }) { Text(NO) }
                }
                line == moved -> TextButton(onClick = { app.movedSeen(group.id) }) { Text(MOVED_SEEN) }
                fell?.waits == true -> TextButton(onClick = { app.show(Screen.Review) }) { Text(TO_THE_REVIEW) }
                fell?.handedTo != null ->
                    TextButton(onClick = { app.confirmMove(group.id, listOf(group.id.id to fell.handedTo)) }) { Text(YES) }
            }
        }
        Row(Modifier.padding(horizontal = 18.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(line, Modifier.weight(1f), style = quiet, color = dim)
            answers()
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
fun Choice(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, enabled, Role.RadioButton, onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Spacer(Modifier.size(12.dp))
        Text(label)
    }
}

@Composable
fun Check(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(checked, enabled, Role.Checkbox, onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.size(12.dp))
        Text(label)
    }
}



/**
 * What this person may do about one member of a group: take them out of
 * it, or change their role, each asked first, saying what it does.
 */
@Composable
fun MemberMenu(app: AppModel, group: Person, m: Member, out: Boolean, roles: List<String>, admin: Boolean = false, handOn: Boolean = false) {
    val asked = group.trust.askedTakeOn.any { it.first == m.id }
    var open by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<String?>(null) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "What to do about ${m.name}") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (admin) {
                DropdownMenuItem(text = { Text("$MAKE_ADMIN…") }, onClick = {
                    open = false
                    asking = "admin"
                })
            }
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
            if (handOn) {
                DropdownMenuItem(text = { Text(if (asked) WITHDRAW_ASK_ITEM else HAND_ON_ITEM) }, onClick = {
                    open = false
                    if (asked) app.handOn(group.id, m.id, ask = false) else asking = "hand on"
                })
            }
        }
    }
    when (asking) {
        "hand on" -> AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(handOnTitle(group.name, m.name)) },
            text = { Text(handOnSays(group.name, m.name)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    app.handOn(group.id, m.id, ask = true)
                }) { Text(ASK) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
        )
        "admin" -> AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(makeAdminTitle(m.name)) },
            text = { Text(makeAdminSays(m.name, group.name)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    app.changeRole(group.id, group.name, m.name, "admin", m.id)
                }) { Text(MAKE_ADMIN) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("Cancel") } },
        )
        "out" -> AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(takeOutTitle(m.name, group.name)) },
            text = { Text(takeOutSays(m.name, group.name) + " " + replacesLine(group.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = null
                        app.takeOutOfGroup(group.id, group.name, m.name, m.id)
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
                                LOWER_ROLE_SAYS + " " + replacesLine(group.name),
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
                            app.changeRole(group.id, group.name, m.name, picked, m.id)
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
    /** How many must be picked at least. */
    least: Int = 1,
    /** Said above the people, where there is no name to give. */
    says: String? = null,
    /**
     * Where people are added to a group: what it is called, for the note on
     * every add (D241, D254), and whether it is new.
     */
    adding: Pair<String, Boolean>? = null,
    /**
     * A new group, where the person has an always-on device: they are asked
     * whether to share it, as the group is made (D166, D182, D280); no
     * answer is a no. Their answer, before [onDone].
     */
    askShare: ((Boolean) -> Unit)? = null,
    /** Its page opens it again where Android took the app away: with what was typed and picked. */
    stays: Boolean = false,
) {
    var name by if (stays) rememberTyped(key = "picked name") else remember { mutableStateOf("") }
    var chosen by if (stays) rememberSaveable(stateSaver = pickedSaver, key = "picked") { mutableStateOf(setOf()) } else remember { mutableStateOf(setOf<String>()) }
    var share by if (stays) rememberSaveable(key = "picked share") { mutableStateOf(false) } else remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                says?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                adding?.let { (space, new) ->
                    val group = if (new) name.trim().ifEmpty { "the group" } else space
                    Text(
                        historyNote(people.map { it.name }.filter { it in chosen }, group, new),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (askShare != null) {
                    Spacer(Modifier.size(8.dp))
                    Check(SHARE_HERE, share) { share = it }
                    Text(
                        shareWithNewGroup(name.trim().ifEmpty { "this group" }),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = chosen.size >= least && (!named || name.isNotBlank()),
                onClick = {
                    onCancel()
                    askShare?.invoke(share)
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
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<FileEntry?>(null) }
    var sharing by remember { mutableStateOf<FileEntry?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    var savingAs by remember { mutableStateOf<String?>(null) }
    var versionsOf by remember { mutableStateOf<FileEntry?>(null) }
    var more by remember { mutableStateOf(false) }
    var deletedShown by remember { mutableStateOf(false) }
    // One of this person's own pictures, as whose picture is asked.
    var picturing by remember { mutableStateOf<String?>(null) }
    picturing?.let { at ->
        val people = app.people.filter { !it.isGroup }
        PickPeople(app, "Use as picture for…", "Use", named = false, one = true, people,
            onDone = { _, chosen ->
                picturing = null
                chosen.firstOrNull()?.let { n -> people.firstOrNull { it.name == n }?.let { app.setPicture(it.id.id, at) } }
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
        val with = app.place.conversation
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
            Box {
                IconButton(onClick = { more = true }) { Icon(Icons.Filled.MoreVert, "More") }
                DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                    DropdownMenuItem(text = { Text("Recently deleted") }, onClick = {
                        more = false
                        deletedShown = true
                    })
                }
            }
        }
    }
    val shown = shownFiles(app.files, app.sort, search)
    Scaffold(
        topBar = {
            if (app.path.isEmpty()) TitleBar("Files", actions) else BackBar(app, title, line, actions)
        },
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
                val movable = !f.category && f.who == null && f.group == null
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
                                    if (offersVersions(f, app.place)) item("Versions…") { versionsOf = f }
                                    item("Share with…") { sharing = f }
                                    item("Move to…") { moving = at }
                                    item("Rename") { renaming = f.name }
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
        NameDialog("Rename", f, "Rename", { renaming = null }) {
            renaming = null
            app.renameFile(f, it)
        }
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${f.name}?") },
            text = {
                Text(
                    app.place.with?.let { "It goes for $it too." } ?: "It goes from all your devices.",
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
    versionsOf?.let { f ->
        val chat = app.place.conversation.takeIf { app.place.shared }
        VersionsDialog(app, joined(app.path, f.name), f.name, chat) { versionsOf = null }
    }
    if (deletedShown) {
        DeletedDialog(app, app.path) { deletedShown = false }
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
                    f.category || f.group != null -> Icons.Filled.Groups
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
                                        f.category || f.group != null -> Icons.Filled.Groups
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
    var name by rememberTypedOver { initial }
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
    done: (Id, String, String) -> Unit,
) {
    var people by remember { mutableStateOf(emptyList<Triple<String, Id, String>>()) }
    var search by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf<Triple<String, Id, String>?>(null) }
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
    if (!mayOpen(bounds.outWidth, bounds.outHeight)) return null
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

/** An answer to a question in a dialog, with what follows from it under it. */
@Composable
private fun Answer(words: String, says: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(words, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(says, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** What a removal asks and says, over whichever page began it: what it leaves, the recovery words where only they do, and what became of it. */
@Composable
fun RemovalDialogs(app: AppModel) {
    app.removalAsked?.let { asked ->
        val d = asked.device
        val dismiss = { app.removalAsked = null }
        val goes = { gone: Gone -> { app.removalAsked = null; app.removeDevice(d, gone); Unit } }
        // Two pages, each with its answers and what follows from them; none is chosen, and closing removes nothing.
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(if (asked.lost) COULD_SOMEBODY else removeDeviceTitle(d.name)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (asked.lost) {
                        Text(USED_MEANS)
                        Answer(NOBODY, NOBODY_SAYS, goes(Gone.Unused))
                        Answer(SOMEBODY, SOMEBODY_SAYS, goes(Gone.MaybeUsed))
                        for (l in asked.ifSomebody) Text(l, style = MaterialTheme.typography.bodySmall)
                    } else {
                        for (l in asked.says) Text(l)
                        Answer(REMOVE_RETIRED, RETIRED_SAYS, goes(Gone.Retired))
                        Answer(REMOVE_LOST, LOST_SAYS) { app.removalAsked = asked.copy(lost = true) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
        )
    }
    app.removing?.let { r ->
        var words by remember(r) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { app.removing = null },
            title = { Text("Your recovery words") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(r.said)
                    RecoveryWords(words, { words = it })
                }
            },
            confirmButton = { TextButton(onClick = { app.removeDevice(r.device, r.gone, words) }) { Text(REMOVE) } },
            dismissButton = { TextButton(onClick = { app.removing = null }) { Text("Cancel") } },
        )
    }
    app.removingNow?.let { (name, gone) ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(removingLine(name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(removingSays(gone))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
        )
    }
    app.removed?.let { lines ->
        AlertDialog(
            onDismissRequest = { app.removed = null },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (l in lines) Text(l)
                }
            },
            confirmButton = { TextButton(onClick = { app.removed = null }) { Text(SEEN) } },
        )
    }
}

/** Settings › Devices: this person's devices, each renamed here, and Add a device. */
@Composable
fun DevicesPage(app: AppModel, notes: SnackbarHostState) {
    var code by remember { mutableStateOf("") }
    var admin by remember { mutableStateOf(false) }
    var at by remember { mutableStateOf("") }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    app.devices.firstOrNull { it.key.toString() == renaming }?.let { d ->
        NameDialog("Rename device", d.name, "Rename", { renaming = null }) {
            renaming = null
            if (it.trim() != d.name) app.renameDevice(d.key, it)
        }
    }
    RemovalDialogs(app)
    Scaffold(
        topBar = { BackBar(app, "Your devices") },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            if (app.copies.isNotEmpty()) item {
                Text(
                    app.copies,
                    Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // How this device keeps its secrets (D147): a warning where the disk is not known to be encrypted.
            app.secrets?.let { (line, warn) ->
                item {
                    Text(
                        line,
                        Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        color = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(app.devices, key = { it.key }) { d ->
                ListItem(
                    leadingContent = { Icon(deviceIcon(d.name), null) },
                    headlineContent = { Text(d.name) },
                    supportingContent = {
                        Column {
                            Text(listOf(if (d.online) "Online" else "Offline", d.note).filter { it.isNotBlank() }.joinToString(" · "))
                            // It speaks a Cardinal this one cannot read; said plainly, gone once they sync.
                            d.unreadable?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            // It runs a version too old to sync with this one at all (D113).
                            if (d.oldSoftware) Text(OLD_SOFTWARE, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { renaming = d.key.toString() }) { Icon(Icons.Filled.Edit, "Rename ${d.name}") }
                            // Every device but this one may be removed, lost or no longer used.
                            if (d.note != THIS_DEVICE) TextButton(onClick = { app.askRemoval(d) }) { Text(REMOVE_DEVICE) }
                        }
                    },
                )
            }
            item {
                Column(
                    Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Add a device", fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                    // Why the last code added no device, as the service says it (D313's among them).
                    val trouble = app.failed[ADD_DEVICE]
                    val adding = app.pending == ADD_DEVICE
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Code shown on the new device") },
                        isError = trouble != null,
                        supportingText = trouble?.let { { Text(it, Modifier.semantics { error(it) }) } },
                        enabled = !adding,
                    )
                    // The power it joins at is chosen here, by the device that types the code.
                    SwitchRow(ADD_AS_ADMIN, ADD_AS_ADMIN_WHY, admin) { admin = it }
                    Button(
                        onClick = {
                            if (code.isNotBlank()) {
                                app.addDevice(code, admin, at)
                                code = ""
                                admin = false
                                // The address goes with that code: a new code listens elsewhere.
                                at = ""
                            }
                        },
                        enabled = code.isNotBlank() && !adding,
                    ) {
                        if (adding) {
                            CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Adding" }, strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                        }
                        Text("Add")
                    }
                    // Where the new device can be reached, for when this one cannot find it
                    // (another network, no looking on this one): out of the way, closed.
                    Expander(ADVANCED) {
                        OutlinedTextField(
                            value = at,
                            onValueChange = { at = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(ADD_AT_LABEL) },
                            placeholder = { Text(ADD_AT_EXAMPLE) },
                            supportingText = { Text(ADD_AT_WHY) },
                            singleLine = true,
                            enabled = !adding,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        )
                    }
                }
            }
        }
    }
}

/** A device's icon by its kind, as its name tells it: phone, laptop or desktop. */
fun deviceIcon(name: String) = deviceKind(name).let {
    when (it) {
        "phone" -> Icons.Filled.PhoneAndroid
        "laptop" -> Icons.Filled.Laptop
        "tablet" -> Icons.Filled.TabletAndroid
        else -> Icons.Filled.Computer
    }
}

/** What kind of device a name says it is. */
fun deviceKind(name: String): String {
    val n = name.lowercase()
    return when {
        listOf("phone", "pixel", "galaxy", "iphone", "android", "sdk_gphone", "emulator").any { it in n } -> "phone"
        listOf("tablet", "ipad", "tab ").any { it in n } -> "tablet"
        listOf("laptop", "book", "thinkpad", "xps").any { it in n } -> "laptop"
        else -> "desktop"
    }
}


/** A QR code, dark on light whatever the theme, with the border scanners need. */
@Composable
fun QrCode(qr: Qr, modifier: Modifier = Modifier, says: String = "The invitation as a QR code") {
    Canvas(modifier.size(260.dp).semantics { contentDescription = says }) {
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
    var name by rememberTyped()
    // Words of the 24, to see that they were written down.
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
                    Text("Welcome to $NAME", style = MaterialTheme.typography.headlineMedium)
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
                        Text("I already use $NAME on another device")
                    }
                    TextButton(onClick = { app.lostDevices() }, modifier = Modifier.fillMaxWidth()) {
                        Text(LOST_DEVICES)
                    }
                }
                SetupStep.Lost, SetupStep.WithWords, is SetupStep.NobodyHas -> WordsSteps(app, step)
                SetupStep.Recover, SetupStep.Sheet, is SetupStep.Reading, is SetupStep.NewWords, is SetupStep.ProveNewWords, is SetupStep.PairAgain ->
                    RecoverySteps(app, step)
                is SetupStep.Words -> {
                    Text("Write these 24 words down", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "They are the only way back in if you lose all your devices, and anyone " +
                            "who has them can become you. They will not be shown again.",
                    )
                    Text(WORDS_BRING)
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
                    // Why the words were not taken stays here, beside them, with what was typed.
                    app.failed[SETUP]?.let {
                        Text(
                            sentence(it),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
                        )
                    }
                    Button(
                        onClick = { app.finishSetup(name, first, second) },
                        enabled = app.pending != SETUP && first.isNotBlank() && second.isNotBlank(),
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
                    // Nothing asked yet: back to the start, nothing to stop.
                    BackHandler { app.leaveNaming() }
                    TextButton(onClick = { app.leaveNaming() }) { Text("Back") }
                }
                is SetupStep.Pairing -> {
                    val shows = step.code.isNotEmpty() && !step.failed
                    Text("Add this device", style = MaterialTheme.typography.headlineMedium)
                    if (shows) {
                        Text("On a device you already use, go to Your devices and type this code.")
                        Text(
                            step.code,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    // The power the typing device chose, before this one joins; or why it failed.
                    step.said?.let { Text(it, fontWeight = FontWeight.Bold) }
                    // Where this device can be reached, for a device that cannot find it: out of the way, closed.
                    if (shows) PairingAddresses(step.addrs)
                    // Why the way back was refused: the device is being added (D315).
                    step.refused?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
                        )
                    }
                    // A way back, always (D315): Cancel ends the code; after a failure, a new code beside Back.
                    BackHandler { app.leavePairing() }
                    if (step.failed) {
                        Button(onClick = { app.showNewCode() }, modifier = Modifier.fillMaxWidth()) {
                            Text(SHOW_NEW_CODE)
                        }
                        TextButton(onClick = { app.leavePairing() }) { Text("Back") }
                    } else {
                        TextButton(onClick = { app.leavePairing() }) { Text(CANCEL_PAIRING) }
                    }
                }
            }
        }
    }
}



/**
 * Under Advanced, beside a code on show: this device's addresses
 * (`pair-show` `addrs`), each on a line of its own with Copy, and a line
 * saying to give one to the other device if it cannot find this one.
 */
@Composable
fun PairingAddresses(addrs: List<String>?) {
    val context = LocalContext.current
    val (line, shown) = pairingAddresses(addrs)
    Expander(ADVANCED) {
        Text(line)
        for (a in shown) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer(Modifier.weight(1f)) { Text(a, fontFamily = FontFamily.Monospace) }
                TextButton(
                    onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("Address", a))
                    },
                    modifier = Modifier.semantics { contentDescription = "Copy $a" },
                ) { Text("Copy") }
            }
        }
    }
}

/** This device was removed from the person's devices (D268, D287): Pair it again, as a new device. */
@Composable
fun RemovedPage(app: AppModel) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(REMOVED_TITLE, style = MaterialTheme.typography.headlineSmall)
        Text(REMOVED_SAYS)
        Button(onClick = { app.pairAgain() }) { Text(PAIR_IT_AGAIN) }
    }
}
