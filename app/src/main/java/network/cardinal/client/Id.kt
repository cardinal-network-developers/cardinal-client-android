package network.cardinal.client

import network.cardinal.client.wire.Ref

/**
 * An id, a key or a voice the service gave: its bytes, whole or as short as
 * a reply gave it. Equal where the bytes are, so it can key a map, which a
 * ByteArray cannot. Hex ([hex], and [toString]) only where a person sees it
 * or text must name it: a file of the app's, a preference, an intent. The
 * bytes are never changed after. Serializable, since Android keeps a list's
 * keys by saving them.
 */
class Id(private val of: ByteArray) : java.io.Serializable {
    private val hash = of.contentHashCode()

    /** It as a request's ref: bytes name this id and nothing else (`apps.md`, Numbers). */
    val ref: Ref get() = Ref.Id(of)

    /** Its bytes, to send: read, never written. */
    val bytes: ByteArray get() = of

    val hex: String get() = of.toHex()

    val isEmpty: Boolean get() = of.isEmpty()

    /** Whether it begins with [start]'s bytes. */
    fun startsWith(start: Id): Boolean =
        start.of.size <= of.size && start.of.indices.all { start.of[it] == of[it] }

    override fun equals(other: Any?) = other is Id && hash == other.hash && of.contentEquals(other.of)
    override fun hashCode() = hash
    override fun toString() = hex

    companion object {
        private const val serialVersionUID = 1L

        /** No id: whoever is at the other end of a call between two, whose frames name no voice. */
        val NONE = Id(ByteArray(0))

        /** The id hex spells, as the app wrote it down; null where it spells none. */
        fun ofHex(hex: String): Id? = hex.hexBytes()?.takeIf { it.isNotEmpty() }?.let(::Id)
    }
}

/**
 * A conversation: a person's, or a group's. An id alone does not say which.
 * Its [key] (and [toString]) is how text names it: a notification's tag, an
 * intent, a preference or a folder.
 */
data class ConversationId(val id: Id, val group: Boolean) : java.io.Serializable {
    /** The id as a request's ref: whom a person's is with, or which group. */
    val ref: Ref get() = id.ref

    /** A request's `who`: a person; null for a group's. */
    val whoRef: Ref? get() = if (group) null else ref

    /** A request's `group`: a group; null for a person's. */
    val groupRef: Ref? get() = if (group) ref else null

    val key: String get() = if (group) GROUP_ID + id.hex else id.hex

    override fun toString() = key

    companion object {
        private const val serialVersionUID = 1L

        /** What the key of a group's conversation starts with, to tell it from a person's. */
        private const val GROUP_ID = "g:"

        fun with(person: Id) = ConversationId(person, group = false)
        fun of(group: Id) = ConversationId(group, group = true)

        /** The conversation a [key] names; null where it names none. */
        fun ofKey(key: String): ConversationId? =
            if (key.startsWith(GROUP_ID)) Id.ofHex(key.substring(GROUP_ID.length))?.let(::of)
            else Id.ofHex(key)?.let(::with)
    }
}
