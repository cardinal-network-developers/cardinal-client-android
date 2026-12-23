package network.cardinal.client

import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.LocusIdCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * New messages, told of as any messaging app does: one notification for
 * each conversation, with a sound and a banner, even with the window closed.
 * The service, which runs while the window is closed, looks whenever the
 * Cardinal service says something changed ([look]); what to show is decided
 * in [decide].
 *
 * Each conversation is an Android conversation, with a shortcut of its own,
 * so the phone's own settings for it (priority, silent, sound) apply.
 */
object Notices {
    /**
     * New messages and missed calls: high importance, with the phone's own
     * sound and vibration, a banner, and the screen turned on. A new id: the
     * first channel, "messages", may have been made quiet on a phone, and an
     * app cannot raise a channel again; it is deleted.
     */
    const val CHANNEL = "messages-alert"

    /** The same, quiet, where the person says so in Settings ([quiet]); and copies from other devices. */
    const val QUIET = "messages-quiet"
    private const val OLD_CHANNEL = "messages"
    private const val QUIET_KEY = "quiet"

    /** Opens a conversation: [CONVERSATION] says which. */
    const val OPEN = "network.cardinal.client.OPEN_CONVERSATION"

    /** Opens Chats, where what waits for an answer is. */
    const val OPEN_CHATS = "network.cardinal.client.OPEN_CHATS"

    /** Opens a conversation and calls back. */
    const val CALL_BACK = "network.cardinal.client.CALL_BACK"
    const val CONVERSATION = "conversation"
    const val REPLY = "network.cardinal.client.REPLY"
    const val MARK_READ = "network.cardinal.client.MARK_READ"
    const val COPY_HERE = "network.cardinal.client.COPY_HERE"
    private const val CLIP = 12
    private const val CLIP_TAG = "clip"

    /** The last copy from another device told of. */
    private var clipTold: Pair<String, String>? = null

    /**
     * A copy made on another of the person's devices, as the service's
     * `clip` says: told of once, quietly, with Copy here, which puts it on
     * the phone's clipboard. An app may write the clipboard from behind;
     * only reading is kept from it.
     */
    fun clip(context: Context, reply: Records.Replies.Clip?) {
        val news = clipIsNews(reply, clipTold) ?: return
        clipTold = news
        val app = context.applicationContext
        val (title, body) = clipTold(news.first, news.second)
        val here = NotificationCompat.Action.Builder(
            null, "Copy here",
            PendingIntent.getBroadcast(
                app, 0, action(app, COPY_HERE, CLIP_TAG),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        ).setShowsUserInterface(false).build()
        val note = NotificationCompat.Builder(app, QUIET)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle(title)
            .setContentText(body)
            .setSilent(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden(app, "Copied on another device"))
            .addAction(here)
            .build()
        notify(app, CLIP_TAG, CLIP, note)
    }

    fun cancelClip(context: Context) =
        NotificationManagerCompat.from(context).cancel(CLIP_TAG, CLIP)
    const val TYPED = "reply"
    private const val SPACE_TAG = "space:"

    /** A conversation's notification is tagged with its id; these tell its two kinds apart. */
    private const val MESSAGES = 10
    private const val MISSED = 11
    private const val OFFER = 13
    private const val SPACE_OFFER = 14

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val one = Mutex()

    /**
     * The conversation on the screen now, in the foreground: nothing is told
     * of it. Only while the screen is on ([onScreen]): set as the window
     * shows it, and taken away as the screen goes off, which Android may
     * say only after a message has come.
     */
    @Volatile var open: ConversationId? = null

    /** Whether the screen is on now: the moment it starts going off, it is not. */
    fun screenOn(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)?.isInteractive == true

    /**
     * [open], where the screen is on at this moment: what a person can be
     * reading. Found off, the open conversation is open no more, until the
     * window shows it again (`AppModel.looking`): the screen lit again for
     * a notification, before Android says it went off, is nobody looking.
     */
    private fun onScreen(context: Context): ConversationId? {
        val o = open ?: return null
        if (screenOn(context)) return o
        open = null
        return null
    }

    /** Chats is in front of the person, and so the cards on it. */
    @Volatile var chatsShown = false

    /** A call this person declined here, which is then not missed. */
    @Volatile var declined: Id? = null

    /** Whose service this is, once it has an identity. */
    @Volatile private var identity: Id? = null

    /** What each conversation was when last looked at, and what its notification shows. */
    private val seen = ConcurrentHashMap<ConversationId, String>()
    private val shown = ConcurrentHashMap<ConversationId, List<String>>()

    /** The Cardinal service went away: what it said may no longer hold. */
    fun forget() {
        identity = null
        seen.clear()
    }

    fun channel(context: Context) {
        val notes = context.getSystemService(NotificationManager::class.java)
        // The phone's own sound and vibration for notifications: none of Cardinal's.
        val sound = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alert = NotificationChannel(CHANNEL, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "New messages and missed calls, with sound, vibration and a banner"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), sound)
            enableVibration(true)
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        val quiet = NotificationChannel(QUIET, "Messages, quietly", NotificationManager.IMPORTANCE_LOW).apply {
            description = "New messages without sound or a banner, when Settings says so; copies from your other devices"
            setShowBadge(true)
        }
        notes.createNotificationChannels(listOf(alert, quiet))
        notes.deleteNotificationChannel(OLD_CHANNEL)
    }

    /** Whether the person asked, in Settings, for messages to be told of quietly. */
    fun quiet(context: Context): Boolean =
        context.applicationContext.getSharedPreferences("notices", 0).getBoolean(QUIET_KEY, false)

    fun setQuiet(context: Context, on: Boolean) {
        context.applicationContext.getSharedPreferences("notices", 0).edit().putBoolean(QUIET_KEY, on).apply()
    }

    /** When the screen was last turned on for a notification ([wake]), by the clock that counts sleep. */
    @Volatile private var litAt = Long.MIN_VALUE / 2

    /**
     * Whether the screen is on for a notification, not for a person: lit by
     * [wake] in the last [LIT_MS]. Turned on before the lock screen comes
     * (a message just after the screen went off), Android resumes the window
     * behind it, which is not the person looking.
     */
    fun litForNotice(): Boolean = android.os.SystemClock.elapsedRealtime() - litAt < LIT_MS

    /** The screen's few seconds on for a notification, and a margin. */
    private const val LIT_MS = 10_000L

    /**
     * Turns the screen on for a few seconds, as a text message does, where
     * it is off: the notification is then seen on the lock screen.
     */
    @Suppress("DEPRECATION")
    private fun wake(context: Context, alert: Boolean, quiet: Boolean) {
        val power = context.getSystemService(PowerManager::class.java) ?: return
        if (!wakesScreen(alert, quiet, power.isInteractive)) return
        litAt = android.os.SystemClock.elapsedRealtime()
        runCatching {
            power.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                "cardinal:message",
            ).acquire(5_000)
        }
    }

    /**
     * Asks the service what each conversation holds, and tells of what is
     * new. A conversation the same as last time is not asked again. [force]
     * shows that conversation's notification again even unchanged.
     */
    suspend fun look(context: Context, force: ConversationId? = null) = one.withLock {
        val app = context.applicationContext
        val link = ServiceLink(CardinalService.socketPath(app))
        val me = identity ?: link.ask(Asks.Status()).identity?.let(::Id) ?: return@withLock
        identity = me
        val talks = mutableListOf<Talk>()
        for (c in link.ask(Asks.Conversations()).conversations) talks += talkFrom(c)
        for (g in link.ask(Asks.Groups()).groups) talks += groupTalkFrom(g)
        val prefs = app.getSharedPreferences("notices", 0)
        // On first start, and after setup, what is there is noted and not told of.
        val primed = "primed:${me.hex}"
        val priming = !prefs.contains(primed)
        val primedAt = if (priming) System.currentTimeMillis() else prefs.getLong(primed, 0)
        val edit = prefs.edit()
        val notes = NotificationManagerCompat.from(app)
        val active = app.getSystemService(NotificationManager::class.java).activeNotifications
        for (t in talks) {
            if (t.seen == seen[t.id] && t.id != force) continue
            val key = "told:${me.hex}:${t.id.key}"
            val notified = prefs.getStringSet(key, null).orEmpty().mapNotNull(Id::ofHex).toSet()
            val messages = if (t.unread == 0) {
                emptyList()
            } else {
                saidOf(link.askFirstPage(Asks.Messages(who = t.id.whoRef, group = t.id.groupRef)).messages)
            }
            val there = active.any { it.tag == t.id.key && it.id == MESSAGES }
            val d = decide(
                t.unread, messages, notified, primedAt,
                open = onScreen(app) == t.id, priming = priming,
                showing = if (there) shown[t.id] ?: emptyList() else null,
                force = t.id == force,
            )
            when (val n = d.notice) {
                Notice.Cancel -> {
                    notes.cancel(t.id.key, MESSAGES)
                    shown.remove(t.id)
                }
                Notice.Leave -> {}
                is Notice.Show -> {
                    post(app, link, t, n.lines, n.alert)
                    shown[t.id] = shownAs(n.lines)
                }
            }
            if (d.notified.isEmpty()) edit.remove(key) else edit.putStringSet(key, d.notified.map { it.hex }.toSet())
            seen[t.id] = t.seen
        }
        // A conversation no longer listed, such as a group left, says nothing more.
        val listed = talks.map { it.id }.toSet()
        for (gone in shown.keys - listed) {
            notes.cancel(gone.key, MESSAGES)
            shown.remove(gone)
        }
        if (priming) edit.putLong(primed, primedAt)
        edit.commit()
        offers(app, link, talks, priming)
        spaceOffers(app, link, "spaces:${me.hex}", priming)
    }

    /**
     * A space of an application somebody shares with this person, told of
     * once, on the Messages channel: who shares what. It opens Chats, where
     * its card asks. Not told of while Chats is in front of the person;
     * answered, here or on another device, it goes.
     */
    private suspend fun spaceOffers(app: Context, link: ServiceLink, key: String, priming: Boolean) {
        val now = try {
            link.ask(Asks.AppOffers()).offers.map(::spaceOfferFrom)
        } catch (_: ServiceError) {
            return
        }
        val prefs = app.getSharedPreferences("notices", 0)
        val told = prefs.getStringSet(key, null).orEmpty()
        val seen = chatsShown && screenOn(app)
        for (o in now) {
            if (o.space.hex in told || priming || seen) continue
            val note = NotificationCompat.Builder(app, messagesChannel(quiet(app)))
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(spaceOfferNotice(o))
                .setContentText(o.sentence)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setContentIntent(
                    PendingIntent.getActivity(
                        app, 0,
                        Intent(app, MainActivity::class.java).setAction(OPEN_CHATS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .setAutoCancel(true)
                .setShowWhen(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(hidden(app, NEW_MESSAGE))
                .build()
            notify(app, SPACE_TAG + o.space.hex, SPACE_OFFER, note)
        }
        val open = now.map { it.space.hex }.toSet()
        if (seen) cancelSpaceOffers(app)
        val notes = NotificationManagerCompat.from(app)
        for (gone in told - open) notes.cancel(SPACE_TAG + gone, SPACE_OFFER)
        if (open != told) prefs.edit().putStringSet(key, open).commit()
    }

    /** Takes away what is said of spaces offered: their cards are on the screen now. */
    fun cancelSpaceOffers(context: Context) {
        val notes = NotificationManagerCompat.from(context)
        for (n in context.getSystemService(NotificationManager::class.java).activeNotifications) {
            if (n.id == SPACE_OFFER) notes.cancel(n.tag, SPACE_OFFER)
        }
    }

    /**
     * A new offer to host this person, told of once on the Messages channel,
     * opening the conversation with the host, where its card is. Not told of
     * where that conversation is on the screen, or was there before the
     * phone started telling.
     */
    private suspend fun offers(app: Context, link: ServiceLink, talks: List<Talk>, priming: Boolean) {
        val now = try {
            hostingsFrom(link.ask(Asks.Hosting()))
        } catch (_: ServiceError) {
            return
        }
        val storing = try {
            link.ask(Asks.Storing())
        } catch (_: ServiceError) {
            null
        }
        val cards = cardsOf(now) + storing?.let(::cardsOfStoring).orEmpty()
        val notes = NotificationManagerCompat.from(app)
        val told = HostCards.told(app)
        val telling = mutableSetOf<String>()
        for (c in toTell(cards, told)) {
            val talk = talks.firstOrNull { !it.id.group && sameWho(c.who, it.id.id) }
            val conversation = talk?.id ?: ConversationId.with(c.who)
            telling += c.key
            if (priming || conversation == onScreen(app)) continue
            val note = NotificationCompat.Builder(app, messagesChannel(quiet(app)))
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(offerNotice(c.name, c.things != null))
                .setLargeIcon(talk?.picture?.let(::bitmap))
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setContentIntent(activity(app, OPEN, conversation))
                .setAutoCancel(true)
                .setShowWhen(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(hidden(app, NEW_MESSAGE))
                .build()
            notify(app, conversation.key, OFFER, note)
        }
        // Only offers still open are kept as told of: one answered is told of no more.
        HostCards.tell(app, telling, cards.filter { it.live }.map { it.key }.toSet())
        for (c in cards.filter { !it.mine && it.key in told && !it.live }) {
            if (cards.none { it.live && sameWho(it.who, c.who) }) {
                val talk = talks.firstOrNull { !it.id.group && sameWho(c.who, it.id.id) }
                notes.cancel((talk?.id ?: ConversationId.with(c.who)).key, OFFER)
            }
        }
    }

    /** Takes away what is said of a conversation: it is on the screen now. */
    fun cancel(context: Context, conversation: ConversationId) {
        val notes = NotificationManagerCompat.from(context)
        notes.cancel(conversation.key, MESSAGES)
        notes.cancel(conversation.key, MISSED)
        notes.cancel(conversation.key, OFFER)
        shown.remove(conversation)
    }

    /** Where the person said no to notifications, nothing is posted, and nothing else changes. */
    private fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notify(context: Context, tag: String, id: Int, note: android.app.Notification) {
        if (!allowed(context)) return
        try {
            NotificationManagerCompat.from(context).notify(tag, id, note)
        } catch (_: SecurityException) {
        }
    }

    private suspend fun post(context: Context, link: ServiceLink, t: Talk, lines: List<Said>, alert: Boolean) {
        // In a group, each writer with their picture, where this person has one for them.
        val pictures = if (t.id.group) {
            runCatching { writersPictures(link.ask(Asks.GroupMembers(group = t.id.groupRef))) }.getOrNull().orEmpty()
        } else {
            emptyMap()
        }
        val them = if (t.id.group) null else person(t.id.key, t.name, t.picture)
        val you = Person.Builder().setName("You").setKey("me").build()
        val style = NotificationCompat.MessagingStyle(you)
        if (t.id.group) {
            style.setConversationTitle(t.name)
            style.setGroupConversation(true)
        }
        for (l in lines) {
            val who = when {
                l.mine -> null
                t.id.group -> l.from.orEmpty().ifEmpty { "Someone" }.let { person("${t.id.key}/$it", it, pictures[it]) }
                else -> them
            }
            style.addMessage(NotificationCompat.MessagingStyle.Message(l.text, l.time ?: System.currentTimeMillis(), who))
        }
        val shortcut = ShortcutInfoCompat.Builder(context, t.id.key)
            .setShortLabel(t.name)
            .setLongLived(true)
            .setLocusId(LocusIdCompat(t.id.key))
            .setIntent(opening(context, OPEN, t.id))
            .setIcon(icon(t.picture) ?: IconCompat.createWithBitmap(initial(t.name)))
            .apply { if (them != null) setPerson(them) }
            .build()
        runCatching { ShortcutManagerCompat.pushDynamicShortcut(context, shortcut) }
        val reply = NotificationCompat.Action.Builder(
            null, "Reply",
            PendingIntent.getBroadcast(
                context, 0, action(context, REPLY, t.id.key),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
            .addRemoteInput(RemoteInput.Builder(TYPED).setLabel("Message ${t.name}").build())
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .setAllowGeneratedReplies(true)
            .build()
        val read = NotificationCompat.Action.Builder(
            null, "Mark as read",
            PendingIntent.getBroadcast(
                context, 0, action(context, MARK_READ, t.id.key),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()
        val quiet = quiet(context)
        val note = NotificationCompat.Builder(context, messagesChannel(quiet))
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setStyle(style)
            .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setShortcutId(t.id.key)
            .setLocusId(LocusIdCompat(t.id.key))
            .setContentIntent(activity(context, OPEN, t.id))
            .setAutoCancel(true)
            .setOnlyAlertOnce(!alert)
            .setWhen(lines.lastOrNull()?.time ?: System.currentTimeMillis())
            .setShowWhen(true)
            .setNumber(lines.count { !it.mine })
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden(context, NEW_MESSAGE))
            .addAction(reply)
            .addAction(read)
            .build()
        notify(context, t.id.key, MESSAGES, note)
        if (allowed(context)) wake(context, alert, quiet)
    }

    /**
     * A call that rang here and was not answered or declined here: said on
     * the Messages channel, opening the conversation, with Call back.
     */
    fun missed(context: Context, call: Records.Call, shown: String? = null) {
        val app = context.applicationContext
        val missed = missedCallFrom(call, shown)
        val conversation = missed.conversation
        if (conversation == onScreen(app)) return
        val back = NotificationCompat.Action.Builder(null, "Call back", activity(app, CALL_BACK, conversation)).build()
        val note = NotificationCompat.Builder(app, messagesChannel(quiet(app)))
            .setSmallIcon(android.R.drawable.sym_call_missed)
            .setContentTitle(missed.title)
            .setLargeIcon(missed.picture?.let(::bitmap))
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setContentIntent(activity(app, OPEN, conversation))
            .setAutoCancel(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden(app, MISSED_CALL))
            .addAction(back)
            .build()
        notify(app, conversation.key, MISSED, note)
    }

    /** What the lock screen shows where the phone hides what notifications say. */
    private fun hidden(context: Context, what: String) = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.stat_notify_chat)
        .setContentTitle(what)
        .build()

    private fun person(key: String, name: String, picture: String?): Person =
        Person.Builder().setName(name).setKey(key)
            .setIcon(icon(picture) ?: IconCompat.createWithBitmap(initial(name))).build()

    /** Where there is no picture, the first letter of the name on a colour of its own, as the window draws it. */
    private fun initial(name: String): Bitmap {
        val side = 192
        val b = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(b)
        val hues = intArrayOf(0xFF5C6BC0.toInt(), 0xFF26A69A.toInt(), 0xFFEF6C00.toInt(), 0xFF8E24AA.toInt(),
            0xFF43A047.toInt(), 0xFFD81B60.toInt(), 0xFF1E88E5.toInt(), 0xFF6D4C41.toInt())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = hues[Math.floorMod(name.hashCode(), hues.size)]
        canvas.drawCircle(side / 2f, side / 2f, side / 2f, paint)
        paint.color = android.graphics.Color.WHITE
        paint.textSize = side * 0.45f
        paint.textAlign = android.graphics.Paint.Align.CENTER
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        val letter = name.trim().firstOrNull()?.uppercase() ?: "?"
        canvas.drawText(letter, side / 2f, side / 2f - (paint.descent() + paint.ascent()) / 2, paint)
        return b
    }

    private fun icon(picture: String?): IconCompat? = picture?.let(::bitmap)?.let(IconCompat::createWithBitmap)

    /** Pictures are small in a notification: decoded once at that size, and kept. */
    private val pictures = ConcurrentHashMap<String, Bitmap>()

    private fun bitmap(path: String): Bitmap? {
        val file = File(path)
        if (!file.isFile) return null
        val key = "$path|${file.lastModified()}"
        pictures[key]?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 192) sample *= 2
        val decoded = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val side = minOf(decoded.width, decoded.height)
        val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
        pictures[key] = square
        return square
    }

    /** The window, opened on a conversation. */
    private fun opening(context: Context, what: String, conversation: ConversationId) =
        Intent(context, MainActivity::class.java)
            .setAction(what)
            .putExtra(CONVERSATION, conversation.key)
            .setIdentifier("$what:${conversation.key}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun activity(context: Context, what: String, conversation: ConversationId): PendingIntent =
        PendingIntent.getActivity(
            context, 0, opening(context, what, conversation),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** An action about what [tag] names: a conversation's key, or the copy told of. */
    private fun action(context: Context, what: String, tag: String) =
        Intent(context, NoticeActions::class.java)
            .setAction(what)
            .putExtra(CONVERSATION, tag)
            .setIdentifier("$what:$tag")
}

/** Reply and Mark as read, from a notification, with the window closed. */
class NoticeActions : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Which conversation, where it is of one; one that names none does nothing.
        val conversation = intent.getStringExtra(Notices.CONVERSATION)?.let(ConversationId::ofKey)
        if (conversation == null && intent.action != Notices.COPY_HERE) return
        val app = context.applicationContext
        val done = goAsync()
        Notices.scope.launch {
            try {
                withTimeoutOrNull(9_000) {
                    val link = ServiceLink(CardinalService.socketPath(app))
                    when (intent.action) {
                        Notices.REPLY -> if (conversation != null) {
                            val typed = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(Notices.TYPED)
                            if (!typed.isNullOrBlank()) {
                                runCatching { link.ask(saying(conversation, typed.toString())) }
                            }
                            // Shown again with the reply in it, which also tells Android it was sent.
                            runCatching { Notices.look(app, force = conversation) }
                        }
                        Notices.COPY_HERE -> {
                            val text = runCatching { link.ask(Asks.Clip()) }.getOrNull()?.text
                            if (!text.isNullOrEmpty()) {
                                val clipboard = app.getSystemService(android.content.ClipboardManager::class.java)
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText(NAME, text))
                            }
                            Notices.cancelClip(app)
                        }
                        Notices.MARK_READ -> if (conversation != null) {
                            runCatching { link.ask(Asks.MarkRead(who = conversation.whoRef, group = conversation.groupRef)) }
                            Notices.cancel(app, conversation)
                            runCatching { Notices.look(app) }
                        }
                    }
                }
            } finally {
                done.finish()
            }
        }
    }
}
