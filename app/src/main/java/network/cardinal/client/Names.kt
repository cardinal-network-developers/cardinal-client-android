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
data class ContactNames(val sameName: String? = null, val publicName: String? = null)

fun contactNames(contacts: Records.Replies.Contacts, people: List<Person>): Map<Id, ContactNames> =
    contacts.contacts.associate { c ->
        Id(c.identity) to ContactNames(sameNameLine(c.sameName, sameBy(people)), c.publicName?.trim()?.ifEmpty { null })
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
