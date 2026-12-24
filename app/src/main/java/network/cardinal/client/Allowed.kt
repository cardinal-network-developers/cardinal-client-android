package network.cardinal.client

import network.cardinal.client.wire.Records

/*
 * Settings › Applications (D366): what each program may have of the
 * person's, and what they have, one question to a page. The first page only
 * opens the others: a program's, with a row for each kind of thing, which
 * opens how much of it the program has; a kind's, with each thing of it,
 * which opens who is in it, which programs may see it, and Rename… and
 * Leave…; and what was deleted. The words are the GTK window's (its
 * `allowed.rs`). Only words, what each page shows from what the service
 * gave, and what a choice on it asks of the service; the pages are
 * AllowedPages.kt's.
 */

const val ALLOWED_TITLE = "Programs you allowed"
const val THINGS_TITLE = "Your things"

/** Where no program has anything. */
const val NONE_YET = "No program may see anything of yours."

/** Of something whose application is not known here. */
const val OTHER_THINGS = "Other things"

/** Under a program that has nothing now. */
const val NOTHING_OF_YOURS = "Nothing of yours"

/** At the foot of a program's page. */
const val TAKE_ALL = "Take everything back"

/** Beside what a program was given one at a time, before D366. */
const val TAKE_BACK = "Take back"

/** What an approval from before D105 covers now. */
const val COVERS_NOTHING = "Allowed long ago, and gives nothing now"

/** How much of a kind of thing a program has, as its page offers it. */
const val ALLOW_ALL = "All, now and later"
const val ALLOW_SOME = "Only those you choose"
const val ALLOW_NONE = "None"

/** Under those chosen. */
const val AND_ITS_OWN = "It also has what it starts itself."
const val REFUSED_LINE = "You said no, and it does not ask any more."

/** On the page of one thing. */
const val ONLY_YOU = "Only you"
const val MAY_SEE_IT = "Programs that may see it"
const val NO_PROGRAM = "None"

/** Beside a program that may not change it. */
const val ONLY_SEES = "Can see it, and change nothing"
const val IT_ENDED = "It ended"
const val ENDED_HERE = "It ended. You can still read it."

/** How much of a kind of thing a program has. */
enum class Allowed(val word: String) {
    /** Everything of the person's in it, now and later. */
    ALL("All"),

    /** Only what they chose, and what it started. */
    SOME("Some"),
    NONE("None"),

    /** They said no until it asked no more. */
    REFUSED("None"),
    ;

    val any get() = this == ALL || this == SOME
}

/** One kind of thing a program uses, by its application, and what the person changes by its [id] (`approval-set`). */
data class KindAllowed(
    val id: Id,
    val application: Id,
    val title: String,
    val allowed: Allowed,
    val change: Boolean,
    /** While it has none, those it would have again. */
    val things: List<Tick>,
    /** It was refused, and has no approval yet. */
    val askedNoMore: Boolean = false,
) {
    fun has(space: Id) = allowed.any && things.any { it.on && it.space == space }

    /** What the service is told it has: all, now and later (null), or these. */
    val chosen: List<Id>? get() = if (allowed == Allowed.ALL) null else things.filter { it.on }.map { it.space }

    /** It, once the person wants [want] of it. */
    fun with(want: Want): KindAllowed {
        val now = when (want) {
            Want.All -> Allowed.ALL
            Want.None -> if (askedNoMore) Allowed.REFUSED else Allowed.NONE
            else -> Allowed.SOME
        }
        return copy(
            allowed = now,
            things = things.map { t ->
                when (want) {
                    Want.All -> t.copy(on = true)
                    // One that had nothing is given this and nothing else.
                    is Want.Give -> t.copy(on = (allowed.any && t.on) || t.space == want.space)
                    is Want.Take -> t.copy(on = t.on && t.space != want.space)
                    Want.Some, Want.None -> t
                }
            },
        )
    }
}

/** What the person wants a program to have of a kind of thing. */
sealed interface Want {
    data object All : Want

    /** Those it has now, and no more by itself. */
    data object Some : Want
    data object None : Want
    data class Give(val space: Id) : Want
    data class Take(val space: Id) : Want
}

fun giveOrTake(on: Boolean, space: Id): Want = if (on) Want.Give(space) else Want.Take(space)

/** What a program was given one at a time, before it was asked about once. */
data class SingleAllowed(val id: Id, val space: Id?, val name: String, val change: Boolean)

/** A program on one device: its name, how that device names it, and which. */
data class ProgramKey(val name: String, val program: String, val on: String)

/** A program the person was asked about, on one device of theirs. */
data class ProgramShown(
    val key: ProgramKey,
    val thisDevice: Boolean,
    val kinds: List<KindAllowed> = emptyList(),
    val singles: List<SingleAllowed> = emptyList(),
) {
    /** Whether there is anything to take back. */
    val any get() = singles.isNotEmpty() || kinds.any { it.allowed.any }
}

/** A thing a program keeps for the person, by its space. */
data class Thing(
    val space: Id,
    val name: String,
    val kind: String,
    /** Nobody else is in it: it is deleted, not left. */
    val alone: Boolean = false,
    /** It ended for them, who have it to read. */
    val ended: Boolean = false,
    val members: List<Member> = emptyList(),
    /** One they joined (`app-taken`): its id there, and the programs on this phone given it for that. */
    val taken: Pair<Id, List<String>>? = null,
)

/**
 * Every program the person was asked about, those on this phone first: from
 * the applications' rows of `approvals`, what is `refused`, and the
 * approvals from before, for one thing each. Of those, one taken back
 * already says nothing, one that goes with an application's row is in it,
 * and one for something the person is in no more ([inIt] says) gives
 * nothing and has no name to tell it by.
 */
fun programsShown(r: Records.Replies.Approvals, inIt: (Id) -> Boolean): List<ProgramShown> {
    val all = linkedMapOf<ProgramKey, ProgramShown>()
    fun add(name: String, program: String, on: String, here: Boolean, more: (ProgramShown) -> ProgramShown) {
        val key = ProgramKey(name.ifBlank { "A program" }, program, on)
        all[key] = more(all[key] ?: ProgramShown(key, here))
    }
    for (a in r.approvals) {
        val on = when {
            a.thisDevice -> THIS_PHONE
            else -> a.device?.ifBlank { null }?.let { "On $it" } ?: "On another device"
        }
        val application = a.application
        if (a.all != null && application != null) {
            val allowed = if (a.revoked) Allowed.NONE else if (a.all) Allowed.ALL else Allowed.SOME
            val kind = KindAllowed(Id(a.id), Id(application), a.title ?: a.covers, allowed, a.change, ticks(a.spaces.orEmpty()) { it.given == true })
            add(a.name, a.program, on, a.thisDevice) { it.copy(kinds = it.kinds + kind) }
        } else if (!a.revoked && a.under == null && a.space?.let { inIt(Id(it)) } != false) {
            val single = SingleAllowed(Id(a.id), a.space?.let(::Id), if (a.space == null) COVERS_NOTHING else a.covers, a.change)
            add(a.name, a.program, on, a.thisDevice) { it.copy(singles = it.singles + single) }
        }
    }
    for (a in r.refused.orEmpty()) {
        val kind = KindAllowed(Id(a.id), Id(a.application), a.title, Allowed.REFUSED, a.change, ticks(a.spaces) { it.given == true }, askedNoMore = true)
        add(a.name, a.program, THIS_PHONE, true) { it.copy(kinds = it.kinds + kind) }
    }
    return all.values.map { p ->
        p.copy(kinds = p.kinds.sortedBy { it.title.lowercase() }, singles = p.singles.sortedBy { it.name.lowercase() })
    }.sortedWith(compareBy({ !it.thisDevice }, { it.key.name.lowercase() }, { it.key.on }))
}

const val THIS_PHONE = "On this phone"

/** The spaces `approvals` names, for `app-members` to be asked of each. */
fun spacesIn(r: Records.Replies.Approvals): List<Id> =
    r.approvals.flatMap { it.spaces.orEmpty().map { s -> Id(s.space) } } +
        r.refused.orEmpty().flatMap { it.spaces.map { s -> Id(s.space) } } +
        r.approvals.filter { it.under == null && !it.revoked }.mapNotNull { it.space?.let(::Id) }

/**
 * What the person has of what programs keep, each once: those of the
 * programs' kinds, those they joined, and those allowed one at a time.
 * [members] is who is in each, as `app-members` says.
 */
fun thingsOf(programs: List<ProgramShown>, taken: List<TakenSpace>, members: (Id) -> Records.Replies.AppMembers?): List<Thing> {
    val all = linkedMapOf<Id, Thing>()
    fun add(space: Id, name: String, kind: String?) {
        val had = all[space]
        if (had == null) all[space] = Thing(space, name, kind ?: OTHER_THINGS)
        else if (had.kind == OTHER_THINGS && kind != null) all[space] = had.copy(kind = kind)
    }
    for (p in programs) {
        for (k in p.kinds) for (t in k.things) add(t.space, t.name, k.title)
        for (s in p.singles) if (s.space != null) add(s.space, s.name, null)
    }
    for (t in taken.filter { !it.left }) {
        add(t.space, t.name, t.application)
        if (!t.revoked) all[t.space] = all.getValue(t.space).copy(taken = t.id to t.programs)
    }
    return all.values.map { t ->
        val r = members(t.space) ?: return@map t
        t.copy(members = r.members.map(::memberFrom), alone = r.leaving.alone, ended = r.leaving.ended)
    }.sortedBy { it.name.lowercase() }
}

/** By what a program is given a thing, and so how that is changed. */
sealed interface GivenBy {
    /** Its application's row: turned on and off. */
    data class Kind(val key: ProgramKey, val application: Id) : GivenBy

    /** An approval for this alone, which can only be taken back. */
    data class Single(val id: Id) : GivenBy

    /** Given for having been joined, to a program from before. */
    data class Taken(val id: Id) : GivenBy
}

/** A program that may see a thing, or could. */
data class MaySee(val name: String, val under: String?, val on: Boolean, val by: GivenBy)

fun mayLine(change: Boolean) = if (change) "Can see and change" else "Can see"

/** "With Ben", "With Ben and Cy", "With Ben, Cy and 3 others". */
fun withLine(names: List<String>): String? = when {
    names.isEmpty() -> null
    names.size > 3 -> "With ${andList(names.take(2) + "${names.size - 2} others")}"
    else -> "With ${andList(names)}"
}

/** Under a thing among its kind: that it ended, or who else is in it. */
fun thingLine(t: Thing): String? = if (t.ended) IT_ENDED else withLine(mayLookAfter(t.members).map(::memberLead))

/** All of it, as last asked, or as the person has changed it since. */
data class AllowedHeld(val programs: List<ProgramShown> = emptyList(), val things: List<Thing> = emptyList()) {
    fun program(key: ProgramKey) = programs.firstOrNull { it.key == key }

    fun kind(key: ProgramKey, application: Id) = program(key)?.kinds?.firstOrNull { it.application == application }

    fun thing(space: Id) = things.firstOrNull { it.space == space }

    /** Each kind of thing the person has, with how many. */
    fun kinds(): List<Pair<String, Int>> = things.groupingBy { it.kind }.eachCount().toList()
        .sortedWith(compareBy({ it.first == OTHER_THINGS }, { it.first.lowercase() }))

    /** Where a program is, only where one of its name is on another device too. */
    private fun whereTwice(key: ProgramKey) = key.on.takeIf { programs.any { it.key.name == key.name && it.key.on != key.on } }

    /** A program's one line: what it has, and where it is, if it is there twice. */
    fun programLine(p: ProgramShown): String {
        val has = p.kinds.filter { it.allowed.any }.map { it.title } + p.singles.filter { it.space != null }.map { it.name }
        return listOfNotNull(whereTwice(p.key), has.joinToString(", ").ifEmpty { NOTHING_OF_YOURS }).joinToString(". ")
    }

    fun maySee(t: Thing): List<MaySee> {
        fun line(p: ProgramShown, change: Boolean, on: Boolean) =
            listOfNotNull(whereTwice(p.key), ONLY_SEES.takeIf { on && !change }).joinToString(". ").ifEmpty { null }
        val given = programs.flatMap { p ->
            p.kinds.filter { k -> k.things.any { it.space == t.space } }.map { k ->
                MaySee(p.key.name, line(p, k.change, k.has(t.space)), k.has(t.space), GivenBy.Kind(p.key, k.application))
            } + p.singles.filter { it.space == t.space }.map { MaySee(p.key.name, line(p, it.change, true), true, GivenBy.Single(it.id)) }
        }
        val joined = t.taken?.let { (id, names) ->
            names.filter { n -> given.none { it.name == n } }.map { MaySee(it, null, true, GivenBy.Taken(id)) }
        }
        return given + joined.orEmpty()
    }

    private fun changed(key: ProgramKey, application: Id, how: (KindAllowed) -> KindAllowed) = copy(
        programs = programs.map { p ->
            if (p.key != key) p else p.copy(kinds = p.kinds.map { if (it.application == application) how(it) else it })
        },
    )

    /** With how much of a kind a program has changed, here at once: what the service is then asked is read from it. */
    fun set(key: ProgramKey, application: Id, want: Want) = changed(key, application) { it.with(want) }

    /** What was refused is allowed: its row is this one now. */
    fun nowAllowed(key: ProgramKey, application: Id, id: Id) = changed(key, application) { it.copy(id = id, askedNoMore = false) }

    /** Without what was given one at a time, or for having been joined. */
    fun without(by: GivenBy) = when (by) {
        is GivenBy.Single -> copy(programs = programs.map { p -> p.copy(singles = p.singles.filter { it.id != by.id }) })
        is GivenBy.Taken -> copy(things = things.map { if (it.taken?.first == by.id) it.copy(taken = null) else it })
        is GivenBy.Kind -> this
    }

    /** Whether a page has something to show still. */
    fun shows(at: AllowedPage) = when (at) {
        is Screen.OfProgram -> program(at.key) != null
        is Screen.OfKind -> kind(at.key, at.application) != null
        is Screen.Things -> things.any { it.kind == at.kind }
        is Screen.OneThing -> thing(at.space) != null
    }
}

/** Over what a program may have of a kind. */
fun asksHowMuch(program: String, k: KindAllowed) = "What may $program ${if (k.change) "see and change" else "see"}?"

/** Under the choice: what goes with it. */
fun kindSays(k: KindAllowed): String? = when (k.allowed) {
    Allowed.SOME -> if (k.things.isEmpty()) "You have nothing in ${k.title} yet. $AND_ITS_OWN" else AND_ITS_OWN
    Allowed.REFUSED -> REFUSED_LINE
    else -> null
}

/** Said where one is taken from a program that had all of a kind, which gives it no new ones either. */
fun noNewOnes(program: String, kind: String) = "$program still has your other $kind. New ones only if you choose them."

/** Said once everything is taken back. */
fun tookAll(program: String) = "$program has nothing of yours now."
