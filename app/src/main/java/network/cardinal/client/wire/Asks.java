// Generated from interface/interface.bin (node 4ded0c3 (cardinal_node main: the merge of interface-crate a6b2c18; the export is the same as a6b2c18's); sha-256 894e3a0a3e95f296ed4206cf5ac4364a2149d3e8687f38572cfe176304ce6de7)
// by generator/ (./gradlew :generator:generate). Do not change it by hand: every build
// of the app checks it is what interface.bin gives (:generator:checkGenerated).
package network.cardinal.client.wire;

import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Every request answered (`apps.md`, and the node's own), by number: each its
 * arguments, any of them left out (null) till set.
 */
public final class Asks {
    private Asks() {}

    /** `hello` (1) */
    public static final class Hello extends Args<Records.Replies.Hello> {
        public Hello() {
            super(Descs.Q_HELLO);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `status` (2); pages after through devices, left_behind, peers, spaces, always_on */
    public static final class Status extends Args<Records.Replies.Status> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Status() {
            super(Descs.Q_STATUS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `watch` (3); a stream follows */
    public static final class Watch extends Args<Done> {
        /** 1 `window` bool, optional */
        public @Nullable Boolean window;

        public Watch() {
            super(Descs.Q_WATCH);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {window};
        }
    }

    /** `stop` (4); the node's own */
    public static final class Stop extends Args<Done> {
        public Stop() {
            super(Descs.Q_STOP);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `reload` (5); the node's own */
    public static final class Reload extends Args<Done> {
        public Reload() {
            super(Descs.Q_RELOAD);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `conditions` (6) */
    public static final class Conditions extends Args<Records.Replies.Conditions> {
        /** 1 `plugged_in` bool, optional */
        public @Nullable Boolean pluggedIn;
        /** 2 `metered` bool, optional */
        public @Nullable Boolean metered;

        public Conditions() {
            super(Descs.Q_CONDITIONS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {pluggedIn, metered};
        }
    }

    /** `network-changed` (7) */
    public static final class NetworkChanged extends Args<Records.Replies.NetworkChanged> {
        /** 1 `why` text, optional */
        public @Nullable String why;

        public NetworkChanged() {
            super(Descs.Q_NETWORK_CHANGED);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {why};
        }
    }

    /** `setup-begin` (8) */
    public static final class SetupBegin extends Args<Records.Replies.SetupBegin> {
        public SetupBegin() {
            super(Descs.Q_SETUP_BEGIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `setup-finish` (9) */
    public static final class SetupFinish extends Args<Records.Replies.SetupFinish> {
        /** 1 `name` text, optional */
        public @Nullable String name;
        /** 2 `answers` [text], optional */
        public @Nullable List<String> answers;
        /** 3 `device` text, optional */
        public @Nullable String device;

        public SetupFinish() {
            super(Descs.Q_SETUP_FINISH);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, answers, device};
        }
    }

    /** `me` (10) */
    public static final class Me extends Args<Records.Replies.Me> {
        /** 1 `name` text, optional */
        public @Nullable String name;

        public Me() {
            super(Descs.Q_ME);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name};
        }
    }

    /** `devices` (11); pages after through devices */
    public static final class Devices extends Args<Records.Replies.Devices> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Devices() {
            super(Descs.Q_DEVICES);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `device-rename` (12) */
    public static final class DeviceRename extends Args<Records.Replies.DeviceRename> {
        /** 1 `device` ref, optional */
        public @Nullable Ref device;
        /** 2 `name` text, optional */
        public @Nullable String name;

        public DeviceRename() {
            super(Descs.Q_DEVICE_RENAME);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {device, name};
        }
    }

    /** `remove-device` (13); the node's own */
    public static final class RemoveDevice extends Args<Records.Replies.RemoveDevice> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `lost` bool, optional */
        public @Nullable Boolean lost;
        /** 3 `words` text, optional */
        public @Nullable String words;

        public RemoveDevice() {
            super(Descs.Q_REMOVE_DEVICE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, lost, words};
        }
    }

    /** `pair-show` (14) */
    public static final class PairShow extends Args<Records.Replies.PairShow> {
        // 1 `admin` bool: no longer used, never sent, passed over when read
        /** 2 `device` text, optional */
        public @Nullable String device;

        public PairShow() {
            super(Descs.Q_PAIR_SHOW);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {device};
        }
    }

    /** `pair-status` (15) */
    public static final class PairStatus extends Args<Records.Replies.PairStatus> {
        public PairStatus() {
            super(Descs.Q_PAIR_STATUS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `pair-type` (16) */
    public static final class PairType extends Args<Records.Replies.PairType> {
        /** 1 `code` text, optional */
        public @Nullable String code;
        /** 2 `at` text, optional */
        public @Nullable String at;
        /** 3 `admin` bool, optional */
        public @Nullable Boolean admin;
        /** 4 `words` text, optional */
        public @Nullable String words;
        /** 5 `device` text, optional */
        public @Nullable String device;

        public PairType() {
            super(Descs.Q_PAIR_TYPE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {code, at, admin, words, device};
        }
    }

    /** `contacts` (30); the node's own; pages after through contacts */
    public static final class Contacts extends Args<Records.Replies.Contacts> {
        /** 1 `all` bool, optional */
        public @Nullable Boolean all;
        /** 2 `after` uint, optional */
        public @Nullable Long after;
        /** 3 `limit` uint, optional */
        public @Nullable Long limit;

        public Contacts() {
            super(Descs.Q_CONTACTS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {all, after, limit};
        }
    }

    /** `contact` (31) */
    public static final class Contact extends Args<Records.Replies.Contact> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `setting` text, optional */
        public @Nullable String setting;
        /** 3 `name` text, optional */
        public @Nullable String name;
        /** 4 `picture` text, optional */
        public @Nullable String picture;
        /** 5 `category` text, optional */
        public @Nullable String category;
        /** 6 `host` text, optional */
        public @Nullable String host;

        public Contact() {
            super(Descs.Q_CONTACT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, setting, name, picture, category, host};
        }
    }

    /** `contact-status` (32); pages after through devices, last_look, nearby_tries, sessions, their_reach, your_reach */
    public static final class ContactStatus extends Args<Records.Replies.ContactStatus> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `look` bool, optional */
        public @Nullable Boolean look;
        /** 3 `at` text, optional */
        public @Nullable String at;
        /** 4 `after` uint, optional */
        public @Nullable Long after;
        /** 5 `limit` uint, optional */
        public @Nullable Long limit;

        public ContactStatus() {
            super(Descs.Q_CONTACT_STATUS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, look, at, after, limit};
        }
    }

    /** `conversations` (33); pages after through conversations */
    public static final class Conversations extends Args<Records.Replies.Conversations> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Conversations() {
            super(Descs.Q_CONVERSATIONS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `messages` (34); pages before through messages */
    public static final class Messages extends Args<Records.Replies.Messages> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `group` ref, optional */
        public @Nullable Ref group;
        /** 3 `before` ref, optional */
        public @Nullable Ref before;
        /** 4 `limit` uint, optional */
        public @Nullable Long limit;

        public Messages() {
            super(Descs.Q_MESSAGES);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, group, before, limit};
        }
    }

    /** `say` (35) */
    public static final class Say extends Args<Records.Replies.Say> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `text` text, optional */
        public @Nullable String text;
        /** 3 `reply_to` ref, optional */
        public @Nullable Ref replyTo;
        /** 4 `attach` [text], optional */
        public @Nullable List<String> attach;
        /** 5 `group` ref, optional */
        public @Nullable Ref group;

        public Say() {
            super(Descs.Q_SAY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, text, replyTo, attach, group};
        }
    }

    /** `save-attachment` (36) */
    public static final class SaveAttachment extends Args<Records.Replies.SaveAttachment> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `id` ref, optional */
        public @Nullable Ref id;
        /** 3 `index` uint, optional */
        public @Nullable Long index;
        /** 4 `to` text, optional */
        public @Nullable String to;
        /** 5 `group` ref, optional */
        public @Nullable Ref group;

        public SaveAttachment() {
            super(Descs.Q_SAVE_ATTACHMENT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, id, index, to, group};
        }
    }

    /** `edit-message` (37) */
    public static final class EditMessage extends Args<Done> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `id` ref, optional */
        public @Nullable Ref id;
        /** 3 `text` text, optional */
        public @Nullable String text;
        /** 4 `group` ref, optional */
        public @Nullable Ref group;

        public EditMessage() {
            super(Descs.Q_EDIT_MESSAGE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, id, text, group};
        }
    }

    /** `delete-message` (38) */
    public static final class DeleteMessage extends Args<Done> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `id` ref, optional */
        public @Nullable Ref id;
        /** 3 `group` ref, optional */
        public @Nullable Ref group;

        public DeleteMessage() {
            super(Descs.Q_DELETE_MESSAGE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, id, group};
        }
    }

    /** `react` (39) */
    public static final class React extends Args<Done> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `id` ref, optional */
        public @Nullable Ref id;
        /** 3 `text` text, optional */
        public @Nullable String text;
        /** 4 `group` ref, optional */
        public @Nullable Ref group;

        public React() {
            super(Descs.Q_REACT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, id, text, group};
        }
    }

    /** `mark-read` (40) */
    public static final class MarkRead extends Args<Records.Replies.MarkRead> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `group` ref, optional */
        public @Nullable Ref group;

        public MarkRead() {
            super(Descs.Q_MARK_READ);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, group};
        }
    }

    /** `read-markers` (41); the node's own */
    public static final class ReadMarkers extends Args<Records.Replies.ReadMarkers> {
        /** 1 `on` bool, optional */
        public @Nullable Boolean on;

        public ReadMarkers() {
            super(Descs.Q_READ_MARKERS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {on};
        }
    }

    /** `invite` (42) */
    public static final class Invite extends Args<Records.Replies.Invite> {
        /** 1 `address` text, optional */
        public @Nullable String address;
        /** 2 `name` text, optional */
        public @Nullable String name;
        /** 3 `hosts_only` bool, optional */
        public @Nullable Boolean hostsOnly;
        /** 4 `no_introductions` bool, optional */
        public @Nullable Boolean noIntroductions;

        public Invite() {
            super(Descs.Q_INVITE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {address, name, hostsOnly, noIntroductions};
        }
    }

    /** `accept` (43) */
    public static final class Accept extends Args<Records.Replies.Accept> {
        /** 1 `code` text, optional */
        public @Nullable String code;
        /** 2 `name` text, optional */
        public @Nullable String name;
        /** 3 `via` text, optional */
        public @Nullable String via;
        /** 4 `hosts_only` bool, optional */
        public @Nullable Boolean hostsOnly;
        /** 5 `no_introductions` bool, optional */
        public @Nullable Boolean noIntroductions;
        /** 6 `for` ref, optional */
        public @Nullable Ref for_;

        public Accept() {
            super(Descs.Q_ACCEPT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {code, name, via, hostsOnly, noIntroductions, for_};
        }
    }

    /** `invitations` (44); pages after through invitations */
    public static final class Invitations extends Args<Records.Replies.Invitations> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Invitations() {
            super(Descs.Q_INVITATIONS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `cancel-invitation` (45) */
    public static final class CancelInvitation extends Args<Done> {
        /** 1 `id` ref, optional */
        public @Nullable Ref id;

        public CancelInvitation() {
            super(Descs.Q_CANCEL_INVITATION);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id};
        }
    }

    /** `introductions` (46); pages after through introductions */
    public static final class Introductions extends Args<Records.Replies.Introductions> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Introductions() {
            super(Descs.Q_INTRODUCTIONS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `introduce` (47) */
    public static final class Introduce extends Args<Done> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `to` ref, optional */
        public @Nullable Ref to;
        /** 3 `note` text, optional */
        public @Nullable String note;

        public Introduce() {
            super(Descs.Q_INTRODUCE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, to, note};
        }
    }

    /** `introduction-accept` (48) */
    public static final class IntroductionAccept extends Args<Records.Replies.IntroductionAccept> {
        /** 1 `id` ref, optional */
        public @Nullable Ref id;

        public IntroductionAccept() {
            super(Descs.Q_INTRODUCTION_ACCEPT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id};
        }
    }

    /** `introduction-decline` (49) */
    public static final class IntroductionDecline extends Args<Done> {
        /** 1 `id` ref, optional */
        public @Nullable Ref id;

        public IntroductionDecline() {
            super(Descs.Q_INTRODUCTION_DECLINE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id};
        }
    }

    /** `groups` (70); pages after through groups, offers, rejoin */
    public static final class Groups extends Args<Records.Replies.Groups> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Groups() {
            super(Descs.Q_GROUPS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `group-create` (71) */
    public static final class GroupCreate extends Args<Records.Replies.GroupCreate> {
        /** 1 `name` text, optional */
        public @Nullable String name;
        /** 2 `people` [ref], optional */
        public @Nullable List<Ref> people;
        /** 3 `for_call` bool, optional */
        public @Nullable Boolean forCall;
        /** 4 `history` bool, optional */
        public @Nullable Boolean history;

        public GroupCreate() {
            super(Descs.Q_GROUP_CREATE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, people, forCall, history};
        }
    }

    /** `group-join` (72) */
    public static final class GroupJoin extends Args<Records.Replies.GroupJoin> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `reach` bool, optional */
        public @Nullable Boolean reach;

        public GroupJoin() {
            super(Descs.Q_GROUP_JOIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, reach};
        }
    }

    /** `group-decline` (73) */
    public static final class GroupDecline extends Args<Done> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;

        public GroupDecline() {
            super(Descs.Q_GROUP_DECLINE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group};
        }
    }

    /** `group-leave` (74) */
    public static final class GroupLeave extends Args<Records.Replies.GroupLeave> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `admins` [ref], optional */
        public @Nullable List<Ref> admins;
        /** 3 `anyway` bool, optional */
        public @Nullable Boolean anyway;

        public GroupLeave() {
            super(Descs.Q_GROUP_LEAVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, admins, anyway};
        }
    }

    /** `group-reach` (75) */
    public static final class GroupReach extends Args<Records.Replies.GroupReach> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `share` bool, optional */
        public @Nullable Boolean share;
        /** 3 `host` text, optional */
        public @Nullable String host;

        public GroupReach() {
            super(Descs.Q_GROUP_REACH);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, share, host};
        }
    }

    /** `group-add` (76) */
    public static final class GroupAdd extends Args<Done> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `people` [ref], optional */
        public @Nullable List<Ref> people;
        /** 3 `shown` text, optional */
        public @Nullable String shown;

        public GroupAdd() {
            super(Descs.Q_GROUP_ADD);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, people, shown};
        }
    }

    /** `group-remove` (77) */
    public static final class GroupRemove extends Args<Records.Replies.GroupRemove> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `who` ref, optional */
        public @Nullable Ref who;

        public GroupRemove() {
            super(Descs.Q_GROUP_REMOVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, who};
        }
    }

    /** `group-members` (78); pages after through members */
    public static final class GroupMembers extends Args<Records.Replies.GroupMembers> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `after` uint, optional */
        public @Nullable Long after;
        /** 3 `limit` uint, optional */
        public @Nullable Long limit;

        public GroupMembers() {
            super(Descs.Q_GROUP_MEMBERS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, after, limit};
        }
    }

    /** `group-set` (79) */
    public static final class GroupSet extends Args<Done> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `name` text, optional */
        public @Nullable String name;
        /** 3 `introductions` bool, optional */
        public @Nullable Boolean introductions;
        /** 4 `for_call` bool, optional */
        public @Nullable Boolean forCall;

        public GroupSet() {
            super(Descs.Q_GROUP_SET);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, name, introductions, forCall};
        }
    }

    /** `group-member` (80) */
    public static final class GroupMember extends Args<Done> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `who` ref, optional */
        public @Nullable Ref who;
        /** 3 `shown` text, optional */
        public @Nullable String shown;
        /** 4 `introduce` bool, optional */
        public @Nullable Boolean introduce;

        public GroupMember() {
            super(Descs.Q_GROUP_MEMBER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, who, shown, introduce};
        }
    }

    /** `group-connect` (81) */
    public static final class GroupConnect extends Args<Records.Replies.GroupConnect> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `who` ref, optional */
        public @Nullable Ref who;
        /** 3 `note` text, optional */
        public @Nullable String note;

        public GroupConnect() {
            super(Descs.Q_GROUP_CONNECT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, who, note};
        }
    }

    /** `group-role` (82) */
    public static final class GroupRole extends Args<Records.Replies.GroupRole> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `who` ref, optional */
        public @Nullable Ref who;
        /** 3 `role` text, optional */
        public @Nullable String role;

        public GroupRole() {
            super(Descs.Q_GROUP_ROLE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, who, role};
        }
    }

    /** `group-post-again` (83); the node's own */
    public static final class GroupPostAgain extends Args<Records.Replies.GroupPostAgain> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;

        public GroupPostAgain() {
            super(Descs.Q_GROUP_POST_AGAIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group};
        }
    }

    /** `group-moved-seen` (84); the node's own */
    public static final class GroupMovedSeen extends Args<Done> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;

        public GroupMovedSeen() {
            super(Descs.Q_GROUP_MOVED_SEEN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group};
        }
    }

    /** `group-confirm-move` (85) */
    public static final class GroupConfirmMove extends Args<Records.Replies.GroupConfirmMove> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;
        /** 2 `moves` [bytes], optional */
        public @Nullable List<byte[]> moves;
        /** 3 `to` [bytes], optional */
        public @Nullable List<byte[]> to;

        public GroupConfirmMove() {
            super(Descs.Q_GROUP_CONFIRM_MOVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, moves, to};
        }
    }

    /** `group-leaving` (86) */
    public static final class GroupLeaving extends Args<Records.Replies.GroupLeaving> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;

        public GroupLeaving() {
            super(Descs.Q_GROUP_LEAVING);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group};
        }
    }

    /** `group-rejoin` (87) */
    public static final class GroupRejoin extends Args<Records.Replies.GroupRejoin> {
        /** 1 `group` ref, optional */
        public @Nullable Ref group;

        public GroupRejoin() {
            super(Descs.Q_GROUP_REJOIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group};
        }
    }

    /** `call` (100) */
    public static final class Call extends Args<Records.Replies.Call> {
        public Call() {
            super(Descs.Q_CALL);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `call-start` (101) */
    public static final class CallStart extends Args<Done> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `group` ref, optional */
        public @Nullable Ref group;
        /** 3 `formats` [bytes], optional */
        public @Nullable List<byte[]> formats;
        /** 4 `format_names` [text], optional */
        public @Nullable List<String> formatNames;
        /** 5 `ring` [ref], optional */
        public @Nullable List<Ref> ring;

        public CallStart() {
            super(Descs.Q_CALL_START);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, group, formats, formatNames, ring};
        }
    }

    /** `call-answer` (102) */
    public static final class CallAnswer extends Args<Done> {
        /** 1 `formats` [bytes], optional */
        public @Nullable List<byte[]> formats;
        /** 2 `format_names` [text], optional */
        public @Nullable List<String> formatNames;
        /** 3 `reach` bool, optional */
        public @Nullable Boolean reach;
        /** 4 `join` bool, optional */
        public @Nullable Boolean join;

        public CallAnswer() {
            super(Descs.Q_CALL_ANSWER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {formats, formatNames, reach, join};
        }
    }

    /** `call-end` (103) */
    public static final class CallEnd extends Args<Done> {
        public CallEnd() {
            super(Descs.Q_CALL_END);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `call-media` (104); a stream follows */
    public static final class CallMedia extends Args<Done> {
        public CallMedia() {
            super(Descs.Q_CALL_MEDIA);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `clip-copy` (105) */
    public static final class ClipCopy extends Args<Records.Replies.ClipCopy> {
        /** 1 `text` text, optional */
        public @Nullable String text;

        public ClipCopy() {
            super(Descs.Q_CLIP_COPY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {text};
        }
    }

    /** `clip` (106) */
    public static final class Clip extends Args<Records.Replies.Clip> {
        public Clip() {
            super(Descs.Q_CLIP);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `files` (120); pages after through files */
    public static final class Files extends Args<Records.Replies.Files> {
        /** 1 `path` text, optional */
        public @Nullable String path;
        /** 2 `after` uint, optional */
        public @Nullable Long after;
        /** 3 `limit` uint, optional */
        public @Nullable Long limit;

        public Files() {
            super(Descs.Q_FILES);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path, after, limit};
        }
    }

    /** `mkdir` (121) */
    public static final class Mkdir extends Args<Records.Replies.Mkdir> {
        /** 1 `path` text, optional */
        public @Nullable String path;

        public Mkdir() {
            super(Descs.Q_MKDIR);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path};
        }
    }

    /** `move` (122) */
    public static final class Move extends Args<Records.Replies.Move> {
        /** 1 `from` text, optional */
        public @Nullable String from;
        /** 2 `to` text, optional */
        public @Nullable String to;

        public Move() {
            super(Descs.Q_MOVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, to};
        }
    }

    /** `remove` (123) */
    public static final class Remove extends Args<Records.Replies.Remove> {
        /** 1 `path` text, optional */
        public @Nullable String path;

        public Remove() {
            super(Descs.Q_REMOVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path};
        }
    }

    /** `copy` (124) */
    public static final class Copy extends Args<Records.Replies.Copy> {
        /** 1 `from` text, optional */
        public @Nullable String from;
        /** 2 `to` text, optional */
        public @Nullable String to;

        public Copy() {
            super(Descs.Q_COPY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, to};
        }
    }

    /** `put` (125) */
    public static final class Put extends Args<Records.Replies.Put> {
        /** 1 `from` text, optional */
        public @Nullable String from;
        /** 2 `to` text, optional */
        public @Nullable String to;

        public Put() {
            super(Descs.Q_PUT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, to};
        }
    }

    /** `save` (126) */
    public static final class Save extends Args<Records.Replies.Save> {
        /** 1 `path` text, optional */
        public @Nullable String path;
        /** 2 `to` text, optional */
        public @Nullable String to;
        /** 3 `version` uint, optional */
        public @Nullable Long version;

        public Save() {
            super(Descs.Q_SAVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path, to, version};
        }
    }

    /** `write` (127) */
    public static final class Write extends Args<Records.Replies.Write> {
        /** 1 `from` text, optional */
        public @Nullable String from;
        /** 2 `path` text, optional */
        public @Nullable String path;

        public Write() {
            super(Descs.Q_WRITE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, path};
        }
    }

    /** `share` (128) */
    public static final class Share extends Args<Records.Replies.Share> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `paths` [text], optional */
        public @Nullable List<String> paths;
        /** 3 `text` text, optional */
        public @Nullable String text;
        /** 4 `group` ref, optional */
        public @Nullable Ref group;

        public Share() {
            super(Descs.Q_SHARE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, paths, text, group};
        }
    }

    /** `mount` (129); the node's own */
    public static final class Mount extends Args<Records.Replies.Mount> {
        /** 1 `path` text, optional */
        public @Nullable String path;

        public Mount() {
            super(Descs.Q_MOUNT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path};
        }
    }

    /** `unmount` (130); the node's own */
    public static final class Unmount extends Args<Done> {
        public Unmount() {
            super(Descs.Q_UNMOUNT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `flush` (131); the node's own */
    public static final class Flush extends Args<Records.Replies.Flush> {
        public Flush() {
            super(Descs.Q_FLUSH);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `conflicts` (132); the node's own; pages after through conflicts */
    public static final class Conflicts extends Args<Records.Replies.Conflicts> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Conflicts() {
            super(Descs.Q_CONFLICTS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `history` (133); pages after through versions */
    public static final class History extends Args<Records.Replies.History> {
        /** 1 `path` text, optional */
        public @Nullable String path;
        /** 2 `after` uint, optional */
        public @Nullable Long after;
        /** 3 `limit` uint, optional */
        public @Nullable Long limit;

        public History() {
            super(Descs.Q_HISTORY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path, after, limit};
        }
    }

    /** `restore` (134) */
    public static final class Restore extends Args<Records.Replies.Restore> {
        /** 1 `path` text, optional */
        public @Nullable String path;
        /** 2 `version` uint, optional */
        public @Nullable Long version;

        public Restore() {
            super(Descs.Q_RESTORE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path, version};
        }
    }

    /** `pin` (135); the node's own */
    public static final class Pin extends Args<Records.Replies.Pin> {
        /** 1 `path` text, optional */
        public @Nullable String path;

        public Pin() {
            super(Descs.Q_PIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path};
        }
    }

    /** `unpin` (136); the node's own */
    public static final class Unpin extends Args<Records.Replies.Unpin> {
        /** 1 `path` text, optional */
        public @Nullable String path;

        public Unpin() {
            super(Descs.Q_UNPIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path};
        }
    }

    /** `retention` (137); the node's own */
    public static final class Retention extends Args<Records.Replies.Retention> {
        /** 1 `mode` text, optional */
        public @Nullable String mode;

        public Retention() {
            super(Descs.Q_RETENTION);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {mode};
        }
    }

    /** `keep-old` (138); the node's own */
    public static final class KeepOld extends Args<Records.Replies.KeepOld> {
        /** 1 `keep` text, optional */
        public @Nullable String keep;
        /** 2 `space` ref, optional */
        public @Nullable Ref space;

        public KeepOld() {
            super(Descs.Q_KEEP_OLD);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {keep, space};
        }
    }

    /** `free-space` (139); the node's own */
    public static final class FreeSpace extends Args<Records.Replies.FreeSpace> {
        /** 1 `dry_run` bool, optional */
        public @Nullable Boolean dryRun;
        /** 2 `unnamed` bool, optional */
        public @Nullable Boolean unnamed;
        /** 3 `delete` bool, optional */
        public @Nullable Boolean delete;

        public FreeSpace() {
            super(Descs.Q_FREE_SPACE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {dryRun, unnamed, delete};
        }
    }

    /** `space-usage` (140); the node's own; pages after through spaces */
    public static final class SpaceUsage extends Args<Records.Replies.SpaceUsage> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public SpaceUsage() {
            super(Descs.Q_SPACE_USAGE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `history-empty` (141); the node's own */
    public static final class HistoryEmpty extends Args<Records.Replies.HistoryEmpty> {
        /** 1 `space` ref, optional */
        public @Nullable Ref space;

        public HistoryEmpty() {
            super(Descs.Q_HISTORY_EMPTY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space};
        }
    }

    /** `guardians` (150); the node's own */
    public static final class Guardians extends Args<Records.Replies.Guardians> {
        public Guardians() {
            super(Descs.Q_GUARDIANS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `guardians-set` (151); the node's own */
    public static final class GuardiansSet extends Args<Records.Replies.GuardiansSet> {
        /** 1 `who` [ref], optional */
        public @Nullable List<Ref> who;
        /** 2 `threshold` uint, optional */
        public @Nullable Long threshold;
        /** 3 `delay` uint, optional */
        public @Nullable Long delay;
        /** 4 `words` text, optional */
        public @Nullable String words;

        public GuardiansSet() {
            super(Descs.Q_GUARDIANS_SET);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, threshold, delay, words};
        }
    }

    /** `guardians-object` (152); the node's own */
    public static final class GuardiansObject extends Args<Done> {
        /** 1 `fingerprint` text, optional */
        public @Nullable String fingerprint;

        public GuardiansObject() {
            super(Descs.Q_GUARDIANS_OBJECT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {fingerprint};
        }
    }

    /** `guardians-ask` (153); the node's own */
    public static final class GuardiansAsk extends Args<Records.Replies.GuardiansAsk> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;

        public GuardiansAsk() {
            super(Descs.Q_GUARDIANS_ASK);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who};
        }
    }

    /** `guarding` (154); the node's own */
    public static final class Guarding extends Args<Records.Replies.Guarding> {
        public Guarding() {
            super(Descs.Q_GUARDING);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `guarding-invite` (155); the node's own */
    public static final class GuardingInvite extends Args<Records.Replies.GuardingInvite> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `at` text, optional */
        public @Nullable String at;

        public GuardingInvite() {
            super(Descs.Q_GUARDING_INVITE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, at};
        }
    }

    /** `guarding-accept` (156); the node's own */
    public static final class GuardingAccept extends Args<Records.Replies.GuardingAccept> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;

        public GuardingAccept() {
            super(Descs.Q_GUARDING_ACCEPT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who};
        }
    }

    /** `guarding-confirm-change` (157); the node's own */
    public static final class GuardingConfirmChange extends Args<Records.Replies.GuardingConfirmChange> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `fingerprint` text, optional */
        public @Nullable String fingerprint;
        /** 3 `understood` bool, optional */
        public @Nullable Boolean understood;

        public GuardingConfirmChange() {
            super(Descs.Q_GUARDING_CONFIRM_CHANGE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, fingerprint, understood};
        }
    }

    /** `guarding-never` (158); the node's own */
    public static final class GuardingNever extends Args<Records.Replies.GuardingNever> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `fingerprint` text, optional */
        public @Nullable String fingerprint;

        public GuardingNever() {
            super(Descs.Q_GUARDING_NEVER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, fingerprint};
        }
    }

    /** `guarding-caution` (159); the node's own */
    public static final class GuardingCaution extends Args<Records.Replies.GuardingCaution> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;

        public GuardingCaution() {
            super(Descs.Q_GUARDING_CAUTION);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who};
        }
    }

    /** `guarding-endorse` (160); the node's own */
    public static final class GuardingEndorse extends Args<Records.Replies.GuardingEndorse> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `fingerprint` text, optional */
        public @Nullable String fingerprint;
        /** 3 `understood` bool, optional */
        public @Nullable Boolean understood;

        public GuardingEndorse() {
            super(Descs.Q_GUARDING_ENDORSE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, fingerprint, understood};
        }
    }

    /** `guarding-confirm` (161); the node's own */
    public static final class GuardingConfirm extends Args<Records.Replies.GuardingConfirm> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `fingerprint` text, optional */
        public @Nullable String fingerprint;
        /** 3 `understood` bool, optional */
        public @Nullable Boolean understood;

        public GuardingConfirm() {
            super(Descs.Q_GUARDING_CONFIRM);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, fingerprint, understood};
        }
    }

    /** `recover` (162); the node's own */
    public static final class Recover extends Args<Records.Replies.Recover> {
        public Recover() {
            super(Descs.Q_RECOVER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `recover-start` (163); the node's own */
    public static final class RecoverStart extends Args<Records.Replies.RecoverStart> {
        /** 1 `code` text, optional */
        public @Nullable String code;
        /** 2 `identity` ref, optional */
        public @Nullable Ref identity;

        public RecoverStart() {
            super(Descs.Q_RECOVER_START);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {code, identity};
        }
    }

    /** `recover-invite` (164); the node's own */
    public static final class RecoverInvite extends Args<Records.Replies.RecoverInvite> {
        /** 1 `at` text, optional */
        public @Nullable String at;

        public RecoverInvite() {
            super(Descs.Q_RECOVER_INVITE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {at};
        }
    }

    // 165 `recover-keep-succession`: no longer answered

    /** `recover-lost-at` (166); the node's own */
    public static final class RecoverLostAt extends Args<Records.Replies.RecoverLostAt> {
        /** 1 `lost_at` uint, optional */
        public @Nullable Long lostAt;

        public RecoverLostAt() {
            super(Descs.Q_RECOVER_LOST_AT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {lostAt};
        }
    }

    /** `recover-cancel` (167); the node's own */
    public static final class RecoverCancel extends Args<Records.Replies.RecoverCancel> {
        public RecoverCancel() {
            super(Descs.Q_RECOVER_CANCEL);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `recover-finish` (168); the node's own */
    public static final class RecoverFinish extends Args<Records.Replies.RecoverFinish> {
        /** 1 `without_account` bool, optional */
        public @Nullable Boolean withoutAccount;
        /** 2 `lost_at` uint, optional */
        public @Nullable Long lostAt;

        public RecoverFinish() {
            super(Descs.Q_RECOVER_FINISH);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {withoutAccount, lostAt};
        }
    }

    /** `keep-work` (169); the node's own */
    public static final class KeepWork extends Args<Records.Replies.KeepWork> {
        /** 1 `name` text, optional */
        public @Nullable String name;
        /** 2 `up_to` text, optional */
        public @Nullable String upTo;

        public KeepWork() {
            super(Descs.Q_KEEP_WORK);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, upTo};
        }
    }

    /** `recovery-check` (170); the node's own */
    public static final class RecoveryCheck extends Args<Done> {
        /** 1 `words` text, optional */
        public @Nullable String words;

        public RecoveryCheck() {
            super(Descs.Q_RECOVERY_CHECK);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {words};
        }
    }

    /** `recovery-sheet` (171); the node's own */
    public static final class RecoverySheet extends Args<Records.Replies.RecoverySheet> {
        public RecoverySheet() {
            super(Descs.Q_RECOVERY_SHEET);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `restore-from-host` (172); the node's own */
    public static final class RestoreFromHost extends Args<Records.Replies.RestoreFromHost> {
        // 3 `key` text: no longer used, never sent, passed over when read
        /** 1 `words` text, optional */
        public @Nullable String words;
        /** 2 `at` text, optional */
        public @Nullable String at;
        /** 4 `key` bytes, optional */
        public @Nullable byte[] key;

        public RestoreFromHost() {
            super(Descs.Q_RESTORE_FROM_HOST);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {words, at, key};
        }
    }

    /** `recover-undo` (173); the node's own */
    public static final class RecoverUndo extends Args<Records.Replies.RecoverUndo> {
        /** 1 `to` bytes, optional */
        public @Nullable byte[] to;

        public RecoverUndo() {
            super(Descs.Q_RECOVER_UNDO);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {to};
        }
    }

    /** `recover-kept-seen` (174); the node's own */
    public static final class RecoverKeptSeen extends Args<Records.Replies.RecoverKeptSeen> {
        /** 1 `to` [bytes], optional */
        public @Nullable List<byte[]> to;

        public RecoverKeptSeen() {
            super(Descs.Q_RECOVER_KEPT_SEEN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {to};
        }
    }

    /** `recover-stop-waiting` (175); the node's own */
    public static final class RecoverStopWaiting extends Args<Records.Replies.RecoverStopWaiting> {
        /** 1 `all` bool, optional */
        public @Nullable Boolean all;
        /** 2 `who` ref, optional */
        public @Nullable Ref who;

        public RecoverStopWaiting() {
            super(Descs.Q_RECOVER_STOP_WAITING);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {all, who};
        }
    }

    /** `router` (180); the node's own */
    public static final class Router extends Args<Records.Replies.Router> {
        /** 1 `on` bool, optional */
        public @Nullable Boolean on;
        /** 2 `this_device` bool, optional */
        public @Nullable Boolean thisDevice;

        public Router() {
            super(Descs.Q_ROUTER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {on, thisDevice};
        }
    }

    /** `bluetooth` (181); the node's own */
    public static final class Bluetooth extends Args<Records.Replies.Bluetooth> {
        /** 1 `mode` text, optional */
        public @Nullable String mode;

        public Bluetooth() {
            super(Descs.Q_BLUETOOTH);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {mode};
        }
    }

    /** `network` (182); the node's own */
    public static final class Network extends Args<Records.Replies.Network> {
        /** 1 `mine` bool, optional */
        public @Nullable Boolean mine;
        /** 2 `name` text, optional */
        public @Nullable String name;

        public Network() {
            super(Descs.Q_NETWORK);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {mine, name};
        }
    }

    /** `host` (183); the node's own */
    public static final class Host extends Args<Records.Replies.Host> {
        /** 1 `addresses` [text], optional */
        public @Nullable List<String> addresses;

        public Host() {
            super(Descs.Q_HOST);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addresses};
        }
    }

    /** `host-off` (184); the node's own */
    public static final class HostOff extends Args<Records.Replies.HostOff> {
        public HostOff() {
            super(Descs.Q_HOST_OFF);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `peer-add` (185); the node's own */
    public static final class PeerAdd extends Args<Records.Replies.PeerAdd> {
        /** 1 `addr` text, optional */
        public @Nullable String addr;

        public PeerAdd() {
            super(Descs.Q_PEER_ADD);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addr};
        }
    }

    /** `peer-remove` (186); the node's own */
    public static final class PeerRemove extends Args<Done> {
        /** 1 `addr` text, optional */
        public @Nullable String addr;

        public PeerRemove() {
            super(Descs.Q_PEER_REMOVE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addr};
        }
    }

    /** `peer-list` (187); the node's own; pages after through peers */
    public static final class PeerList extends Args<Records.Replies.PeerList> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public PeerList() {
            super(Descs.Q_PEER_LIST);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `host-offer` (188) */
    public static final class HostOffer extends Args<Records.Replies.HostOffer> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;
        /** 2 `devices` [text], optional */
        public @Nullable List<String> devices;
        /** 3 `envelopes` uint, optional */
        public @Nullable Long envelopes;
        /** 4 `relay_mb` uint, optional */
        public @Nullable Long relayMb;

        public HostOffer() {
            super(Descs.Q_HOST_OFFER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, devices, envelopes, relayMb};
        }
    }

    /** `host-accept` (189) */
    public static final class HostAccept extends Args<Records.Replies.HostAccept> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;

        public HostAccept() {
            super(Descs.Q_HOST_ACCEPT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who};
        }
    }

    /** `host-end` (190) */
    public static final class HostEnd extends Args<Records.Replies.HostEnd> {
        /** 1 `who` ref, optional */
        public @Nullable Ref who;

        public HostEnd() {
            super(Descs.Q_HOST_END);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who};
        }
    }

    /** `hosting` (191) */
    public static final class Hosting extends Args<Records.Replies.Hosting> {
        public Hosting() {
            super(Descs.Q_HOSTING);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `inspect-on` (200); the node's own */
    public static final class InspectOn extends Args<Records.Replies.InspectOn> {
        /** 1 `minutes` uint, optional */
        public @Nullable Long minutes;

        public InspectOn() {
            super(Descs.Q_INSPECT_ON);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {minutes};
        }
    }

    /** `inspect-off` (201); the node's own */
    public static final class InspectOff extends Args<Records.Replies.InspectOff> {
        public InspectOff() {
            super(Descs.Q_INSPECT_OFF);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `inspect` (202); the node's own; pages after through others, spaces */
    public static final class Inspect extends Args<Records.Replies.Inspect> {
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `after` uint, optional */
        public @Nullable Long after;
        /** 3 `limit` uint, optional */
        public @Nullable Long limit;

        public Inspect() {
            super(Descs.Q_INSPECT);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, after, limit};
        }
    }

    /** `inspect-identity` (203); the node's own; pages after through attached, entries, stalled */
    public static final class InspectIdentity extends Args<Records.Replies.InspectIdentity> {
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `who` ref, optional */
        public @Nullable Ref who;
        /** 3 `entry` ref, optional */
        public @Nullable Ref entry;
        /** 4 `path` [int or text], optional */
        public @Nullable List<Scalar> path;
        /** 5 `value_bytes` uint, optional */
        public @Nullable Long valueBytes;
        /** 6 `items` uint, optional */
        public @Nullable Long items;
        /** 7 `after` uint, optional */
        public @Nullable Long after;
        /** 8 `limit` uint, optional */
        public @Nullable Long limit;

        public InspectIdentity() {
            super(Descs.Q_INSPECT_IDENTITY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, who, entry, path, valueBytes, items, after, limit};
        }
    }

    /** `inspect-space` (204); the node's own; pages after through epochs, heads, kinds, members, reach */
    public static final class InspectSpace extends Args<Records.Replies.InspectSpace> {
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `space` ref, optional */
        public @Nullable Ref space;
        /** 3 `value_bytes` uint, optional */
        public @Nullable Long valueBytes;
        /** 4 `items` uint, optional */
        public @Nullable Long items;
        /** 5 `after` uint, optional */
        public @Nullable Long after;
        /** 6 `limit` uint, optional */
        public @Nullable Long limit;

        public InspectSpace() {
            super(Descs.Q_INSPECT_SPACE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, space, valueBytes, items, after, limit};
        }
    }

    /** `inspect-entries` (205); the node's own; pages after through entries */
    public static final class InspectEntries extends Args<Records.Replies.InspectEntries> {
        // 4 `offset` uint: no longer used, never sent, passed over when read
        // 5 `count` uint: no longer used, never sent, passed over when read
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `space` ref, optional */
        public @Nullable Ref space;
        /** 3 `view` text, optional */
        public @Nullable String view;
        /** 6 `after` uint, optional */
        public @Nullable Long after;
        /** 7 `limit` uint, optional */
        public @Nullable Long limit;

        public InspectEntries() {
            super(Descs.Q_INSPECT_ENTRIES);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, space, view, after, limit};
        }
    }

    /** `inspect-entry` (206); the node's own; pages after through children, ops, signatures */
    public static final class InspectEntry extends Args<Records.Replies.InspectEntry> {
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `space` ref, optional */
        public @Nullable Ref space;
        /** 3 `entry` ref, optional */
        public @Nullable Ref entry;
        /** 4 `sealed_id` ref, optional */
        public @Nullable Ref sealedId;
        /** 5 `path` [int or text], optional */
        public @Nullable List<Scalar> path;
        /** 6 `value_bytes` uint, optional */
        public @Nullable Long valueBytes;
        /** 7 `items` uint, optional */
        public @Nullable Long items;
        /** 8 `after` uint, optional */
        public @Nullable Long after;
        /** 9 `limit` uint, optional */
        public @Nullable Long limit;

        public InspectEntry() {
            super(Descs.Q_INSPECT_ENTRY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, space, entry, sealedId, path, valueBytes, items, after, limit};
        }
    }

    /** `inspect-nodes` (207); the node's own; pages after through nodes */
    public static final class InspectNodes extends Args<Records.Replies.InspectNodes> {
        // 5 `offset` uint: no longer used, never sent, passed over when read
        // 6 `count` uint: no longer used, never sent, passed over when read
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `space` ref, optional */
        public @Nullable Ref space;
        /** 3 `kind` kind, optional */
        public @Nullable Kind kind;
        /** 4 `parent` ref, optional */
        public @Nullable Ref parent;
        /** 7 `after` uint, optional */
        public @Nullable Long after;
        /** 8 `limit` uint, optional */
        public @Nullable Long limit;

        public InspectNodes() {
            super(Descs.Q_INSPECT_NODES);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, space, kind, parent, after, limit};
        }
    }

    /** `inspect-node` (208); the node's own; pages after through fields, history, values */
    public static final class InspectNode extends Args<Records.Replies.InspectNode> {
        /** 1 `token` ref, optional */
        public @Nullable Ref token;
        /** 2 `space` ref, optional */
        public @Nullable Ref space;
        /** 3 `node` ref, optional */
        public @Nullable Ref node;
        /** 4 `path` [int or text], optional */
        public @Nullable List<Scalar> path;
        /** 5 `value_bytes` uint, optional */
        public @Nullable Long valueBytes;
        /** 6 `items` uint, optional */
        public @Nullable Long items;
        /** 7 `after` uint, optional */
        public @Nullable Long after;
        /** 8 `limit` uint, optional */
        public @Nullable Long limit;

        public InspectNode() {
            super(Descs.Q_INSPECT_NODE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {token, space, node, path, valueBytes, items, after, limit};
        }
    }

    /** `debug-tree` (209); the node's own; pages after through items, stuck, unshown */
    public static final class DebugTree extends Args<Records.Replies.DebugTree> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public DebugTree() {
            super(Descs.Q_DEBUG_TREE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `speedtest` (210); the node's own */
    public static final class Speedtest extends Args<Records.Replies.Speedtest> {
        /** 1 `device` ref, optional */
        public @Nullable Ref device;

        public Speedtest() {
            super(Descs.Q_SPEEDTEST);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {device};
        }
    }

    /** `app-questions` (220); pages after through questions */
    public static final class AppQuestions extends Args<Records.Replies.AppQuestions> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public AppQuestions() {
            super(Descs.Q_APP_QUESTIONS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `app-answer` (221) */
    public static final class AppAnswer extends Args<Done> {
        /** 1 `id` uint, optional */
        public @Nullable Long id;
        /** 2 `yes` bool, optional */
        public @Nullable Boolean yes;
        /** 3 `people` [ref], optional */
        public @Nullable List<Ref> people;
        /** 4 `role` text, optional */
        public @Nullable String role;

        public AppAnswer() {
            super(Descs.Q_APP_ANSWER);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, yes, people, role};
        }
    }

    /** `approvals` (222); pages after through approvals */
    public static final class Approvals extends Args<Records.Replies.Approvals> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public Approvals() {
            super(Descs.Q_APPROVALS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `approval-revoke` (223) */
    public static final class ApprovalRevoke extends Args<Done> {
        /** 1 `id` ref, optional */
        public @Nullable Ref id;

        public ApprovalRevoke() {
            super(Descs.Q_APPROVAL_REVOKE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id};
        }
    }

    /** `app-offers` (224); pages after through offers */
    public static final class AppOffers extends Args<Records.Replies.AppOffers> {
        /** 1 `after` uint, optional */
        public @Nullable Long after;
        /** 2 `limit` uint, optional */
        public @Nullable Long limit;

        public AppOffers() {
            super(Descs.Q_APP_OFFERS);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {after, limit};
        }
    }

    /** `app-join` (225) */
    public static final class AppJoin extends Args<Records.Replies.AppJoin> {
        /** 1 `space` ref, optional */
        public @Nullable Ref space;

        public AppJoin() {
            super(Descs.Q_APP_JOIN);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space};
        }
    }

    /** `wake` (226) */
    public static final class Wake extends Args<Records.Replies.Wake> {
        public Wake() {
            super(Descs.Q_WAKE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** `deleted` (227); pages after through files */
    public static final class Deleted extends Args<Records.Replies.Deleted> {
        /** 1 `path` text, optional */
        public @Nullable String path;
        /** 2 `after` uint, optional */
        public @Nullable Long after;
        /** 3 `limit` uint, optional */
        public @Nullable Long limit;
        /** 4 `hidden` bool, optional */
        public @Nullable Boolean hidden;

        public Deleted() {
            super(Descs.Q_DELETED);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path, after, limit, hidden};
        }
    }

    /** `undelete` (228) */
    public static final class Undelete extends Args<Records.Replies.Undelete> {
        /** 1 `path` text, optional */
        public @Nullable String path;
        /** 2 `id` ref, optional */
        public @Nullable Ref id;

        public Undelete() {
            super(Descs.Q_UNDELETE);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {path, id};
        }
    }
}
