package network.cardinal.client

import network.cardinal.client.wire.Records
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Controls not touched for this long, on a picture turned on its side, fade out. */
const val CONTROLS_FADE_MS = 4000L

/**
 * Whether a call's controls are shown: always, unless `fades`; then they go
 * [CONTROLS_FADE_MS] after the last touch or mouse movement, and come back
 * with the next. A tap that brings them back does nothing else ([revealing]).
 */
class Fading {
    var shown by mutableStateOf(true)
    var touched by mutableLongStateOf(0L)
    /** The press under way brought the controls back: its tap is not for what lies under it. */
    var revealing = false

    /** Watches every touch and movement over what it is on, taking none of them. */
    fun watch(m: Modifier): Modifier = m.pointerInput(this) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                if (e.type == PointerEventType.Press) revealing = !shown
                shown = true
                touched = System.nanoTime()
            }
        }
    }

    /**
     * From a touch on: shown, and gone after their time where they fade.
     * Shown is said here again: the wait since the touch before may have
     * ended just after this one, and taken them away.
     */
    suspend fun keep(fades: Boolean) {
        shown = true
        if (!fades) return
        kotlinx.coroutines.delay(CONTROLS_FADE_MS)
        shown = false
    }

    /** For a tap on what lies under: true when it only brought the controls back. */
    fun tookTap(): Boolean = revealing.also { revealing = false }
}

@Composable
fun rememberFading(fades: Boolean): Fading {
    val f = remember { Fading() }
    LaunchedEffect(fades, f.touched) { f.keep(fades) }
    return f
}

/**
 * What is on or off in a call. The picture is what is so now: the
 * microphone crossed out while muted, the camera crossed out while it is
 * off. The word names the thing and never changes, and the button is lit
 * while it is on: Mute while muted.
 */
enum class CallSwitch(val word: String, private val whenOn: ImageVector, private val whenOff: ImageVector) {
    MUTE("Mute", Icons.Filled.MicOff, Icons.Filled.Mic),
    CAMERA("Camera", Icons.Filled.Videocam, Icons.Filled.VideocamOff),
    SPEAKER("Speaker", Icons.Filled.VolumeUp, Icons.Filled.VolumeDown);

    fun icon(on: Boolean): ImageVector = if (on) whenOn else whenOff
}

@Composable
private fun RoundSwitch(s: CallSwitch, on: Boolean, side: Dp, onClick: () -> Unit) =
    RoundButton(s.icon(on), s.word, s.word, side, onClick, on = on)

/**
 * One round button of the compact row, 48 dp, with a short word under it;
 * said by `words` to a screen reader (and a test).
 */
@Composable
private fun RoundButton(
    icon: ImageVector,
    words: String,
    label: String,
    side: Dp,
    onClick: () -> Unit,
    danger: Boolean = false,
    /** For what is on or off ([CallSwitch]): lit while it is on. */
    on: Boolean? = null,
) {
    Column(
        // Seven of them fit a phone's width upright (412 dp), Leave call's whole.
        Modifier.width(side + 2.dp).clearAndSetSemantics {
            contentDescription = words
            role = if (on == null) Role.Button else Role.Switch
            on?.let { toggleableState = ToggleableState(it) }
            onClick { onClick(); true }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val m = Modifier.size(side)
        if (danger) {
            FilledIconButton(
                onClick = onClick,
                modifier = m,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Icon(icon, null) }
        } else {
            FilledTonalIconButton(
                onClick = onClick,
                modifier = m,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (on == true) Color(OverPicture.WORDS) else Color(OverPicture.BUTTON),
                    contentColor = if (on == true) Color(OverPicture.LIT) else Color(OverPicture.WORDS),
                ),
            ) { Icon(icon, null) }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The call's buttons in one compact row over the picture: shared files
 * (between two), Add people (between two) or Who is in it (in a group),
 * the camera, Hide video, mute, the speaker and the end. On its side
 * (`wide`) the call's name sits at the row's start and the row is smaller;
 * upright the name is above it. It fades as [Fading] says. Dark and
 * translucent, with light words and icons ([OverPicture]), it reads over
 * any picture, in either theme; Leave call stays red.
 */
@Composable
fun CompactControls(
    app: AppModel,
    video: CallVideo?,
    name: String,
    wide: Boolean,
    fading: Fading,
    modifier: Modifier = Modifier,
) {
    val toggleCamera = cameraToggle(app)
    // 48 dp at least, upright or on its side.
    val side = 48.dp
    val gap = 2.dp
    // Whose folder the call's files are: the person's, or the group's.
    val who = app.callGroup?.let(ConversationId::of) ?: app.callWho?.let(ConversationId::with)
    AnimatedVisibility(fading.shown, modifier, enter = fadeIn(), exit = fadeOut()) {
        Surface(
            color = Color(OverPicture.BACKDROP),
            contentColor = Color(OverPicture.WORDS),
            shape = RoundedCornerShape(if (wide) 28.dp else 24.dp),
        ) {
            val buttons = @Composable {
                Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Top) {
                    if (who != null) {
                        RoundButton(Icons.Filled.FolderShared, "Shared files", "Files", side, { app.openShared(who, fromCall = true) })
                    }
                    // Add people between two; the group's people on a group call.
                    if (app.callState == "live") {
                        RoundButton(
                            if (app.callInGroup) Icons.Filled.Group else Icons.Filled.PersonAdd,
                            callPeopleWords(app),
                            if (app.callInGroup) "Who" else "Add",
                            side,
                            { openCallPeople(app) },
                        )
                    }
                    if (video != null) {
                        RoundSwitch(CallSwitch.CAMERA, app.cameraOn, side, toggleCamera)
                        if (app.videoShown) RoundButton(Icons.Filled.VisibilityOff, "Hide video", "Hide", side, { app.showVideo(false) })
                    }
                    RoundSwitch(CallSwitch.MUTE, app.muted, side) { app.toggleMute() }
                    RoundSwitch(CallSwitch.SPEAKER, app.speaker, side) { app.toggleSpeaker() }
                    RoundButton(
                        Icons.Filled.CallEnd,
                        if (app.callInGroup) "Leave call" else "End call",
                        if (app.callInGroup) "Leave" else "End call",
                        side,
                        { app.endCall() },
                        danger = true,
                    )
                }
            }
            val title = @Composable { m: Modifier ->
                Column(m) {
                    Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        callLine(app.callState, app.callSeconds) +
                            (app.callPeople?.takeIf { app.callState == "live" }?.let { " · $it on the call" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(OverPicture.QUIET),
                        maxLines = 1,
                    )
                    app.cameraTrouble?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = Color(OverPicture.TROUBLE), maxLines = 2)
                    }
                }
            }
            if (wide) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    title(Modifier.widthIn(max = 180.dp))
                    Spacer(Modifier.width(14.dp))
                    buttons()
                }
            } else {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    title(Modifier.padding(bottom = 6.dp))
                    buttons()
                }
            }
        }
    }
}

/**
 * The quiet line that asks before anything of theirs is shown: once someone's
 * camera comes on, where the service says ("Sam is sharing video. Show?");
 * from a service that does not, between two ("Video from Sam is hidden.
 * Show?"), where nothing of theirs is sent here until then, so whether they
 * share is not known, and in a group, where nothing is asked of anyone until
 * then, the same of the others.
 */
@Composable
fun ShowVideoLine(words: String, app: AppModel, modifier: Modifier = Modifier) {
    // Over the picture, as the compact row: dark, with light words (OverPicture).
    Surface(
        modifier,
        color = Color(OverPicture.BACKDROP),
        contentColor = Color(OverPicture.WORDS),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(words, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f, fill = false))
            TextButton(
                onClick = { app.showVideo(true) },
                colors = ButtonDefaults.textButtonColors(contentColor = Color(OverPicture.WORDS)),
            ) { Text("Show video", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
        }
    }
}

/** The words of [ShowVideoLine] between two. */
fun hiddenVideoLine(name: String) = "Video from $name is hidden. Show?"

/** The words of [ShowVideoLine] in a group. */
const val GROUP_VIDEO_HIDDEN = "Video from the others is hidden. Show?"

/**
 * The words of [ShowVideoLine] where the service says whose camera is on
 * (`basics/video.md#cameras`): of those sharing video and not shown.
 */
fun sharingVideoLine(names: List<String>): String? = when (names.size) {
    0 -> null
    1 -> "${names[0]} is sharing video. Show?"
    else -> names.dropLast(1).joinToString(", ") + " and ${names.last()} are sharing video. Show?"
}

/**
 * Whose video is asked about and whose is shown, from whose cameras are on
 * (`basics/video.md#cameras`). Nothing is asked at the start of a call; a
 * party whose camera comes on is asked about, or, while this person's own
 * camera is on, shown without asking, as is everyone whose camera is on when
 * this person's comes on. A party whose camera goes off is shown and asked
 * about no more, though a yes to them stands for the call; Hide video takes
 * back every yes, and those whose cameras are on are asked about again. A
 * party is a voice in a group, and [THEM] between two.
 */
class Cameras {
    private var on: Set<Id> = emptySet()
    private var own = false
    private val taken = LinkedHashSet<Id>()

    /** Whose cameras are on now, as the call says, in the order it says them. */
    fun update(now: Set<Id>, ownOn: Boolean = own) {
        if (ownOn) taken += if (own) now - on else now
        on = now
        own = ownOn
    }

    /** This person's own camera came on, or went off. */
    fun own(ownOn: Boolean) = update(on, ownOn)

    /** Those asked about: sharing video, and not shown. */
    fun asking(): List<Id> = on.filter { it !in taken }

    /** Those shown: said yes to, or taken, with their camera on. */
    fun shown(): Set<Id> = on.filterTo(LinkedHashSet()) { it in taken }

    /** Whether `party` is shown. */
    fun shows(party: Id) = party in taken && party in on

    /** Show video: everyone asked about is shown. */
    fun yes() {
        taken += on
    }

    /** Hide video: nobody is shown. */
    fun hide() {
        taken.clear()
    }

    companion object {
        /** The other side, on a call between two. */
        val THEM = Id.NONE
    }
}

/** Whether a list of formats a call names (as their ids' bytes) has the one [format] names. */
fun names(formats: List<ByteArray>?, format: ByteArray): Boolean = formats != null && formats.any { it.contentEquals(format) }

/** Whether the other side of a call between two takes video, typed: as [theyTakeVideo] reads it by name. */
fun theyTakeVideo(call: Records.Call): Boolean = names(call.theyTake ?: call.taken, VIDEO_FORMAT_BYTES)

/**
 * What an answer takes on a call between two: voice alone, or after Show
 * video voice and video (`basics/video.md`, Turning it off).
 */
fun taking(video: Boolean): List<String> = if (video) listOf(VOICE_FORMAT, VIDEO_FORMAT) else listOf(VOICE_FORMAT)

