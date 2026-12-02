package network.cardinal.client

import java.io.File
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Versions… and Recently deleted, in the same words as the GTK client. */
class FileHistoryTest {
    private val file = FileEntry(name = "a.txt", folder = false, size = null, time = null)

    @Test
    fun versionsAreOfferedForFilesNotPeople() {
        assertTrue(offersVersions(file, Place()))
        assertFalse(offersVersions(file.copy(folder = true), Place()))
        assertTrue(offersVersions(file, Place(kind = "shared")))
        assertFalse(offersVersions(file, Place(kind = "category")))
    }

    @Test
    fun versionsBySomeoneElseNameThem() {
        val v = FileVersion(version = 2, device = "9f3c2a1b", by = "Bo", size = 10)
        assertEquals("By Bo · 10 bytes", versionLine(v))
        assertEquals("By someone else · 10 bytes", versionLine(v.copy(by = "9f3c2a1b")))
        assertEquals("From Laptop", versionLine(FileVersion(version = 1, device = "Laptop")))
        assertEquals("From one of your devices", versionLine(FileVersion(version = 1, device = "0123abcd")))
        val read = versionFrom(Rec(mapOf("version" to 1L, "device" to "Laptop", "by" to "Bo", "current" to true)))
        assertEquals("Bo", read.by)
        assertTrue(read.current)
    }

    @Test
    fun versionsAreTitledByWhenAndNow() {
        val now = Date()
        assertEquals("Now", versionTitle(FileVersion(version = 3, current = true), now))
        assertEquals("Version 2", versionTitle(FileVersion(version = 2), now))
        assertTrue(versionTitle(FileVersion(version = 3, current = true, time = now.time), now).endsWith(" · Now"))
        assertEquals(listOf(3L, 2L, 1L), versionsShown(listOf(1L, 3L, 2L).map { FileVersion(it) }).map { it.version })
    }

    @Test
    fun anEarlierVersionOpensUnderItsOwnName() {
        val cache = File("/c")
        val a = versionFile(cache, null, "plan.txt", 1, "plan.txt")
        assertEquals("plan.txt", a.name)
        assertTrue(a.path.startsWith("/c/open/"))
        // another version, or another file of that name, is another file
        assertNotEquals(a, versionFile(cache, null, "plan.txt", 2, "plan.txt"))
        assertNotEquals(a, versionFile(cache, null, "trip/plan.txt", 1, "plan.txt"))
        // in a shared folder, in its conversation's folder
        val g = versionFile(cache, aChat("g:ab"), "Groups/Family/plan.txt", 1, "plan.txt")
        assertTrue(g.path, g.path.startsWith("/c/conversations/g_ab/"))
        assertEquals("x", versionFile(cache, null, "x", 1, "../../x").name)
    }

    @Test
    fun recentlyDeletedSaysWhenByWhomAndHowLarge() {
        val now = Date()
        val mine = DeletedFile(id = anId("ab"), name = "a.txt", by = "Laptop", mine = true, size = 2048)
        assertEquals("Deleted by you, on Laptop · ${sizeWord(2048)}", deletedLine(mine, now))
        val theirs = mine.copy(by = "Bo", mine = false, folder = true, size = null)
        assertEquals("Deleted by Bo · Folder", deletedLine(theirs, now))
        assertEquals("Deleted by someone else · Folder", deletedLine(theirs.copy(by = "0123abcd"), now))
        val timed = theirs.copy(time = now.time)
        assertTrue(deletedLine(timed, now).startsWith("Deleted "))
        assertTrue(deletedLine(timed, now).contains(" by Bo"))
        assertEquals("What was deleted from your files", deletedHeading(""))
        assertEquals("What was deleted from trip", deletedHeading("Places/trip"))
    }

    @Test
    fun twoDeletedOfOneNameNeedAnId() {
        val one = DeletedFile(id = anId("aa"), name = "a.txt")
        val other = DeletedFile(id = anId("bb"), name = "b.txt")
        assertFalse(undeleteNeedsId(listOf(one, other), "a.txt"))
        assertTrue(undeleteNeedsId(listOf(one, other, one.copy(id = anId("cc"))), "a.txt"))
    }

    @Test
    fun aRestoreBesideAnotherOfItsNameSaysWhere() {
        assertEquals("Restored a.txt", undeletedNote("a.txt", "trip/a.txt"))
        assertEquals("Restored as a (2).txt", undeletedNote("a.txt", "a (2).txt"))
        assertEquals("Restored as a (2).txt", undeletedNote("a.txt", "People/Bo/a (2).txt"))
    }
}
