package network.cardinal.client.wire

/**
 * Typed records made in the tests, for what no captured reply holds yet:
 * the generated constructors are the package's own, as a reply's reader is
 * what makes them in the app.
 */
object Made {
    fun hello(api: Long, version: String) = Records.Replies.Hello(api, version)

    fun invited(code: String, through: String? = null, couldPassOn: String? = null, nearby: Boolean? = null) =
        Records.Replies.Invite(code, null, through, couldPassOn, nearby)

    fun helpBack(code: String, id: ByteArray, name: String, through: String? = null) = Records.Replies.HelpBack(code, id, name, through)

    fun restoredWithHelp(
        account: Boolean = false, others: Long = 0, started: Boolean = false, name: String? = null, reached: Boolean = false, why: String? = null,
    ) = Records.Replies.RestoreWithHelp(account, null, others, started, name, reached, why)

    fun appSpace(name: String, space: ByteArray, given: Boolean? = null, group: Boolean? = null) = Records.AppSpace(name, space, group, given)

    /** `status`'s *pairing*: field 6 `addrs` since D315. */
    fun pairing(state: String, code: String? = null, addrs: List<String>? = null, error: String? = null) =
        Records.Pairing(null, code, error, state, null, addrs)

    fun appQuestion(
        asks: String,
        id: Long,
        name: String,
        program: String = "/data/local/tmp/cardinal-calendar",
        role: String? = null,
        what: String = "",
        spaces: List<Records.AppSpace>? = null,
        spaceName: String? = null,
        applications: List<Records.AskedApplication>? = null,
        leaving: Records.Leaving? = null,
        chooseAdmins: List<Records.Someone>? = null,
        relayedFor: List<Records.RelayedFor>? = null,
        copy: Records.CopyAsked? = null,
    ) = Records.AppQuestion(
        asks, id, name, program, role, what, spaces, spaceName, null, null, null, null, null, applications, applications?.let { true },
        leaving, chooseAdmins, relayedFor, copy,
    )

    /** What leaving something does (D369). */
    fun leaving(alone: Boolean, ended: Boolean = false, days: Long? = 30, ask: List<String>? = null) = Records.Leaving(alone, ended, days, ask)

    fun deleted(name: String, days: Long?, back: String, who: List<String>? = null, application: String? = "Recipes", waits: Boolean? = null) =
        Records.DeletedSpace(ByteArray(32) { 5 }, name, application, days, waits, back, who)

    fun storing(name: String, days: Long?, mine: Boolean = false) =
        Records.Storing(ByteArray(32) { 6 }, name, mine, true, false, false, null, days, null, emptyList(), "", "", null, null, null, null, null)

    fun someone(id: ByteArray, name: String) = Records.Someone(id, name)

    fun relayed(a: String, aId: ByteArray, b: String, bId: ByteArray) = Records.RelayedFor(a, aId, b, bId)

    fun copyAsked(called: String, holds: String?, thing: Boolean = false, size: Long = 900) = Records.CopyAsked(called, holds, thing, 0, size)

    fun copySent(called: String, holds: String?, thing: Boolean = false, size: Long = 900, kept: Records.AppSpace? = null, places: List<Records.AppSpace>? = null) =
        Records.MessageCopy(called, holds, thing, size, ByteArray(32) { 7 }, kept, places)

    fun asked(title: String, sentence: String, vararg spaces: Records.AppSpace) =
        Records.AskedApplication(ByteArray(32) { title.length.toByte() }, title, sentence, spaces.toList())

    /** An application's row of `approvals` (D366). */
    fun allowed(id: ByteArray, title: String, all: Boolean, vararg spaces: Records.AppSpace, revoked: Boolean = false, device: String? = null) =
        Records.Approval(true, "only what you chose in $title", device, id, "Lists", "org.example.lists 03", revoked, device == null, null, title.toByteArray().copyOf(32), title, all, spaces.toList(), null)

    fun approvals(refused: List<Records.RefusedProgram>?, vararg rows: Records.Approval) =
        Records.Replies.Approvals(rows.toList(), false, null, refused)

    fun refused(id: ByteArray, title: String) =
        Records.RefusedProgram(id, "org.example.lists 03", "Lists", title.toByteArray().copyOf(32), title, true, emptyList())

    fun appOffer(space: ByteArray, name: String, from: String, application: String? = null, sentence: String? = null, handedOn: String? = null) =
        Records.AppOffer(application, from, name, sentence, space, handedOn)

    fun appTaken(space: ByteArray, name: String, left: Boolean? = null, takeOnFrom: String? = null, ownerLeaves: Boolean? = null) =
        Records.AppTaken(ByteArray(16), space, name, null, false, emptyList(), left, takeOnFrom, ownerLeaves)

    fun approval(
        id: ByteArray,
        name: String,
        covers: String,
        space: ByteArray?,
        change: Boolean = false,
        device: String? = null,
        thisDevice: Boolean = false,
        revoked: Boolean = false,
        program: String = "/data/local/tmp/cardinal-calendar",
        under: ByteArray? = null,
    ) = Records.Approval(change, covers, device, id, name, program, revoked, thisDevice, space, null, null, null, null, under)

    fun device(name: String, key: ByteArray, online: Boolean = true, oldSoftware: Boolean? = null) =
        Records.Device(null, null, null, key, name, online, Records.Device.POWER_DEVICE, false, null, null, null, null, oldSoftware)

    fun contact(name: String, identity: ByteArray, unreadable: String? = null) = Records.Contact(
        "", false, identity, false, null, name, false, false, null, null, false, false, null, true, null, null, null, unreadable,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
    )

    fun secrets(keyIn: String? = null, why: String? = null, disk: String? = null, whyWords: String? = null) =
        Records.Secrets(keyIn, why, disk, whyWords)

    fun frozen(id: ByteArray, name: String, owner: Boolean = false, added: List<String> = emptyList()) =
        Records.FrozenMember(added, id, name, owner)

    fun reach() = Records.GroupReach(emptyList(), false, false, false, false, false, emptyList(), emptyList())

    fun offer(name: String, group: ByteArray, handedOn: String? = null, was: ByteArray? = null) =
        Records.Offer("Ana", group, 3, name, reach(), null, null, handedOn, was)

    fun moved(by: String?) = Records.GroupChange(null, by, null, emptyList(), null, emptyList(), null, null, null, null, null, null, null, null)

    /** A group as `groups` lists it, with what piece 2 reads of it. */
    fun group(
        name: String,
        group: ByteArray,
        role: String? = "member",
        ended: String? = null,
        moved: Records.GroupChange? = null,
        frozen: List<Records.FrozenMember>? = null,
        refused: Long? = null,
        movedByFrozen: Boolean? = null,
        carriedBy: String? = null,
        refusedAdded: Long? = null,
        notAdded: List<Pair<String, ByteArray>>? = null,
        takeOn: String? = null,
        askedTakeOn: List<Pair<String, ByteArray>>? = null,
        introduceUnasked: Boolean? = null,
    ) = Records.Group(
        false, emptyList(), emptyList(), ended, group, 0, false, null, 3, moved, name, 0, reach(), role, 0, null,
        null, null, null, null, frozen, refused, movedByFrozen, carriedBy, refusedAdded, introduceUnasked, null, null,
        notAdded?.map { it.first }, notAdded?.map { it.second }, takeOn, askedTakeOn?.map { it.first }, askedTakeOn?.map { it.second }, null,
    )

    fun conversation(name: String, id: ByteArray, untrusted: String? = null, contested: Boolean? = null, frozen: Boolean? = null) =
        Records.Conversation(
            true, id, false, null, name, false, true, null, Records.ContactReach(emptyList(), false, false, false),
            false, null, true, 0, untrusted, contested, frozen, null,
        )

    /** One the group's owner took down: nothing of it but whose it was. */
    fun takenDown(from: String, id: ByteArray, mine: Boolean = false) = Records.Message(
        emptyList(), false, from, id, mine, null, emptyList(), null, null, null, "", 5L, null, null, null, null, true, null,
    )

    fun message(text: String, id: ByteArray, carried: Boolean? = null, time: Long? = null, copy: Records.MessageCopy? = null) = Records.Message(
        emptyList(), false, "Hal", id, false, null, emptyList(), null, null, null, text, time, carried, null, null, null, null, copy,
    )

    fun contactMet(name: String, identity: ByteArray, metDeviceRemoved: Boolean?) = Records.Contact(
        "", false, identity, false, null, name, false, false, null, null, false, false, null, true, null, null, null, null,
        null, null, null, null, null, null, null, null, null, metDeviceRemoved, null, null, null, null, null, null, null,
    )

    fun contacts(vararg c: Records.Contact) = Records.Replies.Contacts(c.toList(), false, null)

    fun space(
        id: ByteArray,
        name: String? = null,
        lockedOut: ByteArray? = null,
        since: Long? = null,
        succeedWithout: List<String>? = null,
    ) = Records.Space(3, id, "other", 0, 3, lockedOut, since, name, null, succeedWithout)

    fun notice(
        name: String,
        spaceName: String,
        space: ByteArray,
        mayRotate: Boolean,
        current: Boolean = true,
        frozen: Boolean = false,
        contested: Boolean = false,
        saidAt: Long? = null,
        startedByName: String? = null,
        startedAt: Long? = null,
        whyNot: String? = null,
    ) = Records.LockedOutNotice(
        contested, current, ByteArray(16), frozen, ByteArray(32), mayRotate, name, false, saidAt, space, spaceName,
        startedAt, null, startedByName, whyNot,
    )

    /** A space of the review, with its latest messages at the times given. */
    fun review(name: String, space: ByteArray, held: Boolean, latest: List<Pair<Records.Message, Long?>> = emptyList()) =
        Records.Review(
            space, name, false,
            latest.map { (m, at) ->
                Records.Message(
                    m.attachments, m.edited, m.from, m.id, m.mine, m.picture, m.reactions, m.readBy, m.replyTo, m.state,
                    m.text, at, m.carried, m.unconfirmed, m.notTheirs, m.author, m.takenDown, m.copy,
                )
            },
            held, null, null,
        )

    fun guarding(
        lostHeld: List<String>? = null, words: String? = null, accepted: List<String> = emptyList(), named: List<String> = emptyList(),
    ) = Records.Replies.Guarding(
        accepted, emptyList(), emptyList(), named, 0, emptyList(), lostHeld, words, null,
    )

    fun removed(name: String, keys: List<String>? = null, members: List<Pair<String, List<String>>> = emptyList()) =
        Records.Replies.RemoveDevice(
            0, name, keys, members.map { (g, who) -> Records.MembersAdded(who, g, ByteArray(32)) }.ifEmpty { null }, null, null, null, null,
        )

    fun change(
        takenOut: List<String>, device: String?, lost: Boolean?, roles: List<Triple<String, String, String>> = emptyList(),
        waits: Boolean? = null, handedTo: String? = null, to: ByteArray? = null, id: ByteArray? = null, group: ByteArray = ByteArray(32),
        at: Long? = null, name: String? = null,
    ) = Records.GroupChange(
        at, "You", group, roles.map { (n, from, t) -> Records.RoleChange(from, n, t) }, null, takenOut, device, to, lost, null, id, waits, handedTo, name,
    )

    fun keptChange(name: String, takenOut: List<String>, device: String? = null, canUndo: Boolean = true) =
        Records.KeptChange(null, "You", canUndo, device, ByteArray(32), null, name, emptyList(), takenOut, ByteArray(32), "", null)

    fun keptMember(
        group: String, member: String, role: String = "member", mine: Boolean = false, owner: String? = null, device: String? = null,
        space: ByteArray = ByteArray(32) { 1 },
    ) = Records.KeptMember(space, group, ByteArray(32) { 2 }, member, role, mine, owner, device)

    fun reviewChanged(name: String, space: ByteArray, latest: List<Records.Message>, changes: List<Records.GroupChange>) =
        Records.Review(space, name, true, latest, true, null, changes)

    fun groupFell(name: String, group: ByteArray, changes: List<Records.GroupChange>) = Records.Group(
        false, changes.map { ByteArray(32) }, changes, null, group, 0, false, null, 3, null, name, 0, reach(), "owner", 0,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
    )

    fun reviewOf(name: String, space: ByteArray, group: Boolean, who: ByteArray?) =
        Records.Review(space, name, group, emptyList(), true, who, null)

    fun recovery(fingerprint: String, endorsed: Long, confirmed: Long, inEffect: Boolean, objected: Boolean, pending: Boolean?) =
        Records.Recovery(null, null, confirmed, null, endorsed, null, fingerprint, null, inEffect, null, objected, pending)

    fun guardians(vararg r: Records.Recovery) = Records.Replies.Guardians(
        emptyList(), emptyList(), emptyList(), true, 0, "", false, 3, emptyList(), emptyList(), r.toList(), 2, null, null, null,
    )

    fun introduction(
        from: String,
        name: String,
        selfGiven: String? = null,
        kind: String = "meet",
        contact: Boolean? = null,
        contactName: String? = null,
        contactOwn: Boolean? = null,
        same: List<Records.SameName>? = null,
    ) = Records.Introduction(from, null, ByteArray(16), kind, name, null, selfGiven, same, contact, contactName, contactOwn)

    fun request(
        from: String,
        askedFor: String,
        name: String,
        own: Boolean,
        contact: Boolean,
        group: String? = "Choir",
        introduced: Boolean? = null,
        refused: Boolean? = null,
    ) = Records.IntroductionRequest(from, group, ByteArray(16), askedFor, ByteArray(32), name, own, contact, null, null, introduced, refused)

    fun part(suite: Long?, first: ByteArray?, cut: Long?) = Records.ConversationPart(ByteArray(32), suite, first, cut)

    fun same(name: String, identity: ByteArray, source: String, group: ByteArray? = null, introducer: ByteArray? = null) =
        Records.SameName(group, identity, introducer, name, source, null)

    fun contactToReach(name: String, identity: ByteArray, unreached: Boolean?, addedBy: String? = null, refused: Boolean = false) =
        Records.Contact(
            "", false, identity, false, null, name, false, false, null, null, refused, false, null, true, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, unreached, addedBy, null, null, null, null,
        )

    fun usage(name: String, kind: String?) = Records.SpaceUsage(true, 1, 0, 2, 3, name, "full", ByteArray(32), kind)

    fun names(
        petname: String?,
        publicName: String?,
        selfGiven: String?,
        past: List<Pair<String, Long>> = emptyList(),
        introducedAs: List<Pair<String, String>> = emptyList(),
        groups: List<Pair<String, String?>> = emptyList(),
    ) = Records.Replies.Names(
        emptyList(), true, groups.map { (g, n) -> Records.SeenIn(ByteArray(32), g, n) }, ByteArray(8),
        introducedAs.map { (by, n) -> Records.Claim(by, ByteArray(8), n) }, null, "x", emptyList(),
        past.map { (n, at) -> Records.PastName(at, "hello", n, null) }, petname, publicName, selfGiven, false, null,
    )

    fun seen(name: String, own: Boolean, notContact: Boolean?, seenIn: List<Pair<String, String?>> = emptyList(), heard: List<Pair<String, String>> = emptyList()) =
        Records.Contact(
            "", false, ByteArray(8), false, null, name, false, own, null, null, false, false, null, true, null, null, null, null,
            null, null, null, null, null, notContact, seenIn.map { (g, n) -> Records.SeenIn(ByteArray(32), g, n) }, null,
            heard.map { (n, how) -> Records.PastName(1, how, n, null) }, null, null, null, null, null, null, null, null,
        )

    /** A typed record as its bytes are read back: what was made is what the service's bytes would make. */
    fun <T : Typed> roundTrip(t: T, kinds: Array<out MessageDesc<*>>): Typed? = Wire.read(Wire.encode(t), kinds)

    /** A group change by position, with D305's `fresh`. */
    fun freshChange(by: String, device: String?, lost: Boolean?, fresh: Boolean?) =
        Records.GroupChange(null, by, ByteArray(32), emptyList(), null, emptyList(), device, null, lost, fresh, null, null, null, null)

    fun removal(name: String, keys: List<String>?, members: List<Pair<String, List<String>>>?, carried: List<Triple<String, Int, Long>>?,
        keptChanges: List<Records.KeptChange>? = null, waiting: List<Records.GroupChange>? = null, keptMembers: List<Records.KeptMember>? = null) =
        Records.Replies.RemoveDevice(
            0, name, keys, members?.map { (g, m) -> Records.MembersAdded(m, g, ByteArray(32)) },
            carried?.map { (g, n, other) -> Records.CarriedWork(ByteArray(32), g, List(n) { ByteArray(16) }, other) },
            keptChanges, waiting, keptMembers,
        )

    fun guardianChange(fingerprint: String, names: List<String>, device: String?, inEffect: Boolean?, objected: Boolean) =
        Records.GuardianChange(
            null, 0, "", null, 0, null, 0, "", fingerprint, names.size.toLong(), ByteArray(8), inEffect, names, 2, null,
            objected, 2, null, device,
        )

    fun guardiansChanging(vararg c: Records.GuardianChange) = Records.Replies.Guardians(
        emptyList(), c.toList(), emptyList(), true, 0, "", false, 3, emptyList(), emptyList(), emptyList(), 2, null, null, null,
    )

    fun groupMoved(name: String, moved: Records.GroupChange?, fell: List<Records.GroupChange>) = Records.Group(
        false, fell.map { ByteArray(32) }, fell, null, ByteArray(32), 0, false, null, 3, moved, name, 0, reach(), "member", 0,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
    )

    /** One keeping of copies in `storing`: 100 GB for 30 days. */
    fun storing(
        who: ByteArray, name: String, mine: Boolean, accepted: Boolean, held: Long?, ended: Boolean, declined: Boolean,
        devices: List<String>, offeredAt: Long, acceptedAt: Long?, endedBy: ByteArray?,
    ) = Records.Storing(
        who, name, mine, accepted, ended, declined, 100_000_000_000, 30, null, devices.map { Records.StoringDevice(it, true, held) },
        "it sees", "it keeps", offeredAt, acceptedAt, null, endedBy, null,
    )

    fun storings(all: List<Records.Storing>) = Records.Replies.Storing(all, listOf("Den"), null, "sees", "keeps")

    fun holder(name: String, thisDevice: Boolean, lastPass: Long?) =
        Records.Holder(false, true, ByteArray(8), null, null, lastPass, 0, name, false, null, "passed", thisDevice)

    fun keeper(name: String, files: Long, contact: ByteArray?, lastFail: Long?) =
        Records.Keeper(ByteArray(8), name, false, true, files, 60_000, null, lastFail, null, contact)

    fun tally(files: Long, fewer: Long, one: Long, none: Long, away: Long, young: Long?) =
        Records.Tally(files, 9_000_000, fewer, 2_000_000, one, 0, none, away, 5_000_000_000, young)

    fun copies(t: Records.Tally?, holders: List<Records.Holder>, partly: List<Records.Keeper>, wanted: Long, away: Long) =
        Records.Copies(3, 1, 0, holders, 0, 7_260_000, 0, wanted, away, t, partly)

    fun old(files: Long, bytes: Long, unchecked: Boolean) = Records.OldVersions(null, null, "30 days", Records.OnlyHere(bytes, files), unchecked)
}
