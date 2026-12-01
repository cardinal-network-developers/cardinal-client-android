package network.cardinal.client

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import network.cardinal.client.wire.Ref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdTest {
    private val sam = Id(byteArrayOf(0x0c, 0xb4.toByte(), 0x62, 0xa5.toByte(), 0x11, 0xad.toByte(), 0x81.toByte(), 0xe3.toByte()))

    @Test
    fun an_id_is_its_bytes_and_keys_a_map() {
        val again = Id(sam.bytes.copyOf())
        assertEquals(sam, again)
        assertEquals(sam.hashCode(), again.hashCode())
        assertEquals("Sam", mapOf(sam to "Sam")[again])
        assertTrue(again in setOf(sam))
        assertNotEquals(sam, Id(sam.bytes.copyOf(7)))
        assertNotEquals(sam, Id(sam.bytes.copyOf().also { it[7] = 0 }))
        assertEquals(Ref.Id(sam.bytes.copyOf()), sam.ref)
    }

    @Test
    fun hex_names_it_where_text_must_and_only_whole() {
        assertEquals("0cb462a511ad81e3", sam.hex)
        assertEquals(sam, Id.ofHex("0cb462a511ad81e3"))
        assertEquals(sam, Id.ofHex("0CB462A511AD81E3"))
        for (no in listOf("", "0", "0cb", "zz", "Sam", "0cb462a511ad81e3 ")) assertNull(no, Id.ofHex(no))
    }

    @Test
    fun a_conversation_is_a_persons_or_a_groups() {
        val hers = ConversationId.with(sam)
        val group = ConversationId.of(sam)
        assertNotEquals(hers, group)
        assertEquals("0cb462a511ad81e3", hers.key)
        assertEquals("g:0cb462a511ad81e3", group.key)
        for (c in listOf(hers, group)) assertEquals(c, ConversationId.ofKey(c.key))
        for (no in listOf("", "g:", "g:x", "clip", "g:0cb", "h:0cb4")) assertNull(no, ConversationId.ofKey(no))
        assertEquals(Ref.Id(sam.bytes), hers.whoRef)
        assertNull(hers.groupRef)
        assertNull(group.whoRef)
        assertEquals(Ref.Id(sam.bytes), group.groupRef)
    }

    @Test
    fun the_start_of_an_identity_is_the_same_person() {
        val whole = Id(sam.bytes + ByteArray(24) { 9 })
        assertTrue(whole.startsWith(sam))
        assertFalse(sam.startsWith(whole))
        assertTrue(sameWho(whole, sam) && sameWho(sam, whole) && sameWho(sam, sam))
        assertFalse(sameWho(whole, Id(byteArrayOf(0x0d))))
        assertFalse("no id is nobody", sameWho(whole, Id.NONE) || sameWho(Id.NONE, sam))
    }

    /** Android keeps a list's keys by saving them: what comes back is the same key. */
    @Test
    fun it_is_kept_as_android_keeps_a_lists_keys() {
        for (kept in listOf<Any>(sam, ConversationId.of(sam))) {
            val out = ByteArrayOutputStream()
            ObjectOutputStream(out).writeObject(kept)
            val back = ObjectInputStream(ByteArrayInputStream(out.toByteArray())).readObject()
            assertEquals(kept, back)
            assertEquals(kept.hashCode(), back.hashCode())
        }
    }
}
