package network.cardinal.client

import network.cardinal.client.wire.Records

/*
 * Names (the 2 line, piece 5 of the port; clients.md "Names", D141, D143,
 * D148): whose each name is, said by its typography in words (the person's
 * own plain, one someone gives themselves in quotation marks), and the
 * same-name warning wherever a name matches another identity's. The GTK
 * window's words (gtk2-5).
 */

/** A name someone gives themselves, in quotation marks. */
fun quoted(name: String) = "“$name”"

/**
 * "Same name as *name*": each other identity once, by the first of its
 * names as the service lists them, each with whose it is. [by] names the
 * group, the introducer or the asker a name is from, where the app knows
 * them. None where nothing matches.
 */
fun sameNameLine(same: List<Records.SameName>?, by: (Records.SameName) -> String? = { null }): String? {
    val seen = mutableSetOf<Id>()
    val said = mutableListOf<String>()
    for (s in same.orEmpty()) {
        if (!seen.add(Id(s.identity))) continue
        val whose = by(s)
        fun of(what: String) = if (whose != null) "${s.name}, as $whose $what" else s.name
        said += when (s.source) {
            "self-given" -> quoted(s.name)
            "past-self-given" -> "${quoted(s.name)}, as they called themselves before"
            "group", "introducer" -> of("calls them")
            "passed-on" -> if (whose != null) "${quoted(s.name)}, as $whose passed it on" else quoted(s.name)
            "asker" -> of("called them, asking to meet them")
            else -> s.name
        }
    }
    return if (said.isEmpty()) null else "Same name as ${andList(said)}"
}

/** The same, as a sentence after what a reply or an event says. */
fun sameNameSaid(same: List<Records.SameName>?): String? = sameNameLine(same)?.let { "$it." }

/** Whose a matching name is, where the list says it: a group's by its name, an introducer's or asker's by what this person calls them. */
fun sameBy(people: List<Person>): (Records.SameName) -> String? = { s ->
    val g = s.group
    if (g != null) {
        people.firstOrNull { it.isGroup && it.id.id == Id(g) }?.name
    } else {
        (s.introducer ?: s.asker)?.let { id -> people.firstOrNull { !it.isGroup && it.id.id == Id(id) }?.name }
    }
}

/** Beneath a person's name in the list, where the name leading is the person's own: the name they give themselves, where it differs. */
fun callsThemselves(p: Person): String? {
    if (p.isGroup || !p.own) return null
    val theirs = p.suggested?.trim()?.ifEmpty { null } ?: return null
    return if (theirs.equals(p.name.trim(), ignoreCase = true)) null else "Calls themselves ${quoted(theirs)}"
}

/** The check mark on the person's own contacts wherever people are listed: a glyph, never a colour; said to a screen reader. */
const val CONTACT_MARK = "✓"
const val CONTACT_MARK_SAID = "Your contact"

/** What a contact record adds to a person of the list: the same-name warning and Introduce as. */
data class ContactNames(
    val sameName: String? = null,
    val publicName: String? = null,
    /** Whether the picture shown for them is one the person chose; false where it is their own (D371). */
    val ownPicture: Boolean? = null,
    /** Whether they give one themselves, whichever is shown. */
    val theirPicture: Boolean = false,
)

fun contactNames(contacts: Records.Replies.Contacts, people: List<Person>): Map<Id, ContactNames> =
    contacts.contacts.associate { c ->
        Id(c.identity) to ContactNames(
            sameNameLine(c.sameName, sameBy(people)), c.publicName?.trim()?.ifEmpty { null }, c.ownPicture, c.theirPicture == true,
        )
    }

/** What Introduce as is now, once set (D143). */
fun publicNameLine(public: String?): String =
    public?.trim()?.ifEmpty { null }?.let { "You introduce them as $it." } ?: "You introduce them by the name they give themselves."

/** Details' field. */
const val INTRODUCE_AS = "Introduce as"

/**
 * What a contact made says (`accept`, `introduction-accept`: `own`,
 * `suggested`, `same_name`): whether the person's own name for them was
 * kept, the name they give themselves, and the same-name warning.
 */
fun connectedLine(name: String?, own: Boolean?, suggested: String?, same: List<Records.SameName>?): String {
    val theirs = suggested?.trim()?.ifEmpty { null }
    val first = when {
        own == true && name != null && theirs != null && !theirs.equals(name.trim(), ignoreCase = true) ->
            "Connected. Saved as $name. They call themselves ${quoted(theirs)}."
        own == true && name != null -> "Connected. Saved as $name."
        theirs != null -> "Connected. They call themselves ${quoted(theirs)}."
        else -> "Connected."
    }
    return listOfNotNull(first, sameNameSaid(same)).joinToString(" ")
}

/** The names sheet's title, and its answer. */
const val NAMES = "Names"

/** One line of the names sheet: what it is, what it says, and whether only the person's old devices noted it (D258). */
data class NameLine(val label: String, val said: String, val oldDevices: Boolean = false)

/**
 * The names sheet (`names`, clients.md "Names"): what the person calls
 * them, Introduce as, what they call themselves and called themselves
 * before, what others called them introducing, passing on or asking, the
 * groups they were seen in, and how the person met them.
 */
fun namesLines(n: Records.Replies.Names, day: (Long) -> String = ::shortDay): List<NameLine> {
    val out = mutableListOf<NameLine>()
    n.petname?.trim()?.ifEmpty { null }?.let { out += NameLine("Saved as", it) }
    n.publicName?.trim()?.ifEmpty { null }?.let { out += NameLine(INTRODUCE_AS, it) }
    val now = n.selfGiven?.trim()?.ifEmpty { null }
    now?.let { out += NameLine("Calls themselves", quoted(it)) }
    // The names they gave themselves before, each until the next came; the one they give now is not said again.
    n.pastNames.forEachIndexed { i, p ->
        if (i == n.pastNames.size - 1 && now != null && now.equals(p.name.trim(), ignoreCase = true)) return@forEachIndexed
        val until = n.pastNames.getOrNull(i + 1)?.let { " until ${day(it.firstSeen)}" }.orEmpty()
        out += NameLine("Before", "Called themselves ${quoted(p.name)}$until", p.oldDevices == true)
    }
    for (c in n.introducedAs) out += NameLine("Introduced as", "${c.by} calls them ${c.name}")
    for (c in n.passedOn) out += NameLine("Passed on", "${quoted(c.name)}, as ${c.by} passed it on")
    for (c in n.askedAs) out += NameLine("Asked for as", "${c.by}, asking to meet them, called them ${c.name}")
    for (g in n.groups) {
        out += NameLine("Seen in", g.name?.trim()?.ifEmpty { null }?.let { "${g.groupName} calls them $it" } ?: "In ${g.groupName}")
    }
    metLine(n.met).takeIf { it.isNotEmpty() }?.let { out += NameLine("How you met", it) }
    return out
}

/** A day, shortly: "20 Nov". */
fun shortDay(ms: Long): String = java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(ms))

/**
 * Which name leads for someone where people are listed (clients.md
 * "Names"): the person's own name for them, plain; where they have given
 * none, the name they give themselves, in quotation marks. A group leads
 * with its name.
 */
fun listLead(p: Person): String =
    if (p.isGroup || p.own) p.name else quoted(p.suggested?.trim()?.ifEmpty { null } ?: p.name)

/** People you have seen (D148): its title, and what it is. */
const val PEOPLE_SEEN = "People you have seen"
const val PEOPLE_SEEN_WHY = "Everyone your devices have seen: your contacts, people in your groups, and people " +
    "introduced to you. Nothing here reaches anyone; it is to tell who is who."

/** One person seen, as the list shows them: who leads, whether a contact, the lines beneath, the same name. */
data class SeenShown(val lead: String, val contact: Boolean, val lines: List<String>, val sameName: String?, val oldDevices: Boolean)

/**
 * One person `contacts` with `seen` lists: a contact as Chats leads them;
 * anyone else by the name `contacts` gives, never as the person's own (a
 * group's name for them, or the name they gave themselves, quoted); beneath,
 * where they were seen, who introduced them, the names they called
 * themselves and how each was heard (D148, D258).
 */
fun seenShown(c: Records.Contact, day: (Long) -> String = ::shortDay): SeenShown {
    val contact = c.notContact != true
    val seenIn = c.seenIn.orEmpty()
    val heard = c.heard.orEmpty()
    val lead = when {
        contact -> if (c.own) c.name else quoted(c.name)
        heard.lastOrNull()?.name?.equals(c.name, ignoreCase = true) == true -> quoted(c.name)
        else -> c.name
    }
    val lines = mutableListOf<String>()
    if (contact) {
        c.suggested?.trim()?.ifEmpty { null }?.takeIf { c.own && !it.equals(c.name, ignoreCase = true) }?.let {
            lines += "Calls themselves ${quoted(it)}"
        }
    }
    for (g in seenIn) lines += g.name?.trim()?.ifEmpty { null }?.let { "In ${g.groupName}, as $it" } ?: "In ${g.groupName}"
    for (m in c.introduced.orEmpty()) {
        lines += when {
            m.by != null && m.group != null -> "${m.by} introduced them, in ${m.group}"
            m.by != null -> "${m.by} introduced them"
            else -> "Introduced to you"
        }
    }
    for (h in heard) {
        val how = when (h.heard) {
            "invitation" -> "in an invitation"
            "journal" -> "noted by another of your devices"
            "card" -> "when they changed their name"
            else -> "when you met"
        }
        lines += "Called themselves ${quoted(h.name)}, $how, ${day(h.firstSeen)}"
    }
    return SeenShown(lead, contact, lines, sameNameLine(c.sameName), c.oldDevices == true)
}

/**
 * Which name leads for a member of a group (clients.md "Names"): a contact
 * with Introduce as, else the person's own name for them, else the name
 * they give themselves, quoted; anyone else with the name they give
 * themselves, quoted, else the group's name for them.
 */
fun memberLead(m: Member): String {
    val theirs = m.suggested?.trim()?.ifEmpty { null }
    val shown = m.shown?.trim()?.ifEmpty { null }
    return when {
        m.you -> m.name
        m.contact -> m.publicName?.trim()?.ifEmpty { null } ?: if (m.own != false) m.name else quoted(theirs ?: m.name)
        theirs != null -> quoted(theirs)
        shown != null -> shown
        else -> m.name
    }
}
