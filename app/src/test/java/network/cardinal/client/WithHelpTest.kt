package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Coming back with the 24 words and a contact's code (`restore-with-help`, D341): what is asked, and what each answer leads to. */
class WithHelpTest {
    private val words = (1..24).joinToString(" ") { "word" }

    @Test
    fun the_words_go_with_one_space_between_and_all_gone_only_on_the_persons_word() {
        val first = helpAsk("  apple \n rope\tfern ", " cardinal:abc ")
        assertEquals("apple rope fern", first.words)
        assertEquals("cardinal:abc", first.code)
        assertNull(first.allGone)
        assertNull(first.name)
        val then = helpAsk(words, "cardinal:abc", allGone = " Ana ")
        assertEquals(true, then.allGone)
        assertEquals("Ana", then.name)
    }

    @Test
    fun the_words_are_counted_as_they_are_typed() {
        assertNull(wordsCounted("  "))
        assertEquals("1 word of 24", wordsCounted("apple"))
        assertEquals("24 words of 24", wordsCounted(words))
    }

    @Test
    fun every_answer_has_its_screen() {
        assertEquals(CameBack.Yes(note = "You are back."), cameBack(Made.restoredWithHelp(account = true, name = "Bo")))
        assertEquals(CameBack.NobodyHas("Bo", 2), cameBack(Made.restoredWithHelp(others = 2, name = "Bo")))
        assertEquals(
            CameBack.Yes(card = "You are back, and in touch with Bo."),
            cameBack(Made.restoredWithHelp(started = true, others = 2, name = "Bo", reached = true)),
        )
        assertEquals(
            CameBack.Yes(
                card = "You are back, but this device could not reach Bo again: the code ended. Ask them for an ordinary invitation.",
            ),
            cameBack(Made.restoredWithHelp(started = true, name = "Bo", why = "the code ended.")),
        )
        // Neither a name nor a reason leaves a hole in the sentence.
        assertEquals(
            CameBack.Yes(card = "You are back, but this device could not reach them again. Ask them for an ordinary invitation."),
            cameBack(Made.restoredWithHelp(started = true)),
        )
    }

    @Test
    fun nobody_has_the_account_is_said_and_one_device_is_one() {
        assertEquals(
            "Bo's device can bring back who you are, and what you and Bo share. Nobody who answered has your own files " +
                "or your list of people.",
            nobodyHasSays("Bo"),
        )
        assertEquals("You had 3 other devices. Do any of them still work?", othersAsked(3))
        assertEquals("You had 1 other device. Does it still work?", othersAsked(1))
        assertEquals("All of them are gone", allGone(3))
        assertEquals("It is gone", allGone(1))
        assertEquals(
            "Start again without them?" to
                "Your other devices are taken off as lost, and cannot come back by themselves.",
            startWithout(3, "Bo"),
        )
        // With none, nothing is said of devices taken off.
        assertFalse(startWithout(0, "Bo").second.contains("device"))
    }

    @Test
    fun the_words_leave_the_model_with_the_page_and_are_kept_nowhere() {
        val model = File("src/main/java/network/cardinal/client/AppModel.kt").readText()
        val setter = model.substringAfter("private set(next) {").substringBefore("}")
        assertTrue(setter.contains("if (!next.asksWords) dropWords()"))
        assertTrue(model.substringAfter("private fun dropWords() {").substringBefore("}").contains("backWords = \"\""))
        assertTrue(model.substringAfter("override fun onCleared() {").substringBefore("super.").contains("dropWords()"))
        val pages = listOf("WithHelp.kt", "Guardians.kt").map { File("src/main/java/network/cardinal/client/$it").readText() }
        for (p in pages) {
            assertFalse(p.contains("rememberSaveable"))
            assertFalse(p.contains("Log."))
        }
        // A keyboard that does not learn them, and no picture of them in the list of recent apps.
        val field = pages[0].substringAfter("fun WordsField(").substringBefore("\n}\n")
        assertTrue(field.contains("KeyboardType.Password") && field.contains("NotInRecents()"))
    }

    @Test
    fun a_refusal_says_what_to_do_and_never_how_a_connection_failed() {
        for (why in listOf(
            "could not reach them at 127.0.0.1:39965 (i/o: Connection refused (os error 111)), nor through the host the code names (the device that shows the code is not there)",
            "Could not reach them. Ask them to keep the code open on their screen, then try again.",
            "timed out",
        )) assertEquals(HELPER_NOT_REACHED, comeBackRefused(why))
        assertEquals(WORDS_WRONG, comeBackRefused("bad phrase: invalid checksum"))
        assertEquals("That is not a code a contact shows.", comeBackRefused("that is not a code a contact shows"))
        assertEquals(notReachedAgain("Bo", null), notReachedAgain("Bo", "no route to 10.0.2.2:4000 (os error 113)"))
    }
}
