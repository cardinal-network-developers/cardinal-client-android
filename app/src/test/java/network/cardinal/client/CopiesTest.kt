package network.cardinal.client

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files

/** When the copies of files in the app's cache go, and which never do. */
class CopiesTest {
    private val root = Files.createTempDirectory("copies").toFile()
    private val cache = File(root, "cache").apply { mkdirs() }
    private val said = mutableListOf<String>()
    private val copies = Copies(cache) { said += it }
    private val now = System.currentTimeMillis()
    private val ana = ConversationId.with(Id(ByteArray(8) { 1 }))
    private val message = Id(ByteArray(16) { 7 })

    @After
    fun away() {
        Copies.open.clear()
        root.deleteRecursively()
    }

    private fun file(at: String) = File(cache, at).apply {
        parentFile!!.mkdirs()
        writeText("as it was")
    }

    @Test
    fun copiesGoAtTheStartWithTheirFolders() {
        val all = listOf(
            "open/17/plan.txt", "open/version-1-2/plan.txt", "conversations/ana/version-1-2/plan.txt",
            "camera/Photo 1.jpg", "outgoing/plan.txt", "adding/17/a", "sharing/17/0/a", "saving/a", "incoming/a", "thumbs-from/a",
        ).map(::file)
        // One made within the hour may still be being opened.
        copies.clean(now + Copies.NEW / 2)
        assertTrue(all.all { it.exists() })
        copies.clean(now + Copies.NEW * 2)
        assertEquals(emptyList<File>(), all.filter { it.exists() })
        assertFalse(File(cache, "open/17").exists() || File(cache, "sharing/17").exists())
    }

    @Test
    fun aDocumentChangedAndNotSavedBackIsNeverRemoved() {
        val asGiven = file("documents/1/plan.txt").also(copies::wrote)
        val edited = file("documents/2/plan.txt").also(copies::wrote)
        // Even with as many letters as before.
        RandomAccessFile(edited, "rw").use { it.write("AS IT WAS".toByteArray()) }
        // From before copies were marked: not known to be unchanged.
        val unknown = file("documents/3/plan.txt")
        assertFalse(copies.changed(asGiven))
        assertTrue(copies.changed(edited))
        copies.clean(now + Copies.UNUSED * 2)
        assertFalse(asGiven.exists())
        assertEquals("AS IT WAS", edited.readText())
        assertTrue(unknown.exists())
        assertEquals(listOf("2 files under documents were changed and not saved back, and are left there"), said)
    }

    @Test
    fun aDocumentStillOpenToWriteStays() {
        val f = file("documents/1/plan.txt").also(copies::wrote)
        Copies.open += f.path
        copies.clean(now + Copies.NEW * 2)
        assertTrue(f.exists())
        assertEquals(emptyList<String>(), said)
    }

    @Test
    fun picturesStayUntilUnusedForThirtyDays() {
        val all = listOf(file("pictures/a.jpg"), file("thumbs/msg-a.jpg.png"), file("thumbs/file-1.png"))
        copies.clean(now + Copies.UNUSED - Copies.DAY)
        assertTrue(all.all { it.exists() })
        // Used again since: from then on.
        all.forEach { it.setLastModified(now - Copies.UNUSED * 2) }
        all.take(2).forEach(copies::used)
        copies.clean(now)
        assertEquals(listOf(true, true, false), all.map { it.exists() })
        copies.clean(now + Copies.UNUSED + Copies.DAY)
        assertTrue(all.none { it.exists() })
    }

    @Test
    fun aPictureGoesWithItsMessage() {
        fun kept(who: ConversationId, m: Id): List<File> {
            val picture = copies.picture(who, Attached("beach.jpg", 9, 0, m)).relativeTo(cache).path
            return listOf(file(picture), file("thumbs/msg-${File(picture).name}.png"))
        }
        val its = kept(ana, message)
        val others = kept(ana, Id(ByteArray(16) { 8 })) + kept(ConversationId.with(Id(ByteArray(8) { 2 })), message)
        copies.forget(ana, emptyList())
        assertTrue(its.all { it.exists() })
        copies.forget(ana, listOf(message))
        assertTrue(its.none { it.exists() })
        assertTrue(others.all { it.exists() })
    }

    @Test
    fun noLinkIsFollowedOut() {
        val theirs = File(root, "away/17/plan.txt").apply { parentFile!!.mkdirs() }.apply { writeText("theirs") }
        Files.createSymbolicLink(File(cache, "open").toPath(), File(root, "away").toPath())
        File(cache, "adding").mkdirs()
        Files.createSymbolicLink(File(cache, "adding/17").toPath(), File(root, "away").toPath())
        copies.clean(now + Copies.UNUSED * 2)
        assertTrue(theirs.exists())
    }

    @Test
    fun aMessageGoneIsToldFromOneFurtherBack() {
        fun m(n: Int, down: Boolean = false) =
            Message(id = Id(ByteArray(16) { n.toByte() }), mine = false, text = "", time = null, state = null, takenDown = down)
        val was = listOf(m(1), m(2), m(3), m(4))
        assertEquals(listOf(m(3).id), Copies.gone(was, listOf(m(2), m(4), m(5)), whole = false))
        assertEquals(emptyList<Id>(), Copies.gone(was, listOf(m(8)), whole = false))
        assertEquals(listOf(m(1).id), Copies.gone(was.take(1), emptyList(), whole = true))
        // Taken down, now or before the window was opened, and only once.
        assertEquals(listOf(m(2).id), Copies.gone(emptyList(), listOf(m(1), m(2, true)), whole = false))
        assertEquals(listOf(m(2).id), Copies.gone(was, listOf(m(1), m(2, true), m(3), m(4)), whole = true))
        assertEquals(emptyList<Id>(), Copies.gone(listOf(m(2, true)), listOf(m(2, true)), whole = true))
    }
}
