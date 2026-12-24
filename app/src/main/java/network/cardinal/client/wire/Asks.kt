// Generated from interface/interface.bin (node 7dfe7f67 (cardinal_node home-update: one question for a program, D366; delete or leave, D367; a copy sent and kept, D368; deletion, D369; names for spaces, D370; one's own picture, D371; Cardinal opens an application's space itself, D372; patterns, D373; cardinal2, interface 5); sha-256 3b19e29a3f407f05da676a1a034dcbf3d81ef55150832848b0f1e311f7e67dc0)
// by generator/ (./gradlew :generator:generate). Do not change it by hand: every build
// of the app checks it is what interface.bin gives (:generator:checkGenerated).
package network.cardinal.client.wire

/**
 * Every request answered (`apps.md`, and the node's own), by number: each
 * its arguments, all of them optional, named where the request is made
 * (`Asks.Files(path = p)`) and null where left out. A request is made
 * whole and never set after: set inside `apply { }`, an argument could be
 * shadowed by a property of its name around the call, and send nothing.
 */
object Asks {

    /** `hello` (1) */
    class Hello : Args<Records.Replies.Hello>(Descs.Q_HELLO) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `status` (2); pages after through devices, left_behind, peers, spaces, always_on */
    class Status(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Status>(Descs.Q_STATUS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `watch` (3); a stream follows */
    class Watch(
        /** 1 `window` bool, optional */
        @JvmField val window: Boolean? = null,
    ) : Args<Done>(Descs.Q_WATCH) {
        override fun wireValues() = arrayOf<Any?>(window)
    }

    /** `stop` (4); the node's own */
    class Stop : Args<Done>(Descs.Q_STOP) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `reload` (5); the node's own */
    class Reload : Args<Done>(Descs.Q_RELOAD) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `conditions` (6) */
    class Conditions(
        /** 1 `plugged_in` bool, optional */
        @JvmField val pluggedIn: Boolean? = null,
        /** 2 `metered` bool, optional */
        @JvmField val metered: Boolean? = null,
    ) : Args<Records.Replies.Conditions>(Descs.Q_CONDITIONS) {
        override fun wireValues() = arrayOf<Any?>(pluggedIn, metered)
    }

    /** `network-changed` (7) */
    class NetworkChanged(
        /** 1 `why` text, optional */
        @JvmField val why: String? = null,
    ) : Args<Records.Replies.NetworkChanged>(Descs.Q_NETWORK_CHANGED) {
        override fun wireValues() = arrayOf<Any?>(why)
    }

    /** `setup-begin` (8) */
    class SetupBegin : Args<Records.Replies.SetupBegin>(Descs.Q_SETUP_BEGIN) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `setup-finish` (9) */
    class SetupFinish(
        /** 1 `name` text, optional */
        @JvmField val name: String? = null,
        /** 2 `answers` [text], optional */
        @JvmField val answers: List<String>? = null,
        /** 3 `device` text, optional */
        @JvmField val device: String? = null,
    ) : Args<Records.Replies.SetupFinish>(Descs.Q_SETUP_FINISH) {
        override fun wireValues() = arrayOf<Any?>(name, answers, device)
    }

    /** `me` (10) */
    class Me(
        /** 1 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Records.Replies.Me>(Descs.Q_ME) {
        override fun wireValues() = arrayOf<Any?>(name)
    }

    /** `devices` (11); pages after through devices */
    class Devices(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Devices>(Descs.Q_DEVICES) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `device-rename` (12) */
    class DeviceRename(
        /** 1 `device` ref, optional */
        @JvmField val device: Ref? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Records.Replies.DeviceRename>(Descs.Q_DEVICE_RENAME) {
        override fun wireValues() = arrayOf<Any?>(device, name)
    }

    /** `remove-device` (13) */
    class RemoveDevice(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `lost` bool, optional */
        @JvmField val lost: Boolean? = null,
        /** 3 `words` text, optional */
        @JvmField val words: String? = null,
        /** 4 `preview` bool, optional */
        @JvmField val preview: Boolean? = null,
    ) : Args<Records.Replies.RemoveDevice>(Descs.Q_REMOVE_DEVICE) {
        override fun wireValues() = arrayOf<Any?>(who, lost, words, preview)
    }

    /** `pair-show` (14) */
    class PairShow(
        /** 2 `device` text, optional */
        @JvmField val device: String? = null,
    ) : Args<Records.Replies.PairShow>(Descs.Q_PAIR_SHOW) {
        // 1 `admin` bool: no longer used, never sent, passed over when read
        override fun wireValues() = arrayOf<Any?>(device)
    }

    /** `pair-status` (15) */
    class PairStatus : Args<Records.Replies.PairStatus>(Descs.Q_PAIR_STATUS) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `pair-type` (16) */
    class PairType(
        /** 1 `code` text, optional */
        @JvmField val code: String? = null,
        /** 2 `at` text, optional */
        @JvmField val at: String? = null,
        /** 3 `admin` bool, optional */
        @JvmField val admin: Boolean? = null,
        /** 4 `words` text, optional */
        @JvmField val words: String? = null,
        /** 5 `device` text, optional */
        @JvmField val device: String? = null,
    ) : Args<Records.Replies.PairType>(Descs.Q_PAIR_TYPE) {
        override fun wireValues() = arrayOf<Any?>(code, at, admin, words, device)
    }

    /** `starts-at-boot` (17) */
    class StartsAtBoot(
        /** 1 `on` bool, optional */
        @JvmField val on: Boolean? = null,
    ) : Args<Records.Replies.StartsAtBoot>(Descs.Q_STARTS_AT_BOOT) {
        override fun wireValues() = arrayOf<Any?>(on)
    }

    /** `pair-again` (18) */
    class PairAgain : Args<Done>(Descs.Q_PAIR_AGAIN) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `pair-stop` (19) */
    class PairStop : Args<Done>(Descs.Q_PAIR_STOP) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `contacts` (30); pages after through contacts */
    class Contacts(
        /** 1 `all` bool, optional */
        @JvmField val all: Boolean? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
        /** 4 `seen` bool, optional */
        @JvmField val seen: Boolean? = null,
    ) : Args<Records.Replies.Contacts>(Descs.Q_CONTACTS) {
        override fun wireValues() = arrayOf<Any?>(all, after, limit, seen)
    }

    /** `contact` (31) */
    class Contact(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `setting` text, optional */
        @JvmField val setting: String? = null,
        /** 3 `name` text, optional */
        @JvmField val name: String? = null,
        /** 4 `picture` text, optional */
        @JvmField val picture: String? = null,
        /** 5 `category` text, optional */
        @JvmField val category: String? = null,
        /** 6 `host` text, optional */
        @JvmField val host: String? = null,
        /** 7 `public_name` text, optional */
        @JvmField val publicName: String? = null,
    ) : Args<Records.Replies.Contact>(Descs.Q_CONTACT) {
        override fun wireValues() = arrayOf<Any?>(who, setting, name, picture, category, host, publicName)
    }

    /** `contact-status` (32); pages after through devices, last_look, nearby_tries, sessions, their_reach, your_reach */
    class ContactStatus(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `look` bool, optional */
        @JvmField val look: Boolean? = null,
        /** 3 `at` text, optional */
        @JvmField val at: String? = null,
        /** 4 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 5 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.ContactStatus>(Descs.Q_CONTACT_STATUS) {
        override fun wireValues() = arrayOf<Any?>(who, look, at, after, limit)
    }

    /** `conversations` (33); pages after through conversations */
    class Conversations(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Conversations>(Descs.Q_CONVERSATIONS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `messages` (34); pages before through messages */
    class Messages(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 3 `before` ref, optional */
        @JvmField val before: Ref? = null,
        /** 4 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Messages>(Descs.Q_MESSAGES) {
        override fun wireValues() = arrayOf<Any?>(who, group, before, limit)
    }

    /** `say` (35) */
    class Say(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `text` text, optional */
        @JvmField val text: String? = null,
        /** 3 `reply_to` ref, optional */
        @JvmField val replyTo: Ref? = null,
        /** 4 `attach` [text], optional */
        @JvmField val attach: List<String>? = null,
        /** 5 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.Say>(Descs.Q_SAY) {
        override fun wireValues() = arrayOf<Any?>(who, text, replyTo, attach, group)
    }

    /** `save-attachment` (36) */
    class SaveAttachment(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `id` ref, optional */
        @JvmField val id: Ref? = null,
        /** 3 `index` uint, optional */
        @JvmField val index: Long? = null,
        /** 4 `to` text, optional */
        @JvmField val to: String? = null,
        /** 5 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.SaveAttachment>(Descs.Q_SAVE_ATTACHMENT) {
        override fun wireValues() = arrayOf<Any?>(who, id, index, to, group)
    }

    /** `edit-message` (37) */
    class EditMessage(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `id` ref, optional */
        @JvmField val id: Ref? = null,
        /** 3 `text` text, optional */
        @JvmField val text: String? = null,
        /** 4 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Done>(Descs.Q_EDIT_MESSAGE) {
        override fun wireValues() = arrayOf<Any?>(who, id, text, group)
    }

    /** `delete-message` (38) */
    class DeleteMessage(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `id` ref, optional */
        @JvmField val id: Ref? = null,
        /** 3 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 4 `back` bool, optional */
        @JvmField val back: Boolean? = null,
    ) : Args<Done>(Descs.Q_DELETE_MESSAGE) {
        override fun wireValues() = arrayOf<Any?>(who, id, group, back)
    }

    /** `react` (39) */
    class React(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `id` ref, optional */
        @JvmField val id: Ref? = null,
        /** 3 `text` text, optional */
        @JvmField val text: String? = null,
        /** 4 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Done>(Descs.Q_REACT) {
        override fun wireValues() = arrayOf<Any?>(who, id, text, group)
    }

    /** `mark-read` (40) */
    class MarkRead(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.MarkRead>(Descs.Q_MARK_READ) {
        override fun wireValues() = arrayOf<Any?>(who, group)
    }

    /** `read-markers` (41) */
    class ReadMarkers(
        /** 1 `on` bool, optional */
        @JvmField val on: Boolean? = null,
    ) : Args<Records.Replies.ReadMarkers>(Descs.Q_READ_MARKERS) {
        override fun wireValues() = arrayOf<Any?>(on)
    }

    /** `invite` (42) */
    class Invite(
        /** 1 `address` text, optional */
        @JvmField val address: String? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
        /** 3 `hosts_only` bool, optional */
        @JvmField val hostsOnly: Boolean? = null,
        /** 4 `no_introductions` bool, optional */
        @JvmField val noIntroductions: Boolean? = null,
        /** 5 `meant_for` text, optional */
        @JvmField val meantFor: String? = null,
        /** 6 `suite` uint, optional */
        @JvmField val suite: Long? = null,
        /** 7 `from_afar` bool, optional */
        @JvmField val fromAfar: Boolean? = null,
    ) : Args<Records.Replies.Invite>(Descs.Q_INVITE) {
        override fun wireValues() = arrayOf<Any?>(address, name, hostsOnly, noIntroductions, meantFor, suite, fromAfar)
    }

    /** `accept` (43) */
    class Accept(
        /** 1 `code` text, optional */
        @JvmField val code: String? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
        /** 3 `via` text, optional */
        @JvmField val via: String? = null,
        /** 4 `hosts_only` bool, optional */
        @JvmField val hostsOnly: Boolean? = null,
        /** 5 `no_introductions` bool, optional */
        @JvmField val noIntroductions: Boolean? = null,
        /** 6 `for` ref, optional */
        @JvmField val for_: Ref? = null,
    ) : Args<Records.Replies.Accept>(Descs.Q_ACCEPT) {
        override fun wireValues() = arrayOf<Any?>(code, name, via, hostsOnly, noIntroductions, for_)
    }

    /** `invitations` (44); pages after through invitations */
    class Invitations(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Invitations>(Descs.Q_INVITATIONS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `cancel-invitation` (45) */
    class CancelInvitation(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Done>(Descs.Q_CANCEL_INVITATION) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `introductions` (46); pages after through introductions, requests */
    class Introductions(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Introductions>(Descs.Q_INTRODUCTIONS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `introduce` (47) */
    class Introduce(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `to` ref, optional */
        @JvmField val to: Ref? = null,
        /** 3 `note` text, optional */
        @JvmField val note: String? = null,
        /** 4 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Done>(Descs.Q_INTRODUCE) {
        override fun wireValues() = arrayOf<Any?>(who, to, note, name)
    }

    /** `introduction-accept` (48) */
    class IntroductionAccept(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Records.Replies.IntroductionAccept>(Descs.Q_INTRODUCTION_ACCEPT) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `introduction-decline` (49) */
    class IntroductionDecline(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Done>(Descs.Q_INTRODUCTION_DECLINE) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `names` (50); pages after through asked_as, groups, introduced_as, passed_on, past_names */
    class Names(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 3 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 4 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Names>(Descs.Q_NAMES) {
        override fun wireValues() = arrayOf<Any?>(who, group, after, limit)
    }

    /** `contact-move` (51) */
    class ContactMove(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `suite` uint, optional */
        @JvmField val suite: Long? = null,
    ) : Args<Records.Replies.ContactMove>(Descs.Q_CONTACT_MOVE) {
        override fun wireValues() = arrayOf<Any?>(who, suite)
    }

    /** `basic-nodes` (52); pages after through nodes */
    class BasicNodes(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `kind` bytes, optional */
        @JvmField val kind: ByteArray? = null,
        /** 3 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 4 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.BasicNodes>(Descs.Q_BASIC_NODES) {
        override fun wireValues() = arrayOf<Any?>(space, kind, after, limit)
    }

    /** `basic-set` (53) */
    class BasicSet(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `kind` bytes, optional */
        @JvmField val kind: ByteArray? = null,
        /** 3 `node` bytes (16), optional */
        @JvmField val node: ByteArray? = null,
        /** 4 `parent` bytes (16), optional */
        @JvmField val parent: ByteArray? = null,
        /** 5 `fields` [*basic field*], optional */
        @JvmField val fields: List<Records.BasicField>? = null,
        /** 6 `text` text, optional */
        @JvmField val text: String? = null,
        /** 7 `reply_to` bytes (16), optional */
        @JvmField val replyTo: ByteArray? = null,
    ) : Args<Records.Replies.BasicSet>(Descs.Q_BASIC_SET) {
        override fun wireValues() = arrayOf<Any?>(space, kind, node, parent, fields, text, replyTo)
    }

    /** `basic-delete` (54) */
    class BasicDelete(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `node` bytes (16), optional */
        @JvmField val node: ByteArray? = null,
    ) : Args<Done>(Descs.Q_BASIC_DELETE) {
        override fun wireValues() = arrayOf<Any?>(space, node)
    }

    /** `space-invite` (55) */
    class SpaceInvite(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.SpaceInvite>(Descs.Q_SPACE_INVITE) {
        override fun wireValues() = arrayOf<Any?>(space, who)
    }

    /** `space-invitations` (56); pages after through invitations */
    class SpaceInvitations(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.SpaceInvitations>(Descs.Q_SPACE_INVITATIONS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `space-invitation-accept` (57) */
    class SpaceInvitationAccept(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Records.Replies.SpaceInvitationAccept>(Descs.Q_SPACE_INVITATION_ACCEPT) {
        override fun wireValues() = arrayOf<Any?>(id, name)
    }

    /** `space-invitation-decline` (58) */
    class SpaceInvitationDecline(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Done>(Descs.Q_SPACE_INVITATION_DECLINE) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `space-invitation-withdraw` (59) */
    class SpaceInvitationWithdraw(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Done>(Descs.Q_SPACE_INVITATION_WITHDRAW) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `groups` (70); pages after through groups, offers, rejoin */
    class Groups(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Groups>(Descs.Q_GROUPS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `group-create` (71) */
    class GroupCreate(
        /** 1 `name` text, optional */
        @JvmField val name: String? = null,
        /** 2 `people` [ref], optional */
        @JvmField val people: List<Ref>? = null,
        /** 3 `for_call` bool, optional */
        @JvmField val forCall: Boolean? = null,
        /** 5 `reach` bool, optional */
        @JvmField val reach: Boolean? = null,
        /** 6 `suite` uint, optional */
        @JvmField val suite: Long? = null,
    ) : Args<Records.Replies.GroupCreate>(Descs.Q_GROUP_CREATE) {
        // 4 `history` bool: no longer used, never sent, passed over when read
        override fun wireValues() = arrayOf<Any?>(name, people, forCall, reach, suite)
    }

    /** `group-join` (72) */
    class GroupJoin(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `reach` bool, optional */
        @JvmField val reach: Boolean? = null,
    ) : Args<Records.Replies.GroupJoin>(Descs.Q_GROUP_JOIN) {
        override fun wireValues() = arrayOf<Any?>(group, reach)
    }

    /** `group-decline` (73) */
    class GroupDecline(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Done>(Descs.Q_GROUP_DECLINE) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `group-leave` (74) */
    class GroupLeave(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `admins` [ref], optional */
        @JvmField val admins: List<Ref>? = null,
        /** 3 `anyway` bool, optional */
        @JvmField val anyway: Boolean? = null,
    ) : Args<Records.Replies.GroupLeave>(Descs.Q_GROUP_LEAVE) {
        override fun wireValues() = arrayOf<Any?>(group, admins, anyway)
    }

    /** `group-reach` (75) */
    class GroupReach(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `share` bool, optional */
        @JvmField val share: Boolean? = null,
        /** 3 `host` text, optional */
        @JvmField val host: String? = null,
    ) : Args<Records.Replies.GroupReach>(Descs.Q_GROUP_REACH) {
        override fun wireValues() = arrayOf<Any?>(group, share, host)
    }

    /** `group-add` (76) */
    class GroupAdd(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `people` [ref], optional */
        @JvmField val people: List<Ref>? = null,
        /** 3 `shown` text, optional */
        @JvmField val shown: String? = null,
    ) : Args<Records.Replies.GroupAdd>(Descs.Q_GROUP_ADD) {
        override fun wireValues() = arrayOf<Any?>(group, people, shown)
    }

    /** `group-remove` (77) */
    class GroupRemove(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.GroupRemove>(Descs.Q_GROUP_REMOVE) {
        override fun wireValues() = arrayOf<Any?>(group, who)
    }

    /** `group-members` (78); pages after through members */
    class GroupMembers(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.GroupMembers>(Descs.Q_GROUP_MEMBERS) {
        override fun wireValues() = arrayOf<Any?>(group, after, limit)
    }

    /** `group-set` (79) */
    class GroupSet(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
        /** 3 `introductions` bool, optional */
        @JvmField val introductions: Boolean? = null,
        /** 4 `for_call` bool, optional */
        @JvmField val forCall: Boolean? = null,
        /** 5 `introduce_unasked` bool, optional */
        @JvmField val introduceUnasked: Boolean? = null,
    ) : Args<Done>(Descs.Q_GROUP_SET) {
        override fun wireValues() = arrayOf<Any?>(group, name, introductions, forCall, introduceUnasked)
    }

    /** `group-member` (80) */
    class GroupMember(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 3 `shown` text, optional */
        @JvmField val shown: String? = null,
        /** 4 `introduce` bool, optional */
        @JvmField val introduce: Boolean? = null,
    ) : Args<Done>(Descs.Q_GROUP_MEMBER) {
        override fun wireValues() = arrayOf<Any?>(group, who, shown, introduce)
    }

    /** `group-connect` (81) */
    class GroupConnect(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 3 `note` text, optional */
        @JvmField val note: String? = null,
        /** 4 `via` ref, optional */
        @JvmField val via: Ref? = null,
    ) : Args<Records.Replies.GroupConnect>(Descs.Q_GROUP_CONNECT) {
        override fun wireValues() = arrayOf<Any?>(group, who, note, via)
    }

    /** `group-role` (82) */
    class GroupRole(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 3 `role` text, optional */
        @JvmField val role: String? = null,
    ) : Args<Records.Replies.GroupRole>(Descs.Q_GROUP_ROLE) {
        override fun wireValues() = arrayOf<Any?>(group, who, role)
    }

    /** `group-post-again` (83) */
    class GroupPostAgain(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.GroupPostAgain>(Descs.Q_GROUP_POST_AGAIN) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `group-moved-seen` (84) */
    class GroupMovedSeen(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Done>(Descs.Q_GROUP_MOVED_SEEN) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `group-confirm-move` (85) */
    class GroupConfirmMove(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `moves` [bytes], optional */
        @JvmField val moves: List<ByteArray>? = null,
        /** 3 `to` [bytes], optional */
        @JvmField val to: List<ByteArray>? = null,
    ) : Args<Records.Replies.GroupConfirmMove>(Descs.Q_GROUP_CONFIRM_MOVE) {
        override fun wireValues() = arrayOf<Any?>(group, moves, to)
    }

    /** `group-leaving` (86) */
    class GroupLeaving(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.GroupLeaving>(Descs.Q_GROUP_LEAVING) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `group-rejoin` (87) */
    class GroupRejoin(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.GroupRejoin>(Descs.Q_GROUP_REJOIN) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `locked-out` (88) */
    class LockedOut(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
    ) : Args<Records.Replies.LockedOut>(Descs.Q_LOCKED_OUT) {
        override fun wireValues() = arrayOf<Any?>(space)
    }

    /** `refresh` (89) */
    class Refresh(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
    ) : Args<Records.Replies.Refresh>(Descs.Q_REFRESH) {
        override fun wireValues() = arrayOf<Any?>(space)
    }

    /** `group-refused-seen` (90) */
    class GroupRefusedSeen(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Done>(Descs.Q_GROUP_REFUSED_SEEN) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `group-move` (91) */
    class GroupMove(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `suite` uint, optional */
        @JvmField val suite: Long? = null,
    ) : Args<Records.Replies.GroupMove>(Descs.Q_GROUP_MOVE) {
        override fun wireValues() = arrayOf<Any?>(group, suite)
    }

    /** `group-hand-on` (92) */
    class GroupHandOn(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 3 `ask` bool, optional */
        @JvmField val ask: Boolean? = null,
    ) : Args<Done>(Descs.Q_GROUP_HAND_ON) {
        override fun wireValues() = arrayOf<Any?>(group, who, ask)
    }

    /** `group-take-on` (93) */
    class GroupTakeOn(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 2 `yes` bool, optional */
        @JvmField val yes: Boolean? = null,
    ) : Args<Done>(Descs.Q_GROUP_TAKE_ON) {
        override fun wireValues() = arrayOf<Any?>(group, yes)
    }

    /** `group-start-fresh` (94) */
    class GroupStartFresh(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.GroupStartFresh>(Descs.Q_GROUP_START_FRESH) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `call` (100) */
    class Call : Args<Records.Replies.Call>(Descs.Q_CALL) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `call-start` (101) */
    class CallStart(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `group` ref, optional */
        @JvmField val group: Ref? = null,
        /** 3 `formats` [bytes], optional */
        @JvmField val formats: List<ByteArray>? = null,
        /** 4 `format_names` [text], optional */
        @JvmField val formatNames: List<String>? = null,
        /** 5 `ring` [ref], optional */
        @JvmField val ring: List<Ref>? = null,
    ) : Args<Done>(Descs.Q_CALL_START) {
        override fun wireValues() = arrayOf<Any?>(who, group, formats, formatNames, ring)
    }

    /** `call-answer` (102) */
    class CallAnswer(
        /** 1 `formats` [bytes], optional */
        @JvmField val formats: List<ByteArray>? = null,
        /** 2 `format_names` [text], optional */
        @JvmField val formatNames: List<String>? = null,
        /** 3 `reach` bool, optional */
        @JvmField val reach: Boolean? = null,
        /** 4 `join` bool, optional */
        @JvmField val join: Boolean? = null,
    ) : Args<Done>(Descs.Q_CALL_ANSWER) {
        override fun wireValues() = arrayOf<Any?>(formats, formatNames, reach, join)
    }

    /** `call-end` (103) */
    class CallEnd : Args<Done>(Descs.Q_CALL_END) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `call-media` (104); a stream follows */
    class CallMedia : Args<Done>(Descs.Q_CALL_MEDIA) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `clip-copy` (105) */
    class ClipCopy(
        /** 1 `text` text, optional */
        @JvmField val text: String? = null,
    ) : Args<Records.Replies.ClipCopy>(Descs.Q_CLIP_COPY) {
        override fun wireValues() = arrayOf<Any?>(text)
    }

    /** `clip` (106) */
    class Clip : Args<Records.Replies.Clip>(Descs.Q_CLIP) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `files` (120); pages after through files */
    class Files(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Files>(Descs.Q_FILES) {
        override fun wireValues() = arrayOf<Any?>(path, after, limit)
    }

    /** `mkdir` (121) */
    class Mkdir(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
    ) : Args<Records.Replies.Mkdir>(Descs.Q_MKDIR) {
        override fun wireValues() = arrayOf<Any?>(path)
    }

    /** `move` (122) */
    class Move(
        /** 1 `from` text, optional */
        @JvmField val from: String? = null,
        /** 2 `to` text, optional */
        @JvmField val to: String? = null,
    ) : Args<Records.Replies.Move>(Descs.Q_MOVE) {
        override fun wireValues() = arrayOf<Any?>(from, to)
    }

    /** `remove` (123) */
    class Remove(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
    ) : Args<Records.Replies.Remove>(Descs.Q_REMOVE) {
        override fun wireValues() = arrayOf<Any?>(path)
    }

    /** `copy` (124) */
    class Copy(
        /** 1 `from` text, optional */
        @JvmField val from: String? = null,
        /** 2 `to` text, optional */
        @JvmField val to: String? = null,
    ) : Args<Records.Replies.Copy>(Descs.Q_COPY) {
        override fun wireValues() = arrayOf<Any?>(from, to)
    }

    /** `put` (125) */
    class Put(
        /** 1 `from` text, optional */
        @JvmField val from: String? = null,
        /** 2 `to` text, optional */
        @JvmField val to: String? = null,
    ) : Args<Records.Replies.Put>(Descs.Q_PUT) {
        override fun wireValues() = arrayOf<Any?>(from, to)
    }

    /** `save` (126) */
    class Save(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
        /** 2 `to` text, optional */
        @JvmField val to: String? = null,
        /** 3 `version` uint, optional */
        @JvmField val version: Long? = null,
    ) : Args<Records.Replies.Save>(Descs.Q_SAVE) {
        override fun wireValues() = arrayOf<Any?>(path, to, version)
    }

    /** `write` (127) */
    class Write(
        /** 1 `from` text, optional */
        @JvmField val from: String? = null,
        /** 2 `path` text, optional */
        @JvmField val path: String? = null,
    ) : Args<Records.Replies.Write>(Descs.Q_WRITE) {
        override fun wireValues() = arrayOf<Any?>(from, path)
    }

    /** `share` (128) */
    class Share(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `paths` [text], optional */
        @JvmField val paths: List<String>? = null,
        /** 3 `text` text, optional */
        @JvmField val text: String? = null,
        /** 4 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Records.Replies.Share>(Descs.Q_SHARE) {
        override fun wireValues() = arrayOf<Any?>(who, paths, text, group)
    }

    /** `mount` (129); the node's own */
    class Mount(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
    ) : Args<Records.Replies.Mount>(Descs.Q_MOUNT) {
        override fun wireValues() = arrayOf<Any?>(path)
    }

    /** `unmount` (130); the node's own */
    class Unmount : Args<Done>(Descs.Q_UNMOUNT) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `flush` (131); the node's own */
    class Flush : Args<Records.Replies.Flush>(Descs.Q_FLUSH) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `conflicts` (132); pages after through conflicts */
    class Conflicts(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Conflicts>(Descs.Q_CONFLICTS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `history` (133); pages after through versions */
    class History(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.History>(Descs.Q_HISTORY) {
        override fun wireValues() = arrayOf<Any?>(path, after, limit)
    }

    /** `restore` (134) */
    class Restore(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
        /** 2 `version` uint, optional */
        @JvmField val version: Long? = null,
    ) : Args<Records.Replies.Restore>(Descs.Q_RESTORE) {
        override fun wireValues() = arrayOf<Any?>(path, version)
    }

    /** `pin` (135); the node's own */
    class Pin(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
    ) : Args<Records.Replies.Pin>(Descs.Q_PIN) {
        override fun wireValues() = arrayOf<Any?>(path)
    }

    /** `unpin` (136); the node's own */
    class Unpin(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
    ) : Args<Records.Replies.Unpin>(Descs.Q_UNPIN) {
        override fun wireValues() = arrayOf<Any?>(path)
    }

    /** `retention` (137); the node's own */
    class Retention(
        /** 1 `mode` text, optional */
        @JvmField val mode: String? = null,
    ) : Args<Records.Replies.Retention>(Descs.Q_RETENTION) {
        override fun wireValues() = arrayOf<Any?>(mode)
    }

    /** `keep-old` (138) */
    class KeepOld(
        /** 1 `keep` text, optional */
        @JvmField val keep: String? = null,
        /** 2 `space` ref, optional */
        @JvmField val space: Ref? = null,
    ) : Args<Records.Replies.KeepOld>(Descs.Q_KEEP_OLD) {
        override fun wireValues() = arrayOf<Any?>(keep, space)
    }

    /** `free-space` (139); the node's own */
    class FreeSpace(
        /** 1 `dry_run` bool, optional */
        @JvmField val dryRun: Boolean? = null,
        /** 2 `unnamed` bool, optional */
        @JvmField val unnamed: Boolean? = null,
        /** 3 `delete` bool, optional */
        @JvmField val delete: Boolean? = null,
    ) : Args<Records.Replies.FreeSpace>(Descs.Q_FREE_SPACE) {
        override fun wireValues() = arrayOf<Any?>(dryRun, unnamed, delete)
    }

    /** `space-usage` (140); pages after through spaces */
    class SpaceUsage(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.SpaceUsage>(Descs.Q_SPACE_USAGE) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `history-empty` (141) */
    class HistoryEmpty(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
    ) : Args<Records.Replies.HistoryEmpty>(Descs.Q_HISTORY_EMPTY) {
        override fun wireValues() = arrayOf<Any?>(space)
    }

    /** `light` (142); the node's own */
    class Light(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `on` bool, optional */
        @JvmField val on: Boolean? = null,
    ) : Args<Records.Replies.Light>(Descs.Q_LIGHT) {
        override fun wireValues() = arrayOf<Any?>(space, on)
    }

    /** `copies` (143); the node's own */
    class Copies(
        /** 1 `away` uint, optional */
        @JvmField val away: Long? = null,
        /** 2 `copies` uint, optional */
        @JvmField val copies: Long? = null,
        /** 3 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 4 `unset` bool, optional */
        @JvmField val unset: Boolean? = null,
    ) : Args<Records.Replies.Copies>(Descs.Q_COPIES) {
        override fun wireValues() = arrayOf<Any?>(away, copies, space, unset)
    }

    /** `guardians` (150) */
    class Guardians : Args<Records.Replies.Guardians>(Descs.Q_GUARDIANS) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `guardians-set` (151) */
    class GuardiansSet(
        /** 1 `who` [ref], optional */
        @JvmField val who: List<Ref>? = null,
        /** 2 `threshold` uint, optional */
        @JvmField val threshold: Long? = null,
        /** 3 `delay` uint, optional */
        @JvmField val delay: Long? = null,
        /** 4 `words` text, optional */
        @JvmField val words: String? = null,
    ) : Args<Records.Replies.GuardiansSet>(Descs.Q_GUARDIANS_SET) {
        override fun wireValues() = arrayOf<Any?>(who, threshold, delay, words)
    }

    /** `guardians-object` (152) */
    class GuardiansObject(
        /** 1 `fingerprint` text, optional */
        @JvmField val fingerprint: String? = null,
    ) : Args<Done>(Descs.Q_GUARDIANS_OBJECT) {
        override fun wireValues() = arrayOf<Any?>(fingerprint)
    }

    /** `guardians-ask` (153) */
    class GuardiansAsk(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.GuardiansAsk>(Descs.Q_GUARDIANS_ASK) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `guarding` (154) */
    class Guarding : Args<Records.Replies.Guarding>(Descs.Q_GUARDING) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `guarding-invite` (155) */
    class GuardingInvite(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `at` text, optional */
        @JvmField val at: String? = null,
    ) : Args<Records.Replies.GuardingInvite>(Descs.Q_GUARDING_INVITE) {
        override fun wireValues() = arrayOf<Any?>(who, at)
    }

    /** `guarding-accept` (156) */
    class GuardingAccept(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.GuardingAccept>(Descs.Q_GUARDING_ACCEPT) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `guarding-confirm-change` (157) */
    class GuardingConfirmChange(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `fingerprint` text, optional */
        @JvmField val fingerprint: String? = null,
        /** 3 `understood` bool, optional */
        @JvmField val understood: Boolean? = null,
    ) : Args<Records.Replies.GuardingConfirmChange>(Descs.Q_GUARDING_CONFIRM_CHANGE) {
        override fun wireValues() = arrayOf<Any?>(who, fingerprint, understood)
    }

    /** `guarding-never` (158) */
    class GuardingNever(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `fingerprint` text, optional */
        @JvmField val fingerprint: String? = null,
    ) : Args<Records.Replies.GuardingNever>(Descs.Q_GUARDING_NEVER) {
        override fun wireValues() = arrayOf<Any?>(who, fingerprint)
    }

    /** `guarding-caution` (159) */
    class GuardingCaution(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.GuardingCaution>(Descs.Q_GUARDING_CAUTION) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `guarding-endorse` (160) */
    class GuardingEndorse(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `fingerprint` text, optional */
        @JvmField val fingerprint: String? = null,
        /** 3 `understood` bool, optional */
        @JvmField val understood: Boolean? = null,
    ) : Args<Records.Replies.GuardingEndorse>(Descs.Q_GUARDING_ENDORSE) {
        override fun wireValues() = arrayOf<Any?>(who, fingerprint, understood)
    }

    /** `guarding-confirm` (161) */
    class GuardingConfirm(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `fingerprint` text, optional */
        @JvmField val fingerprint: String? = null,
        /** 3 `understood` bool, optional */
        @JvmField val understood: Boolean? = null,
    ) : Args<Records.Replies.GuardingConfirm>(Descs.Q_GUARDING_CONFIRM) {
        override fun wireValues() = arrayOf<Any?>(who, fingerprint, understood)
    }

    /** `recover` (162) */
    class Recover : Args<Records.Replies.Recover>(Descs.Q_RECOVER) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `recover-start` (163) */
    class RecoverStart(
        /** 1 `code` text, optional */
        @JvmField val code: String? = null,
        /** 2 `identity` ref, optional */
        @JvmField val identity: Ref? = null,
    ) : Args<Records.Replies.RecoverStart>(Descs.Q_RECOVER_START) {
        override fun wireValues() = arrayOf<Any?>(code, identity)
    }

    /** `recover-invite` (164) */
    class RecoverInvite(
        /** 1 `at` text, optional */
        @JvmField val at: String? = null,
    ) : Args<Records.Replies.RecoverInvite>(Descs.Q_RECOVER_INVITE) {
        override fun wireValues() = arrayOf<Any?>(at)
    }

    // 165 `recover-keep-succession`: no longer answered

    // 166 `recover-lost-at`: no longer answered

    /** `recover-cancel` (167) */
    class RecoverCancel : Args<Records.Replies.RecoverCancel>(Descs.Q_RECOVER_CANCEL) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `recover-finish` (168) */
    class RecoverFinish(
        /** 1 `without_account` bool, optional */
        @JvmField val withoutAccount: Boolean? = null,
    ) : Args<Records.Replies.RecoverFinish>(Descs.Q_RECOVER_FINISH) {
        // 2 `lost_at` uint: no longer used, never sent, passed over when read
        override fun wireValues() = arrayOf<Any?>(withoutAccount)
    }

    // 169 `keep-work`: no longer answered

    /** `recovery-check` (170) */
    class RecoveryCheck(
        /** 1 `words` text, optional */
        @JvmField val words: String? = null,
    ) : Args<Done>(Descs.Q_RECOVERY_CHECK) {
        override fun wireValues() = arrayOf<Any?>(words)
    }

    /** `recovery-sheet` (171) */
    class RecoverySheet : Args<Records.Replies.RecoverySheet>(Descs.Q_RECOVERY_SHEET) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `restore-from-host` (172) */
    class RestoreFromHost(
        /** 1 `words` text, optional */
        @JvmField val words: String? = null,
        /** 2 `at` text, optional */
        @JvmField val at: String? = null,
        /** 3 `key` text, optional */
        @JvmField val key: String? = null,
    ) : Args<Records.Replies.RestoreFromHost>(Descs.Q_RESTORE_FROM_HOST) {
        // 4 `key` bytes: no longer used, never sent, passed over when read
        override fun wireValues() = arrayOf<Any?>(words, at, key)
    }

    /** `recover-undo` (173) */
    class RecoverUndo(
        /** 1 `to` bytes, optional */
        @JvmField val to: ByteArray? = null,
    ) : Args<Records.Replies.RecoverUndo>(Descs.Q_RECOVER_UNDO) {
        override fun wireValues() = arrayOf<Any?>(to)
    }

    /** `recover-kept-seen` (174) */
    class RecoverKeptSeen(
        /** 1 `to` [bytes], optional */
        @JvmField val to: List<ByteArray>? = null,
        /** 2 `members` [*kept member seen*], optional */
        @JvmField val members: List<Records.KeptMemberSeen>? = null,
    ) : Args<Records.Replies.RecoverKeptSeen>(Descs.Q_RECOVER_KEPT_SEEN) {
        override fun wireValues() = arrayOf<Any?>(to, members)
    }

    /** `recover-stop-waiting` (175) */
    class RecoverStopWaiting(
        /** 1 `all` bool, optional */
        @JvmField val all: Boolean? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.RecoverStopWaiting>(Descs.Q_RECOVER_STOP_WAITING) {
        override fun wireValues() = arrayOf<Any?>(all, who)
    }

    /** `recover-words-written` (176) */
    class RecoverWordsWritten : Args<Done>(Descs.Q_RECOVER_WORDS_WRITTEN) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `review` (177); pages after through spaces */
    class Review(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Review>(Descs.Q_REVIEW) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `review-keep` (178) */
    class ReviewKeep(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `not_me` [bytes], optional */
        @JvmField val notMe: List<ByteArray>? = null,
    ) : Args<Records.Replies.ReviewKeep>(Descs.Q_REVIEW_KEEP) {
        override fun wireValues() = arrayOf<Any?>(space, notMe)
    }

    /** `recover-steps` (179) */
    class RecoverSteps(
        /** 1 `step` uint, optional */
        @JvmField val step: Long? = null,
        /** 2 `set_aside` bool, optional */
        @JvmField val setAside: Boolean? = null,
        /** 3 `device` bytes, optional */
        @JvmField val device: ByteArray? = null,
        /** 4 `had` bool, optional */
        @JvmField val had: Boolean? = null,
    ) : Args<Records.Replies.RecoverSteps>(Descs.Q_RECOVER_STEPS) {
        override fun wireValues() = arrayOf<Any?>(step, setAside, device, had)
    }

    /** `router` (180) */
    class Router(
        /** 1 `on` bool, optional */
        @JvmField val on: Boolean? = null,
        /** 2 `this_device` bool, optional */
        @JvmField val thisDevice: Boolean? = null,
    ) : Args<Records.Replies.Router>(Descs.Q_ROUTER) {
        override fun wireValues() = arrayOf<Any?>(on, thisDevice)
    }

    /** `bluetooth` (181) */
    class Bluetooth(
        /** 1 `mode` text, optional */
        @JvmField val mode: String? = null,
    ) : Args<Records.Replies.Bluetooth>(Descs.Q_BLUETOOTH) {
        override fun wireValues() = arrayOf<Any?>(mode)
    }

    /** `network` (182) */
    class Network(
        /** 1 `mine` bool, optional */
        @JvmField val mine: Boolean? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Records.Replies.Network>(Descs.Q_NETWORK) {
        override fun wireValues() = arrayOf<Any?>(mine, name)
    }

    /** `host` (183); the node's own */
    class Host(
        /** 1 `addresses` [text], optional */
        @JvmField val addresses: List<String>? = null,
    ) : Args<Records.Replies.Host>(Descs.Q_HOST) {
        override fun wireValues() = arrayOf<Any?>(addresses)
    }

    /** `host-off` (184); the node's own */
    class HostOff : Args<Records.Replies.HostOff>(Descs.Q_HOST_OFF) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `peer-add` (185); the node's own */
    class PeerAdd(
        /** 1 `addr` text, optional */
        @JvmField val addr: String? = null,
    ) : Args<Records.Replies.PeerAdd>(Descs.Q_PEER_ADD) {
        override fun wireValues() = arrayOf<Any?>(addr)
    }

    /** `peer-remove` (186); the node's own */
    class PeerRemove(
        /** 1 `addr` text, optional */
        @JvmField val addr: String? = null,
    ) : Args<Done>(Descs.Q_PEER_REMOVE) {
        override fun wireValues() = arrayOf<Any?>(addr)
    }

    /** `peer-list` (187); the node's own; pages after through peers */
    class PeerList(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.PeerList>(Descs.Q_PEER_LIST) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `host-offer` (188) */
    class HostOffer(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `devices` [text], optional */
        @JvmField val devices: List<String>? = null,
        /** 3 `envelopes` uint, optional */
        @JvmField val envelopes: Long? = null,
        /** 4 `relay_mb` uint, optional */
        @JvmField val relayMb: Long? = null,
    ) : Args<Records.Replies.HostOffer>(Descs.Q_HOST_OFFER) {
        override fun wireValues() = arrayOf<Any?>(who, devices, envelopes, relayMb)
    }

    /** `host-accept` (189) */
    class HostAccept(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.HostAccept>(Descs.Q_HOST_ACCEPT) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `host-end` (190) */
    class HostEnd(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.HostEnd>(Descs.Q_HOST_END) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `hosting` (191) */
    class Hosting : Args<Records.Replies.Hosting>(Descs.Q_HOSTING) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `store-offer` (192) */
    class StoreOffer(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `devices` [text], optional */
        @JvmField val devices: List<String>? = null,
        /** 3 `bytes` uint, optional */
        @JvmField val bytes: Long? = null,
        /** 4 `serve_mb` uint, optional */
        @JvmField val serveMb: Long? = null,
        /** 5 `days` uint, optional */
        @JvmField val days: Long? = null,
    ) : Args<Records.Replies.StoreOffer>(Descs.Q_STORE_OFFER) {
        override fun wireValues() = arrayOf<Any?>(who, devices, bytes, serveMb, days)
    }

    /** `store-accept` (193) */
    class StoreAccept(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.StoreAccept>(Descs.Q_STORE_ACCEPT) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `store-end` (194) */
    class StoreEnd(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `mine` bool, optional */
        @JvmField val mine: Boolean? = null,
        /** 3 `delete` bool, optional */
        @JvmField val delete: Boolean? = null,
    ) : Args<Records.Replies.StoreEnd>(Descs.Q_STORE_END) {
        override fun wireValues() = arrayOf<Any?>(who, mine, delete)
    }

    /** `storing` (195) */
    class Storing : Args<Records.Replies.Storing>(Descs.Q_STORING) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `store-sheet` (196) */
    class StoreSheet(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
    ) : Args<Records.Replies.StoreSheet>(Descs.Q_STORE_SHEET) {
        override fun wireValues() = arrayOf<Any?>(who)
    }

    /** `inspect-on` (200); the node's own */
    class InspectOn(
        /** 1 `minutes` uint, optional */
        @JvmField val minutes: Long? = null,
    ) : Args<Records.Replies.InspectOn>(Descs.Q_INSPECT_ON) {
        override fun wireValues() = arrayOf<Any?>(minutes)
    }

    /** `inspect-off` (201); the node's own */
    class InspectOff : Args<Records.Replies.InspectOff>(Descs.Q_INSPECT_OFF) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `inspect` (202); the node's own; pages after through others, spaces */
    class Inspect(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Inspect>(Descs.Q_INSPECT) {
        override fun wireValues() = arrayOf<Any?>(token, after, limit)
    }

    /** `inspect-identity` (203); the node's own; pages after through attached, entries, stalled */
    class InspectIdentity(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 3 `entry` ref, optional */
        @JvmField val entry: Ref? = null,
        /** 4 `path` [int or text], optional */
        @JvmField val path: List<Scalar>? = null,
        /** 5 `value_bytes` uint, optional */
        @JvmField val valueBytes: Long? = null,
        /** 6 `items` uint, optional */
        @JvmField val items: Long? = null,
        /** 7 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 8 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.InspectIdentity>(Descs.Q_INSPECT_IDENTITY) {
        override fun wireValues() = arrayOf<Any?>(token, who, entry, path, valueBytes, items, after, limit)
    }

    /** `inspect-space` (204); the node's own; pages after through epochs, heads, kinds, members, reach */
    class InspectSpace(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 3 `value_bytes` uint, optional */
        @JvmField val valueBytes: Long? = null,
        /** 4 `items` uint, optional */
        @JvmField val items: Long? = null,
        /** 5 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 6 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.InspectSpace>(Descs.Q_INSPECT_SPACE) {
        override fun wireValues() = arrayOf<Any?>(token, space, valueBytes, items, after, limit)
    }

    /** `inspect-entries` (205); the node's own; pages after through entries */
    class InspectEntries(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 3 `view` text, optional */
        @JvmField val view: String? = null,
        /** 6 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 7 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.InspectEntries>(Descs.Q_INSPECT_ENTRIES) {
        // 4 `offset` uint: no longer used, never sent, passed over when read
        // 5 `count` uint: no longer used, never sent, passed over when read
        override fun wireValues() = arrayOf<Any?>(token, space, view, after, limit)
    }

    /** `inspect-entry` (206); the node's own; pages after through children, ops, signatures */
    class InspectEntry(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 3 `entry` ref, optional */
        @JvmField val entry: Ref? = null,
        /** 4 `sealed_id` ref, optional */
        @JvmField val sealedId: Ref? = null,
        /** 5 `path` [int or text], optional */
        @JvmField val path: List<Scalar>? = null,
        /** 6 `value_bytes` uint, optional */
        @JvmField val valueBytes: Long? = null,
        /** 7 `items` uint, optional */
        @JvmField val items: Long? = null,
        /** 8 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 9 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.InspectEntry>(Descs.Q_INSPECT_ENTRY) {
        override fun wireValues() = arrayOf<Any?>(token, space, entry, sealedId, path, valueBytes, items, after, limit)
    }

    /** `inspect-nodes` (207); the node's own; pages after through nodes */
    class InspectNodes(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 3 `kind` kind, optional */
        @JvmField val kind: Kind? = null,
        /** 4 `parent` ref, optional */
        @JvmField val parent: Ref? = null,
        /** 7 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 8 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.InspectNodes>(Descs.Q_INSPECT_NODES) {
        // 5 `offset` uint: no longer used, never sent, passed over when read
        // 6 `count` uint: no longer used, never sent, passed over when read
        override fun wireValues() = arrayOf<Any?>(token, space, kind, parent, after, limit)
    }

    /** `inspect-node` (208); the node's own; pages after through fields, history, values */
    class InspectNode(
        /** 1 `token` ref, optional */
        @JvmField val token: Ref? = null,
        /** 2 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 3 `node` ref, optional */
        @JvmField val node: Ref? = null,
        /** 4 `path` [int or text], optional */
        @JvmField val path: List<Scalar>? = null,
        /** 5 `value_bytes` uint, optional */
        @JvmField val valueBytes: Long? = null,
        /** 6 `items` uint, optional */
        @JvmField val items: Long? = null,
        /** 7 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 8 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.InspectNode>(Descs.Q_INSPECT_NODE) {
        override fun wireValues() = arrayOf<Any?>(token, space, node, path, valueBytes, items, after, limit)
    }

    /** `debug-tree` (209); the node's own; pages after through items, stuck, unshown */
    class DebugTree(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.DebugTree>(Descs.Q_DEBUG_TREE) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `speedtest` (210); the node's own */
    class Speedtest(
        /** 1 `device` ref, optional */
        @JvmField val device: Ref? = null,
    ) : Args<Records.Replies.Speedtest>(Descs.Q_SPEEDTEST) {
        override fun wireValues() = arrayOf<Any?>(device)
    }

    /** `app-questions` (220); pages after through questions */
    class AppQuestions(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.AppQuestions>(Descs.Q_APP_QUESTIONS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `app-answer` (221) */
    class AppAnswer(
        /** 1 `id` uint, optional */
        @JvmField val id: Long? = null,
        /** 2 `yes` bool, optional */
        @JvmField val yes: Boolean? = null,
        /** 3 `people` [ref], optional */
        @JvmField val people: List<Ref>? = null,
        /** 4 `role` text, optional */
        @JvmField val role: String? = null,
        /** 5 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 6 `spaces` [ref], optional */
        @JvmField val spaces: List<Ref>? = null,
        /** 7 `admins` [ref], optional */
        @JvmField val admins: List<Ref>? = null,
        /** 8 `anyway` bool, optional */
        @JvmField val anyway: Boolean? = null,
        /** 9 `copy` bool, optional */
        @JvmField val copy: Boolean? = null,
    ) : Args<Done>(Descs.Q_APP_ANSWER) {
        override fun wireValues() = arrayOf<Any?>(id, yes, people, role, space, spaces, admins, anyway, copy)
    }

    /** `approvals` (222); pages after through approvals, refused */
    class Approvals(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.Approvals>(Descs.Q_APPROVALS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `approval-revoke` (223) */
    class ApprovalRevoke(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Done>(Descs.Q_APPROVAL_REVOKE) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `app-offers` (224); pages after through offers */
    class AppOffers(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.AppOffers>(Descs.Q_APP_OFFERS) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `app-join` (225) */
    class AppJoin(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `reach` bool, optional */
        @JvmField val reach: Boolean? = null,
    ) : Args<Records.Replies.AppJoin>(Descs.Q_APP_JOIN) {
        override fun wireValues() = arrayOf<Any?>(space, reach)
    }

    /** `wake` (226) */
    class Wake : Args<Records.Replies.Wake>(Descs.Q_WAKE) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `deleted` (227); pages after through files */
    class Deleted(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
        /** 4 `hidden` bool, optional */
        @JvmField val hidden: Boolean? = null,
    ) : Args<Records.Replies.Deleted>(Descs.Q_DELETED) {
        override fun wireValues() = arrayOf<Any?>(path, after, limit, hidden)
    }

    /** `undelete` (228) */
    class Undelete(
        /** 1 `path` text, optional */
        @JvmField val path: String? = null,
        /** 2 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Records.Replies.Undelete>(Descs.Q_UNDELETE) {
        override fun wireValues() = arrayOf<Any?>(path, id)
    }

    /** `journal-replace` (229) */
    class JournalReplace : Args<Records.Replies.JournalReplace>(Descs.Q_JOURNAL_REPLACE) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `app-decline` (230) */
    class AppDecline(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
    ) : Args<Done>(Descs.Q_APP_DECLINE) {
        override fun wireValues() = arrayOf<Any?>(space)
    }

    /** `group-not-added-seen` (231) */
    class GroupNotAddedSeen(
        /** 1 `group` ref, optional */
        @JvmField val group: Ref? = null,
    ) : Args<Done>(Descs.Q_GROUP_NOT_ADDED_SEEN) {
        override fun wireValues() = arrayOf<Any?>(group)
    }

    /** `app-taken` (232); pages after through taken */
    class AppTaken(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.AppTaken>(Descs.Q_APP_TAKEN) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `app-taken-revoke` (233) */
    class AppTakenRevoke(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
    ) : Args<Done>(Descs.Q_APP_TAKEN_REVOKE) {
        override fun wireValues() = arrayOf<Any?>(id)
    }

    /** `app-leave` (234) */
    class AppLeave(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `admins` [ref], optional */
        @JvmField val admins: List<Ref>? = null,
        /** 3 `anyway` bool, optional */
        @JvmField val anyway: Boolean? = null,
    ) : Args<Records.Replies.AppLeave>(Descs.Q_APP_LEAVE) {
        override fun wireValues() = arrayOf<Any?>(space, admins, anyway)
    }

    /** `app-take-on` (235) */
    class AppTakeOn(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `yes` bool, optional */
        @JvmField val yes: Boolean? = null,
    ) : Args<Done>(Descs.Q_APP_TAKE_ON) {
        override fun wireValues() = arrayOf<Any?>(space, yes)
    }

    /** `app-members` (236); pages after through members */
    class AppMembers(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 3 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.AppMembers>(Descs.Q_APP_MEMBERS) {
        override fun wireValues() = arrayOf<Any?>(space, after, limit)
    }

    /** `help-back` (237) */
    class HelpBack(
        /** 1 `who` ref, optional */
        @JvmField val who: Ref? = null,
        /** 2 `at` text, optional */
        @JvmField val at: String? = null,
    ) : Args<Records.Replies.HelpBack>(Descs.Q_HELP_BACK) {
        override fun wireValues() = arrayOf<Any?>(who, at)
    }

    /** `restore-with-help` (238) */
    class RestoreWithHelp(
        /** 1 `words` text, optional */
        @JvmField val words: String? = null,
        /** 2 `code` text, optional */
        @JvmField val code: String? = null,
        /** 3 `all_gone` bool, optional */
        @JvmField val allGone: Boolean? = null,
        /** 4 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Records.Replies.RestoreWithHelp>(Descs.Q_RESTORE_WITH_HELP) {
        override fun wireValues() = arrayOf<Any?>(words, code, allGone, name)
    }

    /** `approval-set` (239) */
    class ApprovalSet(
        /** 1 `id` ref, optional */
        @JvmField val id: Ref? = null,
        /** 2 `all` bool, optional */
        @JvmField val all: Boolean? = null,
        /** 3 `spaces` [ref], optional */
        @JvmField val spaces: List<Ref>? = null,
    ) : Args<Done>(Descs.Q_APPROVAL_SET) {
        override fun wireValues() = arrayOf<Any?>(id, all, spaces)
    }

    /** `copy-keep` (240) */
    class CopyKeep(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `message` ref, optional */
        @JvmField val message: Ref? = null,
        /** 3 `into` ref, optional */
        @JvmField val into: Ref? = null,
        /** 4 `new` bool, optional */
        @JvmField val new: Boolean? = null,
    ) : Args<Records.Replies.CopyKeep>(Descs.Q_COPY_KEEP) {
        override fun wireValues() = arrayOf<Any?>(space, message, into, new)
    }

    /** `deleted-spaces` (241); pages after through spaces */
    class DeletedSpaces(
        /** 1 `after` uint, optional */
        @JvmField val after: Long? = null,
        /** 2 `limit` uint, optional */
        @JvmField val limit: Long? = null,
    ) : Args<Records.Replies.DeletedSpaces>(Descs.Q_DELETED_SPACES) {
        override fun wireValues() = arrayOf<Any?>(after, limit)
    }

    /** `space-bring-back` (242) */
    class SpaceBringBack(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
    ) : Args<Records.Replies.SpaceBringBack>(Descs.Q_SPACE_BRING_BACK) {
        override fun wireValues() = arrayOf<Any?>(space)
    }

    /** `space-erase` (243) */
    class SpaceErase(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `words` text, optional */
        @JvmField val words: String? = null,
    ) : Args<Records.Replies.SpaceErase>(Descs.Q_SPACE_ERASE) {
        override fun wireValues() = arrayOf<Any?>(space, words)
    }

    /** `app-rename` (244) */
    class AppRename(
        /** 1 `space` ref, optional */
        @JvmField val space: Ref? = null,
        /** 2 `name` text, optional */
        @JvmField val name: String? = null,
    ) : Args<Records.Replies.AppRename>(Descs.Q_APP_RENAME) {
        override fun wireValues() = arrayOf<Any?>(space, name)
    }

    /** `my-picture` (245) */
    class MyPicture(
        /** 1 `picture` text, optional */
        @JvmField val picture: String? = null,
    ) : Args<Records.Replies.MyPicture>(Descs.Q_MY_PICTURE) {
        override fun wireValues() = arrayOf<Any?>(picture)
    }

    /** `app-window` (246); a stream follows */
    class AppWindow : Args<Done>(Descs.Q_APP_WINDOW) {
        override fun wireValues() = arrayOf<Any?>()
    }

    /** `app-check` (247) */
    class AppCheck(
        /** 1 `document` bytes, optional */
        @JvmField val document: ByteArray? = null,
        /** 2 `look` bytes, optional */
        @JvmField val look: ByteArray? = null,
    ) : Args<Records.Replies.AppCheck>(Descs.Q_APP_CHECK) {
        override fun wireValues() = arrayOf<Any?>(document, look)
    }
}
