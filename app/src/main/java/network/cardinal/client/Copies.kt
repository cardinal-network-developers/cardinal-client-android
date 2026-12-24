package network.cardinal.client

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/**
 * The copies of files this app makes in its own cache, and when they go.
 *
 * - `open`, `conversations`: files opened from Files, and earlier versions
 *   of files, handed to the app that shows them.
 * - `pictures`: the pictures that came with messages; `thumbs`: small ones,
 *   `msg-` of those and `file-` of pictures in Files.
 * - `camera`: a photo taken for a message, until it is sent.
 * - `outgoing`, `adding`, `sharing`, `saving`, `incoming`, `thumbs-from`:
 *   on the way from another app to the service, or from it to where the
 *   person saves, and done with at once unless stopped short.
 * - `documents`: what other apps open through [CardinalDocuments], the only
 *   ones that another app may write.
 *
 * They go as the window starts, but for those made within the hour: another
 * app may still be opening one. A picture stays until unused for thirty
 * days, and goes at once with its message. Letting go of any loses nothing,
 * since the service has the file, but for a document that was changed and
 * not saved back: that is never removed. One as it was handed out is told by
 * its time, which [wrote] sets long ago and any change to it moves.
 */
class Copies(private val cache: File, private val log: (String) -> Unit) {
    /** Notes that [file] is as it is handed to another app now. */
    fun wrote(file: File) {
        if (!file.setLastModified(MARK)) log("a copy could not be marked")
    }

    /** Whether [file] was changed since [wrote], or was never marked. */
    fun changed(file: File): Boolean = file.lastModified() != MARK

    /** Notes that a picture is shown now, once a day. */
    fun used(file: File) {
        val now = System.currentTimeMillis()
        if (file.exists() && now - file.lastModified() > DAY) file.setLastModified(now)
    }

    /** Lets go of what is no longer wanted, as the window starts at [now]. */
    fun clean(now: Long) {
        for (dir in PASSING) remove(File(cache, dir), now) { now - it.lastModified() > NEW }
        for (dir in PICTURES) remove(File(cache, dir), now) { now - it.lastModified() > UNUSED }
        var left = 0
        remove(File(cache, DOCUMENTS), now) {
            val edited = changed(it)
            if (edited && it.path !in open) left += 1
            // Its folder was made for it, and says when.
            !edited && it.path !in open && now - it.parentFile!!.lastModified() > NEW
        }
        if (left > 0) log("$left files under $DOCUMENTS were changed and not saved back, and are left there")
    }

    /** Lets go of the pictures that came with [messages] of a conversation, deleted or taken down. */
    fun forget(who: ConversationId, messages: Collection<Id>) {
        val its = messages.map { pictureName(who, it) }
        if (its.isEmpty()) return
        val now = System.currentTimeMillis()
        remove(File(cache, "pictures"), now) { f -> its.any { f.name.startsWith(it) } }
        remove(File(cache, "thumbs"), now) { f -> its.any { f.name.startsWith("msg-$it") } }
    }

    /** Where a picture that came with a message is kept. */
    fun picture(who: ConversationId, a: Attached) =
        File(File(cache, "pictures"), "${pictureName(who, a.messageId)}${a.index}-${File(a.name).name}")

    private fun pictureName(who: ConversationId, message: Id) = "${who.key.replace(':', '-')}-$message-"

    /** Removes the files under [dir] that [which] picks, and the folders in it left empty; no link is followed. */
    private fun remove(dir: File, now: Long, which: (File) -> Boolean) {
        if (!Files.isDirectory(dir.toPath(), LinkOption.NOFOLLOW_LINKS)) return
        for (f in dir.listFiles().orEmpty()) {
            val at = f.toPath()
            if (Files.isDirectory(at, LinkOption.NOFOLLOW_LINKS)) {
                // Only an empty one goes, and not one just made for a copy to come.
                val new = now - f.lastModified() <= NEW
                remove(f, now, which)
                if (!new) f.delete()
            } else if (Files.isRegularFile(at, LinkOption.NOFOLLOW_LINKS) && which(f) && !f.delete()) {
                log("a copy could not be removed")
            }
        }
    }

    companion object {
        const val DOCUMENTS = "documents"
        const val OPENED = "open"
        private val PASSING = listOf(
            OPENED, "conversations", "camera", "outgoing", "adding", "sharing", "saving", "incoming", "thumbs-from",
        )
        private val PICTURES = listOf("pictures", "thumbs")

        /** The time of a copy as it was handed out: in 2001, a whole second, which no phone rounds. */
        private const val MARK = 1_000_000_000_000L
        const val NEW = 3_600_000L
        const val DAY = 24 * NEW
        const val UNUSED = 30 * DAY

        /** The documents another app has open to write now, by path: saved back when it closes them. */
        val open: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

        /** This app's own, noting what is wrong in the phone's log. */
        fun of(context: android.content.Context) =
            Copies(context.cacheDir) { android.util.Log.w("Cardinal", it) }

        /**
         * Those of [was], what a conversation showed, whose files are to go
         * now that it holds [now]: taken down, or gone. [now] may begin later
         * than [was] did, unless it is [whole], so one is gone only from the
         * first message in both on.
         */
        fun gone(was: List<Message>, now: List<Message>, whole: Boolean): List<Id> {
            val here = now.mapTo(HashSet()) { it.id }
            val from = if (whole) 0 else was.indexOfFirst { it.id in here }
            val missing = if (from < 0) emptyList() else was.drop(from).map { it.id }.filter { it !in here }
            val known = was.filter { it.takenDown }.mapTo(HashSet()) { it.id }
            return missing + now.filter { it.takenDown && it.id !in known }.map { it.id }
        }
    }
}
