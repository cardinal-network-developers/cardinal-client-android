package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The base encoding against the node's vectors (`vectors/encoding.json`), and the interface's tables. */
class BaseTest {
    private val vectors = JSONObject(javaClass.getResource("/vectors/encoding.json")!!.readText())

    @Test
    fun every_valid_vector_decodes_renders_and_encodes_back() {
        val valid = vectors.getJSONArray("valid")
        assertTrue(valid.length() > 20)
        for (i in 0 until valid.length()) {
            val v = valid.getJSONObject(i)
            val bytes = v.getString("hex").hexBytes()!!
            val value = Base.decode(bytes)
            assertEquals(v.getString("name"), v.getString("text"), Base.render(value))
            assertArrayEquals(v.getString("name"), bytes, Base.encode(value))
        }
    }

    @Test
    fun every_invalid_vector_is_refused() {
        val invalid = vectors.getJSONArray("invalid")
        assertTrue(invalid.length() > 20)
        for (i in 0 until invalid.length()) {
            val v = invalid.getJSONObject(i)
            val bytes = v.getString("hex").hexBytes()!!
            val refused = runCatching { Base.decode(bytes) }.exceptionOrNull()
            assertTrue("${v.getString("name")} was read", refused is Malformed)
        }
    }

    @Test
    fun integers_beyond_two_to_the_sixty_are_not_written() {
        assertArrayEquals("f8ffffffffffffff7f".hexBytes(), Base.encode((1L shl 60) - 1))
        assertThrows(IllegalArgumentException::class.java) { Base.encode(1L shl 60) }
        assertThrows(IllegalArgumentException::class.java) { Base.encode(-(1L shl 60) - 1) }
    }

    @Test
    fun the_tables_number_every_request_once() {
        val numbers = Api.requests.map { it.n }
        assertEquals(numbers.size, numbers.toSet().size)
        assertEquals(1L, Api.spec("hello").n)
        assertEquals(35L, Api.spec("say").n)
        assertEquals(Api.Page.Before, Api.spec("messages").page)
        assertEquals(Api.Page.After, Api.spec("conversations").page)
        assertEquals(Api.Page.Whole, Api.spec("say").page)
        // No longer answered, and so not asked.
        assertThrows(IllegalArgumentException::class.java) { Api.spec("recover-keep-succession") }
        for (r in Api.requests) {
            for (f in r.args + r.reply) {
                var t = f.ty
                while (t is Api.Ty.Of) t = t.item
                if (t is Api.Ty.Rec) assertTrue("${r.name}.${f.name}: ${t.name}", t.name in Api.records)
            }
        }
    }

    @Test
    fun a_request_is_one_record_numbered_as_the_tables_say() {
        val req = request("say", "who" to HexId("00ff"), "text" to "hi", "attach" to listOf("/a"), "reply_to" to null)
        assertEquals("{0: 35, 1: h'00ff', 2: \"hi\", 4: [\"/a\"]}", Base.render(Base.decode(Api.encode(req))))
        // A name, or the start of an id typed, goes as text.
        val typed = request("messages", "who" to "Ana", "limit" to 5)
        assertEquals("{0: 34, 1: \"Ana\", 4: 5}", Base.render(Base.decode(Api.encode(typed))))
        assertEquals("{0: 3, 1: 1}", Base.render(Base.decode(Api.encode(request("watch", "window" to true)))))
        assertThrows(IllegalArgumentException::class.java) { Api.encode(request("say", "nobody" to "x")) }
        assertThrows(IllegalArgumentException::class.java) { Api.encode(request("say", "text" to 3)) }
    }

    @Test
    fun a_reply_is_read_by_name_with_ids_as_hex() {
        val wire = Record()
            .with(0, 0L)
            .with(2, listOf(
                Record().with(2, "abcd".hexBytes()!!).with(5, "Sam").with(13, 2L).with(12, 1L)
                    .with(4, Record().with(2, 1L).with(3, "hi").with(4, 7L))
                    .with(99, "a field this client does not know"),
            ))
            .with(3, 0L)
        val reply = Api.reply(request("conversations"), Base.encode(wire))
        assertFalse(reply.optBoolean("more"))
        val c = reply.recs("conversations").single()
        assertEquals("abcd", c.getString("id"))
        assertEquals("Sam", c.optString("name"))
        assertEquals(2, c.optInt("unread"))
        assertTrue(c.optBoolean("trusted"))
        assertTrue(c.optRec("last")!!.optBoolean("mine"))
        assertEquals(7L, c.optRec("last")!!.getLong("time"))
        assertFalse(c.has("99"))
        assertNull(c.optRec("reach"))
        val p = personFrom(c)
        assertEquals(aChat("abcd"), p.id)
        assertEquals("You: hi", p.preview)
    }

    @Test
    fun a_no_is_the_services_words_and_its_number() {
        val no = Base.encode(Record().with(0, Api.NEEDS_FOR).with(1, "say whom"))
        val e = assertThrows(ServiceError::class.java) { Api.reply(request("accept"), no) }
        assertEquals("say whom", e.message)
        assertEquals(Api.NEEDS_FOR, e.status)
        // No words: called by its status's name.
        val bare = Base.encode(Record().with(0, Api.UNKNOWN).with(1, ""))
        assertEquals("unknown request", assertThrows(ServiceError::class.java) { Api.reply(request("me"), bare) }.message)
        // Without why at all, it is not what an error's reply is (read as strictly as the reference).
        assertThrows(network.cardinal.client.wire.NotAsDeclared::class.java) {
            Api.reply(request("me"), Base.encode(Record().with(0, Api.UNKNOWN)))
        }
    }

    @Test
    fun ids_go_as_bytes_and_what_is_typed_as_text() {
        // An id the service gave, whole or as short as it gave it, goes as its bytes.
        val full = "ab".repeat(32)
        assertEquals(
            "{0: 34, 1: h'$full'}",
            Base.render(Base.decode(Api.encode(request("messages", "who" to HexId(full))))),
        )
        assertEquals(
            "{0: 34, 1: h'0011223344556677'}",
            Base.render(Base.decode(Api.encode(request("messages", "who" to HexId("0011223344556677"))))),
        )
        // Hex a person typed, or a name that looks like hex, is text: as bytes it would name no id.
        assertEquals(
            "{0: 34, 1: \"cafe\"}",
            Base.render(Base.decode(Api.encode(request("messages", "who" to "cafe")))),
        )
    }

    @Test
    fun a_hosts_key_is_sent_as_the_sheet_prints_it_and_the_bytes_never() {
        val key = "5a".repeat(32)
        // As the sheet prints it, in field 3 (D312); field 4, the bytes, is no longer used.
        val printed = "bdd5-mpjt-5bdd"
        val restore = request("restore-from-host", "words" to "w", "at" to "10.0.0.2:7171", "key" to printed)
        assertEquals(
            "{0: 172, 1: \"w\", 2: \"10.0.0.2:7171\", 3: \"$printed\"}",
            Base.render(Base.decode(Api.encode(restore))),
        )
        // The sheet lists each host's key as bytes, in field 4; field 2, the old text, is read no more.
        val sheet = Record().with(0, 0L).with(
            2,
            listOf(Record().with(1, listOf("10.0.0.2:7171")).with(2, "an old sheet key").with(3, "nuc").with(4, key.hexBytes()!!)),
        )
        val hosts = alwaysOnFrom(Api.reply(request("recovery-sheet"), Base.encode(sheet)))
        assertEquals(listOf(AlwaysOn("nuc", anId(key))), hosts)
        val old = Record().with(0, 0L).with(2, listOf(Record().with(2, "an old sheet key").with(3, "nuc")))
        assertEquals(listOf(AlwaysOn("nuc", anId(""))), alwaysOnFrom(Api.reply(request("host-off"), Base.encode(old))))
    }

    @Test
    fun too_large_says_which_item_and_the_rest_is_still_asked_for() {
        val no = Base.encode(Record().with(0, Api.TOO_LARGE).with(1, "too large").with(2, 3L).with(3, "0a0b".hexBytes()!!))
        val e = assertThrows(ServiceError::class.java) { Api.reply(request("conversations"), no) }
        assertEquals(Api.TOO_LARGE, e.status)
        assertEquals(3L, e.at)
        assertEquals(anId("0a0b"), e.id)
        // Another error says no more than why.
        val other = assertThrows(ServiceError::class.java) {
            Api.reply(request("conversations"), Base.encode(Record().with(0, Api.FAILED).with(1, "no")))
        }
        assertNull(other.at)
        assertNull(other.id)

        // Page by page, past the one item too large on its own.
        val asked = mutableListOf<Long?>()
        val all = LinkByName.paged(request("conversations")) { r ->
            val after = r.args["after"] as Long?
            asked += after
            when (after) {
                null -> rec("conversations" to listOf(rec("name" to "A")), "more" to true, "next" to 1)
                1L -> throw ServiceError("too large", Api.TOO_LARGE, at = 1)
                else -> rec("conversations" to listOf(rec("name" to "C")), "more" to false)
            }
        }
        assertEquals(listOf(null, 1L, 2L), asked)
        assertEquals(listOf("A", "C"), all.recs("conversations").map { it.optString("name") })
        assertFalse(all.optBoolean("more"))
        // The first item too large: the rest still comes.
        val rest = LinkByName.paged(request("conversations")) { r ->
            if (r.args["after"] == null) throw ServiceError("too large", Api.TOO_LARGE, at = 0)
            rec("conversations" to listOf(rec("name" to "B")), "more" to false)
        }
        assertEquals(listOf("B"), rest.recs("conversations").map { it.optString("name") })
        // Without saying which, it is the answer.
        assertThrows(ServiceError::class.java) {
            LinkByName.paged(request("conversations")) { throw ServiceError("too large", Api.TOO_LARGE) }
        }
        // And a page of its own is asked for once.
        var once = 0
        LinkByName.paged(request("conversations", "after" to 5L)) { once += 1; rec("more" to true, "next" to 9) }
        assertEquals(1, once)
    }

    @Test
    fun the_programs_report_is_one_record_numbered_as_a_reply() {
        val holds = Record().with(1, 2_400_000L).with(2, 1L).with(5, 12L).with(7, 3L).with(9, 100L)
        val said = Record().with(0, 0L).with(2, holds).with(3, "The Cardinal data in /x was written by an earlier version.")
            .with(4, "other").with(5, "earlier")
        val store = storeFrom(Api.said("--store", Base.encode(said)))
        assertTrue(store.refused)
        assertTrue(store.earlier)
        assertTrue(store.identity)
        assertEquals(3L, store.spaces)
        assertEquals(2_400_100L, store.bytes)
        assertEquals(0L, Api.said("--clear", Base.encode(Record().with(0, 0L))).map.size.toLong())
        val no = Base.encode(Record().with(0, Api.FAILED).with(1, "Cardinal is running on this data. Stop it first."))
        assertEquals(
            "Cardinal is running on this data. Stop it first.",
            assertThrows(ServiceError::class.java) { Api.said("--clear", no) }.message,
        )
        // A line of JSON, as an older program wrote, is not a record.
        assertThrows(Malformed::class.java) { Api.said("--store", "{\"store\": \"current\"}\n".toByteArray()) }
    }

    @Test
    fun pages_are_put_together_list_by_list() {
        val spec = Api.spec("groups")
        val one = rec("groups" to listOf(rec("name" to "A")), "offers" to emptyList<Rec>(), "more" to true, "next" to 1)
        val two = rec("groups" to listOf(rec("name" to "B")), "offers" to listOf(rec("name" to "C")), "more" to false)
        val all = Api.joined(spec, listOf(one, two))
        assertEquals(listOf("A", "B"), all.recs("groups").map { it.optString("name") })
        assertEquals(listOf("C"), all.recs("offers").map { it.optString("name") })
        assertFalse(all.optBoolean("more"))
        assertFalse(all.has("next"))
    }

    @Test
    fun events_and_frames_are_known_by_key_zero() {
        val changed = Base.encode(Record().with(0, 1L).with(1, 7L))
        assertEquals("changed" to 7L, Api.stream("watch", changed)!!.let { it.first to it.second.optLong("seq") })
        assertNull(Api.stream("watch", Base.encode(Record().with(0, 9L))))
        val audio = Frames.read(Frames.audio(byteArrayOf(1, 2, 3)))!!
        assertTrue(audio.audio)
        assertArrayEquals(byteArrayOf(1, 2, 3), audio.bytes)
        assertEquals("{0: 1, 1: h'010203'}", Base.render(Base.decode(Frames.audio(byteArrayOf(1, 2, 3)))))
        val video = Frames.read(Frames.other(byteArrayOf(9), VIDEO_FORMAT_BYTES))!!
        assertFalse(video.audio)
        assertArrayEquals(VIDEO_FORMAT_BYTES, video.format)
        val voice = byteArrayOf(6, 6, 6, 6, 6, 6, 6, 6)
        val from = Frames.read(Base.encode(Record().with(0, 1L).with(1, byteArrayOf(5)).with(3, voice)))!!
        assertArrayEquals(voice, from.from)
        // A voice is eight bytes (`call-media`'s table): one of another length is not a frame.
        assertThrows(Malformed::class.java) {
            Frames.read(Base.encode(Record().with(0, 1L).with(1, byteArrayOf(5)).with(3, byteArrayOf(6))))
        }
    }
}
