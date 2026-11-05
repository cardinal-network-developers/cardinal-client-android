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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.File
import kotlin.math.floor

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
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
        }
        if (savedInstanceState == null) opened(intent)
    }

    override fun onStop() {
        if (model.callName == null) overLock(false)
        super.onStop()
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
     * A ring shows the call, Answer on it answers, and a `cardinal:` link
     * fills in the invitation, leaving connecting to the person.
     */
    private fun opened(intent: Intent?) {
        when (intent?.action) {
            CardinalService.RING -> overLock(true)
            CardinalService.ANSWER -> {
                overLock(true)
                model.answer()
            }
            Intent.ACTION_VIEW -> {
                val link = intent.data ?: return
                if (link.scheme == "cardinal") model.arrive(link.toString())
            }
        }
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
    when {
        away != null -> Centered(away)
        app.needsSetup -> Setup(app)
        app.callName != null -> CallPage(app)
        else -> Pages(app)
    }
}

@Composable
fun CallPage(app: AppModel) {
    val name = app.callName ?: return
    val ringing = app.callState == "ringing"
    val live = app.callState == "live"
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
    val atEar = !ringing && !app.speaker
    DisposableEffect(near, atEar) {
        if (atEar) near?.acquire()
        onDispose {
            if (near?.isHeld == true) near.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
        }
    }
    Scaffold { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Avatar(name.take(1).uppercase(), 128)
            Spacer(Modifier.height(22.dp))
            Text(name, style = MaterialTheme.typography.headlineMedium)
            Text(
                callLine(app.callState, app.callSeconds),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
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
                    Text(if (ringing) "Decline" else "End call")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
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
    when (val s = app.screen) {
        Screen.People -> PeoplePage(app, notes)
        is Screen.Chat -> ChatPage(app, s.id, notes)
        is Screen.About -> AboutPage(app, s.id)
        Screen.Files -> FilesPage(app)
        Screen.Devices -> DevicesPage(app, notes)
        Screen.Add -> AddPage(app, notes)
    }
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
    Scaffold(
        topBar = { TopAppBar(title = { Text("People") }) },
        bottomBar = { MainBar(app) },
        snackbarHost = { SnackbarHost(notes) },
        floatingActionButton = {
            FloatingActionButton(onClick = { app.show(Screen.Add) }) {
                Icon(Icons.Filled.Add, "Add someone")
            }
        },
    ) { inner ->
        if (app.people.isEmpty()) {
            Box(Modifier.padding(inner)) { Centered("Add someone to start talking.") }
        }
        LazyColumn(contentPadding = inner) {
            items(app.people, key = { it.id }) { person ->
                ListItem(
                    modifier = Modifier.clickable { app.show(Screen.Chat(person.id)) },
                    leadingContent = { Avatar(person.initial) },
                    headlineContent = {
                        Text(person.name, fontWeight = FontWeight.Bold, maxLines = 1)
                    },
                    supportingContent = {
                        Text(person.preview, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    trailingContent = {
                        if (person.unread > 0) Badge(person.unread)
                    },
                )
            }
        }
    }
}

@Composable
fun Avatar(initial: String, size: Int = 48) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(initial, fontWeight = FontWeight.Bold)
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
fun BackBar(app: AppModel, title: String, subtitle: String? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = {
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
    var saving by remember { mutableStateOf<Attached?>(null) }
    val saveTo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val file = saving
        if (uri != null && file != null) app.saveFile(id, file, uri)
        saving = null
    }
    LaunchedEffect(id) { app.sendNoFiles() }
    val list = rememberLazyListState()
    LaunchedEffect(app.messages.size) {
        if (app.messages.isNotEmpty()) list.animateScrollToItem(app.messages.size - 1)
    }
    Scaffold(
        topBar = {
            BackBar(app, person.name, "${person.standing} · ${person.connection}") {
                IconButton(onClick = { app.call(person) }) {
                    Icon(Icons.Filled.Call, "Call ${person.name}")
                }
                IconButton(onClick = { app.show(Screen.About(id)) }) {
                    Icon(Icons.Filled.Info, "About ${person.name}")
                }
            }
        },
        snackbarHost = { SnackbarHost(notes) },
        bottomBar = {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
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
                    IconButton(onClick = {
                        // A test names the file here, since it cannot work the picker.
                        val named = File(context.filesDir, "pick")
                        if (named.exists()) app.addFile(named.readText().trim()) else pick.launch("*/*")
                    }) {
                        Icon(Icons.Filled.AttachFile, "Attach a file")
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f).focusRequester(field),
                        placeholder = { Text("Message ${person.name}") },
                        shape = RoundedCornerShape(24.dp),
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
        if (app.messages.isEmpty()) {
            Box(Modifier.padding(inner)) { Centered("No messages yet") }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = inner.calculateTopPadding() + 12.dp,
                bottom = inner.calculateBottomPadding() + 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
        ) {
            items(app.messages, key = { it.id }) { m ->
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
) {
    val colors = MaterialTheme.colorScheme
    var acting by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        m.replyTo?.let { to ->
            Text(
                replyingTo(all.firstOrNull { it.id == to }, name),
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
                Row {
                    for (e in REACTIONS) {
                        TextButton(onClick = {
                            acting = false
                            onReact(e)
                        }) { Text(e) }
                    }
                }
                DropdownMenuItem(text = { Text("Reply") }, onClick = {
                    acting = false
                    onReply()
                })
                DropdownMenuItem(text = { Text("Copy") }, onClick = {
                    acting = false
                    clipboard.setText(AnnotatedString(m.text))
                })
                if (m.mine) {
                    DropdownMenuItem(text = { Text("Edit") }, onClick = {
                        acting = false
                        onEdit()
                    })
                    DropdownMenuItem(
                        text = { Text("Delete for both of you", color = colors.error) },
                        onClick = {
                            acting = false
                            onTakeBack()
                        },
                    )
                }
            }
        }
        for (file in m.files) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.AttachFile, null, Modifier.size(18.dp))
                Text(file.line, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { onSave(file) }) { Text("Save") }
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
fun AboutPage(app: AppModel, id: String) {
    val person = app.people.firstOrNull { it.id == id } ?: return
    var asking by remember { mutableStateOf(false) }
    var typed by remember(id) { mutableStateOf(person.name) }
    var was by remember(id) { mutableStateOf(person.name) }
    LaunchedEffect(person.name) {
        // A new name fills the field, unless the person is changing it.
        if (typed == was) typed = person.name
        was = person.name
    }
    Scaffold(topBar = { BackBar(app, "About ${person.name}") }) { inner ->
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
        }
    }
}

@Composable
fun FilesPage(app: AppModel) {
    Scaffold(
        topBar = {
            if (app.path.isEmpty()) {
                TitleBar("Files")
            } else {
                BackBar(app, app.path.substringAfterLast('/'), app.path)
            }
        },
        bottomBar = { MainBar(app) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            if (app.files.isEmpty()) {
                item { Text("Nothing here yet", Modifier.padding(18.dp)) }
            }
            items(app.files, key = { it.name }) { f ->
                ListItem(
                    modifier = if (f.folder) Modifier.clickable { app.open(f) } else Modifier,
                    leadingContent = {
                        Icon(if (f.folder) Icons.Filled.Folder else Icons.Filled.Description, null)
                    },
                    headlineContent = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        val facts = listOfNotNull(
                            f.size?.takeIf { !f.folder }?.let(::sizeWord),
                            f.time?.takeIf { !f.folder }?.let { whenSaid(it) },
                        )
                        if (facts.isNotEmpty()) Text(facts.joinToString(" · "))
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleBar(title: String) {
    TopAppBar(title = { Text(title) })
}

@Composable
fun DevicesPage(app: AppModel, notes: SnackbarHostState) {
    var code by remember { mutableStateOf("") }
    Scaffold(
        topBar = { TitleBar("Your devices") },
        bottomBar = { MainBar(app) },
        snackbarHost = { SnackbarHost(notes) },
    ) { inner ->
        LazyColumn(contentPadding = inner) {
            item {
                Text(
                    app.copies,
                    Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(app.devices, key = { it.name }) { d ->
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Computer, null) },
                    headlineContent = { Text(d.name) },
                    supportingContent = { Text(d.note) },
                    trailingContent = { Text(if (d.online) "Online" else "Offline") },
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
                    Button(
                        onClick = {
                            if (code.isNotBlank()) {
                                app.addDevice(code)
                                code = ""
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
                        label = { Text("What should your devices call you?") },
                    )
                    Button(onClick = { app.beginSetup() }, modifier = Modifier.fillMaxWidth()) {
                        Text("This is my first device")
                    }
                    OutlinedButton(onClick = { app.joinDevices() }, modifier = Modifier.fillMaxWidth()) {
                        Text("I already use Cardinal on another device")
                    }
                }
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
                is SetupStep.Pairing -> {
                    Text("Add this device", style = MaterialTheme.typography.headlineMedium)
                    Text("On a device you already use, go to Your devices and type this code.")
                    Text(
                        step.code,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
    }
}
