package network.cardinal.client

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class KeptTest {
    private val ben = ConversationId.with(Id.ofHex("0b".repeat(32))!!)
    private val club = ConversationId.of(Id.ofHex("0c".repeat(16))!!)
    private val file = File(Files.createTempDirectory("drafts").toFile(), "drafts")

    private fun drafts() = Drafts(file) { "secret" !in it }

    @Test
    fun draftsAreThereAgain() {
        drafts().apply {
            keep(ben, "half a \"sentence\"\nand more")
            keep(club, "who brings")
            writeNow()
        }
        drafts().apply {
            assertEquals("half a \"sentence\"\nand more", of(ben))
            assertEquals("who brings", of(club))
            keep(club, "")
            keep(ben, "")
            writeNow()
        }
        assertFalse("nothing is left of what was sent or cleared", file.exists())
    }

    @Test
    fun whatMayNotBeWrittenDownIsNot() {
        drafts().apply {
            keep(ben, "a secr")
            writeNow()
            // More of it is typed: what was there of it goes too, and here it stays.
            keep(ben, "a secret")
            keep(club, "who brings")
            writeNow()
            assertEquals("a secret", of(ben))
        }
        assertFalse("secr" in file.readText())
        assertEquals("", drafts().of(ben))
        assertEquals("who brings", drafts().of(club))
    }

    @Test
    fun aDraftGoesWithItsConversation() {
        val now = ConversationId.of(Id.ofHex("0d".repeat(16))!!)
        val moved = Person("Supper club", now, true, false, 0, "", moves = Moves(was = club.id))
        drafts().apply {
            keep(ben, "to nobody")
            keep(club, "who brings")
            only(listOf(moved))
            writeNow()
        }
        assertEquals("", drafts().of(ben))
        assertEquals("", drafts().of(club))
        assertEquals("who brings", drafts().of(now))
    }

    @Test
    fun aFileThatIsBrokenIsNone() {
        file.writeText("{\"half")
        assertEquals("", drafts().of(ben))
        assertFalse(file.exists())
    }

    @Test
    fun everyPageIsOpenedAgain() {
        val key = ProgramKey("Notes, or so", "org.notes", "Ana's phone")
        val id = Id.ofHex("0e".repeat(16))!!
        val all = listOf(
            Screen.People, Screen.Chat(ben), Screen.Chat(club), Screen.About(ben), Screen.Connection(ben), Screen.Keeping(ben),
            Screen.Keeping(ben, Screen.Part(SettingsPart.STORAGE), offering = true), Screen.Files, Screen.Apps, Screen.AppsWith(ben), Screen.OfApp("0f", "Lists"), Screen.OfApp("", "Others", ben), Screen.Devices, Screen.Review,
            Screen.ReachPeople, Screen.OtherDevices, Screen.Seen, Screen.Add(true), Screen.Add(false), Screen.Settings,
            Screen.OfProgram(key), Screen.OfKind(key, id), Screen.Things("Lists"), Screen.OneThing(id, "Lists"),
        ) + SettingsPart.entries.map(Screen::Part)
        for (s in all) assertEquals(s, screenOf(s.inWords()))
        // Its code is no more.
        assertEquals(Screen.About(ben), screenOf(Screen.HelpBack(ben).inWords()))
        for (none in listOf(listOf(), listOf("chat"), listOf("chat", "xy"), listOf("part", "NONE"), listOf("else"))) assertNull(screenOf(none))
    }
}
