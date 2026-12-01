package network.cardinal.client

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the phone tells of, and what it takes away. */
class NotifyTest {
    private fun theirs(id: String, time: Long = 100) = Said(anId(id), false, "text $id", time)
    private fun mine(id: String, time: Long = 100) = Said(anId(id), true, "mine $id", time)

    @Test
    fun aNewMessageIsToldOfWithASound() {
        val d = decide(1, listOf(mine("a"), theirs("b")), emptySet(), primedAt = 0)
        assertEquals(Notice.Show(listOf(theirs("b")), alert = true), d.notice)
        assertEquals(setOf(anId("b")), d.notified)
    }

    @Test
    fun aSecondMessageAddsALineAndSoundsAgain() {
        val d = decide(2, listOf(theirs("b"), theirs("c")), setOf(anId("b")), primedAt = 0, showing = listOf("b:text b"))
        assertEquals(Notice.Show(listOf(theirs("b"), theirs("c")), alert = true), d.notice)
        assertEquals(setOf(anId("b"), anId("c")), d.notified)
    }

    @Test
    fun aMessageToldOfIsNotToldOfAgain() {
        // As after the service restarted: what was told of is remembered.
        val d = decide(1, listOf(theirs("b")), setOf(anId("b")), primedAt = 0)
        assertEquals(Notice.Leave, d.notice)
        assertEquals(setOf(anId("b")), d.notified)
    }

    @Test
    fun thisPersonsOwnMessagesAreNeverToldOf() {
        // From any of their devices: the service says `mine` of them all.
        val d = decide(0, listOf(theirs("a"), mine("b"), mine("c")), emptySet(), primedAt = 0)
        assertEquals(Notice.Cancel, d.notice)
        assertEquals(emptySet<String>(), d.notified)
        assertEquals(emptyList<Said>(), unreadOf(listOf(mine("b")), 1))
    }

    @Test
    fun readAnywhereTakesTheNotificationAway() {
        val d = decide(0, listOf(theirs("b")), setOf(anId("b")), primedAt = 0, showing = listOf("b:text b"))
        assertEquals(Notice.Cancel, d.notice)
        assertEquals(emptySet<String>(), d.notified)
    }

    @Test
    fun theConversationOnTheScreenIsNotToldOf() {
        val d = decide(1, listOf(theirs("b")), emptySet(), primedAt = 0, open = true)
        assertEquals(Notice.Cancel, d.notice)
        // And it is not told of later, when the window closes before it is read.
        assertEquals(setOf(anId("b")), d.notified)
        assertEquals(Notice.Leave, decide(1, listOf(theirs("b")), d.notified, primedAt = 0).notice)
    }

    @Test
    fun whatWasThereBeforeIsNotedAndNotToldOf() {
        val first = decide(2, listOf(theirs("a"), theirs("b")), emptySet(), primedAt = 500, priming = true)
        assertEquals(Notice.Leave, first.notice)
        assertEquals(setOf(anId("a"), anId("b")), first.notified)
        // A message from before that comes in later, as a new device catches up.
        val late = decide(3, listOf(theirs("a"), theirs("b"), theirs("old", time = 10)), first.notified, primedAt = 500)
        assertEquals(Notice.Leave, late.notice)
        // A new one is told of, with the rest still unread.
        val now = decide(4, listOf(theirs("a"), theirs("b"), theirs("old", 10), theirs("new", 900)), late.notified, 500)
        assertTrue((now.notice as Notice.Show).alert)
        assertEquals(listOf(anId("a"), anId("b"), anId("old"), anId("new")), (now.notice as Notice.Show).lines.map { it.id })
    }

    @Test
    fun aReplyIsShownWithoutASound() {
        val before = listOf(theirs("b"))
        val after = before + mine("r")
        val d = decide(1, after, setOf(anId("b")), primedAt = 0, showing = shownAs(before))
        assertEquals(Notice.Show(after, alert = false), d.notice)
        // Unchanged, it is shown again only when asked, as after a reply that did not go.
        assertEquals(Notice.Leave, decide(1, after, setOf(anId("b")), 0, showing = shownAs(after)).notice)
        assertEquals(Notice.Show(after, false), decide(1, after, setOf(anId("b")), 0, showing = shownAs(after), force = true).notice)
    }

    @Test
    fun aNotificationSwipedAwayIsNotPutBackForAChange() {
        val d = decide(1, listOf(theirs("b"), mine("r")), setOf(anId("b")), primedAt = 0, showing = null)
        assertEquals(Notice.Leave, d.notice)
    }

    @Test
    fun anEditedMessageChangesTheLineQuietly() {
        val edited = Said(anId("b"), false, "changed", 100)
        val d = decide(1, listOf(edited), setOf(anId("b")), primedAt = 0, showing = shownAs(listOf(theirs("b"))))
        assertEquals(Notice.Show(listOf(edited), alert = false), d.notice)
    }

    @Test
    fun aNotificationShowsTheNewestLines() {
        val many = (1..12).map { theirs("m$it") }
        val lines = noticeLines(many, 12)
        assertEquals(NOTICE_LINES, lines.size)
        assertEquals(anId("m12"), lines.last().id)
    }

    @Test
    fun messagesAndConversationsAreReadAsTheServiceSaysThem() {
        val photo = fixture(JSONObject(
            """{"id":"x","mine":false,"text":"","time":5,"from":"Sam",
               "attachments":[{"name":"a.jpg","type":"image/jpeg"},{"name":"b.txt","type":"text/plain"}]}""",
        ))
        assertEquals(Said(anId("x"), false, "Photo and 1 more", 5, "Sam"), saidFrom(photo))
        val c = fixture("""{"id":"ab","name":"Sam","unread":2,"picture":null,"last":{"mine":false,"text":"hi","time":1}}""")
        val t = talkFrom(c)
        assertEquals(Talk(aChat("ab"), "Sam", 2, null, t.seen), t)
        val g = groupTalkFrom(fixture("""{"group":"cd","name":"Walk","unread":0,"last":null}"""))
        assertEquals(GROUP_ID + "cd", g.id.key)
        assertTrue(g.id.group)
        assertEquals("Missed call from Sam", missedCallLine("Sam"))
    }

    @Test
    fun aCopyFromAnotherDeviceIsToldOfOnceByWhereAndItsStart() {
        val clip = fixture(JSONObject().put("text", "first line\nsecond").put("from", "Saint Joseph").put("here", false))
        val news = clipIsNews(clip, null)
        assertEquals("Saint Joseph" to "first line\nsecond", news)
        assertEquals("Copied on Saint Joseph" to "first line…", clipTold(news!!.first, news.second))
        assertEquals(null, clipIsNews(clip, news))
        assertEquals(null, clipIsNews(fixture(JSONObject().put("text", "x").put("from", "desk").put("here", true)), null))
        assertEquals(null, clipIsNews(fixture(JSONObject().put("text", JSONObject.NULL)), null))
        assertEquals(81, clipTold("a", "x".repeat(100)).second.length)
    }

    @Test
    fun aCallTakenOnAnotherDeviceIsNotMissed() {
        assertTrue(takenElsewhere(anId("c1"), anId("c1"), "answered_elsewhere"))
        assertTrue(takenElsewhere(anId("c1"), anId("c1"), "declined_elsewhere"))
        assertFalse(takenElsewhere(anId("c1"), anId("c1"), "missed"))
        // A group declined while its call rang, here: not a missed call either.
        assertTrue(takenElsewhere(anId("c1"), anId("c1"), "declined"))
        assertFalse(takenElsewhere(anId("c1"), anId("c0"), "answered_elsewhere"))
        assertFalse(takenElsewhere(anId("c1"), null, null))
    }

    @Test
    fun messagesAlertOnTheirOwnChannelUnlessQuietAndWakeOnlyAnAsleepScreen() {
        assertEquals("messages-alert", messagesChannel(quiet = false))
        assertEquals("messages-quiet", messagesChannel(quiet = true))
        assertTrue(wakesScreen(alert = true, quiet = false, interactive = false))
        assertFalse(wakesScreen(alert = true, quiet = false, interactive = true))
        assertFalse(wakesScreen(alert = true, quiet = true, interactive = false))
        assertFalse(wakesScreen(alert = false, quiet = false, interactive = false))
    }
}
