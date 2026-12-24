package network.cardinal.client

import network.cardinal.client.wire.Made
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Applications, a page for each question. */
class AllowedTest {
    private fun bytes(n: Int, size: Int = 32) = ByteArray(size) { n.toByte() }
    private fun space(n: Int, name: String, given: Boolean? = null) = Made.appSpace(name, bytes(n), given)
    private val baking = Id(bytes(1))
    private val soups = Id(bytes(2))
    private val two = arrayOf(space(1, "Baking", true), space(2, "Soups", false))
    private val reply = Made.approvals(
        listOf(Made.refused(bytes(5, 16), "Chores")),
        Made.allowed(bytes(1, 16), "Recipes", true, *two, device = "Laptop"),
        Made.allowed(bytes(2, 16), "Recipes", false, *two),
        Made.allowed(bytes(3, 16), "Shopping", true, revoked = true),
        // One that goes with an application's row; one from before; one of a thing left; one that covers nothing.
        Made.approval(bytes(6, 16), "Lists", "Baking", bytes(1), under = bytes(2, 16)),
        Made.approval(bytes(7, 16), "Old", "Kitchen", bytes(9), change = true, thisDevice = true),
        Made.approval(bytes(8, 16), "Old", "0808", bytes(8), thisDevice = true),
        Made.approval(bytes(10, 16), "Older", "nothing", null, thisDevice = true),
    )
    private val shown = programsShown(reply) { it != Id(bytes(8)) }
    private val held = AllowedHeld(shown, thingsOf(shown, emptyList()) { null })
    private val here = shown[0]
    private val recipes = here.kinds[1]

    @Test
    fun a_program_has_one_line_and_says_where_only_if_it_is_there_twice() {
        assertEquals(listOf("Lists", "Old", "Older", "Lists"), shown.map { it.key.name })
        assertEquals(
            listOf("On this phone. Recipes", "Kitchen", NOTHING_OF_YOURS, "On Laptop. Recipes"),
            shown.map(held::programLine),
        )
        assertEquals(listOf("Chores" to "None", "Recipes" to "Some", "Shopping" to "None"), here.kinds.map { it.title to it.allowed.word })
        assertEquals("All", shown[3].kinds[0].allowed.word)
        assertEquals(COVERS_NOTHING, shown[2].singles[0].name)
        assertTrue(shown[2].any)
    }

    @Test
    fun things_are_counted_by_kind_and_each_is_there_once() {
        assertEquals(listOf("Recipes" to 2, OTHER_THINGS to 1), held.kinds())
        val joined = listOf(
            TakenSpace(Id(bytes(1, 16)), baking, "Baking", "Recipes", listOf("Lists", "Cook")),
            TakenSpace(Id(bytes(2, 16)), Id(bytes(4)), "Trip", "Trips", emptyList()),
            TakenSpace(Id(bytes(3, 16)), Id(bytes(5)), "Gone", "Trips", emptyList(), left = true),
        )
        val more = AllowedHeld(shown, thingsOf(shown, joined) { null })
        assertEquals(listOf("Recipes" to 2, "Trips" to 1, OTHER_THINGS to 1), more.kinds())
        // Given for having been joined, to one that is not among those asked about.
        val may = more.maySee(more.thing(baking)!!)
        assertEquals(listOf("Lists", "Lists", "Cook"), may.map { it.name })
        assertEquals(GivenBy.Taken(Id(bytes(1, 16))), may[2].by)
        assertEquals(2, more.without(may[2].by).let { it.maySee(it.thing(baking)!!) }.size)
        assertTrue(more.maySee(more.thing(Id(bytes(4)))!!).isEmpty())
    }

    @Test
    fun a_thing_says_who_is_in_it_and_which_programs_may_see_it() {
        val may = held.maySee(held.thing(soups)!!)
        assertEquals(listOf("On this phone" to false, "On Laptop" to false), may.map { it.under to it.on })
        val sees = AllowedHeld(listOf(here.copy(kinds = listOf(recipes.copy(change = false)))), held.things)
        assertEquals(ONLY_SEES, sees.maySee(held.thing(baking)!!)[0].under)
        fun someone(n: Int, name: String) = Member(Id(bytes(n)), name, null, you = false, contact = true, admin = false)
        val ben = someone(1, "Ben")
        val thing = Thing(baking, "Baking", "Recipes", members = listOf(ben, ben.copy(name = "Me", you = true), ben.copy(name = "Al", left = true)))
        assertEquals("With Ben", thingLine(thing))
        assertEquals(IT_ENDED, thingLine(thing.copy(ended = true)))
        assertNull(thingLine(thing.copy(members = emptyList())))
        assertEquals("With Ben, Cy and Di", withLine(listOf("Ben", "Cy", "Di")))
        assertEquals("With Ben, Cy and 2 others", withLine(listOf("Ben", "Cy", "Di", "Ed")))
    }

    @Test
    fun a_choice_is_shown_at_once_and_says_what_the_service_is_told() {
        val app = recipes.application
        assertEquals(listOf(baking), recipes.chosen)
        val all = held.set(here.key, app, Want.All)
        assertNull(all.kind(here.key, app)!!.chosen)
        // One taken from a program that had all leaves it the rest, chosen.
        val less = all.set(here.key, app, Want.Take(baking)).kind(here.key, app)!!
        assertEquals(Allowed.SOME to listOf(soups), less.allowed to less.chosen)
        // None keeps what it would have again; one given to a program with none is all it has.
        val none = held.set(here.key, app, Want.None)
        assertFalse(none.kind(here.key, app)!!.has(baking))
        assertEquals(listOf(baking), none.set(here.key, app, Want.Some).kind(here.key, app)!!.chosen)
        assertEquals(listOf(soups), none.set(here.key, app, Want.Give(soups)).kind(here.key, app)!!.chosen)
        // The same program elsewhere is another.
        assertEquals(Allowed.ALL, none.kind(shown[3].key, app)!!.allowed)
        // What was refused has an approval of its own once it is allowed, and stays refused until then.
        val chores = here.kinds[0].application
        assertEquals(Allowed.REFUSED, held.set(here.key, chores, Want.None).kind(here.key, chores)!!.allowed)
        val now = held.set(here.key, chores, Want.All).nowAllowed(here.key, chores, Id(bytes(9, 16))).kind(here.key, chores)!!
        assertEquals(Id(bytes(9, 16)) to false, now.id to now.askedNoMore)
    }

    @Test
    fun a_page_says_only_what_is_needed_to_decide_on_it() {
        assertEquals("What may Lists see and change?", asksHowMuch("Lists", recipes))
        assertEquals("What may Lists see?", asksHowMuch("Lists", recipes.copy(change = false)))
        assertEquals(AND_ITS_OWN, kindSays(recipes))
        assertEquals("You have nothing in Recipes yet. $AND_ITS_OWN", kindSays(recipes.copy(things = emptyList())))
        assertEquals(REFUSED_LINE, kindSays(here.kinds[0]))
        assertNull(kindSays(here.kinds[2]))
    }

    @Test
    fun a_page_whose_subject_is_gone_closes() {
        assertTrue(held.shows(Screen.OfProgram(here.key)))
        assertTrue(held.shows(Screen.OneThing(baking, "Recipes")))
        val less = held.copy(things = held.things.filter { it.kind == OTHER_THINGS })
        assertFalse(less.shows(Screen.OneThing(baking, "Recipes")))
        assertFalse(less.shows(Screen.Things("Recipes")))
        assertFalse(held.shows(Screen.OfKind(here.key, Id(bytes(77)))))
    }
}
