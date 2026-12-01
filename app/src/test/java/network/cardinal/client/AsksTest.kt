package network.cardinal.client

import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Ref
import network.cardinal.client.wire.Wire
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The requests asked typed send exactly the bytes the way by name sent,
 * family by family (wire/README.md): each as AppModel makes it, beside the
 * request by name main made for the same intent, for a person's
 * conversation, a group's, and an id that is not hex.
 */
class AsksTest {
    private val person = "0cb462a511ad81e3"
    private val group = "5f9a87a001479485126e0c7c2b6dd8f2efbd5ffafb72960cdd48f021f9142df4"
    private val message = "00112233445566778899aabbccddeeff"
    private val ids = listOf(person, GROUP_ID + group)

    /** How many requests' bytes this test compared. */
    private var compared = 0

    private fun same(what: String, old: Ask, new: Args<*>) {
        assertEquals(what, Api.encode(old).toHex(), Wire.encode(new).toHex())
        compared += 1
    }

    @org.junit.After
    fun said() = println("requests' bytes compared both ways: $compared")

    /** The first family: requests answered only that they were done, or whose few words are read. */
    @Test
    fun the_writes_and_small_asks_are_the_bytes_they_were() {
        same("me", request("me"), Asks.Me())
        same("me named", request("me", "name" to "Ana"), Asks.Me(name = "Ana"))
        same("read-markers", request("read-markers"), Asks.ReadMarkers())
        for (on in listOf(true, false)) {
            same("read-markers $on", request("read-markers", "on" to on), Asks.ReadMarkers(on = on))
            same("network $on", request("network", "mine" to on), Asks.Network(mine = on))
            same("router $on", request("router", "on" to on), Asks.Router(on = on))
            same("router here $on", request("router", "on" to on, "this_device" to true), Asks.Router(on = on, thisDevice = true))
        }
        same("retention", request("retention", "mode" to "on-demand"), Asks.Retention(mode = "on-demand"))
        val chosen = listOf(person, "fc2e61cd63c29126")
        same("group-add to call", request("group-add", "group" to HexId(group), "people" to chosen.map { HexId(it) }),
            Asks.GroupAdd(group = anId(group).ref, people = chosen.map { anId(it).ref }))
        for (id in ids) {
            val g = if (id.startsWith(GROUP_ID)) id else GROUP_ID + id
            val names = listOf("Sam", "Bo", "0cb462a5")
            same("group-add $id", request("group-add", target(g), "people" to names), Asks.GroupAdd(group = aChat(g).groupRef, people = names.map { Ref.Typed(it) }))
            for (name in listOf("Choir", "")) {
                same("group-set $id $name", request("group-set", target(g), "name" to name.trim().ifEmpty { null }, "for_call" to false),
                    Asks.GroupSet(group = aChat(g).groupRef, name = name.trim().ifEmpty { null }, forCall = false))
            }
            same("group-remove $id", request("group-remove", target(g), "who" to "Sam"), Asks.GroupRemove(group = aChat(g).groupRef, who = Ref.Typed("Sam")))
            same("group-role $id", request("group-role", target(g), "who" to "Bo", "role" to "reader"),
                Asks.GroupRole(group = aChat(g).groupRef, who = Ref.Typed("Bo"), role = "reader"))
            same("group-post-again $id", request("group-post-again", target(g)), Asks.GroupPostAgain(group = aChat(g).groupRef))
            same("group-moved-seen $id", request("group-moved-seen", target(g)), Asks.GroupMovedSeen(group = aChat(g).groupRef))
            val moves = listOf(group, "aa".repeat(32))
            same("group-confirm-move $id", request("group-confirm-move", target(g), "moves" to moves.map(::HexId)),
                Asks.GroupConfirmMove(group = aChat(g).groupRef, moves = moves.map { anId(it).bytes }))
            same("group-connect $id", request("group-connect", target(g), "who" to "Sam"), Asks.GroupConnect(group = aChat(g).groupRef, who = Ref.Typed("Sam")))
            same("group-reach $id", request("group-reach", target(g), "share" to true), Asks.GroupReach(group = aChat(g).groupRef, share = true))
            for ((admins, anyway) in listOf(emptyList<String>() to false, listOf(person, "fc2e61cd63c29126") to true)) {
                same("group-leave $id $admins", request("group-leave", target(g), "admins" to admins.takeIf { it.isNotEmpty() }?.map(::HexId), "anyway" to (if (anyway) true else null)),
                    Asks.GroupLeave(group = aChat(g).groupRef, admins = admins.takeIf { it.isNotEmpty() }?.map { anId(it).ref }, anyway = if (anyway) true else null))
            }
            same("edit-message $id", request("edit-message", target(id), "id" to HexId(message), "text" to "héllo"),
                Asks.EditMessage(who = aChat(id).whoRef, group = aChat(id).groupRef, id = anId(message).ref, text = "héllo"))
            same("react $id", request("react", target(id), "id" to HexId(message), "text" to "👍"),
                Asks.React(who = aChat(id).whoRef, group = aChat(id).groupRef, id = anId(message).ref, text = "👍"))
            same("react none $id", request("react", target(id), "id" to HexId(message), "text" to ""),
                Asks.React(who = aChat(id).whoRef, group = aChat(id).groupRef, id = anId(message).ref, text = ""))
            same("delete-message $id", request("delete-message", target(id), "id" to HexId(message)),
                Asks.DeleteMessage(who = aChat(id).whoRef, group = aChat(id).groupRef, id = anId(message).ref))
            same("save-attachment $id", request("save-attachment", target(id), "id" to HexId(message), "index" to 2, "to" to "/c/p.jpg"),
                Asks.SaveAttachment(who = aChat(id).whoRef, group = aChat(id).groupRef, id = anId(message).ref, index = 2L, to = "/c/p.jpg"))
        }
        same("group-reach with none", request("group-reach", "group" to null, "share" to false), Asks.GroupReach(group = null, share = false))
        same("group-create", request("group-create", "name" to "Choir", "people" to listOf("Sam", "Bo")),
            Asks.GroupCreate(name = "Choir", people = listOf("Sam", "Bo").map { Ref.Typed(it) }))
        // By its id as bytes: as text before, for a service that took no id there.
        same("group-rejoin", request("group-rejoin", "group" to HexId(group)), Asks.GroupRejoin(group = anId(group).ref))
        same("group-create for a call", request("group-create", "name" to "Sam, Bo", "people" to chosen.map { HexId(it) }, "for_call" to true),
            Asks.GroupCreate(name = "Sam, Bo", people = chosen.map { anId(it).ref }, forCall = true))
        for (at in listOf("Documents/a b.txt", "x")) {
            same("write $at", request("write", "from" to "/c/in", "path" to at), Asks.Write(from = "/c/in", path = at))
        }
        same("introduce", request("introduce", "who" to "Sam", "to" to "Bo"), Asks.Introduce(who = Ref.Typed("Sam"), to = Ref.Typed("Bo")))
        same("device-rename", request("device-rename", "device" to HexId(person), "name" to "Phone"), Asks.DeviceRename(device = anId(person).ref, name = "Phone"))
        for (at in listOf("Documents/a b.txt", "People/Sam/x", "")) {
            same("save $at", request("save", "path" to at, "to" to "/c/x"), Asks.Save(path = at, to = "/c/x"))
            same("save version $at", request("save", "path" to at, "to" to "/c/x", "version" to 3L), Asks.Save(path = at, to = "/c/x", version = 3L))
            same("copy $at", request("copy", "from" to at, "to" to ""), Asks.Copy(from = at, to = ""))
            same("share $at", request("share", "who" to HexId(person), "paths" to listOf(at), "text" to ""), Asks.Share(who = anId(person).ref, paths = listOf(at), text = ""))
            same("move $at", request("move", "from" to at, "to" to "$at 2"), Asks.Move(from = at, to = "$at 2"))
            same("remove $at", request("remove", "path" to at), Asks.Remove(path = at))
            same("restore $at", request("restore", "path" to at, "version" to 1L), Asks.Restore(path = at, version = 1L))
            same("mkdir $at", request("mkdir", "path" to at), Asks.Mkdir(path = at))
            same("put $at", request("put", "from" to "/c/in", "to" to at), Asks.Put(from = "/c/in", to = at))
            same("history $at", request("history", "path" to at), Asks.History(path = at))
            same("history page $at", request("history", "path" to at, "after" to 9L), Asks.History(path = at, after = 9L))
            same("deleted $at", request("deleted", "path" to at), Asks.Deleted(path = at))
            same("undelete $at", request("undelete", "path" to at, "id" to null), Asks.Undelete(path = at, id = null))
            same("undelete by id $at", request("undelete", "path" to at, "id" to HexId(message)), Asks.Undelete(path = at, id = anId(message).ref))
        }
    }

    /** The second family: `status`, and what is read with it; setting up and pairing. */
    @Test
    fun status_setup_and_pairing_are_the_bytes_they_were() {
        same("status", request("status"), Asks.Status())
        same("status page", request("status", "after" to 3L), Asks.Status(after = 3L))
        same("recovery-sheet", request("recovery-sheet"), Asks.RecoverySheet())
        same("bluetooth", request("bluetooth"), Asks.Bluetooth())
        for (mode in listOf("off", "open", "always")) same("bluetooth $mode", request("bluetooth", "mode" to mode), Asks.Bluetooth(mode = mode))
        same("pair-status", request("pair-status"), Asks.PairStatus())
        for (admin in listOf(false, true)) {
            val old = request("pair-type", "code" to "abc 123")
            if (admin) old.put("admin", true)
            same("pair-type $admin", old, Asks.PairType(code = "abc 123", admin = if (admin) true else null))
        }
        same("setup-begin", request("setup-begin"), Asks.SetupBegin())
        same("setup-finish", request("setup-finish", "name" to "Ana", "device" to "Pixel 8", "answers" to listOf("apple", "rope")),
            Asks.SetupFinish(name = "Ana", device = "Pixel 8", answers = listOf("apple", "rope")))
        same("pair-show", request("pair-show", "device" to "Pixel 8"), Asks.PairShow(device = "Pixel 8"))
    }

    /** The third family: a group's members, a contact and its status, hosting, invitations and introductions. */
    @Test
    fun contacts_hosting_and_invitations_are_the_bytes_they_were() {
        for (id in listOf(person, "ab".repeat(32))) {
            same("contact-status $id", request("contact-status", "who" to HexId(id)), Asks.ContactStatus(who = anId(id).ref))
            for (yes in listOf(true, false)) {
                same("contact hosts $id $yes", request("contact", "who" to HexId(id), "setting" to if (yes) "name-hosts" else "no-hosts"),
                    Asks.Contact(who = anId(id).ref, setting = if (yes) "name-hosts" else "no-hosts"))
            }
            same("contact no-host $id", request("contact", "who" to HexId(id), "setting" to "no-host", "host" to "nuc"),
                Asks.Contact(who = anId(id).ref, setting = "no-host", host = "nuc"))
            for (setting in listOf("trust", "untrust", "refuse")) {
                same("contact $setting $id", request("contact", "who" to HexId(id), "setting" to setting), Asks.Contact(who = anId(id).ref, setting = setting))
            }
            for (name in listOf("Sammy", "")) same("contact name $id $name", request("contact", "who" to HexId(id), "name" to name), Asks.Contact(who = anId(id).ref, name = name))
            for (pic in listOf("/c/p.png", "")) same("contact picture $id", request("contact", "who" to HexId(id), "picture" to pic), Asks.Contact(who = anId(id).ref, picture = pic))
            for ((devices, envelopes, mb) in listOf(Triple(emptyList<String>(), null, null), Triple(listOf("nuc", "pi"), 50L, 2000L))) {
                same("host-offer $id $devices", request("host-offer", "who" to HexId(id), "devices" to devices.ifEmpty { null }, "envelopes" to envelopes, "relay_mb" to mb),
                    Asks.HostOffer(who = anId(id).ref, devices = devices.ifEmpty { null }, envelopes = envelopes, relayMb = mb))
            }
            same("host-accept $id", request("host-accept", "who" to HexId(id)), Asks.HostAccept(who = anId(id).ref))
            same("host-end $id", request("host-end", "who" to HexId(id)), Asks.HostEnd(who = anId(id).ref))
        }
        for (id in listOf(GROUP_ID + group, GROUP_ID + person)) {
            same("group-members $id", request("group-members", target(id)), Asks.GroupMembers(group = aChat(id).groupRef))
            same("group-leaving $id", request("group-leaving", target(id)), Asks.GroupLeaving(group = aChat(id).groupRef))
        }
        same("group-members by id", request("group-members", "group" to HexId(group)), Asks.GroupMembers(group = anId(group).ref))
        same("hosting", request("hosting"), Asks.Hosting())
        same("introductions", request("introductions"), Asks.Introductions())
        same("space-usage", request("space-usage"), Asks.SpaceUsage())
        for (hostsOnly in listOf(true, false)) {
            for (address in listOf("", " 203.0.113.9:7171 ")) {
                val old = request("invite", "hosts_only" to hostsOnly)
                if (address.isNotBlank()) old.put("address", address.trim())
                same("invite $hostsOnly $address", old, Asks.Invite(hostsOnly = hostsOnly, address = if (address.isNotBlank()) address.trim() else null))
            }
        }
        for (whom in listOf(null, "Bo")) {
            val old = request("accept", "code" to "cardinal:abc")
            if (whom != null) old.put("for", whom)
            same("accept $whom", old, Asks.Accept(code = "cardinal:abc", for_ = whom?.let { Ref.Typed(it) }))
        }
    }

    /** The fourth family: guardians and recovery, the history kept. */
    @Test
    fun guardians_and_recovery_are_the_bytes_they_were() {
        same("guardians", request("guardians"), Asks.Guardians())
        same("guarding", request("guarding"), Asks.Guarding())
        same("recover", request("recover"), Asks.Recover())
        same("recover-invite", request("recover-invite"), Asks.RecoverInvite())
        for (who in listOf("Sam", "0cb462a5")) {
            same("guardians-ask $who", request("guardians-ask", "who" to who), Asks.GuardiansAsk(who = Ref.Typed(who)))
            same("guarding-accept $who", request("guarding-accept", "who" to who), Asks.GuardingAccept(who = Ref.Typed(who)))
            same("guarding-invite $who", request("guarding-invite", "who" to who), Asks.GuardingInvite(who = Ref.Typed(who)))
            same("guarding-caution $who", request("guarding-caution", "who" to who), Asks.GuardingCaution(who = Ref.Typed(who)))
            same("guarding-never $who", request("guarding-never", "who" to who, "fingerprint" to "apple rope"),
                Asks.GuardingNever(who = Ref.Typed(who), fingerprint = "apple rope"))
            for (act in Heed.values()) {
                for (understood in listOf(true, false)) {
                    for (fingerprint in listOf(null, "apple rope tide mint fox")) {
                        val cmd = mapOf(Heed.Endorse to "guarding-endorse", Heed.Confirm to "guarding-confirm", Heed.Change to "guarding-confirm-change")[act]!!
                        val old = request(cmd, "who" to who, "understood" to understood)
                        if (fingerprint != null) old.put("fingerprint", fingerprint)
                        same("$act $who $understood $fingerprint", old, act.ask(who, understood, fingerprint))
                    }
                }
            }
        }
        for (words in listOf(null, "a b c")) {
            val old = request("guardians-set", "who" to listOf("Sam", "Bo"), "threshold" to 2, "delay" to 86_400L)
            if (words != null) old.put("words", words.trim())
            same("guardians-set $words", old, Asks.GuardiansSet(who = listOf("Sam", "Bo").map { Ref.Typed(it) }, threshold = 2L, delay = 86_400L, words = words?.trim()))
        }
        same("guardians-object", request("guardians-object", "fingerprint" to "apple rope"), Asks.GuardiansObject(fingerprint = "apple rope"))
        same("recover-undo", request("recover-undo", "to" to HexId(group)), Asks.RecoverUndo(to = anId(group).bytes))
        same("recover-kept-seen", request("recover-kept-seen", "to" to listOf(HexId(group), HexId("ab".repeat(32)))),
            Asks.RecoverKeptSeen(to = listOf(anId(group).bytes, anId("ab".repeat(32)).bytes)))
        for (keep in listOf("30 days", "all")) same("keep-old $keep", request("keep-old", "keep" to keep), Asks.KeepOld(keep = keep))
        for (space in listOf(null, group)) {
            val old = request("history-empty")
            if (space != null) old.put("space", HexId(space))
            same("history-empty $space", old, Asks.HistoryEmpty(space = space?.let { anId(it).ref }))
        }
        for (code in listOf(null, " cardinal:recover ")) {
            val old = request("recover-start")
            if (code != null) old.put("code", code.trim())
            same("recover-start $code", old, Asks.RecoverStart(code = code?.trim()))
        }
        for (lost in 0..4) {
            for (without in listOf(true, false)) {
                val at = lostAt(lost)
                val old = request("recover-finish")
                at?.let { old.put("lost_at", it) }
                if (without) old.put("without_account", true)
                same("recover-finish $lost $without", old, Asks.RecoverFinish(lostAt = at, withoutAccount = if (without) true else null))
            }
        }
    }

    /** The fifth family: `watch`, the clipboard, the phone's conditions and its nudges. */
    @Test
    fun watch_clip_conditions_and_nudges_are_the_bytes_they_were() {
        same("watch", request("watch"), Asks.Watch())
        same("watch from the window", request("watch", "window" to true), Asks.Watch(window = true))
        same("clip", request("clip"), Asks.Clip())
        for (text in listOf("a link", "two\nlines", "")) same("clip-copy $text", request("clip-copy", "text" to text), Asks.ClipCopy(text = text))
        for (p in listOf(true, false)) for (m in listOf(true, false)) {
            same("conditions $p $m", request("conditions", "plugged_in" to p, "metered" to m), Asks.Conditions(pluggedIn = p, metered = m))
        }
        same("wake", request(Nudges.WAKE), Asks.Wake())
        for (why in listOf("wifi", null)) {
            same("network-changed $why", request(Nudges.NETWORK_CHANGED, "why" to why), Asks.NetworkChanged(why = why))
        }
    }

    /**
     * What the service's program writes, read typed, says what it said by
     * name; and what another device copied is told of alike.
     */
    @Test
    fun the_program_and_the_clipboard_read_as_they_did() {
        val holds = Record().with(1, 2_400_000L).with(2, 1L).with(3, 2L).with(4, 9L).with(5, 12L).with(6, 0L).with(7, 3L).with(8, 0L).with(9, 100L)
        for (store in listOf("current", "other", "empty")) {
            val said = Record().with(0, 0L).with(2, holds).with(4, store)
            if (store == "other") said.with(3, "The Cardinal data in /x was written by an earlier version.").with(5, "earlier")
            val msg = Base.encode(said)
            assertEquals(storeFrom(Api.said("--store", msg)), storeFrom(ServiceLink.programSaid("--store", msg) as network.cardinal.client.wire.Records.Program.Store))
        }
        ServiceLink.programSaid("--clear", Base.encode(Record().with(0, 0L)))
        val no = Base.encode(Record().with(0, Api.FAILED).with(1, "Cardinal is running on this data. Stop it first."))
        assertEquals("Cardinal is running on this data. Stop it first.", org.junit.Assert.assertThrows(ServiceError::class.java) {
            ServiceLink.programSaid("--clear", no)
        }.message)
        // A line of JSON, as an older program wrote, is not a record: Malformed, as before.
        org.junit.Assert.assertThrows(Malformed::class.java) { ServiceLink.programSaid("--store", "{\"store\": \"current\"}\n".toByteArray()) }

        val told = "Laptop" to "a link"
        for (clip in listOf(
            Record().with(0, 0L),
            Record().with(0, 0L).with(2, "Laptop").with(3, false).with(5, "a link"),
            Record().with(0, 0L).with(2, "Laptop").with(3, false).with(5, "another"),
            Record().with(0, 0L).with(2, "Laptop").with(3, true).with(5, "here"),
            Record().with(0, 0L).with(3, false).with(5, "from nowhere"),
            Record().with(0, 0L).with(2, "Laptop").with(5, "no here"),
        )) {
            val msg = Base.encode(clip)
            for (before in listOf(null, told)) {
                assertEquals(clipIsNews(Api.reply(request("clip"), msg), before), clipIsNews(ServiceLink.replyTo(Asks.Clip(), msg), before))
            }
        }
    }

    /**
     * What waits above everything answers with typed requests now: each
     * answer sends the bytes main's `Answer` sent for it, by name.
     */
    @Test
    fun answers_send_what_they_sent() {
        fun bytes(a: Answer) = a.requests.map { Wire.encode(it.ask!!).toHex() }
        fun old(cmd: String, vararg fields: Pair<String, Any?>) = Api.encode(request(cmd, *fields)).toHex()
        val reach = JSONObject().put("ask", true).put("who", org.json.JSONArray().put("Bo")).put("what", org.json.JSONArray().put("203.0.113.9:7171"))
        val asks = offerFrom(fixture(JSONObject().put("group", group).put("name", "Club").put("from", "Ana").put("reach", reach)))
        assertEquals(
            listOf(
                listOf(old("group-join", "group" to HexId(group), "reach" to true)),
                listOf(old("group-join", "group" to HexId(group), "reach" to false)),
                listOf(old("group-decline", "group" to HexId(group))),
            ),
            asks.answers.map(::bytes),
        )
        val plain = offerFrom(fixture(JSONObject().put("group", group).put("name", "Club").put("from", "Ana")))
        assertEquals(listOf(listOf(old("group-join", "group" to HexId(group))), listOf(old("group-decline", "group" to HexId(group)))), plain.answers.map(::bytes))
        val g = groupFrom(fixture(JSONObject().put("group", group).put("name", "Choir").put("members", 3)
            .put("reach", JSONObject().put("shared", true).put("added", org.json.JSONArray().put("Cy")))))
        assertEquals(
            listOf(listOf(old("group-reach", "group" to HexId(group), "share" to true)), listOf(old("group-reach", "group" to HexId(group), "share" to false))),
            addedFrom(g)!!.answers.map(::bytes),
        )
        assertEquals(anId(group), addedFrom(g)!!.answers[0].group)
        val stillIn = listOf(Record().with(1, group.hexBytes()!!).with(2, "Choir").with(3, emptyList<Any>()),
            Record().with(1, "ab".repeat(32).hexBytes()!!).with(2, "Club").with(3, emptyList<Any>()))
        val still = stillSeesFrom("Cy", ServiceLink.replyTo(Asks.Contact(), Base.encode(Record().with(0, 0L).with(6, stillIn))))!!
        assertEquals(
            listOf(listOf(old("group-reach", "group" to HexId(group), "share" to false), old("group-reach", "group" to HexId("ab".repeat(32)), "share" to false)), emptyList()),
            still.answers.map(::bytes),
        )
        val intro = "0a0b0c0d".repeat(4)
        for (kind in listOf("meet", "introduced")) {
            val one = Record().with(1, "Ana").with(3, intro.hexBytes()!!).with(4, kind).with(5, "Bo")
            val i = ServiceLink.replyTo(Asks.Introductions(), Base.encode(Record().with(0, 0L).with(2, listOf(one)).with(3, false)))
                .introductions.map(::introductionFrom).single()
            assertEquals(
                listOf(listOf(old("introduction-accept", "id" to HexId(intro))), listOf(old("introduction-decline", "id" to HexId(intro)))),
                i.answers.map(::bytes),
            )
            // As the way by name reads it, too.
            assertEquals(i, introductionFrom(fixture(JSONObject().put("id", intro).put("kind", kind).put("from", "Ana").put("name", "Bo"))))
        }
    }
}
