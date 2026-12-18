package network.cardinal.client

import kotlinx.coroutines.runBlocking
import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Ref
import network.cardinal.client.wire.Typed
import network.cardinal.client.wire.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pages asked and put together as the crate's client asks them
 * (crates/interface/src/export.rs, `one_page` and the paging rules; and
 * `client::Pages` going past what is too large, as `ask_past`), against
 * services of the test's own that cut their answers as the node does,
 * from the request's bytes alone: so the way by name and the typed way
 * are held to the same service, and to each other where their rules are
 * the same.
 */
class PagingTest {
    /** A service: what each message asked was, and the reply to it. */
    private abstract class Service {
        val asked = mutableListOf<String>()

        abstract fun answer(r: Record): Record

        fun reply(msg: ByteArray): ByteArray {
            asked += msg.toHex()
            return Base.encode(answer(Base.decodeRecord(msg)))
        }

        fun <R : Typed> typed(args: Args<R>): R = Wire.paged(args, ServiceLink.MAX_PAGES) { q -> ServiceLink.replyTo(q, reply(Wire.encode(q))) }

        fun byName(req: Ask): Rec = LinkByName.paged(req) { q -> LinkByName.replyTo(q, reply(Api.encode(q))) }
    }

    /** Error 4, naming the item too large by its place or its id. */
    private fun tooLarge(at: Long? = null, id: ByteArray? = null) =
        Record().with(0, Api.TOO_LARGE).with(1, "too large").also { r -> at?.let { r[2] = it }; id?.let { r[3] = it } }

    /**
     * A folder of [names], cut by position as the node cuts `files`: from
     * `after`, at most [perPage] to a page (and `limit`), a page ending
     * before an item too large ([huge]), which is error 4 where it is the
     * first of its page.
     */
    private class Folder(val names: List<String>, val perPage: Int, val huge: Set<Int> = emptySet()) : Service() {
        override fun answer(r: Record): Record {
            val after = (r[2] as Long?)?.toInt() ?: 0
            val limit = (r[3] as Long?)?.toInt() ?: Int.MAX_VALUE
            if (after in huge) return Record().with(0, Api.TOO_LARGE).with(1, "too large").with(2, after.toLong())
            var end = after
            while (end < names.size && end - after < minOf(perPage, limit) && end !in huge) end += 1
            val page = (after until minOf(end, names.size)).map { Record().with(3, false).with(5, names[it]) }
            val out = Record().with(0, 0L).with(2, page).with(3, (r[1] as String?).orEmpty())
                .with(4, Record().with(1, "mine")).with(5, end < names.size)
            if (end < names.size) out[6] = end.toLong()
            return out
        }
    }

    /**
     * A conversation of [count] messages, the newest last, each with its
     * number in its id: cut back from the newest as the node cuts
     * `messages`, from before `before`, at most [perPage] to a page (and
     * `limit`), a page ending before a message too large ([huge]), which
     * is error 4, by its id, where it is the newest of its page.
     */
    private class Talk(val count: Int, val perPage: Int, val huge: Set<Int> = emptySet()) : Service() {
        fun id(i: Int) = ByteArray(16) { (i shr (8 * (it % 2))).toByte() }

        fun message(i: Int) = Record().with(1, emptyList<Any>()).with(2, false).with(4, id(i)).with(5, i % 2 == 0)
            .with(7, emptyList<Any>()).with(11, "message $i")

        override fun answer(r: Record): Record {
            val before = (r[3] as ByteArray?)?.let { b -> (0 until count).first { id(it).contentEquals(b) } } ?: count
            val limit = (r[4] as Long?)?.toInt() ?: Int.MAX_VALUE
            if (before - 1 in huge) return Record().with(0, Api.TOO_LARGE).with(1, "too large").with(3, id(before - 1))
            var from = before
            while (from > 0 && before - from < minOf(perPage, limit) && from - 1 !in huge) from -= 1
            val out = Record().with(0, 0L).with(3, (from until before).map(::message)).with(4, "Sam").with(5, from > 0)
            if (from > 0) out[6] = id(from)
            return out
        }
    }

    private val names = (0 until 23).map { "file $it" }

    @Test
    fun a_listing_comes_page_after_page_past_what_is_too_large_alike() {
        for (huge in listOf(emptySet(), setOf(5), setOf(0), setOf(4, 5, 6), setOf(22), setOf(19, 20, 21, 22))) {
            val old = Folder(names, 4, huge)
            val new = Folder(names, 4, huge)
            val byName = old.byName(request("files", "path" to "Documents"))
            val typed = new.typed(Asks.Files(path = "Documents"))
            assertEquals("$huge: the same asked", old.asked, new.asked)
            assertEquals("$huge: the same shown", byName.recs("files").map(::fileFrom), typed.files.map(::fileFrom))
            assertEquals(names.filterIndexed { i, _ -> i !in huge }, typed.files.map { it.name })
            assertEquals(false to null, typed.more to typed.next)
            assertEquals("Documents", typed.path)
        }
    }

    @Test
    fun every_item_too_large_is_an_empty_answer() {
        val all = Folder(names.take(3), 4, setOf(0, 1, 2))
        val typed = all.typed(Asks.Files(path = ""))
        assertTrue(typed.files.isEmpty())
        assertEquals(false, typed.more)
        // Error 4 at 0, 1, 2, then the page past the last: empty, no more.
        assertEquals(4, all.asked.size)
    }

    @Test
    fun a_page_asked_for_itself_is_that_page_alone() {
        for (args in listOf(Asks.Files(path = "", limit = 2), Asks.Files(path = "", after = 8), Asks.Files(path = "", after = 8, limit = 3))) {
            val s = Folder(names, 4)
            val page = s.typed(args)
            assertEquals(1, s.asked.size)
            assertTrue("more comes after it, and is said", page.more && page.next != null)
        }
        // Of one too large, the page from past it.
        val s = Folder(names, 4, setOf(8))
        val page = s.typed(Asks.Files(path = "", after = 8, limit = 3))
        assertEquals(listOf("file 9", "file 10", "file 11"), page.files.map { it.name })
        assertEquals(2, s.asked.size)
        // Back from the newest, the same: `limit`, or `before`.
        val t = Talk(30, 10)
        val newest = t.typed(Asks.Messages(who = anId("0cb462a511ad81e3").ref, limit = 5))
        assertEquals((25 until 30).map { "message $it" }, newest.messages.map { it.text })
        assertTrue(newest.more && newest.next!!.contentEquals(t.id(25)))
        assertEquals(1, t.asked.size)
    }

    @Test
    fun a_page_that_adds_nothing_ends_the_asking() {
        // A service that says more comes, and gives nothing.
        val s = object : Service() {
            override fun answer(r: Record): Record {
                val after = (r[2] as Long?) ?: 0L
                return Record().with(0, 0L).with(2, emptyList<Any>()).with(3, "").with(4, Record().with(1, "mine"))
                    .with(5, true).with(6, after + 1)
            }
        }
        val got = s.typed(Asks.Files(path = ""))
        assertTrue(got.files.isEmpty())
        assertEquals(false to null, got.more to got.next)
        // The first page, then one more that added nothing.
        assertEquals(2, s.asked.size)
    }

    @Test
    fun going_past_must_move_forward() {
        // Error 4 naming an item before where the page began: the error is the answer.
        val behind = object : Service() {
            override fun answer(r: Record): Record = tooLarge(at = 0L)
        }
        val e = assertThrows(ServiceError::class.java) { behind.typed(Asks.Files(path = "", after = 5)) }
        assertEquals(Api.TOO_LARGE to 0L, e.status to e.at)
        assertEquals(1, behind.asked.size)
        // Error 4 naming the id it was asked before: the same.
        val same = object : Service() {
            override fun answer(r: Record): Record = tooLarge(id = (r[3] as ByteArray?) ?: ByteArray(16) { 7 })
        }
        val again = assertThrows(ServiceError::class.java) { same.typed(Asks.Messages(who = anId("0cb462a511ad81e3").ref)) }
        assertTrue(again.id!!.bytes.contentEquals(ByteArray(16) { 7 }))
        // Asked before 7, then before 7 again: that is the answer.
        assertEquals(2, same.asked.size)
        // Error 4 naming nothing: the answer.
        val unnamed = object : Service() {
            override fun answer(r: Record): Record = tooLarge()
        }
        assertThrows(ServiceError::class.java) { unnamed.typed(Asks.Files(path = "")) }
        assertEquals(1, unnamed.asked.size)
        // A service that would never stop is asked no more than so many times.
        val endless = object : Service() {
            override fun answer(r: Record): Record = tooLarge(at = (r[2] as Long?) ?: 0L)
        }
        assertThrows(ServiceError::class.java) { endless.typed(Asks.Files(path = "")) }
        assertEquals(ServiceLink.MAX_PAGES, endless.asked.size)
    }

    @Test
    fun a_conversation_without_a_page_of_its_own_comes_whole_back_from_the_newest() {
        val t = Talk(47, 10, setOf(30, 12, 13))
        val all = t.typed(Asks.Messages(who = anId("0cb462a511ad81e3").ref))
        assertEquals((0 until 47).filter { it !in setOf(30, 12, 13) }.map { "message $it" }, all.messages.map { it.text })
        assertEquals(false to null, all.more to all.next)
        assertEquals("Sam", all.name)
    }

    /**
     * What a conversation shows (the app's own [messagesBack], as many pages
     * back as the person went), typed, is what the way by name showed and
     * asked, with a message too large for a reply passed over.
     */
    @Test
    fun a_conversation_shows_what_it_showed_page_by_page() = runBlocking {
        val person = "0cb462a511ad81e3"
        val group = GROUP_ID + "5f9a87a001479485126e0c7c2b6dd8f2efbd5ffafb72960cdd48f021f9142df4"
        for (huge in listOf(emptySet(), setOf(449), setOf(260), setOf(199, 200), (240 until 255).toSet())) {
            for (pages in 1..4) {
                for (id in listOf(person, group)) {
                    val old = Talk(450, 120, huge)
                    val new = Talk(450, 120, huge)
                    val byName = messagesBackByName(id, pages) { old.byName(it) }
                    val typed = messagesBack(aChat(id), pages) { new.typed(it) }
                    assertEquals("$huge $pages: the same asked", old.asked, new.asked)
                    assertEquals("$huge $pages: the same shown", byName, typed)
                    assertFalse(typed.first.any { m -> huge.any { m.text == "message $it" } })
                }
            }
        }
        // The one change: more than 20 too large in a row ended the way by
        // name's page with error 4; the pager goes on past them, as the
        // crate's does, while each is another than the last.
        val old = Talk(450, 120, (200 until 225).toSet())
        val new = Talk(450, 120, (200 until 225).toSet())
        assertThrows(ServiceError::class.java) { runBlocking { messagesBackByName(person, 3) { old.byName(it) } } }
        val (shown, more) = messagesBack(aChat(person), 3) { new.typed(it) }
        assertEquals((80 until 200).map { "message $it" } + (225 until 450).map { "message $it" }, shown.map { it.text })
        assertTrue(more)
    }

    /**
     * A Basic's nodes (`basic-nodes`, D311.4), cut as the node cuts them:
     * in node-id order from `after`, at most [perPage] to a page (and
     * `limit`), with `more` and `next`.
     */
    private class Nodes(val count: Int, val perPage: Int) : Service() {
        fun id(i: Int) = ByteArray(16) { if (it == 15) i.toByte() else 0 }

        override fun answer(r: Record): Record {
            val after = (r[3] as Long?)?.toInt() ?: 0
            val limit = (r[4] as Long?)?.toInt() ?: Int.MAX_VALUE
            val end = minOf(count, after + minOf(perPage, limit))
            val page = (after until end).map {
                Record().with(1, id(it)).with(2, ByteArray(16)).with(3, ByteArray(8)).with(4, true).with(5, emptyList<Any>())
            }
            val out = Record().with(0, 0L).with(2, page).with(3, end < count)
            if (end < count) out[4] = end.toLong()
            return out
        }
    }

    @Test
    fun a_basics_nodes_come_page_after_page() {
        val s = Nodes(5, 2)
        val all = s.typed(Asks.BasicNodes(space = Ref.Id(ByteArray(32)), kind = "calendar".toByteArray()))
        assertEquals((0 until 5).map { s.id(it).toList() }, all.nodes.map { it.id.toList() })
        assertEquals(false to null, all.more to all.next)
        assertEquals(3, s.asked.size)
        // A page asked for itself is that page alone.
        val one = Nodes(5, 2).typed(Asks.BasicNodes(space = Ref.Id(ByteArray(32)), kind = "calendar".toByteArray(), after = 2, limit = 2))
        assertEquals(listOf(2, 3).map { s.id(it).toList() }, one.nodes.map { it.id.toList() })
        assertEquals(true to 4L, one.more to one.next)
    }
}
