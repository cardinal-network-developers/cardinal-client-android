package network.cardinal.client

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The glossary (glossary.md): no everyday string uses a word from its Never
 * list. Strings in Details › Connection, Settings › Network and Technical
 * details may: a file or a stretch of one says so with `glossary: technical`
 * and `glossary: everyday` comments. Request names and log lines are not
 * shown, so only strings a person could read are looked at.
 */
class GlossaryTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "glossary.md").exists() }

    private val never: List<Pair<Regex, String>> = File(root, "glossary.md").readLines()
        .dropWhile { it.trim() != "## Never" }
        .mapNotNull { Regex("""^- `(.+)` (.*)$""").find(it) }
        .map { Regex(it.groupValues[1]) to it.groupValues[2] }

    private fun wrong(text: String): String? = never.firstOrNull { it.first.containsMatchIn(text) }
        ?.let { "\"$text\": ${it.second}" }

    /** What a person could read: a literal with a space in it, or one starting with a capital. */
    private fun readable(s: String) = s.isNotBlank() && (s.contains(' ') || s.first().isUpperCase()) &&
        !s.startsWith("android.") && !s.startsWith("network.cardinal")

    @Test
    fun theNeverListIsRead() {
        assertTrue(never.size > 10)
        assertTrue(wrong("Sam keeps your mail") != null)
        assertTrue(wrong("Sam keeps your messages") == null)
    }

    @Test
    fun noEverydayStringInTheSourceUsesANeverWord() {
        val found = mutableListOf<String>()
        val sources = File(root, "app/src/main/java").walk().filter { it.extension == "kt" }
        for (f in sources) {
            var technical = false
            for ((i, line) in f.readLines().withIndex()) {
                if ("glossary: technical" in line) technical = true
                if ("glossary: everyday" in line) technical = false
                val code = line.trim()
                if ("glossary: ok" in code) continue
                if (technical || code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) continue
                if ("Log." in code || "request(" in code || "Exception(" in code || "error(" in code) continue
                for (m in Regex(""""((?:[^"\\]|\\.)*)"""").findAll(code)) {
                    val s = m.groupValues[1]
                    // A branch on what the service said is not shown.
                    if (code.substring(m.range.last + 1).trimStart().startsWith("->")) continue
                    if (readable(s)) wrong(s)?.let { found += "${f.name}:${i + 1}: $it" }
                }
            }
        }
        val xml = File(root, "app/src/main/res/values/strings.xml")
        Regex("""<string name="([^"]+)">([^<]*)</string>""").findAll(xml.readText()).forEach {
            val name = it.groupValues[1]
            if (!name.startsWith("connection_") && !name.startsWith("network_") && !name.startsWith("technical_")) {
                wrong(it.groupValues[2])?.let { w -> found += "strings.xml $name: $w" }
            }
        }
        assertTrue(found.joinToString("\n"), found.isEmpty())
    }

    @Test
    fun theCardsAndLinesSayEverydayWords() {
        val said = mutableListOf<String>()
        for (mine in listOf(true, false)) for (state in CardState.entries) for (them in listOf(true, false)) {
            val c = HostCard(anId("aabb"), "Sam", mine, state, 1L, 1L, null, endedByThem = them)
            said += cardLine(c)
            said += infoTitle(c)
            said += infoGives(c)
        }
        said += offerNotice("Sam")
        for (mine in listOf(true, false)) for (accepted in listOf(true, false)) {
            said += helpLine(Hosted(anId("aabb"), "Sam", mine, accepted, emptyList(), null, null, null, ""))
        }
        for (connected in listOf(true, false)) {
            said += presenceLine(Person("Sam", aChat("aabb"), true, true, 0, "", connected = connected))
        }
        said += messageSaid(Message(anId("x"), true, "hi", 1L, "sent"), "Sam")
        said += NETWORK_QUESTION
        said += NETWORK_WHY
        val found = said.mapNotNull(::wrong)
        assertTrue(found.joinToString("\n"), found.isEmpty())
    }
}
