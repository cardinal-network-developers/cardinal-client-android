// Generated from interface/interface.bin (node de6f6b64 (cardinal_node home-update: one question for a program, D366; delete or leave, D367; a copy sent and kept, D368; deletion, D369; names for spaces, D370; one's own picture, D371; Cardinal opens an application's space itself, D372; patterns, D373; cardinal2, interface 5); sha-256 3b19e29a3f407f05da676a1a034dcbf3d81ef55150832848b0f1e311f7e67dc0)
// by generator/ (./gradlew :generator:generate). Do not change it by hand: every build
// of the app checks it is what interface.bin gives (:generator:checkGenerated).
package network.cardinal.client.wire;

import java.util.HashMap;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The records the replies, events and frames hold, by the tables' names, each its fields. */
@SuppressWarnings("unchecked")
public final class Records {
    private Records() {}

    /** The interface these records are of, as `hello` answers it. */
    public static final long VERSION = 5L;

    /** The most a message may be, either way, in bytes. */
    public static final int MAX_MESSAGE = 262144;

    /** The version of the Bluetooth bridge these messages are: the service's must be the same. */
    public static final long BRIDGE_VERSION = 1L;

    /** The most a message of the Bluetooth bridge may be, in bytes. */
    public static final int MAX_BRIDGE_MESSAGE = 16384;

    /** The oldest service these records read (`hello`'s `version`, compared as `Wire.newEnough` says). */
    public static final String MIN_SERVICE = "0.2.0";

    /** What a refusal with no why is called where its status has no name here: one of a later service's. */
    public static final String UNNAMED_STATUS = "failed";

    /** Status 0, "ok". */
    public static final long STATUS_OK = 0L;

    /** Status 1, "failed". */
    public static final long STATUS_FAILED = 1L;

    /** Status 2, "malformed". */
    public static final long STATUS_MALFORMED = 2L;

    /** Status 3, "unknown request". */
    public static final long STATUS_UNKNOWN_REQUEST = 3L;

    /** Status 4, "too large". */
    public static final long STATUS_TOO_LARGE = 4L;

    /** Status 5, "needs words". */
    public static final long STATUS_NEEDS_WORDS = 5L;

    /** Status 6, "needs for". */
    public static final long STATUS_NEEDS_FOR = 6L;

    /** Status 7, "nobody on". */
    public static final long STATUS_NOBODY_ON = 7L;

    /** A status's name; null for one this build does not know. */
    public static @Nullable String statusName(long status) {
        if (status == 0L) return "ok";
        if (status == 1L) return "failed";
        if (status == 2L) return "malformed";
        if (status == 3L) return "unknown request";
        if (status == 4L) return "too large";
        if (status == 5L) return "needs words";
        if (status == 6L) return "needs for";
        if (status == 7L) return "nobody on";
        return null;
    }

    /** *app offer* */
    public static final class AppOffer extends Typed {
        /** 1 `application` text, optional */
        @Nullable public final String application;
        /** 2 `from` text */
        @NotNull public final String from;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `sentence` text, optional */
        @Nullable public final String sentence;
        /** 5 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 6 `handed_on` text, optional */
        @Nullable public final String handedOn;

        AppOffer(@Nullable String application, @NotNull String from, @NotNull String name, @Nullable String sentence, @NotNull byte[] space, @Nullable String handedOn) {
            super(Descs.R_APP_OFFER);
            this.application = application;
            this.from = from;
            this.name = name;
            this.sentence = sentence;
            this.space = space;
            this.handedOn = handedOn;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {application, from, name, sentence, space, handedOn};
        }
    }

    /** *app question* */
    public static final class AppQuestion extends Typed {
        /** 1 `asks` text, one of `space`, `new-space`, `share`, `unshare`, `set-role`, `propose`, `hand-on`, `applications`, `leave`, `send-copy` */
        @NotNull public final String asks;
        /** 2 `id` uint */
        public final long id;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `program` text */
        @NotNull public final String program;
        /** 5 `role` text, optional, one of `reader`, `writer` */
        @Nullable public final String role;
        /** 6 `what` text */
        @NotNull public final String what;
        /** 7 `spaces` [*app space*], optional */
        @Nullable public final List<Records.AppSpace> spaces;
        /** 8 `space_name` text, optional */
        @Nullable public final String spaceName;
        /** 9 `who` text, optional */
        @Nullable public final String who;
        /** 10 `text` text, optional */
        @Nullable public final String text;
        /** 11 `files` [text], optional */
        @Nullable public final List<String> files;
        /** 12 `kind` bytes (32), optional */
        @Nullable public final byte[] kind;
        /** 13 `fields` [*basic field*], optional */
        @Nullable public final List<Records.BasicField> fields;
        /** 14 `applications` [*asked application*], optional */
        @Nullable public final List<Records.AskedApplication> applications;
        /** 15 `change` bool, optional */
        @Nullable public final Boolean change;
        /** 16 `leaving` *leaving*, optional */
        @Nullable public final Records.Leaving leaving;
        /** 17 `choose_admins` [*someone*], optional */
        @Nullable public final List<Records.Someone> chooseAdmins;
        /** 18 `relayed_for` [*relayed for*], optional */
        @Nullable public final List<Records.RelayedFor> relayedFor;
        /** 19 `copy` *copy asked*, optional */
        @Nullable public final Records.CopyAsked copy;
        /** `asks` "space". */
        public static final String ASKS_SPACE = "space";
        /** `asks` "new-space". */
        public static final String ASKS_NEW_SPACE = "new-space";
        /** `asks` "share". */
        public static final String ASKS_SHARE = "share";
        /** `asks` "unshare". */
        public static final String ASKS_UNSHARE = "unshare";
        /** `asks` "set-role". */
        public static final String ASKS_SET_ROLE = "set-role";
        /** `asks` "propose". */
        public static final String ASKS_PROPOSE = "propose";
        /** `asks` "hand-on". */
        public static final String ASKS_HAND_ON = "hand-on";
        /** `asks` "applications". */
        public static final String ASKS_APPLICATIONS = "applications";
        /** `asks` "leave". */
        public static final String ASKS_LEAVE = "leave";
        /** `asks` "send-copy". */
        public static final String ASKS_SEND_COPY = "send-copy";
        /** `role` "reader". */
        public static final String ROLE_READER = "reader";
        /** `role` "writer". */
        public static final String ROLE_WRITER = "writer";

        AppQuestion(@NotNull String asks, long id, @NotNull String name, @NotNull String program, @Nullable String role, @NotNull String what, @Nullable List<Records.AppSpace> spaces, @Nullable String spaceName, @Nullable String who, @Nullable String text, @Nullable List<String> files, @Nullable byte[] kind, @Nullable List<Records.BasicField> fields, @Nullable List<Records.AskedApplication> applications, @Nullable Boolean change, @Nullable Records.Leaving leaving, @Nullable List<Records.Someone> chooseAdmins, @Nullable List<Records.RelayedFor> relayedFor, @Nullable Records.CopyAsked copy) {
            super(Descs.R_APP_QUESTION);
            this.asks = asks;
            this.id = id;
            this.name = name;
            this.program = program;
            this.role = role;
            this.what = what;
            this.spaces = spaces;
            this.spaceName = spaceName;
            this.who = who;
            this.text = text;
            this.files = files;
            this.kind = kind;
            this.fields = fields;
            this.applications = applications;
            this.change = change;
            this.leaving = leaving;
            this.chooseAdmins = chooseAdmins;
            this.relayedFor = relayedFor;
            this.copy = copy;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {asks, id, name, program, role, what, spaces, spaceName, who, text, files, kind, fields, applications, change, leaving, chooseAdmins, relayedFor, copy};
        }
    }

    /** *app space* */
    public static final class AppSpace extends Typed {
        /** 1 `name` text */
        @NotNull public final String name;
        /** 2 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 3 `group` bool, optional */
        @Nullable public final Boolean group;
        /** 4 `given` bool, optional */
        @Nullable public final Boolean given;

        AppSpace(@NotNull String name, @NotNull byte[] space, @Nullable Boolean group, @Nullable Boolean given) {
            super(Descs.R_APP_SPACE);
            this.name = name;
            this.space = space;
            this.group = group;
            this.given = given;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, space, group, given};
        }
    }

    /** *app taken* */
    public static final class AppTaken extends Typed {
        /** 1 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 2 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `application` text, optional */
        @Nullable public final String application;
        /** 5 `revoked` bool */
        public final boolean revoked;
        /** 6 `programs` [text] */
        @NotNull public final List<String> programs;
        /** 7 `left` bool, optional */
        @Nullable public final Boolean left;
        /** 8 `take_on_from` text, optional */
        @Nullable public final String takeOnFrom;
        /** 9 `owner_leaves` bool, optional */
        @Nullable public final Boolean ownerLeaves;

        AppTaken(@NotNull byte[] id, @NotNull byte[] space, @NotNull String name, @Nullable String application, boolean revoked, @NotNull List<String> programs, @Nullable Boolean left, @Nullable String takeOnFrom, @Nullable Boolean ownerLeaves) {
            super(Descs.R_APP_TAKEN);
            this.id = id;
            this.space = space;
            this.name = name;
            this.application = application;
            this.revoked = revoked;
            this.programs = programs;
            this.left = left;
            this.takeOnFrom = takeOnFrom;
            this.ownerLeaves = ownerLeaves;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, space, name, application, revoked, programs, left, takeOnFrom, ownerLeaves};
        }
    }

    /** *approval* */
    public static final class Approval extends Typed {
        // 4 `family` bytes (32): no longer used, never sent, passed over when read
        /** 1 `change` bool */
        public final boolean change;
        /** 2 `covers` text */
        @NotNull public final String covers;
        /** 3 `device` text, optional */
        @Nullable public final String device;
        /** 5 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 6 `name` text */
        @NotNull public final String name;
        /** 7 `program` text */
        @NotNull public final String program;
        /** 8 `revoked` bool */
        public final boolean revoked;
        /** 9 `this_device` bool */
        public final boolean thisDevice;
        /** 10 `space` bytes (32), optional */
        @Nullable public final byte[] space;
        /** 11 `application` bytes (32), optional */
        @Nullable public final byte[] application;
        /** 12 `title` text, optional */
        @Nullable public final String title;
        /** 13 `all` bool, optional */
        @Nullable public final Boolean all;
        /** 14 `spaces` [*app space*], optional */
        @Nullable public final List<Records.AppSpace> spaces;
        /** 15 `under` bytes (16), optional */
        @Nullable public final byte[] under;

        Approval(boolean change, @NotNull String covers, @Nullable String device, @NotNull byte[] id, @NotNull String name, @NotNull String program, boolean revoked, boolean thisDevice, @Nullable byte[] space, @Nullable byte[] application, @Nullable String title, @Nullable Boolean all, @Nullable List<Records.AppSpace> spaces, @Nullable byte[] under) {
            super(Descs.R_APPROVAL);
            this.change = change;
            this.covers = covers;
            this.device = device;
            this.id = id;
            this.name = name;
            this.program = program;
            this.revoked = revoked;
            this.thisDevice = thisDevice;
            this.space = space;
            this.application = application;
            this.title = title;
            this.all = all;
            this.spaces = spaces;
            this.under = under;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {change, covers, device, id, name, program, revoked, thisDevice, space, application, title, all, spaces, under};
        }
    }

    /** *asked application* */
    public static final class AskedApplication extends Typed {
        /** 1 `application` bytes (32) */
        @NotNull public final byte[] application;
        /** 2 `title` text */
        @NotNull public final String title;
        /** 3 `sentence` text */
        @NotNull public final String sentence;
        /** 4 `spaces` [*app space*] */
        @NotNull public final List<Records.AppSpace> spaces;

        AskedApplication(@NotNull byte[] application, @NotNull String title, @NotNull String sentence, @NotNull List<Records.AppSpace> spaces) {
            super(Descs.R_ASKED_APPLICATION);
            this.application = application;
            this.title = title;
            this.sentence = sentence;
            this.spaces = spaces;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {application, title, sentence, spaces};
        }
    }

    /** *attached log* */
    public static final class AttachedLog extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `entries` uint */
        public final long entries;
        /** 3 `id` bytes (32) */
        @NotNull public final byte[] id;

        AttachedLog(long bytes, long entries, @NotNull byte[] id) {
            super(Descs.R_ATTACHED_LOG);
            this.bytes = bytes;
            this.entries = entries;
            this.id = id;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, entries, id};
        }
    }

    /** *attachment* */
    public static final class Attachment extends Typed {
        /** 1 `name` text */
        @NotNull public final String name;
        /** 2 `size` uint, optional */
        @Nullable public final Long size;
        /** 3 `type` text */
        @NotNull public final String type;

        Attachment(@NotNull String name, @Nullable Long size, @NotNull String type) {
            super(Descs.R_ATTACHMENT);
            this.name = name;
            this.size = size;
            this.type = type;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, size, type};
        }
    }

    /** *basic field* */
    public static final class BasicField extends Typed {
        /** 1 `key` uint */
        public final long key;
        /** 2 `value` bytes */
        @NotNull public final byte[] value;

        public BasicField(long key, @NotNull byte[] value) {
            super(Descs.R_BASIC_FIELD);
            this.key = key;
            this.value = value;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {key, value};
        }
    }

    /** *basic node* */
    public static final class BasicNode extends Typed {
        /** 1 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 2 `parent` bytes (16) */
        @NotNull public final byte[] parent;
        /** 3 `author` bytes (8) */
        @NotNull public final byte[] author;
        /** 4 `mine` bool */
        public final boolean mine;
        /** 5 `fields` [*basic field*] */
        @NotNull public final List<Records.BasicField> fields;

        BasicNode(@NotNull byte[] id, @NotNull byte[] parent, @NotNull byte[] author, boolean mine, @NotNull List<Records.BasicField> fields) {
            super(Descs.R_BASIC_NODE);
            this.id = id;
            this.parent = parent;
            this.author = author;
            this.mine = mine;
            this.fields = fields;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, parent, author, mine, fields};
        }
    }

    /** *bluetooth* */
    public static final class Bluetooth extends Typed {
        /** 1 `available` bool, optional */
        @Nullable public final Boolean available;
        /** 2 `channels_in` uint */
        public final long channelsIn;
        /** 3 `error` text, optional */
        @Nullable public final String error;
        /** 4 `mode` text, one of `off`, `open`, `always` */
        @NotNull public final String mode;
        /** 5 `on` bool */
        public final boolean on;
        /** 6 `psm` uint, optional */
        @Nullable public final Long psm;
        /** 7 `radio` text, optional */
        @Nullable public final String radio;
        /** 8 `recognized` uint */
        public final long recognized;
        /** 9 `seen` uint */
        public final long seen;
        /** 10 `why_not` text, optional */
        @Nullable public final String whyNot;
        /** 11 `windows` uint */
        public final long windows;
        /** 12 `too_old` bool, optional */
        @Nullable public final Boolean tooOld;
        /** `mode` "off". */
        public static final String MODE_OFF = "off";
        /** `mode` "open". */
        public static final String MODE_OPEN = "open";
        /** `mode` "always". */
        public static final String MODE_ALWAYS = "always";

        Bluetooth(@Nullable Boolean available, long channelsIn, @Nullable String error, @NotNull String mode, boolean on, @Nullable Long psm, @Nullable String radio, long recognized, long seen, @Nullable String whyNot, long windows, @Nullable Boolean tooOld) {
            super(Descs.R_BLUETOOTH);
            this.available = available;
            this.channelsIn = channelsIn;
            this.error = error;
            this.mode = mode;
            this.on = on;
            this.psm = psm;
            this.radio = radio;
            this.recognized = recognized;
            this.seen = seen;
            this.whyNot = whyNot;
            this.windows = windows;
            this.tooOld = tooOld;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {available, channelsIn, error, mode, on, psm, radio, recognized, seen, whyNot, windows, tooOld};
        }
    }

    /** *call* */
    public static final class Call extends Typed {
        /** 1 `frames` *frames*, optional */
        @Nullable public final Records.Frames frames;
        /** 2 `group` bytes (32), optional */
        @Nullable public final byte[] group;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `linked` uint, optional */
        @Nullable public final Long linked;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `offered` [bytes (32)], optional */
        @Nullable public final List<byte[]> offered;
        /** 7 `people` uint, optional */
        @Nullable public final Long people;
        /** 8 `picture` text, optional */
        @Nullable public final String picture;
        /** 9 `seconds` uint, optional */
        @Nullable public final Long seconds;
        /** 10 `state` text, one of `calling`, `ringing`, `live` */
        @NotNull public final String state;
        /** 11 `taken` [bytes (32)], optional */
        @Nullable public final List<byte[]> taken;
        /** 12 `who` bytes (8) */
        @NotNull public final byte[] who;
        /** 13 `voices` [*voice*], optional */
        @Nullable public final List<Records.Voice> voices;
        /** 14 `they_take` [bytes (32)], optional */
        @Nullable public final List<byte[]> theyTake;
        /** 15 `camera` bool, optional */
        @Nullable public final Boolean camera;
        /** 16 `caller` *member*, optional */
        @Nullable public final Records.Member caller;
        /** 17 `admins` [*member*], optional */
        @Nullable public final List<Records.Member> admins;
        /** 18 `joins` bool, optional */
        @Nullable public final Boolean joins;
        /** 19 `reach` *group reach*, optional */
        @Nullable public final Records.GroupReach reach;
        /** 20 `for_call` bool, optional */
        @Nullable public final Boolean forCall;
        /** `state` "calling". */
        public static final String STATE_CALLING = "calling";
        /** `state` "ringing". */
        public static final String STATE_RINGING = "ringing";
        /** `state` "live". */
        public static final String STATE_LIVE = "live";

        Call(@Nullable Records.Frames frames, @Nullable byte[] group, @NotNull byte[] id, @Nullable Long linked, @NotNull String name, @Nullable List<byte[]> offered, @Nullable Long people, @Nullable String picture, @Nullable Long seconds, @NotNull String state, @Nullable List<byte[]> taken, @NotNull byte[] who, @Nullable List<Records.Voice> voices, @Nullable List<byte[]> theyTake, @Nullable Boolean camera, @Nullable Records.Member caller, @Nullable List<Records.Member> admins, @Nullable Boolean joins, @Nullable Records.GroupReach reach, @Nullable Boolean forCall) {
            super(Descs.R_CALL);
            this.frames = frames;
            this.group = group;
            this.id = id;
            this.linked = linked;
            this.name = name;
            this.offered = offered;
            this.people = people;
            this.picture = picture;
            this.seconds = seconds;
            this.state = state;
            this.taken = taken;
            this.who = who;
            this.voices = voices;
            this.theyTake = theyTake;
            this.camera = camera;
            this.caller = caller;
            this.admins = admins;
            this.joins = joins;
            this.reach = reach;
            this.forCall = forCall;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {frames, group, id, linked, name, offered, people, picture, seconds, state, taken, who, voices, theyTake, camera, caller, admins, joins, reach, forCall};
        }
    }

    /** *call ended* */
    public static final class CallEnded extends Typed {
        /** 1 `group` bytes (32), optional */
        @Nullable public final byte[] group;
        /** 2 `how` text, one of `missed`, `answered_elsewhere`, `declined_elsewhere`, `declined`, `over`, `not_answered`, `they_declined`, `busy`, `cancelled` */
        @NotNull public final String how;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `name` text */
        @NotNull public final String name;
        /** 5 `who` bytes (8) */
        @NotNull public final byte[] who;
        /** 6 `at` uint, optional */
        @Nullable public final Long at;
        /** `how` "missed". */
        public static final String HOW_MISSED = "missed";
        /** `how` "answered_elsewhere". */
        public static final String HOW_ANSWERED_ELSEWHERE = "answered_elsewhere";
        /** `how` "declined_elsewhere". */
        public static final String HOW_DECLINED_ELSEWHERE = "declined_elsewhere";
        /** `how` "declined". */
        public static final String HOW_DECLINED = "declined";
        /** `how` "over". */
        public static final String HOW_OVER = "over";
        /** `how` "not_answered". */
        public static final String HOW_NOT_ANSWERED = "not_answered";
        /** `how` "they_declined". */
        public static final String HOW_THEY_DECLINED = "they_declined";
        /** `how` "busy". */
        public static final String HOW_BUSY = "busy";
        /** `how` "cancelled". */
        public static final String HOW_CANCELLED = "cancelled";

        CallEnded(@Nullable byte[] group, @NotNull String how, @NotNull byte[] id, @NotNull String name, @NotNull byte[] who, @Nullable Long at) {
            super(Descs.R_CALL_ENDED);
            this.group = group;
            this.how = how;
            this.id = id;
            this.name = name;
            this.who = who;
            this.at = at;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, how, id, name, who, at};
        }
    }

    /** *carried work* */
    public static final class CarriedWork extends Typed {
        /** 1 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `messages` [bytes (16)] */
        @NotNull public final List<byte[]> messages;
        /** 4 `other` uint */
        public final long other;

        CarriedWork(@NotNull byte[] group, @NotNull String name, @NotNull List<byte[]> messages, long other) {
            super(Descs.R_CARRIED_WORK);
            this.group = group;
            this.name = name;
            this.messages = messages;
            this.other = other;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, name, messages, other};
        }
    }

    /** *claim* */
    public static final class Claim extends Typed {
        /** 1 `by` text */
        @NotNull public final String by;
        /** 2 `by_id` bytes (8) */
        @NotNull public final byte[] byId;
        /** 3 `name` text */
        @NotNull public final String name;

        Claim(@NotNull String by, @NotNull byte[] byId, @NotNull String name) {
            super(Descs.R_CLAIM);
            this.by = by;
            this.byId = byId;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {by, byId, name};
        }
    }

    /** *conditions* */
    public static final class Conditions extends Typed {
        /** 1 `helps` bool */
        public final boolean helps;
        /** 2 `metered` bool */
        public final boolean metered;
        /** 3 `plugged_in` bool, optional */
        @Nullable public final Boolean pluggedIn;

        Conditions(boolean helps, boolean metered, @Nullable Boolean pluggedIn) {
            super(Descs.R_CONDITIONS);
            this.helps = helps;
            this.metered = metered;
            this.pluggedIn = pluggedIn;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {helps, metered, pluggedIn};
        }
    }

    /** *conflict* */
    public static final class Conflict extends Typed {
        /** 1 `copies` [text] */
        @NotNull public final List<String> copies;
        /** 2 `delete_conflict` bool */
        public final boolean deleteConflict;
        /** 3 `path` text */
        @NotNull public final String path;
        /** 4 `versions` [*version*] */
        @NotNull public final List<Records.Version> versions;

        Conflict(@NotNull List<String> copies, boolean deleteConflict, @NotNull String path, @NotNull List<Records.Version> versions) {
            super(Descs.R_CONFLICT);
            this.copies = copies;
            this.deleteConflict = deleteConflict;
            this.path = path;
            this.versions = versions;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {copies, deleteConflict, path, versions};
        }
    }

    /** *contact* */
    public static final class Contact extends Typed {
        /** 1 `category` text */
        @NotNull public final String category;
        /** 2 `connected` bool */
        public final boolean connected;
        /** 3 `identity` bytes (8) */
        @NotNull public final byte[] identity;
        /** 4 `introductions` bool */
        public final boolean introductions;
        /** 5 `met` *met*, optional */
        @Nullable public final Records.Met met;
        /** 6 `name` text */
        @NotNull public final String name;
        /** 7 `nearby` bool */
        public final boolean nearby;
        /** 8 `own` bool */
        public final boolean own;
        /** 9 `picture` text, optional */
        @Nullable public final String picture;
        /** 10 `recovered` text, optional */
        @Nullable public final String recovered;
        /** 11 `refused` bool */
        public final boolean refused;
        /** 12 `relayed` bool */
        public final boolean relayed;
        /** 13 `suggested` text, optional */
        @Nullable public final String suggested;
        /** 14 `trusted` bool */
        public final boolean trusted;
        /** 15 `recovered_seen` uint, optional */
        @Nullable public final Long recoveredSeen;
        /** 16 `recovered_new_guardians` bool, optional */
        @Nullable public final Boolean recoveredNewGuardians;
        /** 17 `recovered_delay` uint, optional */
        @Nullable public final Long recoveredDelay;
        /** 18 `unreadable` text, optional */
        @Nullable public final String unreadable;
        /** 19 `public_name` text, optional */
        @Nullable public final String publicName;
        /** 20 `same_name` [*same name*], optional */
        @Nullable public final List<Records.SameName> sameName;
        /** 21 `untrusted` text, optional */
        @Nullable public final String untrusted;
        /** 22 `contested` bool, optional */
        @Nullable public final Boolean contested;
        /** 23 `frozen` bool, optional */
        @Nullable public final Boolean frozen;
        /** 24 `not_contact` bool, optional */
        @Nullable public final Boolean notContact;
        /** 25 `seen_in` [*seen in*], optional */
        @Nullable public final List<Records.SeenIn> seenIn;
        /** 26 `introduced` [*met*], optional */
        @Nullable public final List<Records.Met> introduced;
        /** 27 `heard` [*past name*], optional */
        @Nullable public final List<Records.PastName> heard;
        /** 28 `met_device_removed` bool, optional */
        @Nullable public final Boolean metDeviceRemoved;
        /** 29 `suite` uint, optional */
        @Nullable public final Long suite;
        /** 30 `unreached` bool, optional */
        @Nullable public final Boolean unreached;
        /** 31 `added_by` text, optional */
        @Nullable public final String addedBy;
        /** 32 `old_devices` bool, optional */
        @Nullable public final Boolean oldDevices;
        /** 33 `move_to` uint, optional */
        @Nullable public final Long moveTo;
        /** 34 `own_picture` bool, optional */
        @Nullable public final Boolean ownPicture;
        /** 35 `their_picture` bool, optional */
        @Nullable public final Boolean theirPicture;

        Contact(@NotNull String category, boolean connected, @NotNull byte[] identity, boolean introductions, @Nullable Records.Met met, @NotNull String name, boolean nearby, boolean own, @Nullable String picture, @Nullable String recovered, boolean refused, boolean relayed, @Nullable String suggested, boolean trusted, @Nullable Long recoveredSeen, @Nullable Boolean recoveredNewGuardians, @Nullable Long recoveredDelay, @Nullable String unreadable, @Nullable String publicName, @Nullable List<Records.SameName> sameName, @Nullable String untrusted, @Nullable Boolean contested, @Nullable Boolean frozen, @Nullable Boolean notContact, @Nullable List<Records.SeenIn> seenIn, @Nullable List<Records.Met> introduced, @Nullable List<Records.PastName> heard, @Nullable Boolean metDeviceRemoved, @Nullable Long suite, @Nullable Boolean unreached, @Nullable String addedBy, @Nullable Boolean oldDevices, @Nullable Long moveTo, @Nullable Boolean ownPicture, @Nullable Boolean theirPicture) {
            super(Descs.R_CONTACT);
            this.category = category;
            this.connected = connected;
            this.identity = identity;
            this.introductions = introductions;
            this.met = met;
            this.name = name;
            this.nearby = nearby;
            this.own = own;
            this.picture = picture;
            this.recovered = recovered;
            this.refused = refused;
            this.relayed = relayed;
            this.suggested = suggested;
            this.trusted = trusted;
            this.recoveredSeen = recoveredSeen;
            this.recoveredNewGuardians = recoveredNewGuardians;
            this.recoveredDelay = recoveredDelay;
            this.unreadable = unreadable;
            this.publicName = publicName;
            this.sameName = sameName;
            this.untrusted = untrusted;
            this.contested = contested;
            this.frozen = frozen;
            this.notContact = notContact;
            this.seenIn = seenIn;
            this.introduced = introduced;
            this.heard = heard;
            this.metDeviceRemoved = metDeviceRemoved;
            this.suite = suite;
            this.unreached = unreached;
            this.addedBy = addedBy;
            this.oldDevices = oldDevices;
            this.moveTo = moveTo;
            this.ownPicture = ownPicture;
            this.theirPicture = theirPicture;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {category, connected, identity, introductions, met, name, nearby, own, picture, recovered, refused, relayed, suggested, trusted, recoveredSeen, recoveredNewGuardians, recoveredDelay, unreadable, publicName, sameName, untrusted, contested, frozen, notContact, seenIn, introduced, heard, metDeviceRemoved, suite, unreached, addedBy, oldDevices, moveTo, ownPicture, theirPicture};
        }
    }

    /** *contact reach* */
    public static final class ContactReach extends Typed {
        /** 1 `named` [text] */
        @NotNull public final List<String> named;
        /** 2 `said_no` bool */
        public final boolean saidNo;
        /** 3 `shared` bool */
        public final boolean shared;
        /** 4 `waiting` bool */
        public final boolean waiting;

        ContactReach(@NotNull List<String> named, boolean saidNo, boolean shared, boolean waiting) {
            super(Descs.R_CONTACT_REACH);
            this.named = named;
            this.saidNo = saidNo;
            this.shared = shared;
            this.waiting = waiting;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {named, saidNo, shared, waiting};
        }
    }

    /** *contact's device* */
    public static final class ContactsDevice extends Typed {
        /** 1 `addr` text, optional */
        @Nullable public final String addr;
        /** 2 `bytes_received` uint, optional */
        @Nullable public final Long bytesReceived;
        /** 3 `bytes_sent` uint, optional */
        @Nullable public final Long bytesSent;
        /** 4 `carrier` text, optional */
        @Nullable public final String carrier;
        /** 5 `heard_ms_ago` uint, optional */
        @Nullable public final Long heardMsAgo;
        /** 6 `kept_in_touch` bool */
        public final boolean keptInTouch;
        /** 7 `key` bytes (8) */
        @NotNull public final byte[] key;
        /** 8 `online` bool */
        public final boolean online;
        /** 9 `open_for_s` uint, optional */
        @Nullable public final Long openForS;
        /** 10 `opened_by` text, optional, one of `you`, `them` */
        @Nullable public final String openedBy;
        /** 11 `packets_dropped` uint, optional */
        @Nullable public final Long packetsDropped;
        /** 12 `packets_lost` uint, optional */
        @Nullable public final Long packetsLost;
        /** 13 `route` text, optional, one of `direct`, `relay` */
        @Nullable public final String route;
        /** 14 `rtt_ms` uint, optional */
        @Nullable public final Long rttMs;
        /** 15 `they_see_you_at` text, optional */
        @Nullable public final String theySeeYouAt;
        /** 16 `through` text, optional */
        @Nullable public final String through;
        /** 17 `unreadable` *unreadable*, optional */
        @Nullable public final Records.Unreadable unreadable;
        /** 18 `kept_alive_s` uint, optional */
        @Nullable public final Long keptAliveS;
        /** 19 `path` *known path*, optional */
        @Nullable public final Records.KnownPath path;
        /** 20 `neighbour` bool */
        public final boolean neighbour;
        /** `opened_by` "you". */
        public static final String OPENED_BY_YOU = "you";
        /** `opened_by` "them". */
        public static final String OPENED_BY_THEM = "them";
        /** `route` "direct". */
        public static final String ROUTE_DIRECT = "direct";
        /** `route` "relay". */
        public static final String ROUTE_RELAY = "relay";

        ContactsDevice(@Nullable String addr, @Nullable Long bytesReceived, @Nullable Long bytesSent, @Nullable String carrier, @Nullable Long heardMsAgo, boolean keptInTouch, @NotNull byte[] key, boolean online, @Nullable Long openForS, @Nullable String openedBy, @Nullable Long packetsDropped, @Nullable Long packetsLost, @Nullable String route, @Nullable Long rttMs, @Nullable String theySeeYouAt, @Nullable String through, @Nullable Records.Unreadable unreadable, @Nullable Long keptAliveS, @Nullable Records.KnownPath path, boolean neighbour) {
            super(Descs.R_CONTACT_S_DEVICE);
            this.addr = addr;
            this.bytesReceived = bytesReceived;
            this.bytesSent = bytesSent;
            this.carrier = carrier;
            this.heardMsAgo = heardMsAgo;
            this.keptInTouch = keptInTouch;
            this.key = key;
            this.online = online;
            this.openForS = openForS;
            this.openedBy = openedBy;
            this.packetsDropped = packetsDropped;
            this.packetsLost = packetsLost;
            this.route = route;
            this.rttMs = rttMs;
            this.theySeeYouAt = theySeeYouAt;
            this.through = through;
            this.unreadable = unreadable;
            this.keptAliveS = keptAliveS;
            this.path = path;
            this.neighbour = neighbour;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addr, bytesReceived, bytesSent, carrier, heardMsAgo, keptInTouch, key, online, openForS, openedBy, packetsDropped, packetsLost, route, rttMs, theySeeYouAt, through, unreadable, keptAliveS, path, neighbour};
        }
    }

    /** *conversation* */
    public static final class Conversation extends Typed {
        /** 1 `connected` bool */
        public final boolean connected;
        /** 2 `id` bytes (8) */
        @NotNull public final byte[] id;
        /** 3 `introductions` bool */
        public final boolean introductions;
        /** 4 `last` *last message*, optional */
        @Nullable public final Records.LastMessage last;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `nearby` bool */
        public final boolean nearby;
        /** 7 `own` bool */
        public final boolean own;
        /** 8 `picture` text, optional */
        @Nullable public final String picture;
        /** 9 `reach` *contact reach* */
        @NotNull public final Records.ContactReach reach;
        /** 10 `relayed` bool */
        public final boolean relayed;
        /** 11 `suggested` text, optional */
        @Nullable public final String suggested;
        /** 12 `trusted` bool */
        public final boolean trusted;
        /** 13 `unread` uint */
        public final long unread;
        /** 14 `untrusted` text, optional */
        @Nullable public final String untrusted;
        /** 15 `contested` bool, optional */
        @Nullable public final Boolean contested;
        /** 16 `frozen` bool, optional */
        @Nullable public final Boolean frozen;
        /** 17 `since` uint, optional */
        @Nullable public final Long since;

        Conversation(boolean connected, @NotNull byte[] id, boolean introductions, @Nullable Records.LastMessage last, @NotNull String name, boolean nearby, boolean own, @Nullable String picture, @NotNull Records.ContactReach reach, boolean relayed, @Nullable String suggested, boolean trusted, long unread, @Nullable String untrusted, @Nullable Boolean contested, @Nullable Boolean frozen, @Nullable Long since) {
            super(Descs.R_CONVERSATION);
            this.connected = connected;
            this.id = id;
            this.introductions = introductions;
            this.last = last;
            this.name = name;
            this.nearby = nearby;
            this.own = own;
            this.picture = picture;
            this.reach = reach;
            this.relayed = relayed;
            this.suggested = suggested;
            this.trusted = trusted;
            this.unread = unread;
            this.untrusted = untrusted;
            this.contested = contested;
            this.frozen = frozen;
            this.since = since;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {connected, id, introductions, last, name, nearby, own, picture, reach, relayed, suggested, trusted, unread, untrusted, contested, frozen, since};
        }
    }

    /** *conversation part* */
    public static final class ConversationPart extends Typed {
        /** 1 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 2 `suite` uint, optional */
        @Nullable public final Long suite;
        /** 3 `first` bytes (16), optional */
        @Nullable public final byte[] first;
        /** 4 `cut` uint, optional */
        @Nullable public final Long cut;

        ConversationPart(@NotNull byte[] space, @Nullable Long suite, @Nullable byte[] first, @Nullable Long cut) {
            super(Descs.R_CONVERSATION_PART);
            this.space = space;
            this.suite = suite;
            this.first = first;
            this.cut = cut;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space, suite, first, cut};
        }
    }

    /** *copies* */
    public static final class Copies extends Typed {
        /** 1 `blobs` uint */
        public final long blobs;
        /** 2 `count` uint */
        public final long count;
        /** 3 `eligible` uint */
        public final long eligible;
        /** 4 `holders` [*holder*] */
        @NotNull public final List<Records.Holder> holders;
        /** 5 `interval_ms` uint */
        public final long intervalMs;
        /** 6 `now` uint */
        public final long now;
        /** 7 `older_than_ms` uint */
        public final long olderThanMs;
        /** 8 `wanted` uint, optional */
        @Nullable public final Long wanted;
        /** 9 `wanted_away` uint, optional */
        @Nullable public final Long wantedAway;
        /** 10 `tally` *tally*, optional */
        @Nullable public final Records.Tally tally;
        /** 11 `partly` [*keeper*], optional */
        @Nullable public final List<Records.Keeper> partly;

        Copies(long blobs, long count, long eligible, @NotNull List<Records.Holder> holders, long intervalMs, long now, long olderThanMs, @Nullable Long wanted, @Nullable Long wantedAway, @Nullable Records.Tally tally, @Nullable List<Records.Keeper> partly) {
            super(Descs.R_COPIES);
            this.blobs = blobs;
            this.count = count;
            this.eligible = eligible;
            this.holders = holders;
            this.intervalMs = intervalMs;
            this.now = now;
            this.olderThanMs = olderThanMs;
            this.wanted = wanted;
            this.wantedAway = wantedAway;
            this.tally = tally;
            this.partly = partly;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {blobs, count, eligible, holders, intervalMs, now, olderThanMs, wanted, wantedAway, tally, partly};
        }
    }

    /** *copy asked* */
    public static final class CopyAsked extends Typed {
        /** 1 `called` text */
        @NotNull public final String called;
        /** 2 `holds` text, optional */
        @Nullable public final String holds;
        /** 3 `thing` bool */
        public final boolean thing;
        /** 4 `files` uint */
        public final long files;
        /** 5 `size` uint */
        public final long size;

        CopyAsked(@NotNull String called, @Nullable String holds, boolean thing, long files, long size) {
            super(Descs.R_COPY_ASKED);
            this.called = called;
            this.holds = holds;
            this.thing = thing;
            this.files = files;
            this.size = size;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {called, holds, thing, files, size};
        }
    }

    /** *data held* */
    public static final class DataHeld extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `identity` bool */
        public final boolean identity;
        /** 3 `local` uint */
        public final long local;
        /** 4 `local_bytes` uint */
        public final long localBytes;
        /** 5 `objects` uint */
        public final long objects;
        /** 6 `other` bool */
        public final boolean other;
        /** 7 `spaces` uint */
        public final long spaces;
        /** 8 `unsaved` uint */
        public final long unsaved;
        /** 9 `unsaved_bytes` uint */
        public final long unsavedBytes;
        /** 10 `stored_for` uint, optional */
        @Nullable public final Long storedFor;
        /** 11 `stored_bytes` uint, optional */
        @Nullable public final Long storedBytes;

        DataHeld(long bytes, boolean identity, long local, long localBytes, long objects, boolean other, long spaces, long unsaved, long unsavedBytes, @Nullable Long storedFor, @Nullable Long storedBytes) {
            super(Descs.R_DATA_HELD);
            this.bytes = bytes;
            this.identity = identity;
            this.local = local;
            this.localBytes = localBytes;
            this.objects = objects;
            this.other = other;
            this.spaces = spaces;
            this.unsaved = unsaved;
            this.unsavedBytes = unsavedBytes;
            this.storedFor = storedFor;
            this.storedBytes = storedBytes;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, identity, local, localBytes, objects, other, spaces, unsaved, unsavedBytes, storedFor, storedBytes};
        }
    }

    /** *deleted file* */
    public static final class DeletedFile extends Typed {
        /** 1 `by` text, optional */
        @Nullable public final String by;
        /** 2 `folder` bool */
        public final boolean folder;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `mine` bool, optional */
        @Nullable public final Boolean mine;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `size` uint, optional */
        @Nullable public final Long size;
        /** 7 `time` uint, optional */
        @Nullable public final Long time;

        DeletedFile(@Nullable String by, boolean folder, @NotNull byte[] id, @Nullable Boolean mine, @NotNull String name, @Nullable Long size, @Nullable Long time) {
            super(Descs.R_DELETED_FILE);
            this.by = by;
            this.folder = folder;
            this.id = id;
            this.mine = mine;
            this.name = name;
            this.size = size;
            this.time = time;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {by, folder, id, mine, name, size, time};
        }
    }

    /** *deleted space* */
    public static final class DeletedSpace extends Typed {
        /** 1 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `application` text, optional */
        @Nullable public final String application;
        /** 4 `days` uint, optional */
        @Nullable public final Long days;
        /** 5 `waits` bool, optional */
        @Nullable public final Boolean waits;
        /** 6 `back` text, one of `whole`, `rejoin`, `read`, `ask` */
        @NotNull public final String back;
        /** 7 `who` [text], optional */
        @Nullable public final List<String> who;
        /** `back` "whole". */
        public static final String BACK_WHOLE = "whole";
        /** `back` "rejoin". */
        public static final String BACK_REJOIN = "rejoin";
        /** `back` "read". */
        public static final String BACK_READ = "read";
        /** `back` "ask". */
        public static final String BACK_ASK = "ask";

        DeletedSpace(@NotNull byte[] space, @NotNull String name, @Nullable String application, @Nullable Long days, @Nullable Boolean waits, @NotNull String back, @Nullable List<String> who) {
            super(Descs.R_DELETED_SPACE);
            this.space = space;
            this.name = name;
            this.application = application;
            this.days = days;
            this.waits = waits;
            this.back = back;
            this.who = who;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space, name, application, days, waits, back, who};
        }
    }

    /** *device* */
    public static final class Device extends Typed {
        /** 1 `addr` text, optional */
        @Nullable public final String addr;
        /** 2 `carrier` text, optional */
        @Nullable public final String carrier;
        /** 3 `fetch` *fetch*, optional */
        @Nullable public final Records.Fetch fetch;
        /** 4 `key` bytes (8) */
        @NotNull public final byte[] key;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `online` bool */
        public final boolean online;
        /** 7 `power` text, one of `device`, `admin`, `root` */
        @NotNull public final String power;
        /** 8 `this` bool */
        public final boolean this_;
        /** 9 `through` text, optional */
        @Nullable public final String through;
        /** 10 `unreadable` *unreadable*, optional */
        @Nullable public final Records.Unreadable unreadable;
        /** 11 `dials` uint, optional */
        @Nullable public final Long dials;
        /** 12 `redial_s` uint, optional */
        @Nullable public final Long redialS;
        /** 13 `old_software` bool, optional */
        @Nullable public final Boolean oldSoftware;
        /** `power` "device". */
        public static final String POWER_DEVICE = "device";
        /** `power` "admin". */
        public static final String POWER_ADMIN = "admin";
        /** `power` "root". */
        public static final String POWER_ROOT = "root";

        Device(@Nullable String addr, @Nullable String carrier, @Nullable Records.Fetch fetch, @NotNull byte[] key, @NotNull String name, boolean online, @NotNull String power, boolean this_, @Nullable String through, @Nullable Records.Unreadable unreadable, @Nullable Long dials, @Nullable Long redialS, @Nullable Boolean oldSoftware) {
            super(Descs.R_DEVICE);
            this.addr = addr;
            this.carrier = carrier;
            this.fetch = fetch;
            this.key = key;
            this.name = name;
            this.online = online;
            this.power = power;
            this.this_ = this_;
            this.through = through;
            this.unreadable = unreadable;
            this.dials = dials;
            this.redialS = redialS;
            this.oldSoftware = oldSoftware;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addr, carrier, fetch, key, name, online, power, this_, through, unreadable, dials, redialS, oldSoftware};
        }
    }

    /** *encryption key* */
    public static final class EncryptionKey extends Typed {
        /** 1 `entry` bytes (32) */
        @NotNull public final byte[] entry;
        /** 2 `len` uint */
        public final long len;
        /** 3 `x25519` bytes (32) */
        @NotNull public final byte[] x25519;

        EncryptionKey(@NotNull byte[] entry, long len, @NotNull byte[] x25519) {
            super(Descs.R_ENCRYPTION_KEY);
            this.entry = entry;
            this.len = len;
            this.x25519 = x25519;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {entry, len, x25519};
        }
    }

    /** *endpoint* */
    public static final class Endpoint extends Typed {
        /** 1 `endpoint` text */
        @NotNull public final String endpoint;
        /** 2 `local` bool */
        public final boolean local;
        /** 3 `tried` bool */
        public final boolean tried;
        /** 4 `why_not` text, optional */
        @Nullable public final String whyNot;

        Endpoint(@NotNull String endpoint, boolean local, boolean tried, @Nullable String whyNot) {
            super(Descs.R_ENDPOINT);
            this.endpoint = endpoint;
            this.local = local;
            this.tried = tried;
            this.whyNot = whyNot;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {endpoint, local, tried, whyNot};
        }
    }

    /** *entry* */
    public static final class Entry extends Typed {
        /** 1 `accepted` bool, optional */
        @Nullable public final Boolean accepted;
        /** 2 `author` bytes (32), optional */
        @Nullable public final byte[] author;
        /** 3 `author_ok` bool, optional */
        @Nullable public final Boolean authorOk;
        /** 4 `bytes` uint, optional */
        @Nullable public final Long bytes;
        /** 5 `entry` bytes (32), optional */
        @Nullable public final byte[] entry;
        /** 6 `epoch` bytes (16), optional */
        @Nullable public final byte[] epoch;
        /** 7 `genesis` bool, optional */
        @Nullable public final Boolean genesis;
        /** 8 `open_key` bool, optional */
        @Nullable public final Boolean openKey;
        /** 9 `parents` [bytes (32)], optional */
        @Nullable public final List<byte[]> parents;
        /** 10 `position` uint, optional */
        @Nullable public final Long position;
        /** 11 `sealed_id` bytes (32), optional */
        @Nullable public final byte[] sealedId;
        /** 12 `signer` bytes (32), optional */
        @Nullable public final byte[] signer;
        /** 13 `starts_epoch` bool, optional */
        @Nullable public final Boolean startsEpoch;
        /** 14 `time` uint, optional */
        @Nullable public final Long time;
        /** 15 `unwitnessed` bool, optional */
        @Nullable public final Boolean unwitnessed;
        /** 16 `valid` bool, optional */
        @Nullable public final Boolean valid;
        /** 17 `weigh` *weight* */
        @NotNull public final Records.Weight weigh;
        /** 18 `wraps` uint, optional */
        @Nullable public final Long wraps;

        Entry(@Nullable Boolean accepted, @Nullable byte[] author, @Nullable Boolean authorOk, @Nullable Long bytes, @Nullable byte[] entry, @Nullable byte[] epoch, @Nullable Boolean genesis, @Nullable Boolean openKey, @Nullable List<byte[]> parents, @Nullable Long position, @Nullable byte[] sealedId, @Nullable byte[] signer, @Nullable Boolean startsEpoch, @Nullable Long time, @Nullable Boolean unwitnessed, @Nullable Boolean valid, @NotNull Records.Weight weigh, @Nullable Long wraps) {
            super(Descs.R_ENTRY);
            this.accepted = accepted;
            this.author = author;
            this.authorOk = authorOk;
            this.bytes = bytes;
            this.entry = entry;
            this.epoch = epoch;
            this.genesis = genesis;
            this.openKey = openKey;
            this.parents = parents;
            this.position = position;
            this.sealedId = sealedId;
            this.signer = signer;
            this.startsEpoch = startsEpoch;
            this.time = time;
            this.unwitnessed = unwitnessed;
            this.valid = valid;
            this.weigh = weigh;
            this.wraps = wraps;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {accepted, author, authorOk, bytes, entry, epoch, genesis, openKey, parents, position, sealedId, signer, startsEpoch, time, unwitnessed, valid, weigh, wraps};
        }
    }

    /** *epoch* */
    public static final class Epoch extends Typed {
        /** 1 `entries` uint */
        public final long entries;
        /** 2 `held` bool */
        public final boolean held;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `started_by` *started by*, optional */
        @Nullable public final Records.StartedBy startedBy;

        Epoch(long entries, boolean held, @NotNull byte[] id, @Nullable Records.StartedBy startedBy) {
            super(Descs.R_EPOCH);
            this.entries = entries;
            this.held = held;
            this.id = id;
            this.startedBy = startedBy;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {entries, held, id, startedBy};
        }
    }

    /** *fetch* */
    public static final class Fetch extends Typed {
        /** 1 `latency_ms` uint */
        public final long latencyMs;
        /** 2 `rate` uint */
        public final long rate;
        /** 3 `received` uint */
        public final long received;
        /** 4 `replies` uint */
        public final long replies;

        Fetch(long latencyMs, long rate, long received, long replies) {
            super(Descs.R_FETCH);
            this.latencyMs = latencyMs;
            this.rate = rate;
            this.received = received;
            this.replies = replies;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {latencyMs, rate, received, replies};
        }
    }

    /** *file* */
    public static final class File extends Typed {
        /** 1 `added_by` text, optional */
        @Nullable public final String addedBy;
        /** 2 `category` bool, optional */
        @Nullable public final Boolean category;
        /** 3 `folder` bool */
        public final boolean folder;
        /** 4 `mine` bool, optional */
        @Nullable public final Boolean mine;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `size` uint, optional */
        @Nullable public final Long size;
        /** 7 `time` uint, optional */
        @Nullable public final Long time;
        /** 8 `versions` uint, optional */
        @Nullable public final Long versions;
        /** 9 `who` bytes (8), optional */
        @Nullable public final byte[] who;
        /** 10 `group` bytes (32), optional */
        @Nullable public final byte[] group;
        /** 11 `carried` bool, optional */
        @Nullable public final Boolean carried;

        File(@Nullable String addedBy, @Nullable Boolean category, boolean folder, @Nullable Boolean mine, @NotNull String name, @Nullable Long size, @Nullable Long time, @Nullable Long versions, @Nullable byte[] who, @Nullable byte[] group, @Nullable Boolean carried) {
            super(Descs.R_FILE);
            this.addedBy = addedBy;
            this.category = category;
            this.folder = folder;
            this.mine = mine;
            this.name = name;
            this.size = size;
            this.time = time;
            this.versions = versions;
            this.who = who;
            this.group = group;
            this.carried = carried;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addedBy, category, folder, mine, name, size, time, versions, who, group, carried};
        }
    }

    /** *frames* */
    public static final class Frames extends Typed {
        /** 1 `in` uint */
        public final long in;
        /** 2 `new` uint */
        public final long new_;

        Frames(long in, long new_) {
            super(Descs.R_FRAMES);
            this.in = in;
            this.new_ = new_;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {in, new_};
        }
    }

    /** *frozen member* */
    public static final class FrozenMember extends Typed {
        /** 1 `added` [text] */
        @NotNull public final List<String> added;
        /** 2 `id` bytes (8) */
        @NotNull public final byte[] id;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `owner` bool */
        public final boolean owner;

        FrozenMember(@NotNull List<String> added, @NotNull byte[] id, @NotNull String name, boolean owner) {
            super(Descs.R_FROZEN_MEMBER);
            this.added = added;
            this.id = id;
            this.name = name;
            this.owner = owner;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {added, id, name, owner};
        }
    }

    /** *group* */
    public static final class Group extends Typed {
        // 13 `public` bool: no longer used, never sent, passed over when read
        /** 1 `admin` bool */
        public final boolean admin;
        /** 2 `did_not_stand` [bytes (32)] */
        @NotNull public final List<byte[]> didNotStand;
        /** 3 `did_not_stand_changes` [*group change*] */
        @NotNull public final List<Records.GroupChange> didNotStandChanges;
        /** 4 `ended` text, optional */
        @Nullable public final String ended;
        /** 5 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 6 `held_back` uint */
        public final long heldBack;
        /** 7 `introductions` bool */
        public final boolean introductions;
        /** 8 `last` *last message*, optional */
        @Nullable public final Records.LastMessage last;
        /** 9 `members` uint */
        public final long members;
        /** 10 `moved` *group change*, optional */
        @Nullable public final Records.GroupChange moved;
        /** 11 `name` text */
        @NotNull public final String name;
        /** 12 `not_posted` uint */
        public final long notPosted;
        /** 14 `reach` *group reach* */
        @NotNull public final Records.GroupReach reach;
        /** 15 `role` text, optional */
        @Nullable public final String role;
        /** 16 `unread` uint */
        public final long unread;
        /** 17 `was` bytes (32), optional */
        @Nullable public final byte[] was;
        /** 18 `confirm` [bytes (32)], optional */
        @Nullable public final List<byte[]> confirm;
        /** 19 `to_confirm` [*group change*], optional */
        @Nullable public final List<Records.GroupChange> toConfirm;
        /** 20 `for_call` bool, optional */
        @Nullable public final Boolean forCall;
        /** 21 `last_call` *call ended*, optional */
        @Nullable public final Records.CallEnded lastCall;
        /** 22 `frozen` [*frozen member*], optional */
        @Nullable public final List<Records.FrozenMember> frozen;
        /** 23 `refused` uint, optional */
        @Nullable public final Long refused;
        /** 24 `moved_by_frozen` bool, optional */
        @Nullable public final Boolean movedByFrozen;
        /** 25 `carried_by` text, optional */
        @Nullable public final String carriedBy;
        /** 26 `refused_added` uint, optional */
        @Nullable public final Long refusedAdded;
        /** 27 `introduce_unasked` bool, optional */
        @Nullable public final Boolean introduceUnasked;
        /** 28 `suite` uint, optional */
        @Nullable public final Long suite;
        /** 29 `move_to` uint, optional */
        @Nullable public final Long moveTo;
        /** 30 `not_added` [text], optional */
        @Nullable public final List<String> notAdded;
        /** 31 `not_added_ids` [bytes (8)], optional */
        @Nullable public final List<byte[]> notAddedIds;
        /** 32 `take_on` text, optional */
        @Nullable public final String takeOn;
        /** 33 `asked_take_on` [text], optional */
        @Nullable public final List<String> askedTakeOn;
        /** 34 `asked_take_on_ids` [bytes (8)], optional */
        @Nullable public final List<byte[]> askedTakeOnIds;
        /** 35 `since` uint, optional */
        @Nullable public final Long since;

        Group(boolean admin, @NotNull List<byte[]> didNotStand, @NotNull List<Records.GroupChange> didNotStandChanges, @Nullable String ended, @NotNull byte[] group, long heldBack, boolean introductions, @Nullable Records.LastMessage last, long members, @Nullable Records.GroupChange moved, @NotNull String name, long notPosted, @NotNull Records.GroupReach reach, @Nullable String role, long unread, @Nullable byte[] was, @Nullable List<byte[]> confirm, @Nullable List<Records.GroupChange> toConfirm, @Nullable Boolean forCall, @Nullable Records.CallEnded lastCall, @Nullable List<Records.FrozenMember> frozen, @Nullable Long refused, @Nullable Boolean movedByFrozen, @Nullable String carriedBy, @Nullable Long refusedAdded, @Nullable Boolean introduceUnasked, @Nullable Long suite, @Nullable Long moveTo, @Nullable List<String> notAdded, @Nullable List<byte[]> notAddedIds, @Nullable String takeOn, @Nullable List<String> askedTakeOn, @Nullable List<byte[]> askedTakeOnIds, @Nullable Long since) {
            super(Descs.R_GROUP);
            this.admin = admin;
            this.didNotStand = didNotStand;
            this.didNotStandChanges = didNotStandChanges;
            this.ended = ended;
            this.group = group;
            this.heldBack = heldBack;
            this.introductions = introductions;
            this.last = last;
            this.members = members;
            this.moved = moved;
            this.name = name;
            this.notPosted = notPosted;
            this.reach = reach;
            this.role = role;
            this.unread = unread;
            this.was = was;
            this.confirm = confirm;
            this.toConfirm = toConfirm;
            this.forCall = forCall;
            this.lastCall = lastCall;
            this.frozen = frozen;
            this.refused = refused;
            this.movedByFrozen = movedByFrozen;
            this.carriedBy = carriedBy;
            this.refusedAdded = refusedAdded;
            this.introduceUnasked = introduceUnasked;
            this.suite = suite;
            this.moveTo = moveTo;
            this.notAdded = notAdded;
            this.notAddedIds = notAddedIds;
            this.takeOn = takeOn;
            this.askedTakeOn = askedTakeOn;
            this.askedTakeOnIds = askedTakeOnIds;
            this.since = since;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {admin, didNotStand, didNotStandChanges, ended, group, heldBack, introductions, last, members, moved, name, notPosted, reach, role, unread, was, confirm, toConfirm, forCall, lastCall, frozen, refused, movedByFrozen, carriedBy, refusedAdded, introduceUnasked, suite, moveTo, notAdded, notAddedIds, takeOn, askedTakeOn, askedTakeOnIds, since};
        }
    }

    /** *group change* */
    public static final class GroupChange extends Typed {
        /** 1 `at` uint, optional */
        @Nullable public final Long at;
        /** 2 `by` text, optional */
        @Nullable public final String by;
        /** 3 `group` bytes (32), optional */
        @Nullable public final byte[] group;
        /** 4 `roles` [*role change*] */
        @NotNull public final List<Records.RoleChange> roles;
        /** 5 `seen` uint, optional */
        @Nullable public final Long seen;
        /** 6 `taken_out` [text] */
        @NotNull public final List<String> takenOut;
        /** 7 `device` text, optional */
        @Nullable public final String device;
        /** 8 `to` bytes (32), optional */
        @Nullable public final byte[] to;
        /** 9 `lost` bool, optional */
        @Nullable public final Boolean lost;
        /** 10 `fresh` bool, optional */
        @Nullable public final Boolean fresh;
        /** 11 `id` bytes (32), optional */
        @Nullable public final byte[] id;
        /** 12 `waits` bool, optional */
        @Nullable public final Boolean waits;
        /** 13 `handed_to` text, optional */
        @Nullable public final String handedTo;
        /** 14 `name` text, optional */
        @Nullable public final String name;

        GroupChange(@Nullable Long at, @Nullable String by, @Nullable byte[] group, @NotNull List<Records.RoleChange> roles, @Nullable Long seen, @NotNull List<String> takenOut, @Nullable String device, @Nullable byte[] to, @Nullable Boolean lost, @Nullable Boolean fresh, @Nullable byte[] id, @Nullable Boolean waits, @Nullable String handedTo, @Nullable String name) {
            super(Descs.R_GROUP_CHANGE);
            this.at = at;
            this.by = by;
            this.group = group;
            this.roles = roles;
            this.seen = seen;
            this.takenOut = takenOut;
            this.device = device;
            this.to = to;
            this.lost = lost;
            this.fresh = fresh;
            this.id = id;
            this.waits = waits;
            this.handedTo = handedTo;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {at, by, group, roles, seen, takenOut, device, to, lost, fresh, id, waits, handedTo, name};
        }
    }

    /** *group reach* */
    public static final class GroupReach extends Typed {
        // 3 `public` bool: no longer used, never sent, passed over when read
        // 10 `named` [text]: no longer used, never sent, passed over when read
        /** 1 `added` [text] */
        @NotNull public final List<String> added;
        /** 2 `ask` bool */
        public final boolean ask;
        /** 4 `said_no` bool */
        public final boolean saidNo;
        /** 5 `set` bool */
        public final boolean set;
        /** 6 `shared` bool */
        public final boolean shared;
        /** 7 `waiting` bool */
        public final boolean waiting;
        /** 8 `what` [text] */
        @NotNull public final List<String> what;
        /** 9 `who` [text] */
        @NotNull public final List<String> who;

        GroupReach(@NotNull List<String> added, boolean ask, boolean saidNo, boolean set, boolean shared, boolean waiting, @NotNull List<String> what, @NotNull List<String> who) {
            super(Descs.R_GROUP_REACH);
            this.added = added;
            this.ask = ask;
            this.saidNo = saidNo;
            this.set = set;
            this.shared = shared;
            this.waiting = waiting;
            this.what = what;
            this.who = who;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {added, ask, saidNo, set, shared, waiting, what, who};
        }
    }

    /** *group shown* */
    public static final class GroupShown extends Typed {
        /** 1 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `what` [text] */
        @NotNull public final List<String> what;

        GroupShown(@NotNull byte[] group, @NotNull String name, @NotNull List<String> what) {
            super(Descs.R_GROUP_SHOWN);
            this.group = group;
            this.name = name;
            this.what = what;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, name, what};
        }
    }

    /** *guarded* */
    public static final class Guarded extends Typed {
        /** 1 `account_copy` bool */
        public final boolean accountCopy;
        /** 2 `changes` [*guardian change*] */
        @NotNull public final List<Records.GuardianChange> changes;
        /** 3 `delay` uint */
        public final long delay;
        /** 4 `delay_text` text */
        @NotNull public final String delayText;
        /** 5 `guardians` uint */
        public final long guardians;
        /** 6 `helpers` uint */
        public final long helpers;
        /** 7 `id` bytes (32) */
        @NotNull public final byte[] id;
        /** 8 `name` text */
        @NotNull public final String name;
        /** 9 `never` [text] */
        @NotNull public final List<String> never;
        /** 10 `persona` bytes (32) */
        @NotNull public final byte[] persona;
        /** 11 `persona_at` text, optional */
        @Nullable public final String personaAt;
        /** 12 `recoveries` [*recovery*] */
        @NotNull public final List<Records.Recovery> recoveries;
        /** 13 `threshold` uint */
        public final long threshold;
        /** 14 `waiting` uint */
        public final long waiting;
        /** 15 `warning` text, optional */
        @Nullable public final String warning;
        /** 16 `persona_devices` uint, optional */
        @Nullable public final Long personaDevices;

        Guarded(boolean accountCopy, @NotNull List<Records.GuardianChange> changes, long delay, @NotNull String delayText, long guardians, long helpers, @NotNull byte[] id, @NotNull String name, @NotNull List<String> never, @NotNull byte[] persona, @Nullable String personaAt, @NotNull List<Records.Recovery> recoveries, long threshold, long waiting, @Nullable String warning, @Nullable Long personaDevices) {
            super(Descs.R_GUARDED);
            this.accountCopy = accountCopy;
            this.changes = changes;
            this.delay = delay;
            this.delayText = delayText;
            this.guardians = guardians;
            this.helpers = helpers;
            this.id = id;
            this.name = name;
            this.never = never;
            this.persona = persona;
            this.personaAt = personaAt;
            this.recoveries = recoveries;
            this.threshold = threshold;
            this.waiting = waiting;
            this.warning = warning;
            this.personaDevices = personaDevices;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {accountCopy, changes, delay, delayText, guardians, helpers, id, name, never, persona, personaAt, recoveries, threshold, waiting, warning, personaDevices};
        }
    }

    /** *guardian change* */
    public static final class GuardianChange extends Typed {
        /** 1 `caution` text, optional */
        @Nullable public final String caution;
        /** 2 `confirm_delay` uint */
        public final long confirmDelay;
        /** 3 `confirm_delay_text` text */
        @NotNull public final String confirmDelayText;
        /** 4 `confirm_from_ms` uint, optional */
        @Nullable public final Long confirmFromMs;
        /** 5 `confirmed` uint */
        public final long confirmed;
        /** 6 `confirmed_by_me` bool, optional */
        @Nullable public final Boolean confirmedByMe;
        /** 7 `delay` uint */
        public final long delay;
        /** 8 `delay_text` text */
        @NotNull public final String delayText;
        /** 9 `fingerprint` text */
        @NotNull public final String fingerprint;
        /** 10 `guardians` uint */
        public final long guardians;
        /** 11 `id` bytes */
        @NotNull public final byte[] id;
        /** 12 `in_effect` bool, optional */
        @Nullable public final Boolean inEffect;
        /** 13 `names` [text], optional */
        @Nullable public final List<String> names;
        /** 14 `needed` uint, optional */
        @Nullable public final Long needed;
        /** 15 `never` bool, optional */
        @Nullable public final Boolean never;
        /** 16 `objected` bool */
        public final boolean objected;
        /** 17 `threshold` uint */
        public final long threshold;
        /** 18 `waits_until_ms` uint, optional */
        @Nullable public final Long waitsUntilMs;
        /** 19 `device` text, optional */
        @Nullable public final String device;

        GuardianChange(@Nullable String caution, long confirmDelay, @NotNull String confirmDelayText, @Nullable Long confirmFromMs, long confirmed, @Nullable Boolean confirmedByMe, long delay, @NotNull String delayText, @NotNull String fingerprint, long guardians, @NotNull byte[] id, @Nullable Boolean inEffect, @Nullable List<String> names, @Nullable Long needed, @Nullable Boolean never, boolean objected, long threshold, @Nullable Long waitsUntilMs, @Nullable String device) {
            super(Descs.R_GUARDIAN_CHANGE);
            this.caution = caution;
            this.confirmDelay = confirmDelay;
            this.confirmDelayText = confirmDelayText;
            this.confirmFromMs = confirmFromMs;
            this.confirmed = confirmed;
            this.confirmedByMe = confirmedByMe;
            this.delay = delay;
            this.delayText = delayText;
            this.fingerprint = fingerprint;
            this.guardians = guardians;
            this.id = id;
            this.inEffect = inEffect;
            this.names = names;
            this.needed = needed;
            this.never = never;
            this.objected = objected;
            this.threshold = threshold;
            this.waitsUntilMs = waitsUntilMs;
            this.device = device;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {caution, confirmDelay, confirmDelayText, confirmFromMs, confirmed, confirmedByMe, delay, delayText, fingerprint, guardians, id, inEffect, names, needed, never, objected, threshold, waitsUntilMs, device};
        }
    }

    /** *holder* */
    public static final class Holder extends Typed {
        /** 1 `checking` bool */
        public final boolean checking;
        /** 2 `counted` bool */
        public final boolean counted;
        /** 3 `key` bytes (8) */
        @NotNull public final byte[] key;
        /** 4 `last_check` uint, optional */
        @Nullable public final Long lastCheck;
        /** 5 `last_fail` uint, optional */
        @Nullable public final Long lastFail;
        /** 6 `last_pass` uint, optional */
        @Nullable public final Long lastPass;
        /** 7 `missed` uint */
        public final long missed;
        /** 8 `name` text */
        @NotNull public final String name;
        /** 9 `online` bool */
        public final boolean online;
        /** 10 `reason` text, optional */
        @Nullable public final String reason;
        /** 11 `state` text */
        @NotNull public final String state;
        /** 12 `this` bool */
        public final boolean this_;

        Holder(boolean checking, boolean counted, @NotNull byte[] key, @Nullable Long lastCheck, @Nullable Long lastFail, @Nullable Long lastPass, long missed, @NotNull String name, boolean online, @Nullable String reason, @NotNull String state, boolean this_) {
            super(Descs.R_HOLDER);
            this.checking = checking;
            this.counted = counted;
            this.key = key;
            this.lastCheck = lastCheck;
            this.lastFail = lastFail;
            this.lastPass = lastPass;
            this.missed = missed;
            this.name = name;
            this.online = online;
            this.reason = reason;
            this.state = state;
            this.this_ = this_;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {checking, counted, key, lastCheck, lastFail, lastPass, missed, name, online, reason, state, this_};
        }
    }

    /** *host* */
    public static final class Host extends Typed {
        // 2 `key` text: no longer used, never sent, passed over when read
        /** 1 `addresses` [text] */
        @NotNull public final List<String> addresses;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `key` bytes (32) */
        @NotNull public final byte[] key;
        /** 5 `who` bytes (32), optional */
        @Nullable public final byte[] who;

        Host(@NotNull List<String> addresses, @NotNull String name, @NotNull byte[] key, @Nullable byte[] who) {
            super(Descs.R_HOST);
            this.addresses = addresses;
            this.name = name;
            this.key = key;
            this.who = who;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addresses, name, key, who};
        }
    }

    /** *hostable* */
    public static final class Hostable extends Typed {
        /** 1 `name` text */
        @NotNull public final String name;
        /** 2 `outside` bool */
        public final boolean outside;
        /** 3 `sees` text */
        @NotNull public final String sees;
        /** 4 `services` [text] */
        @NotNull public final List<String> services;

        Hostable(@NotNull String name, boolean outside, @NotNull String sees, @NotNull List<String> services) {
            super(Descs.R_HOSTABLE);
            this.name = name;
            this.outside = outside;
            this.sees = sees;
            this.services = services;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, outside, sees, services};
        }
    }

    /** *hosting* */
    public static final class Hosting extends Typed {
        /** 1 `accepted` bool */
        public final boolean accepted;
        /** 2 `devices` [text] */
        @NotNull public final List<String> devices;
        /** 3 `ended` bool */
        public final boolean ended;
        /** 4 `envelopes` uint, optional */
        @Nullable public final Long envelopes;
        /** 5 `mine` bool */
        public final boolean mine;
        /** 6 `name` text */
        @NotNull public final String name;
        /** 7 `relay_bytes` uint, optional */
        @Nullable public final Long relayBytes;
        /** 8 `sees` text */
        @NotNull public final String sees;
        /** 9 `waiting` uint, optional */
        @Nullable public final Long waiting;
        /** 10 `who` bytes (32) */
        @NotNull public final byte[] who;
        /** 11 `serving` [*hostable*] */
        @NotNull public final List<Records.Hostable> serving;
        /** 12 `offered_at` uint, optional */
        @Nullable public final Long offeredAt;
        /** 13 `after` bytes (16), optional */
        @Nullable public final byte[] after;
        /** 14 `accepted_at` uint, optional */
        @Nullable public final Long acceptedAt;
        /** 15 `ended_at` uint, optional */
        @Nullable public final Long endedAt;
        /** 16 `ended_by` bytes (32), optional */
        @Nullable public final byte[] endedBy;
        /** 17 `declined` bool */
        public final boolean declined;

        Hosting(boolean accepted, @NotNull List<String> devices, boolean ended, @Nullable Long envelopes, boolean mine, @NotNull String name, @Nullable Long relayBytes, @NotNull String sees, @Nullable Long waiting, @NotNull byte[] who, @NotNull List<Records.Hostable> serving, @Nullable Long offeredAt, @Nullable byte[] after, @Nullable Long acceptedAt, @Nullable Long endedAt, @Nullable byte[] endedBy, boolean declined) {
            super(Descs.R_HOSTING);
            this.accepted = accepted;
            this.devices = devices;
            this.ended = ended;
            this.envelopes = envelopes;
            this.mine = mine;
            this.name = name;
            this.relayBytes = relayBytes;
            this.sees = sees;
            this.waiting = waiting;
            this.who = who;
            this.serving = serving;
            this.offeredAt = offeredAt;
            this.after = after;
            this.acceptedAt = acceptedAt;
            this.endedAt = endedAt;
            this.endedBy = endedBy;
            this.declined = declined;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {accepted, devices, ended, envelopes, mine, name, relayBytes, sees, waiting, who, serving, offeredAt, after, acceptedAt, endedAt, endedBy, declined};
        }
    }

    /** *identity* */
    public static final class Identity extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `contested` bool */
        public final boolean contested;
        /** 3 `encryption_key` *encryption key*, optional */
        @Nullable public final Records.EncryptionKey encryptionKey;
        /** 4 `encryption_keys_held` uint */
        public final long encryptionKeysHeld;
        /** 5 `entries` uint */
        public final long entries;
        /** 6 `frozen` bool */
        public final boolean frozen;
        /** 7 `heads` [bytes (32)] */
        @NotNull public final List<byte[]> heads;
        /** 8 `id` bytes (32) */
        @NotNull public final byte[] id;
        /** 9 `keys` [*key*] */
        @NotNull public final List<Records.Key> keys;
        /** 10 `recovery_policies` uint */
        public final long recoveryPolicies;
        /** 11 `removed` [bytes (32)] */
        @NotNull public final List<byte[]> removed;

        Identity(long bytes, boolean contested, @Nullable Records.EncryptionKey encryptionKey, long encryptionKeysHeld, long entries, boolean frozen, @NotNull List<byte[]> heads, @NotNull byte[] id, @NotNull List<Records.Key> keys, long recoveryPolicies, @NotNull List<byte[]> removed) {
            super(Descs.R_IDENTITY);
            this.bytes = bytes;
            this.contested = contested;
            this.encryptionKey = encryptionKey;
            this.encryptionKeysHeld = encryptionKeysHeld;
            this.entries = entries;
            this.frozen = frozen;
            this.heads = heads;
            this.id = id;
            this.keys = keys;
            this.recoveryPolicies = recoveryPolicies;
            this.removed = removed;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, contested, encryptionKey, encryptionKeysHeld, entries, frozen, heads, id, keys, recoveryPolicies, removed};
        }
    }

    /** *identity entry* */
    public static final class IdentityEntry extends Typed {
        /** 1 `body` uint */
        public final long body;
        /** 2 `bytes` uint */
        public final long bytes;
        /** 3 `header` *value* */
        @NotNull public final Records.Value header;
        /** 4 `id` bytes (32) */
        @NotNull public final byte[] id;
        /** 5 `in_effect` bool */
        public final boolean inEffect;
        /** 6 `ops` [*op*] */
        @NotNull public final List<Records.Op> ops;
        /** 7 `parents` [bytes (32)] */
        @NotNull public final List<byte[]> parents;
        /** 8 `signatures` uint */
        public final long signatures;
        /** 9 `signer` bytes (32) */
        @NotNull public final byte[] signer;
        /** 10 `signer_power` text, optional */
        @Nullable public final String signerPower;
        /** 11 `valid` bool */
        public final boolean valid;

        IdentityEntry(long body, long bytes, @NotNull Records.Value header, @NotNull byte[] id, boolean inEffect, @NotNull List<Records.Op> ops, @NotNull List<byte[]> parents, long signatures, @NotNull byte[] signer, @Nullable String signerPower, boolean valid) {
            super(Descs.R_IDENTITY_ENTRY);
            this.body = body;
            this.bytes = bytes;
            this.header = header;
            this.id = id;
            this.inEffect = inEffect;
            this.ops = ops;
            this.parents = parents;
            this.signatures = signatures;
            this.signer = signer;
            this.signerPower = signerPower;
            this.valid = valid;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {body, bytes, header, id, inEffect, ops, parents, signatures, signer, signerPower, valid};
        }
    }

    /** *inspection* */
    public static final class Inspection extends Typed {
        /** 1 `on` bool */
        public final boolean on;
        /** 2 `until` uint, optional */
        @Nullable public final Long until;

        Inspection(boolean on, @Nullable Long until) {
            super(Descs.R_INSPECTION);
            this.on = on;
            this.until = until;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {on, until};
        }
    }

    /** *introduction* */
    public static final class Introduction extends Typed {
        /** 1 `from` text */
        @NotNull public final String from;
        /** 2 `group` text, optional */
        @Nullable public final String group;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `kind` text, one of `meet`, `introduced` */
        @NotNull public final String kind;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `note` text, optional */
        @Nullable public final String note;
        /** 7 `self_given` text, optional */
        @Nullable public final String selfGiven;
        /** 8 `same_name` [*same name*], optional */
        @Nullable public final List<Records.SameName> sameName;
        /** 9 `contact` bool, optional */
        @Nullable public final Boolean contact;
        /** 10 `contact_name` text, optional */
        @Nullable public final String contactName;
        /** 11 `contact_own` bool, optional */
        @Nullable public final Boolean contactOwn;
        /** `kind` "meet". */
        public static final String KIND_MEET = "meet";
        /** `kind` "introduced". */
        public static final String KIND_INTRODUCED = "introduced";

        Introduction(@NotNull String from, @Nullable String group, @NotNull byte[] id, @NotNull String kind, @NotNull String name, @Nullable String note, @Nullable String selfGiven, @Nullable List<Records.SameName> sameName, @Nullable Boolean contact, @Nullable String contactName, @Nullable Boolean contactOwn) {
            super(Descs.R_INTRODUCTION);
            this.from = from;
            this.group = group;
            this.id = id;
            this.kind = kind;
            this.name = name;
            this.note = note;
            this.selfGiven = selfGiven;
            this.sameName = sameName;
            this.contact = contact;
            this.contactName = contactName;
            this.contactOwn = contactOwn;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, group, id, kind, name, note, selfGiven, sameName, contact, contactName, contactOwn};
        }
    }

    /** *introduction request* */
    public static final class IntroductionRequest extends Typed {
        /** 1 `from` text */
        @NotNull public final String from;
        /** 2 `group` text, optional */
        @Nullable public final String group;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `asked_for` text */
        @NotNull public final String askedFor;
        /** 5 `identity` bytes (8) */
        @NotNull public final byte[] identity;
        /** 6 `name` text */
        @NotNull public final String name;
        /** 7 `own` bool */
        public final boolean own;
        /** 8 `contact` bool */
        public final boolean contact;
        /** 9 `note` text, optional */
        @Nullable public final String note;
        /** 10 `same_name` [*same name*], optional */
        @Nullable public final List<Records.SameName> sameName;
        /** 11 `introduced` bool, optional */
        @Nullable public final Boolean introduced;
        /** 12 `refused` bool, optional */
        @Nullable public final Boolean refused;

        IntroductionRequest(@NotNull String from, @Nullable String group, @NotNull byte[] id, @NotNull String askedFor, @NotNull byte[] identity, @NotNull String name, boolean own, boolean contact, @Nullable String note, @Nullable List<Records.SameName> sameName, @Nullable Boolean introduced, @Nullable Boolean refused) {
            super(Descs.R_INTRODUCTION_REQUEST);
            this.from = from;
            this.group = group;
            this.id = id;
            this.askedFor = askedFor;
            this.identity = identity;
            this.name = name;
            this.own = own;
            this.contact = contact;
            this.note = note;
            this.sameName = sameName;
            this.introduced = introduced;
            this.refused = refused;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, group, id, askedFor, identity, name, own, contact, note, sameName, introduced, refused};
        }
    }

    /** *invitation* */
    public static final class Invitation extends Typed {
        /** 1 `cancelled` bool */
        public final boolean cancelled;
        /** 2 `expired` bool */
        public final boolean expired;
        /** 3 `hosts_only` bool */
        public final boolean hostsOnly;
        /** 4 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 5 `made` uint, optional */
        @Nullable public final Long made;
        /** 6 `name` text, optional */
        @Nullable public final String name;
        /** 7 `outstanding` bool */
        public final boolean outstanding;
        /** 8 `used` uint */
        public final long used;
        /** 9 `uses` uint */
        public final long uses;
        /** 10 `meant_for` text, optional */
        @Nullable public final String meantFor;

        Invitation(boolean cancelled, boolean expired, boolean hostsOnly, @NotNull byte[] id, @Nullable Long made, @Nullable String name, boolean outstanding, long used, long uses, @Nullable String meantFor) {
            super(Descs.R_INVITATION);
            this.cancelled = cancelled;
            this.expired = expired;
            this.hostsOnly = hostsOnly;
            this.id = id;
            this.made = made;
            this.name = name;
            this.outstanding = outstanding;
            this.used = used;
            this.uses = uses;
            this.meantFor = meantFor;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {cancelled, expired, hostsOnly, id, made, name, outstanding, used, uses, meantFor};
        }
    }

    /** *keeper* */
    public static final class Keeper extends Typed {
        /** 1 `key` bytes (8) */
        @NotNull public final byte[] key;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `this` bool */
        public final boolean this_;
        /** 4 `online` bool */
        public final boolean online;
        /** 5 `files` uint */
        public final long files;
        /** 6 `last_heard` uint, optional */
        @Nullable public final Long lastHeard;
        /** 7 `last_pass` uint, optional */
        @Nullable public final Long lastPass;
        /** 8 `last_fail` uint, optional */
        @Nullable public final Long lastFail;
        /** 9 `reason` text, optional */
        @Nullable public final String reason;
        /** 10 `contact` bytes (32), optional */
        @Nullable public final byte[] contact;

        Keeper(@NotNull byte[] key, @NotNull String name, boolean this_, boolean online, long files, @Nullable Long lastHeard, @Nullable Long lastPass, @Nullable Long lastFail, @Nullable String reason, @Nullable byte[] contact) {
            super(Descs.R_KEEPER);
            this.key = key;
            this.name = name;
            this.this_ = this_;
            this.online = online;
            this.files = files;
            this.lastHeard = lastHeard;
            this.lastPass = lastPass;
            this.lastFail = lastFail;
            this.reason = reason;
            this.contact = contact;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {key, name, this_, online, files, lastHeard, lastPass, lastFail, reason, contact};
        }
    }

    /** *kept change* */
    public static final class KeptChange extends Typed {
        /** 1 `at` uint, optional */
        @Nullable public final Long at;
        /** 2 `by` text */
        @NotNull public final String by;
        /** 3 `can_undo` bool */
        public final boolean canUndo;
        /** 4 `device` text, optional */
        @Nullable public final String device;
        /** 5 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 6 `handed_to` text, optional */
        @Nullable public final String handedTo;
        /** 7 `name` text */
        @NotNull public final String name;
        /** 8 `roles` [*role change*] */
        @NotNull public final List<Records.RoleChange> roles;
        /** 9 `taken_out` [text] */
        @NotNull public final List<String> takenOut;
        /** 10 `to` bytes (32) */
        @NotNull public final byte[] to;
        /** 11 `undo` text */
        @NotNull public final String undo;
        /** 12 `undone` bytes (32), optional */
        @Nullable public final byte[] undone;

        KeptChange(@Nullable Long at, @NotNull String by, boolean canUndo, @Nullable String device, @NotNull byte[] group, @Nullable String handedTo, @NotNull String name, @NotNull List<Records.RoleChange> roles, @NotNull List<String> takenOut, @NotNull byte[] to, @NotNull String undo, @Nullable byte[] undone) {
            super(Descs.R_KEPT_CHANGE);
            this.at = at;
            this.by = by;
            this.canUndo = canUndo;
            this.device = device;
            this.group = group;
            this.handedTo = handedTo;
            this.name = name;
            this.roles = roles;
            this.takenOut = takenOut;
            this.to = to;
            this.undo = undo;
            this.undone = undone;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {at, by, canUndo, device, group, handedTo, name, roles, takenOut, to, undo, undone};
        }
    }

    /** *kept member* */
    public static final class KeptMember extends Typed {
        /** 1 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `who` bytes (32) */
        @NotNull public final byte[] who;
        /** 4 `member` text */
        @NotNull public final String member;
        /** 5 `role` text, one of `owner`, `admin`, `member`, `reader` */
        @NotNull public final String role;
        /** 6 `mine` bool */
        public final boolean mine;
        /** 7 `owner` text, optional */
        @Nullable public final String owner;
        /** 8 `device` text, optional */
        @Nullable public final String device;
        /** `role` "owner". */
        public static final String ROLE_OWNER = "owner";
        /** `role` "admin". */
        public static final String ROLE_ADMIN = "admin";
        /** `role` "member". */
        public static final String ROLE_MEMBER = "member";
        /** `role` "reader". */
        public static final String ROLE_READER = "reader";

        KeptMember(@NotNull byte[] space, @NotNull String name, @NotNull byte[] who, @NotNull String member, @NotNull String role, boolean mine, @Nullable String owner, @Nullable String device) {
            super(Descs.R_KEPT_MEMBER);
            this.space = space;
            this.name = name;
            this.who = who;
            this.member = member;
            this.role = role;
            this.mine = mine;
            this.owner = owner;
            this.device = device;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space, name, who, member, role, mine, owner, device};
        }
    }

    /** *kept member seen* */
    public static final class KeptMemberSeen extends Typed {
        /** 1 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 2 `who` bytes (32) */
        @NotNull public final byte[] who;

        public KeptMemberSeen(@NotNull byte[] space, @NotNull byte[] who) {
            super(Descs.R_KEPT_MEMBER_SEEN);
            this.space = space;
            this.who = who;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space, who};
        }
    }

    /** *key* */
    public static final class Key extends Typed {
        /** 1 `added_in` bytes (32) */
        @NotNull public final byte[] addedIn;
        /** 2 `key` bytes (32) */
        @NotNull public final byte[] key;
        /** 3 `link_key` *link key*, optional */
        @Nullable public final Records.LinkKey linkKey;
        /** 4 `name` text, optional */
        @Nullable public final String name;
        /** 5 `power` text */
        @NotNull public final String power;
        /** 6 `recovery_key` uint, optional */
        @Nullable public final Long recoveryKey;
        /** 7 `this_device` bool */
        public final boolean thisDevice;

        Key(@NotNull byte[] addedIn, @NotNull byte[] key, @Nullable Records.LinkKey linkKey, @Nullable String name, @NotNull String power, @Nullable Long recoveryKey, boolean thisDevice) {
            super(Descs.R_KEY);
            this.addedIn = addedIn;
            this.key = key;
            this.linkKey = linkKey;
            this.name = name;
            this.power = power;
            this.recoveryKey = recoveryKey;
            this.thisDevice = thisDevice;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addedIn, key, linkKey, name, power, recoveryKey, thisDevice};
        }
    }

    /** *kind count* */
    public static final class KindCount extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `conflicts` uint */
        public final long conflicts;
        /** 3 `deleted` uint */
        public final long deleted;
        /** 4 `kind` kind */
        @NotNull public final Kind kind;
        /** 5 `nodes` uint */
        public final long nodes;

        KindCount(long bytes, long conflicts, long deleted, @NotNull Kind kind, long nodes) {
            super(Descs.R_KIND_COUNT);
            this.bytes = bytes;
            this.conflicts = conflicts;
            this.deleted = deleted;
            this.kind = kind;
            this.nodes = nodes;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, conflicts, deleted, kind, nodes};
        }
    }

    /** *known path* */
    public static final class KnownPath extends Typed {
        /** 1 `addr` text */
        @NotNull public final String addr;
        /** 2 `checking` bool */
        public final boolean checking;
        /** 3 `confirmed_s_ago` uint, optional */
        @Nullable public final Long confirmedSAgo;
        /** 4 `misses` uint */
        public final long misses;
        /** 5 `next_check_s` uint */
        public final long nextCheckS;
        /** 6 `probes` uint */
        public final long probes;
        /** 7 `wait_s` uint */
        public final long waitS;

        KnownPath(@NotNull String addr, boolean checking, @Nullable Long confirmedSAgo, long misses, long nextCheckS, long probes, long waitS) {
            super(Descs.R_KNOWN_PATH);
            this.addr = addr;
            this.checking = checking;
            this.confirmedSAgo = confirmedSAgo;
            this.misses = misses;
            this.nextCheckS = nextCheckS;
            this.probes = probes;
            this.waitS = waitS;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addr, checking, confirmedSAgo, misses, nextCheckS, probes, waitS};
        }
    }

    /** *last message* */
    public static final class LastMessage extends Typed {
        /** 1 `from` text, optional */
        @Nullable public final String from;
        /** 2 `mine` bool */
        public final boolean mine;
        /** 3 `text` text */
        @NotNull public final String text;
        /** 4 `time` uint, optional */
        @Nullable public final Long time;
        /** 5 `author` bytes (8), optional */
        @Nullable public final byte[] author;

        LastMessage(@Nullable String from, boolean mine, @NotNull String text, @Nullable Long time, @Nullable byte[] author) {
            super(Descs.R_LAST_MESSAGE);
            this.from = from;
            this.mine = mine;
            this.text = text;
            this.time = time;
            this.author = author;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, mine, text, time, author};
        }
    }

    /** *leaving* */
    public static final class Leaving extends Typed {
        /** 1 `alone` bool */
        public final boolean alone;
        /** 2 `ended` bool */
        public final boolean ended;
        /** 3 `days` uint, optional */
        @Nullable public final Long days;
        /** 4 `ask` [text], optional */
        @Nullable public final List<String> ask;

        Leaving(boolean alone, boolean ended, @Nullable Long days, @Nullable List<String> ask) {
            super(Descs.R_LEAVING);
            this.alone = alone;
            this.ended = ended;
            this.days = days;
            this.ask = ask;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {alone, ended, days, ask};
        }
    }

    /** *link key* */
    public static final class LinkKey extends Typed {
        /** 1 `len` uint */
        public final long len;
        /** 2 `x25519` bytes (32) */
        @NotNull public final byte[] x25519;

        LinkKey(long len, @NotNull byte[] x25519) {
            super(Descs.R_LINK_KEY);
            this.len = len;
            this.x25519 = x25519;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {len, x25519};
        }
    }

    /** *locked out* */
    public static final class LockedOut extends Typed {
        /** 1 `epoch` bytes (16) */
        @NotNull public final byte[] epoch;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `since` uint */
        public final long since;
        /** 4 `space` bytes (32) */
        @NotNull public final byte[] space;

        LockedOut(@NotNull byte[] epoch, @NotNull String name, long since, @NotNull byte[] space) {
            super(Descs.R_LOCKED_OUT);
            this.epoch = epoch;
            this.name = name;
            this.since = since;
            this.space = space;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {epoch, name, since, space};
        }
    }

    /** *locked out notice* */
    public static final class LockedOutNotice extends Typed {
        /** 1 `contested` bool */
        public final boolean contested;
        /** 2 `current` bool */
        public final boolean current;
        /** 3 `epoch` bytes (16) */
        @NotNull public final byte[] epoch;
        /** 4 `frozen` bool */
        public final boolean frozen;
        /** 5 `identity` bytes (32) */
        @NotNull public final byte[] identity;
        /** 6 `may_rotate` bool */
        public final boolean mayRotate;
        /** 7 `name` text */
        @NotNull public final String name;
        /** 8 `owner` bool */
        public final boolean owner;
        /** 9 `said_at` uint, optional */
        @Nullable public final Long saidAt;
        /** 10 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 11 `space_name` text */
        @NotNull public final String spaceName;
        /** 12 `started_at` uint, optional */
        @Nullable public final Long startedAt;
        /** 13 `started_by` bytes (32), optional */
        @Nullable public final byte[] startedBy;
        /** 14 `started_by_name` text, optional */
        @Nullable public final String startedByName;
        /** 15 `why_not` text, optional */
        @Nullable public final String whyNot;

        LockedOutNotice(boolean contested, boolean current, @NotNull byte[] epoch, boolean frozen, @NotNull byte[] identity, boolean mayRotate, @NotNull String name, boolean owner, @Nullable Long saidAt, @NotNull byte[] space, @NotNull String spaceName, @Nullable Long startedAt, @Nullable byte[] startedBy, @Nullable String startedByName, @Nullable String whyNot) {
            super(Descs.R_LOCKED_OUT_NOTICE);
            this.contested = contested;
            this.current = current;
            this.epoch = epoch;
            this.frozen = frozen;
            this.identity = identity;
            this.mayRotate = mayRotate;
            this.name = name;
            this.owner = owner;
            this.saidAt = saidAt;
            this.space = space;
            this.spaceName = spaceName;
            this.startedAt = startedAt;
            this.startedBy = startedBy;
            this.startedByName = startedByName;
            this.whyNot = whyNot;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {contested, current, epoch, frozen, identity, mayRotate, name, owner, saidAt, space, spaceName, startedAt, startedBy, startedByName, whyNot};
        }
    }

    /** *lost device* */
    public static final class LostDevice extends Typed {
        /** 1 `key` bytes (8) */
        @NotNull public final byte[] key;
        /** 2 `name` text, optional */
        @Nullable public final String name;
        /** 3 `set_aside` uint, optional */
        @Nullable public final Long setAside;

        LostDevice(@NotNull byte[] key, @Nullable String name, @Nullable Long setAside) {
            super(Descs.R_LOST_DEVICE);
            this.key = key;
            this.name = name;
            this.setAside = setAside;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {key, name, setAside};
        }
    }

    /** *member* */
    public static final class Member extends Typed {
        /** 1 `contact` bool */
        public final boolean contact;
        /** 2 `id` bytes (8) */
        @NotNull public final byte[] id;
        /** 3 `introduce` bool */
        public final boolean introduce;
        /** 4 `left` bool */
        public final boolean left;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `own` bool, optional */
        @Nullable public final Boolean own;
        /** 7 `picture` text, optional */
        @Nullable public final String picture;
        /** 8 `role` text, one of `owner`, `admin`, `member`, `reader`, `taken out` */
        @NotNull public final String role;
        /** 9 `shown` text, optional */
        @Nullable public final String shown;
        /** 10 `suggested` text, optional */
        @Nullable public final String suggested;
        /** 11 `taken_out` bool, optional */
        @Nullable public final Boolean takenOut;
        /** 12 `you` bool */
        public final boolean you;
        /** 13 `reach` text, optional */
        @Nullable public final String reach;
        /** 14 `reaches_you` bool, optional */
        @Nullable public final Boolean reachesYou;
        /** 15 `through` text, optional */
        @Nullable public final String through;
        /** 16 `same_name` [*same name*], optional */
        @Nullable public final List<Records.SameName> sameName;
        /** 17 `untrusted` text, optional */
        @Nullable public final String untrusted;
        /** 18 `public_name` text, optional */
        @Nullable public final String publicName;
        /** 19 `contested` bool, optional */
        @Nullable public final Boolean contested;
        /** 20 `frozen` bool, optional */
        @Nullable public final Boolean frozen;
        /** `role` "owner". */
        public static final String ROLE_OWNER = "owner";
        /** `role` "admin". */
        public static final String ROLE_ADMIN = "admin";
        /** `role` "member". */
        public static final String ROLE_MEMBER = "member";
        /** `role` "reader". */
        public static final String ROLE_READER = "reader";
        /** `role` "taken out". */
        public static final String ROLE_TAKEN_OUT = "taken out";

        Member(boolean contact, @NotNull byte[] id, boolean introduce, boolean left, @NotNull String name, @Nullable Boolean own, @Nullable String picture, @NotNull String role, @Nullable String shown, @Nullable String suggested, @Nullable Boolean takenOut, boolean you, @Nullable String reach, @Nullable Boolean reachesYou, @Nullable String through, @Nullable List<Records.SameName> sameName, @Nullable String untrusted, @Nullable String publicName, @Nullable Boolean contested, @Nullable Boolean frozen) {
            super(Descs.R_MEMBER);
            this.contact = contact;
            this.id = id;
            this.introduce = introduce;
            this.left = left;
            this.name = name;
            this.own = own;
            this.picture = picture;
            this.role = role;
            this.shown = shown;
            this.suggested = suggested;
            this.takenOut = takenOut;
            this.you = you;
            this.reach = reach;
            this.reachesYou = reachesYou;
            this.through = through;
            this.sameName = sameName;
            this.untrusted = untrusted;
            this.publicName = publicName;
            this.contested = contested;
            this.frozen = frozen;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {contact, id, introduce, left, name, own, picture, role, shown, suggested, takenOut, you, reach, reachesYou, through, sameName, untrusted, publicName, contested, frozen};
        }
    }

    /** *members added* */
    public static final class MembersAdded extends Typed {
        /** 1 `members` [text] */
        @NotNull public final List<String> members;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `space` bytes (32) */
        @NotNull public final byte[] space;

        MembersAdded(@NotNull List<String> members, @NotNull String name, @NotNull byte[] space) {
            super(Descs.R_MEMBERS_ADDED);
            this.members = members;
            this.name = name;
            this.space = space;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {members, name, space};
        }
    }

    /** *message* */
    public static final class Message extends Typed {
        /** 1 `attachments` [*attachment*] */
        @NotNull public final List<Records.Attachment> attachments;
        /** 2 `edited` bool */
        public final boolean edited;
        /** 3 `from` text, optional */
        @Nullable public final String from;
        /** 4 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 5 `mine` bool */
        public final boolean mine;
        /** 6 `picture` text, optional */
        @Nullable public final String picture;
        /** 7 `reactions` [*reaction*] */
        @NotNull public final List<Records.Reaction> reactions;
        /** 8 `read_by` uint, optional */
        @Nullable public final Long readBy;
        /** 9 `reply_to` bytes (16), optional */
        @Nullable public final byte[] replyTo;
        /** 10 `state` text, optional, one of `sent`, `waiting`, `read` */
        @Nullable public final String state;
        /** 11 `text` text */
        @NotNull public final String text;
        /** 12 `time` uint, optional */
        @Nullable public final Long time;
        /** 13 `carried` bool, optional */
        @Nullable public final Boolean carried;
        /** 14 `unconfirmed` bool, optional */
        @Nullable public final Boolean unconfirmed;
        /** 15 `not_theirs` bool, optional */
        @Nullable public final Boolean notTheirs;
        /** 16 `author` bytes (8), optional */
        @Nullable public final byte[] author;
        /** 17 `taken_down` bool, optional */
        @Nullable public final Boolean takenDown;
        /** 18 `copy` *message copy*, optional */
        @Nullable public final Records.MessageCopy copy;
        /** `state` "sent". */
        public static final String STATE_SENT = "sent";
        /** `state` "waiting". */
        public static final String STATE_WAITING = "waiting";
        /** `state` "read". */
        public static final String STATE_READ = "read";

        Message(@NotNull List<Records.Attachment> attachments, boolean edited, @Nullable String from, @NotNull byte[] id, boolean mine, @Nullable String picture, @NotNull List<Records.Reaction> reactions, @Nullable Long readBy, @Nullable byte[] replyTo, @Nullable String state, @NotNull String text, @Nullable Long time, @Nullable Boolean carried, @Nullable Boolean unconfirmed, @Nullable Boolean notTheirs, @Nullable byte[] author, @Nullable Boolean takenDown, @Nullable Records.MessageCopy copy) {
            super(Descs.R_MESSAGE);
            this.attachments = attachments;
            this.edited = edited;
            this.from = from;
            this.id = id;
            this.mine = mine;
            this.picture = picture;
            this.reactions = reactions;
            this.readBy = readBy;
            this.replyTo = replyTo;
            this.state = state;
            this.text = text;
            this.time = time;
            this.carried = carried;
            this.unconfirmed = unconfirmed;
            this.notTheirs = notTheirs;
            this.author = author;
            this.takenDown = takenDown;
            this.copy = copy;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {attachments, edited, from, id, mine, picture, reactions, readBy, replyTo, state, text, time, carried, unconfirmed, notTheirs, author, takenDown, copy};
        }
    }

    /** *message copy* */
    public static final class MessageCopy extends Typed {
        /** 1 `called` text */
        @NotNull public final String called;
        /** 2 `holds` text, optional */
        @Nullable public final String holds;
        /** 3 `thing` bool */
        public final boolean thing;
        /** 4 `size` uint */
        public final long size;
        /** 5 `application` bytes (32) */
        @NotNull public final byte[] application;
        /** 6 `kept` *app space*, optional */
        @Nullable public final Records.AppSpace kept;
        /** 7 `spaces` [*app space*], optional */
        @Nullable public final List<Records.AppSpace> spaces;

        MessageCopy(@NotNull String called, @Nullable String holds, boolean thing, long size, @NotNull byte[] application, @Nullable Records.AppSpace kept, @Nullable List<Records.AppSpace> spaces) {
            super(Descs.R_MESSAGE_COPY);
            this.called = called;
            this.holds = holds;
            this.thing = thing;
            this.size = size;
            this.application = application;
            this.kept = kept;
            this.spaces = spaces;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {called, holds, thing, size, application, kept, spaces};
        }
    }

    /** *met* */
    public static final class Met extends Typed {
        /** 1 `by` text, optional */
        @Nullable public final String by;
        /** 2 `group` text, optional */
        @Nullable public final String group;
        /** 3 `how` text */
        @NotNull public final String how;
        /** 4 `via` text, optional */
        @Nullable public final String via;

        Met(@Nullable String by, @Nullable String group, @NotNull String how, @Nullable String via) {
            super(Descs.R_MET);
            this.by = by;
            this.group = group;
            this.how = how;
            this.via = via;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {by, group, how, via};
        }
    }

    /** *nearby* */
    public static final class Nearby extends Typed {
        /** 1 `they_give_secret` bool */
        public final boolean theyGiveSecret;
        /** 2 `you_give_secret` bool */
        public final boolean youGiveSecret;

        Nearby(boolean theyGiveSecret, boolean youGiveSecret) {
            super(Descs.R_NEARBY);
            this.theyGiveSecret = theyGiveSecret;
            this.youGiveSecret = youGiveSecret;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {theyGiveSecret, youGiveSecret};
        }
    }

    /** *network* */
    public static final class Network extends Typed {
        /** 1 `answered` bool, optional */
        @Nullable public final Boolean answered;
        /** 2 `ask` bool */
        public final boolean ask;
        /** 3 `known` bool */
        public final boolean known;
        /** 4 `mine` bool */
        public final boolean mine;
        /** 5 `name` text, optional */
        @Nullable public final String name;
        /** 6 `router` text, optional */
        @Nullable public final String router;
        /** 7 `routers` bool */
        public final boolean routers;

        Network(@Nullable Boolean answered, boolean ask, boolean known, boolean mine, @Nullable String name, @Nullable String router, boolean routers) {
            super(Descs.R_NETWORK);
            this.answered = answered;
            this.ask = ask;
            this.known = known;
            this.mine = mine;
            this.name = name;
            this.router = router;
            this.routers = routers;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {answered, ask, known, mine, name, router, routers};
        }
    }

    /** *no longer needed* */
    public static final class NoLongerNeeded extends Typed {
        /** 1 `at_ms` uint */
        public final long atMs;
        /** 2 `id` bytes (32) */
        @NotNull public final byte[] id;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `text` text */
        @NotNull public final String text;

        NoLongerNeeded(long atMs, @NotNull byte[] id, @NotNull String name, @NotNull String text) {
            super(Descs.R_NO_LONGER_NEEDED);
            this.atMs = atMs;
            this.id = id;
            this.name = name;
            this.text = text;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {atMs, id, name, text};
        }
    }

    /** *node* */
    public static final class Node extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `children` uint */
        public final long children;
        /** 3 `created` uint, optional */
        @Nullable public final Long created;
        /** 4 `created_in` bytes (32) */
        @NotNull public final byte[] createdIn;
        /** 5 `creator` bytes (32) */
        @NotNull public final byte[] creator;
        /** 6 `delete_conflict` bool */
        public final boolean deleteConflict;
        /** 7 `deleted` bool */
        public final boolean deleted;
        /** 8 `fields` [[uint]] */
        @NotNull public final List<List<Long>> fields;
        /** 9 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 10 `kind` kind */
        @NotNull public final Kind kind;
        /** 11 `name` text */
        @NotNull public final String name;
        /** 12 `parent` bytes (16) */
        @NotNull public final byte[] parent;
        /** 13 `position` uint, optional */
        @Nullable public final Long position;

        Node(long bytes, long children, @Nullable Long created, @NotNull byte[] createdIn, @NotNull byte[] creator, boolean deleteConflict, boolean deleted, @NotNull List<List<Long>> fields, @NotNull byte[] id, @NotNull Kind kind, @NotNull String name, @NotNull byte[] parent, @Nullable Long position) {
            super(Descs.R_NODE);
            this.bytes = bytes;
            this.children = children;
            this.created = created;
            this.createdIn = createdIn;
            this.creator = creator;
            this.deleteConflict = deleteConflict;
            this.deleted = deleted;
            this.fields = fields;
            this.id = id;
            this.kind = kind;
            this.name = name;
            this.parent = parent;
            this.position = position;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, children, created, createdIn, creator, deleteConflict, deleted, fields, id, kind, name, parent, position};
        }
    }

    /** *node field* */
    public static final class NodeField extends Typed {
        /** 1 `conflict` bool */
        public final boolean conflict;
        /** 2 `k` uint */
        public final long k;
        /** 3 `values` [*node value*] */
        @NotNull public final List<Records.NodeValue> values;

        NodeField(boolean conflict, long k, @NotNull List<Records.NodeValue> values) {
            super(Descs.R_NODE_FIELD);
            this.conflict = conflict;
            this.k = k;
            this.values = values;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {conflict, k, values};
        }
    }

    /** *node history* */
    public static final class NodeHistory extends Typed {
        /** 1 `accepted` bool */
        public final boolean accepted;
        /** 2 `author` bytes (32) */
        @NotNull public final byte[] author;
        /** 3 `bytes` uint */
        public final long bytes;
        /** 4 `entry` bytes (32) */
        @NotNull public final byte[] entry;
        /** 5 `index` uint */
        public final long index;
        /** 6 `op` uint, optional */
        @Nullable public final Long op;
        /** 7 `time` uint, optional */
        @Nullable public final Long time;
        /** 8 `valid` bool */
        public final boolean valid;

        NodeHistory(boolean accepted, @NotNull byte[] author, long bytes, @NotNull byte[] entry, long index, @Nullable Long op, @Nullable Long time, boolean valid) {
            super(Descs.R_NODE_HISTORY);
            this.accepted = accepted;
            this.author = author;
            this.bytes = bytes;
            this.entry = entry;
            this.index = index;
            this.op = op;
            this.time = time;
            this.valid = valid;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {accepted, author, bytes, entry, index, op, time, valid};
        }
    }

    /** *node value* */
    public static final class NodeValue extends Typed {
        /** 1 `entry` bytes (32) */
        @NotNull public final byte[] entry;
        /** 2 `op` uint */
        public final long op;
        /** 3 `v` *value* */
        @NotNull public final Records.Value v;

        NodeValue(@NotNull byte[] entry, long op, @NotNull Records.Value v) {
            super(Descs.R_NODE_VALUE);
            this.entry = entry;
            this.op = op;
            this.v = v;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {entry, op, v};
        }
    }

    /** *offer* */
    public static final class Offer extends Typed {
        // 5 `public` bool: no longer used, never sent, passed over when read
        /** 1 `from` text */
        @NotNull public final String from;
        /** 2 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 3 `members` uint */
        public final long members;
        /** 4 `name` text */
        @NotNull public final String name;
        /** 6 `reach` *group reach* */
        @NotNull public final Records.GroupReach reach;
        /** 7 `for_call` bool, optional */
        @Nullable public final Boolean forCall;
        /** 8 `last_call` *call ended*, optional */
        @Nullable public final Records.CallEnded lastCall;
        /** 9 `handed_on` text, optional */
        @Nullable public final String handedOn;
        /** 10 `was` bytes (32), optional */
        @Nullable public final byte[] was;

        Offer(@NotNull String from, @NotNull byte[] group, long members, @NotNull String name, @NotNull Records.GroupReach reach, @Nullable Boolean forCall, @Nullable Records.CallEnded lastCall, @Nullable String handedOn, @Nullable byte[] was) {
            super(Descs.R_OFFER);
            this.from = from;
            this.group = group;
            this.members = members;
            this.name = name;
            this.reach = reach;
            this.forCall = forCall;
            this.lastCall = lastCall;
            this.handedOn = handedOn;
            this.was = was;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, group, members, name, reach, forCall, lastCall, handedOn, was};
        }
    }

    /** *old versions* */
    public static final class OldVersions extends Typed {
        /** 1 `at` uint, optional */
        @Nullable public final Long at;
        /** 2 `bytes` uint, optional */
        @Nullable public final Long bytes;
        /** 3 `keep` text */
        @NotNull public final String keep;
        /** 4 `only_here` *only here*, optional */
        @Nullable public final Records.OnlyHere onlyHere;
        /** 5 `unchecked` bool, optional */
        @Nullable public final Boolean unchecked;

        OldVersions(@Nullable Long at, @Nullable Long bytes, @NotNull String keep, @Nullable Records.OnlyHere onlyHere, @Nullable Boolean unchecked) {
            super(Descs.R_OLD_VERSIONS);
            this.at = at;
            this.bytes = bytes;
            this.keep = keep;
            this.onlyHere = onlyHere;
            this.unchecked = unchecked;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {at, bytes, keep, onlyHere, unchecked};
        }
    }

    /** *only here* */
    public static final class OnlyHere extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `files` uint */
        public final long files;

        OnlyHere(long bytes, long files) {
            super(Descs.R_ONLY_HERE);
            this.bytes = bytes;
            this.files = files;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, files};
        }
    }

    /** *op* */
    public static final class Op extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `creates` bytes (16), optional */
        @Nullable public final byte[] creates;
        /** 3 `index` uint, optional */
        @Nullable public final Long index;
        /** 4 `kind` kind, optional */
        @Nullable public final Kind kind;
        /** 5 `op` *value* */
        @NotNull public final Records.Value op;
        /** 6 `reach` bool, optional */
        @Nullable public final Boolean reach;

        Op(long bytes, @Nullable byte[] creates, @Nullable Long index, @Nullable Kind kind, @NotNull Records.Value op, @Nullable Boolean reach) {
            super(Descs.R_OP);
            this.bytes = bytes;
            this.creates = creates;
            this.index = index;
            this.kind = kind;
            this.op = op;
            this.reach = reach;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, creates, index, kind, op, reach};
        }
    }

    /** *other log* */
    public static final class OtherLog extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `entries` uint */
        public final long entries;
        /** 3 `id` bytes (32) */
        @NotNull public final byte[] id;
        /** 4 `name` text, optional */
        @Nullable public final String name;

        OtherLog(long bytes, long entries, @NotNull byte[] id, @Nullable String name) {
            super(Descs.R_OTHER_LOG);
            this.bytes = bytes;
            this.entries = entries;
            this.id = id;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, entries, id, name};
        }
    }

    /** *pair again* */
    public static final class PairAgain extends Typed {
        /** 1 `key` bytes (8) */
        @NotNull public final byte[] key;
        /** 2 `name` text, optional */
        @Nullable public final String name;
        /** 3 `back` bool, optional */
        @Nullable public final Boolean back;

        PairAgain(@NotNull byte[] key, @Nullable String name, @Nullable Boolean back) {
            super(Descs.R_PAIR_AGAIN);
            this.key = key;
            this.name = name;
            this.back = back;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {key, name, back};
        }
    }

    /** *pairing* */
    public static final class Pairing extends Typed {
        /** 1 `admin` text, optional */
        @Nullable public final String admin;
        /** 2 `code` text, optional */
        @Nullable public final String code;
        /** 3 `error` text, optional */
        @Nullable public final String error;
        /** 4 `state` text, one of `showing`, `joining`, `failed` */
        @NotNull public final String state;
        /** 5 `power` text, optional */
        @Nullable public final String power;
        /** 6 `addrs` [text], optional */
        @Nullable public final List<String> addrs;
        /** `state` "showing". */
        public static final String STATE_SHOWING = "showing";
        /** `state` "joining". */
        public static final String STATE_JOINING = "joining";
        /** `state` "failed". */
        public static final String STATE_FAILED = "failed";

        Pairing(@Nullable String admin, @Nullable String code, @Nullable String error, @NotNull String state, @Nullable String power, @Nullable List<String> addrs) {
            super(Descs.R_PAIRING);
            this.admin = admin;
            this.code = code;
            this.error = error;
            this.state = state;
            this.power = power;
            this.addrs = addrs;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {admin, code, error, state, power, addrs};
        }
    }

    /** *past name* */
    public static final class PastName extends Typed {
        // 4 `space` bytes (32): no longer used, never sent, passed over when read
        /** 1 `first_seen` uint */
        public final long firstSeen;
        /** 2 `heard` text, one of `hello`, `invitation`, `journal`, `card` */
        @NotNull public final String heard;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 5 `old_devices` bool, optional */
        @Nullable public final Boolean oldDevices;
        /** `heard` "hello". */
        public static final String HEARD_HELLO = "hello";
        /** `heard` "invitation". */
        public static final String HEARD_INVITATION = "invitation";
        /** `heard` "journal". */
        public static final String HEARD_JOURNAL = "journal";
        /** `heard` "card". */
        public static final String HEARD_CARD = "card";

        PastName(long firstSeen, @NotNull String heard, @NotNull String name, @Nullable Boolean oldDevices) {
            super(Descs.R_PAST_NAME);
            this.firstSeen = firstSeen;
            this.heard = heard;
            this.name = name;
            this.oldDevices = oldDevices;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {firstSeen, heard, name, oldDevices};
        }
    }

    /** *peer* */
    public static final class Peer extends Typed {
        /** 1 `addr` text */
        @NotNull public final String addr;
        /** 2 `device` text, optional */
        @Nullable public final String device;

        Peer(@NotNull String addr, @Nullable String device) {
            super(Descs.R_PEER);
            this.addr = addr;
            this.device = device;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addr, device};
        }
    }

    /** *place* */
    public static final class Place extends Typed {
        /** 1 `kind` text, one of `mine`, `category`, `shared` */
        @NotNull public final String kind;
        /** 2 `name` text, optional */
        @Nullable public final String name;
        /** 3 `who` bytes (8), optional */
        @Nullable public final byte[] who;
        /** 4 `group` bytes (32), optional */
        @Nullable public final byte[] group;
        /** `kind` "mine". */
        public static final String KIND_MINE = "mine";
        /** `kind` "category". */
        public static final String KIND_CATEGORY = "category";
        /** `kind` "shared". */
        public static final String KIND_SHARED = "shared";

        Place(@NotNull String kind, @Nullable String name, @Nullable byte[] who, @Nullable byte[] group) {
            super(Descs.R_PLACE);
            this.kind = kind;
            this.name = name;
            this.who = who;
            this.group = group;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {kind, name, who, group};
        }
    }

    /** *policy* */
    public static final class Policy extends Typed {
        // 1 `history_shared` bool: no longer used, never sent, passed over when read
        // 2 `public` bool: no longer used, never sent, passed over when read
        // 3 `rotate_after` uint: no longer used, never sent, passed over when read

        Policy() {
            super(Descs.R_POLICY);
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {};
        }
    }

    /** *progress* */
    public static final class Progress extends Typed {
        /** 1 `bytes_fetched` uint */
        public final long bytesFetched;
        /** 2 `bytes_pending` uint */
        public final long bytesPending;
        /** 3 `bytes_wanted` uint */
        public final long bytesWanted;
        /** 4 `files_pending` uint */
        public final long filesPending;
        /** 5 `last_error` text, optional */
        @Nullable public final String lastError;
        /** 6 `rate` uint */
        public final long rate;

        Progress(long bytesFetched, long bytesPending, long bytesWanted, long filesPending, @Nullable String lastError, long rate) {
            super(Descs.R_PROGRESS);
            this.bytesFetched = bytesFetched;
            this.bytesPending = bytesPending;
            this.bytesWanted = bytesWanted;
            this.filesPending = filesPending;
            this.lastError = lastError;
            this.rate = rate;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytesFetched, bytesPending, bytesWanted, filesPending, lastError, rate};
        }
    }

    /** *reach node* */
    public static final class ReachNode extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `fields` [*node field*] */
        @NotNull public final List<Records.NodeField> fields;
        /** 3 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 4 `identity` bytes (32), optional */
        @Nullable public final byte[] identity;

        ReachNode(long bytes, @NotNull List<Records.NodeField> fields, @NotNull byte[] id, @Nullable byte[] identity) {
            super(Descs.R_REACH_NODE);
            this.bytes = bytes;
            this.fields = fields;
            this.id = id;
            this.identity = identity;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, fields, id, identity};
        }
    }

    /** *reach seen* */
    public static final class ReachSeen extends Typed {
        /** 1 `device` bytes (8), optional */
        @Nullable public final byte[] device;
        /** 2 `endpoints` [*endpoint*] */
        @NotNull public final List<Records.Endpoint> endpoints;
        /** 3 `host` bytes (8) */
        @NotNull public final byte[] host;
        /** 4 `session` bool */
        public final boolean session;
        /** 5 `this_device` bool */
        public final boolean thisDevice;

        ReachSeen(@Nullable byte[] device, @NotNull List<Records.Endpoint> endpoints, @NotNull byte[] host, boolean session, boolean thisDevice) {
            super(Descs.R_REACH_SEEN);
            this.device = device;
            this.endpoints = endpoints;
            this.host = host;
            this.session = session;
            this.thisDevice = thisDevice;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {device, endpoints, host, session, thisDevice};
        }
    }

    /** *reaction* */
    public static final class Reaction extends Typed {
        /** 1 `count` uint */
        public final long count;
        /** 2 `mine` bool */
        public final boolean mine;
        /** 3 `text` text */
        @NotNull public final String text;

        Reaction(long count, boolean mine, @NotNull String text) {
            super(Descs.R_REACTION);
            this.count = count;
            this.mine = mine;
            this.text = text;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {count, mine, text};
        }
    }

    /** *recovery* */
    public static final class Recovery extends Typed {
        /** 1 `caution` text, optional */
        @Nullable public final String caution;
        /** 2 `confirm_from_ms` uint, optional */
        @Nullable public final Long confirmFromMs;
        /** 3 `confirmed` uint */
        public final long confirmed;
        /** 4 `confirmed_by_me` bool, optional */
        @Nullable public final Boolean confirmedByMe;
        /** 5 `endorsed` uint */
        public final long endorsed;
        /** 6 `endorsed_by_me` bool, optional */
        @Nullable public final Boolean endorsedByMe;
        /** 7 `fingerprint` text */
        @NotNull public final String fingerprint;
        /** 8 `id` bytes (32), optional */
        @Nullable public final byte[] id;
        /** 9 `in_effect` bool */
        public final boolean inEffect;
        /** 10 `keeps_keys` bool, optional */
        @Nullable public final Boolean keepsKeys;
        /** 11 `objected` bool */
        public final boolean objected;
        /** 12 `pending` bool, optional */
        @Nullable public final Boolean pending;

        Recovery(@Nullable String caution, @Nullable Long confirmFromMs, long confirmed, @Nullable Boolean confirmedByMe, long endorsed, @Nullable Boolean endorsedByMe, @NotNull String fingerprint, @Nullable byte[] id, boolean inEffect, @Nullable Boolean keepsKeys, boolean objected, @Nullable Boolean pending) {
            super(Descs.R_RECOVERY);
            this.caution = caution;
            this.confirmFromMs = confirmFromMs;
            this.confirmed = confirmed;
            this.confirmedByMe = confirmedByMe;
            this.endorsed = endorsed;
            this.endorsedByMe = endorsedByMe;
            this.fingerprint = fingerprint;
            this.id = id;
            this.inEffect = inEffect;
            this.keepsKeys = keepsKeys;
            this.objected = objected;
            this.pending = pending;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {caution, confirmFromMs, confirmed, confirmedByMe, endorsed, endorsedByMe, fingerprint, id, inEffect, keepsKeys, objected, pending};
        }
    }

    /** *redial* */
    public static final class Redial extends Typed {
        /** 1 `alone` bool */
        public final boolean alone;
        /** 2 `helps` bool */
        public final boolean helps;
        /** 3 `sparing` *sparing*, optional */
        @Nullable public final Records.Sparing sparing;

        Redial(boolean alone, boolean helps, @Nullable Records.Sparing sparing) {
            super(Descs.R_REDIAL);
            this.alone = alone;
            this.helps = helps;
            this.sparing = sparing;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {alone, helps, sparing};
        }
    }

    /** *refused program* */
    public static final class RefusedProgram extends Typed {
        /** 1 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 2 `program` text */
        @NotNull public final String program;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `application` bytes (32) */
        @NotNull public final byte[] application;
        /** 5 `title` text */
        @NotNull public final String title;
        /** 6 `change` bool */
        public final boolean change;
        /** 7 `spaces` [*app space*] */
        @NotNull public final List<Records.AppSpace> spaces;

        RefusedProgram(@NotNull byte[] id, @NotNull String program, @NotNull String name, @NotNull byte[] application, @NotNull String title, boolean change, @NotNull List<Records.AppSpace> spaces) {
            super(Descs.R_REFUSED_PROGRAM);
            this.id = id;
            this.program = program;
            this.name = name;
            this.application = application;
            this.title = title;
            this.change = change;
            this.spaces = spaces;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, program, name, application, title, change, spaces};
        }
    }

    /** *rejoin* */
    public static final class Rejoin extends Typed {
        /** 1 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 2 `members` uint */
        public final long members;
        /** 3 `name` text */
        @NotNull public final String name;

        Rejoin(@NotNull byte[] group, long members, @NotNull String name) {
            super(Descs.R_REJOIN);
            this.group = group;
            this.members = members;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, members, name};
        }
    }

    /** *relayed for* */
    public static final class RelayedFor extends Typed {
        /** 1 `a` text */
        @NotNull public final String a;
        /** 2 `a_id` bytes (8) */
        @NotNull public final byte[] aId;
        /** 3 `b` text */
        @NotNull public final String b;
        /** 4 `b_id` bytes (8) */
        @NotNull public final byte[] bId;

        RelayedFor(@NotNull String a, @NotNull byte[] aId, @NotNull String b, @NotNull byte[] bId) {
            super(Descs.R_RELAYED_FOR);
            this.a = a;
            this.aId = aId;
            this.b = b;
            this.bId = bId;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {a, aId, b, bId};
        }
    }

    /** *review* */
    public static final class Review extends Typed {
        /** 1 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `group` bool */
        public final boolean group;
        /** 4 `latest` [*message*] */
        @NotNull public final List<Records.Message> latest;
        /** 5 `held` bool */
        public final boolean held;
        /** 6 `who` bytes (8), optional */
        @Nullable public final byte[] who;
        /** 7 `changes` [*group change*], optional */
        @Nullable public final List<Records.GroupChange> changes;

        Review(@NotNull byte[] space, @NotNull String name, boolean group, @NotNull List<Records.Message> latest, boolean held, @Nullable byte[] who, @Nullable List<Records.GroupChange> changes) {
            super(Descs.R_REVIEW);
            this.space = space;
            this.name = name;
            this.group = group;
            this.latest = latest;
            this.held = held;
            this.who = who;
            this.changes = changes;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {space, name, group, latest, held, who, changes};
        }
    }

    /** *role change* */
    public static final class RoleChange extends Typed {
        /** 1 `from` text */
        @NotNull public final String from;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `to` text */
        @NotNull public final String to;

        RoleChange(@NotNull String from, @NotNull String name, @NotNull String to) {
            super(Descs.R_ROLE_CHANGE);
            this.from = from;
            this.name = name;
            this.to = to;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {from, name, to};
        }
    }

    /** *root* */
    public static final class Root extends Typed {
        /** 1 `children` uint */
        public final long children;
        /** 2 `id` bytes (16) */
        @NotNull public final byte[] id;

        Root(long children, @NotNull byte[] id) {
            super(Descs.R_ROOT);
            this.children = children;
            this.id = id;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {children, id};
        }
    }

    /** *router* */
    public static final class Router extends Typed {
        /** 1 `error` text, optional */
        @Nullable public final String error;
        /** 2 `everywhere` bool */
        public final boolean everywhere;
        /** 3 `external` text, optional */
        @Nullable public final String external;
        /** 4 `named` [text] */
        @NotNull public final List<String> named;
        /** 5 `network` *network* */
        @NotNull public final Records.Network network;
        /** 6 `on` bool */
        public final boolean on;
        /** 7 `protocol` text, optional */
        @Nullable public final String protocol;
        /** 8 `seconds_left` uint, optional */
        @Nullable public final Long secondsLeft;
        /** 9 `this_device` bool */
        public final boolean thisDevice;

        Router(@Nullable String error, boolean everywhere, @Nullable String external, @NotNull List<String> named, @NotNull Records.Network network, boolean on, @Nullable String protocol, @Nullable Long secondsLeft, boolean thisDevice) {
            super(Descs.R_ROUTER);
            this.error = error;
            this.everywhere = everywhere;
            this.external = external;
            this.named = named;
            this.network = network;
            this.on = on;
            this.protocol = protocol;
            this.secondsLeft = secondsLeft;
            this.thisDevice = thisDevice;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {error, everywhere, external, named, network, on, protocol, secondsLeft, thisDevice};
        }
    }

    /** *same name* */
    public static final class SameName extends Typed {
        /** 1 `group` bytes (32), optional */
        @Nullable public final byte[] group;
        /** 2 `identity` bytes (8) */
        @NotNull public final byte[] identity;
        /** 3 `introducer` bytes (8), optional */
        @Nullable public final byte[] introducer;
        /** 4 `name` text */
        @NotNull public final String name;
        /** 5 `source` text, one of `petname`, `self-given`, `past-self-given`, `group`, `introducer`, `passed-on`, `public-name`, `asker` */
        @NotNull public final String source;
        /** 6 `asker` bytes (8), optional */
        @Nullable public final byte[] asker;
        /** `source` "petname". */
        public static final String SOURCE_PETNAME = "petname";
        /** `source` "self-given". */
        public static final String SOURCE_SELF_GIVEN = "self-given";
        /** `source` "past-self-given". */
        public static final String SOURCE_PAST_SELF_GIVEN = "past-self-given";
        /** `source` "group". */
        public static final String SOURCE_GROUP = "group";
        /** `source` "introducer". */
        public static final String SOURCE_INTRODUCER = "introducer";
        /** `source` "passed-on". */
        public static final String SOURCE_PASSED_ON = "passed-on";
        /** `source` "public-name". */
        public static final String SOURCE_PUBLIC_NAME = "public-name";
        /** `source` "asker". */
        public static final String SOURCE_ASKER = "asker";

        SameName(@Nullable byte[] group, @NotNull byte[] identity, @Nullable byte[] introducer, @NotNull String name, @NotNull String source, @Nullable byte[] asker) {
            super(Descs.R_SAME_NAME);
            this.group = group;
            this.identity = identity;
            this.introducer = introducer;
            this.name = name;
            this.source = source;
            this.asker = asker;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, identity, introducer, name, source, asker};
        }
    }

    /** *secrets* */
    public static final class Secrets extends Typed {
        /** 1 `key_in` text, optional */
        @Nullable public final String keyIn;
        /** 2 `why` text, optional, one of `chosen`, `starts at boot`, `missing` */
        @Nullable public final String why;
        /** 3 `disk` text, optional, one of `encrypted`, `not encrypted`, `unknown` */
        @Nullable public final String disk;
        /** 4 `why_words` text, optional */
        @Nullable public final String whyWords;
        /** `why` "chosen". */
        public static final String WHY_CHOSEN = "chosen";
        /** `why` "starts at boot". */
        public static final String WHY_STARTS_AT_BOOT = "starts at boot";
        /** `why` "missing". */
        public static final String WHY_MISSING = "missing";
        /** `disk` "encrypted". */
        public static final String DISK_ENCRYPTED = "encrypted";
        /** `disk` "not encrypted". */
        public static final String DISK_NOT_ENCRYPTED = "not encrypted";
        /** `disk` "unknown". */
        public static final String DISK_UNKNOWN = "unknown";

        Secrets(@Nullable String keyIn, @Nullable String why, @Nullable String disk, @Nullable String whyWords) {
            super(Descs.R_SECRETS);
            this.keyIn = keyIn;
            this.why = why;
            this.disk = disk;
            this.whyWords = whyWords;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {keyIn, why, disk, whyWords};
        }
    }

    /** *seen in* */
    public static final class SeenIn extends Typed {
        /** 1 `group` bytes (32) */
        @NotNull public final byte[] group;
        /** 2 `group_name` text */
        @NotNull public final String groupName;
        /** 3 `name` text, optional */
        @Nullable public final String name;

        SeenIn(@NotNull byte[] group, @NotNull String groupName, @Nullable String name) {
            super(Descs.R_SEEN_IN);
            this.group = group;
            this.groupName = groupName;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {group, groupName, name};
        }
    }

    /** *set aside* */
    public static final class SetAside extends Typed {
        /** 1 `entry` bytes (8) */
        @NotNull public final byte[] entry;
        /** 2 `space` bytes (8) */
        @NotNull public final byte[] space;
        /** 3 `time_ms` uint, optional */
        @Nullable public final Long timeMs;

        SetAside(@NotNull byte[] entry, @NotNull byte[] space, @Nullable Long timeMs) {
            super(Descs.R_SET_ASIDE);
            this.entry = entry;
            this.space = space;
            this.timeMs = timeMs;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {entry, space, timeMs};
        }
    }

    /** *shape* */
    public static final class Shape extends Typed {
        /** 1 `here` bool, optional */
        @Nullable public final Boolean here;
        /** 2 `id` bytes (32), optional */
        @Nullable public final byte[] id;
        /** 3 `is` text, one of `blob reference`, `epoch key` */
        @NotNull public final String is;
        /** 4 `levels` uint, optional */
        @Nullable public final Long levels;
        /** 5 `size` uint, optional */
        @Nullable public final Long size;
        /** `is` "blob reference". */
        public static final String IS_BLOB_REFERENCE = "blob reference";
        /** `is` "epoch key". */
        public static final String IS_EPOCH_KEY = "epoch key";

        Shape(@Nullable Boolean here, @Nullable byte[] id, @NotNull String is, @Nullable Long levels, @Nullable Long size) {
            super(Descs.R_SHAPE);
            this.here = here;
            this.id = id;
            this.is = is;
            this.levels = levels;
            this.size = size;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {here, id, is, levels, size};
        }
    }

    /** *signature* */
    public static final class Signature extends Typed {
        // 2 `signature` uint: no longer used, never sent, passed over when read
        /** 1 `key` bytes (32) */
        @NotNull public final byte[] key;
        /** 3 `signature` bytes */
        @NotNull public final byte[] signature;

        Signature(@NotNull byte[] key, @NotNull byte[] signature) {
            super(Descs.R_SIGNATURE);
            this.key = key;
            this.signature = signature;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {key, signature};
        }
    }

    /** *someone* */
    public static final class Someone extends Typed {
        /** 1 `id` bytes (8) */
        @NotNull public final byte[] id;
        /** 2 `name` text */
        @NotNull public final String name;

        Someone(@NotNull byte[] id, @NotNull String name) {
            super(Descs.R_SOMEONE);
            this.id = id;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, name};
        }
    }

    /** *space* */
    public static final class Space extends Typed {
        /** 1 `entries` uint */
        public final long entries;
        /** 2 `id` bytes (8) */
        @NotNull public final byte[] id;
        /** 3 `kind` text, one of `account`, `journal`, `files`, `other`, `arriving` */
        @NotNull public final String kind;
        /** 4 `set_aside` uint */
        public final long setAside;
        /** 5 `valid` uint */
        public final long valid;
        /** 6 `locked_out` bytes (16), optional */
        @Nullable public final byte[] lockedOut;
        /** 7 `locked_out_since` uint, optional */
        @Nullable public final Long lockedOutSince;
        /** 8 `name` text, optional */
        @Nullable public final String name;
        /** 9 `held` uint, optional */
        @Nullable public final Long held;
        /** 10 `succeed_without` [text], optional */
        @Nullable public final List<String> succeedWithout;
        /** `kind` "account". */
        public static final String KIND_ACCOUNT = "account";
        /** `kind` "journal". */
        public static final String KIND_JOURNAL = "journal";
        /** `kind` "files". */
        public static final String KIND_FILES = "files";
        /** `kind` "other". */
        public static final String KIND_OTHER = "other";
        /** `kind` "arriving". */
        public static final String KIND_ARRIVING = "arriving";

        Space(long entries, @NotNull byte[] id, @NotNull String kind, long setAside, long valid, @Nullable byte[] lockedOut, @Nullable Long lockedOutSince, @Nullable String name, @Nullable Long held, @Nullable List<String> succeedWithout) {
            super(Descs.R_SPACE);
            this.entries = entries;
            this.id = id;
            this.kind = kind;
            this.setAside = setAside;
            this.valid = valid;
            this.lockedOut = lockedOut;
            this.lockedOutSince = lockedOutSince;
            this.name = name;
            this.held = held;
            this.succeedWithout = succeedWithout;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {entries, id, kind, setAside, valid, lockedOut, lockedOutSince, name, held, succeedWithout};
        }
    }

    /** *space held* */
    public static final class SpaceHeld extends Typed {
        /** 1 `account` bool */
        public final boolean account;
        /** 2 `bytes` uint */
        public final long bytes;
        /** 3 `entries` uint, optional */
        @Nullable public final Long entries;
        /** 4 `epochs` uint, optional */
        @Nullable public final Long epochs;
        /** 5 `files` bool */
        public final boolean files;
        /** 6 `id` bytes (32) */
        @NotNull public final byte[] id;
        /** 7 `label` text, optional */
        @Nullable public final String label;
        /** 8 `members` uint, optional */
        @Nullable public final Long members;
        /** 9 `my_role` uint, optional */
        @Nullable public final Long myRole;
        /** 10 `nodes` uint, optional */
        @Nullable public final Long nodes;
        /** 11 `opened` bool */
        public final boolean opened;
        /** 12 `pending` uint */
        public final long pending;
        /** 13 `profile` kind, optional */
        @Nullable public final Kind profile;
        /** 14 `sealed` uint */
        public final long sealed;
        /** 15 `successor` bytes (32), optional */
        @Nullable public final byte[] successor;
        /** 16 `valid` uint, optional */
        @Nullable public final Long valid;

        SpaceHeld(boolean account, long bytes, @Nullable Long entries, @Nullable Long epochs, boolean files, @NotNull byte[] id, @Nullable String label, @Nullable Long members, @Nullable Long myRole, @Nullable Long nodes, boolean opened, long pending, @Nullable Kind profile, long sealed, @Nullable byte[] successor, @Nullable Long valid) {
            super(Descs.R_SPACE_HELD);
            this.account = account;
            this.bytes = bytes;
            this.entries = entries;
            this.epochs = epochs;
            this.files = files;
            this.id = id;
            this.label = label;
            this.members = members;
            this.myRole = myRole;
            this.nodes = nodes;
            this.opened = opened;
            this.pending = pending;
            this.profile = profile;
            this.sealed = sealed;
            this.successor = successor;
            this.valid = valid;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {account, bytes, entries, epochs, files, id, label, members, myRole, nodes, opened, pending, profile, sealed, successor, valid};
        }
    }

    /** *space invitation* */
    public static final class SpaceInvitation extends Typed {
        /** 1 `id` bytes (16) */
        @NotNull public final byte[] id;
        /** 2 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 3 `space_name` text */
        @NotNull public final String spaceName;
        /** 4 `identity` bytes (32) */
        @NotNull public final byte[] identity;
        /** 5 `name` text */
        @NotNull public final String name;
        /** 6 `mine` bool */
        public final boolean mine;
        /** 7 `declined` bool, optional */
        @Nullable public final Boolean declined;
        /** 8 `told` uint, optional */
        @Nullable public final Long told;
        /** 9 `shared` [text], optional */
        @Nullable public final List<String> shared;

        SpaceInvitation(@NotNull byte[] id, @NotNull byte[] space, @NotNull String spaceName, @NotNull byte[] identity, @NotNull String name, boolean mine, @Nullable Boolean declined, @Nullable Long told, @Nullable List<String> shared) {
            super(Descs.R_SPACE_INVITATION);
            this.id = id;
            this.space = space;
            this.spaceName = spaceName;
            this.identity = identity;
            this.name = name;
            this.mine = mine;
            this.declined = declined;
            this.told = told;
            this.shared = shared;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, space, spaceName, identity, name, mine, declined, told, shared};
        }
    }

    /** *space member* */
    public static final class SpaceMember extends Typed {
        /** 1 `added_by` bytes (32), optional */
        @Nullable public final byte[] addedBy;
        /** 2 `identity` bytes (32) */
        @NotNull public final byte[] identity;
        /** 3 `left` bool */
        public final boolean left;
        /** 4 `log_held` bool */
        public final boolean logHeld;
        /** 5 `name` text, optional */
        @Nullable public final String name;
        /** 6 `reach_node` bytes (16) */
        @NotNull public final byte[] reachNode;
        /** 7 `role` uint */
        public final long role;

        SpaceMember(@Nullable byte[] addedBy, @NotNull byte[] identity, boolean left, boolean logHeld, @Nullable String name, @NotNull byte[] reachNode, long role) {
            super(Descs.R_SPACE_MEMBER);
            this.addedBy = addedBy;
            this.identity = identity;
            this.left = left;
            this.logHeld = logHeld;
            this.name = name;
            this.reachNode = reachNode;
            this.role = role;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {addedBy, identity, left, logHeld, name, reachNode, role};
        }
    }

    /** *space usage* */
    public static final class SpaceUsage extends Typed {
        /** 1 `full` bool */
        public final boolean full;
        /** 2 `history_bytes` uint */
        public final long historyBytes;
        /** 3 `history_days` uint, optional */
        @Nullable public final Long historyDays;
        /** 4 `live_bytes` uint */
        public final long liveBytes;
        /** 5 `log_bytes` uint */
        public final long logBytes;
        /** 6 `name` text */
        @NotNull public final String name;
        /** 7 `retention` text, one of `on-demand`, `history`, `full`, `history-days` */
        @NotNull public final String retention;
        /** 8 `space` bytes (32) */
        @NotNull public final byte[] space;
        /** 9 `kind` text, optional */
        @Nullable public final String kind;
        /** `retention` "on-demand". */
        public static final String RETENTION_ON_DEMAND = "on-demand";
        /** `retention` "history". */
        public static final String RETENTION_HISTORY = "history";
        /** `retention` "full". */
        public static final String RETENTION_FULL = "full";
        /** `retention` "history-days". */
        public static final String RETENTION_HISTORY_DAYS = "history-days";

        SpaceUsage(boolean full, long historyBytes, @Nullable Long historyDays, long liveBytes, long logBytes, @NotNull String name, @NotNull String retention, @NotNull byte[] space, @Nullable String kind) {
            super(Descs.R_SPACE_USAGE);
            this.full = full;
            this.historyBytes = historyBytes;
            this.historyDays = historyDays;
            this.liveBytes = liveBytes;
            this.logBytes = logBytes;
            this.name = name;
            this.retention = retention;
            this.space = space;
            this.kind = kind;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {full, historyBytes, historyDays, liveBytes, logBytes, name, retention, space, kind};
        }
    }

    /** *sparing* */
    public static final class Sparing extends Typed {
        /** 1 `next_s` uint */
        public final long nextS;
        /** 2 `wait_s` uint */
        public final long waitS;

        Sparing(long nextS, long waitS) {
            super(Descs.R_SPARING);
            this.nextS = nextS;
            this.waitS = waitS;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {nextS, waitS};
        }
    }

    /** *started by* */
    public static final class StartedBy extends Typed {
        /** 1 `author` bytes (32) */
        @NotNull public final byte[] author;
        /** 2 `entry` bytes (32) */
        @NotNull public final byte[] entry;
        /** 3 `time` uint, optional */
        @Nullable public final Long time;

        StartedBy(@NotNull byte[] author, @NotNull byte[] entry, @Nullable Long time) {
            super(Descs.R_STARTED_BY);
            this.author = author;
            this.entry = entry;
            this.time = time;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {author, entry, time};
        }
    }

    /** *stats* */
    public static final class Stats extends Typed {
        /** 1 `appended` uint */
        public final long appended;
        /** 2 `recomputed` uint */
        public final long recomputed;

        Stats(long appended, long recomputed) {
            super(Descs.R_STATS);
            this.appended = appended;
            this.recomputed = recomputed;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {appended, recomputed};
        }
    }

    /** *step* */
    public static final class Step extends Typed {
        /** 1 `at` uint */
        public final long at;
        /** 2 `ok` bool, optional */
        @Nullable public final Boolean ok;
        /** 3 `text` text */
        @NotNull public final String text;

        Step(long at, @Nullable Boolean ok, @NotNull String text) {
            super(Descs.R_STEP);
            this.at = at;
            this.ok = ok;
            this.text = text;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {at, ok, text};
        }
    }

    /** *store* */
    public static final class Store extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `objects` uint */
        public final long objects;

        Store(long bytes, long objects) {
            super(Descs.R_STORE);
            this.bytes = bytes;
            this.objects = objects;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, objects};
        }
    }

    /** *storing* */
    public static final class Storing extends Typed {
        /** 1 `who` bytes (32) */
        @NotNull public final byte[] who;
        /** 2 `name` text */
        @NotNull public final String name;
        /** 3 `mine` bool */
        public final boolean mine;
        /** 4 `accepted` bool */
        public final boolean accepted;
        /** 5 `ended` bool */
        public final boolean ended;
        /** 6 `declined` bool */
        public final boolean declined;
        /** 7 `bytes` uint, optional */
        @Nullable public final Long bytes;
        /** 8 `days` uint, optional */
        @Nullable public final Long days;
        /** 9 `serve_bytes` uint, optional */
        @Nullable public final Long serveBytes;
        /** 10 `devices` [*storing device*] */
        @NotNull public final List<Records.StoringDevice> devices;
        /** 11 `sees` text */
        @NotNull public final String sees;
        /** 12 `keeps` text */
        @NotNull public final String keeps;
        /** 13 `offered_at` uint, optional */
        @Nullable public final Long offeredAt;
        /** 14 `accepted_at` uint, optional */
        @Nullable public final Long acceptedAt;
        /** 15 `ended_at` uint, optional */
        @Nullable public final Long endedAt;
        /** 16 `ended_by` bytes (32), optional */
        @Nullable public final byte[] endedBy;
        /** 17 `after` bytes (16), optional */
        @Nullable public final byte[] after;

        Storing(@NotNull byte[] who, @NotNull String name, boolean mine, boolean accepted, boolean ended, boolean declined, @Nullable Long bytes, @Nullable Long days, @Nullable Long serveBytes, @NotNull List<Records.StoringDevice> devices, @NotNull String sees, @NotNull String keeps, @Nullable Long offeredAt, @Nullable Long acceptedAt, @Nullable Long endedAt, @Nullable byte[] endedBy, @Nullable byte[] after) {
            super(Descs.R_STORING);
            this.who = who;
            this.name = name;
            this.mine = mine;
            this.accepted = accepted;
            this.ended = ended;
            this.declined = declined;
            this.bytes = bytes;
            this.days = days;
            this.serveBytes = serveBytes;
            this.devices = devices;
            this.sees = sees;
            this.keeps = keeps;
            this.offeredAt = offeredAt;
            this.acceptedAt = acceptedAt;
            this.endedAt = endedAt;
            this.endedBy = endedBy;
            this.after = after;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {who, name, mine, accepted, ended, declined, bytes, days, serveBytes, devices, sees, keeps, offeredAt, acceptedAt, endedAt, endedBy, after};
        }
    }

    /** *storing device* */
    public static final class StoringDevice extends Typed {
        /** 1 `name` text */
        @NotNull public final String name;
        /** 2 `outside` bool */
        public final boolean outside;
        /** 3 `held` uint, optional */
        @Nullable public final Long held;

        StoringDevice(@NotNull String name, boolean outside, @Nullable Long held) {
            super(Descs.R_STORING_DEVICE);
            this.name = name;
            this.outside = outside;
            this.held = held;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, outside, held};
        }
    }

    /** *stuck item* */
    public static final class StuckItem extends Typed {
        /** 1 `dirty` text */
        @NotNull public final String dirty;
        /** 2 `kind` text */
        @NotNull public final String kind;
        /** 3 `opens` uint */
        public final long opens;
        /** 4 `path` text */
        @NotNull public final String path;
        /** 5 `staged` bool */
        public final boolean staged;

        StuckItem(@NotNull String dirty, @NotNull String kind, long opens, @NotNull String path, boolean staged) {
            super(Descs.R_STUCK_ITEM);
            this.dirty = dirty;
            this.kind = kind;
            this.opens = opens;
            this.path = path;
            this.staged = staged;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {dirty, kind, opens, path, staged};
        }
    }

    /** *succession* */
    public static final class Succession extends Typed {
        /** 1 `id` text */
        @NotNull public final String id;
        /** 2 `space` text */
        @NotNull public final String space;

        Succession(@NotNull String id, @NotNull String space) {
            super(Descs.R_SUCCESSION);
            this.id = id;
            this.space = space;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {id, space};
        }
    }

    /** *tally* */
    public static final class Tally extends Typed {
        /** 1 `files` uint */
        public final long files;
        /** 2 `bytes` uint */
        public final long bytes;
        /** 3 `fewer` uint */
        public final long fewer;
        /** 4 `missing_bytes` uint */
        public final long missingBytes;
        /** 5 `one` uint */
        public final long one;
        /** 6 `one_bytes` uint */
        public final long oneBytes;
        /** 7 `none` uint */
        public final long none;
        /** 8 `fewer_away` uint */
        public final long fewerAway;
        /** 9 `room` uint */
        public final long room;
        /** 10 `young` uint, optional */
        @Nullable public final Long young;

        Tally(long files, long bytes, long fewer, long missingBytes, long one, long oneBytes, long none, long fewerAway, long room, @Nullable Long young) {
            super(Descs.R_TALLY);
            this.files = files;
            this.bytes = bytes;
            this.fewer = fewer;
            this.missingBytes = missingBytes;
            this.one = one;
            this.oneBytes = oneBytes;
            this.none = none;
            this.fewerAway = fewerAway;
            this.room = room;
            this.young = young;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {files, bytes, fewer, missingBytes, one, oneBytes, none, fewerAway, room, young};
        }
    }

    /** *this device* */
    public static final class ThisDevice extends Typed {
        /** 1 `key` bytes (32) */
        @NotNull public final byte[] key;
        /** 2 `link_x25519` bytes (32) */
        @NotNull public final byte[] linkX25519;
        /** 3 `name` text, optional */
        @Nullable public final String name;

        ThisDevice(@NotNull byte[] key, @NotNull byte[] linkX25519, @Nullable String name) {
            super(Descs.R_THIS_DEVICE);
            this.key = key;
            this.linkX25519 = linkX25519;
            this.name = name;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {key, linkX25519, name};
        }
    }

    /** *tree item* */
    public static final class TreeItem extends Typed {
        /** 1 `dirty` bool */
        public final boolean dirty;
        /** 2 `ino` uint */
        public final long ino;
        /** 3 `kind` text, one of `dir`, `file`, `link`, `conflict` */
        @NotNull public final String kind;
        /** 4 `local` bool */
        public final boolean local;
        /** 5 `node` bytes (6), optional */
        @Nullable public final byte[] node;
        /** 6 `path` text */
        @NotNull public final String path;
        /** 7 `size` uint */
        public final long size;
        /** `kind` "dir". */
        public static final String KIND_DIR = "dir";
        /** `kind` "file". */
        public static final String KIND_FILE = "file";
        /** `kind` "link". */
        public static final String KIND_LINK = "link";
        /** `kind` "conflict". */
        public static final String KIND_CONFLICT = "conflict";

        TreeItem(boolean dirty, long ino, @NotNull String kind, boolean local, @Nullable byte[] node, @NotNull String path, long size) {
            super(Descs.R_TREE_ITEM);
            this.dirty = dirty;
            this.ino = ino;
            this.kind = kind;
            this.local = local;
            this.node = node;
            this.path = path;
            this.size = size;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {dirty, ino, kind, local, node, path, size};
        }
    }

    /** *unreadable* */
    public static final class Unreadable extends Typed {
        /** 1 `reason` text */
        @NotNull public final String reason;
        /** 2 `retry_in_s` uint */
        public final long retryInS;
        /** 3 `says` text */
        @NotNull public final String says;
        /** 4 `since` uint */
        public final long since;
        /** 5 `theirs` bool */
        public final boolean theirs;
        /** 6 `version` text, optional */
        @Nullable public final String version;

        Unreadable(@NotNull String reason, long retryInS, @NotNull String says, long since, boolean theirs, @Nullable String version) {
            super(Descs.R_UNREADABLE);
            this.reason = reason;
            this.retryInS = retryInS;
            this.says = says;
            this.since = since;
            this.theirs = theirs;
            this.version = version;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {reason, retryInS, says, since, theirs, version};
        }
    }

    /** *unshown node* */
    public static final class UnshownNode extends Typed {
        /** 1 `name` text */
        @NotNull public final String name;
        /** 2 `node` bytes (6) */
        @NotNull public final byte[] node;

        UnshownNode(@NotNull String name, @NotNull byte[] node) {
            super(Descs.R_UNSHOWN_NODE);
            this.name = name;
            this.node = node;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {name, node};
        }
    }

    /** *value* */
    public static final class Value extends Typed {
        /** 1 `cut` bool, optional */
        @Nullable public final Boolean cut;
        /** 2 `fields` [*value field*], optional */
        @Nullable public final List<Records.ValueField> fields;
        /** 3 `data` bytes, optional */
        @Nullable public final byte[] data;
        /** 4 `inner` *value*, optional */
        @Nullable public final Records.Value inner;
        /** 5 `items` [*value*], optional */
        @Nullable public final List<Records.Value> items;
        /** 6 `len` uint, optional */
        @Nullable public final Long len;
        /** 7 `n` uint, optional */
        @Nullable public final Long n;
        /** 8 `shape` *shape*, optional */
        @Nullable public final Records.Shape shape;
        /** 9 `t` text, one of `int`, `bytes`, `text`, `list`, `record`, `secret`, `deep`, `cleared` */
        @NotNull public final String t;
        /** 10 `v` int or text, optional */
        @Nullable public final Scalar v;
        /** 11 `what` text, optional */
        @Nullable public final String what;
        /** 12 `withheld` text, optional */
        @Nullable public final String withheld;
        /** `t` "int". */
        public static final String T_INT = "int";
        /** `t` "bytes". */
        public static final String T_BYTES = "bytes";
        /** `t` "text". */
        public static final String T_TEXT = "text";
        /** `t` "list". */
        public static final String T_LIST = "list";
        /** `t` "record". */
        public static final String T_RECORD = "record";
        /** `t` "secret". */
        public static final String T_SECRET = "secret";
        /** `t` "deep". */
        public static final String T_DEEP = "deep";
        /** `t` "cleared". */
        public static final String T_CLEARED = "cleared";

        Value(@Nullable Boolean cut, @Nullable List<Records.ValueField> fields, @Nullable byte[] data, @Nullable Records.Value inner, @Nullable List<Records.Value> items, @Nullable Long len, @Nullable Long n, @Nullable Records.Shape shape, @NotNull String t, @Nullable Scalar v, @Nullable String what, @Nullable String withheld) {
            super(Descs.R_VALUE);
            this.cut = cut;
            this.fields = fields;
            this.data = data;
            this.inner = inner;
            this.items = items;
            this.len = len;
            this.n = n;
            this.shape = shape;
            this.t = t;
            this.v = v;
            this.what = what;
            this.withheld = withheld;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {cut, fields, data, inner, items, len, n, shape, t, v, what, withheld};
        }
    }

    /** *value field* */
    public static final class ValueField extends Typed {
        /** 1 `k` uint */
        public final long k;
        /** 2 `v` *value* */
        @NotNull public final Records.Value v;

        ValueField(long k, @NotNull Records.Value v) {
            super(Descs.R_VALUE_FIELD);
            this.k = k;
            this.v = v;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {k, v};
        }
    }

    /** *version* */
    public static final class Version extends Typed {
        /** 1 `current` bool, optional */
        @Nullable public final Boolean current;
        /** 2 `device` text */
        @NotNull public final String device;
        /** 3 `here` bool, optional */
        @Nullable public final Boolean here;
        /** 4 `size` uint, optional */
        @Nullable public final Long size;
        /** 5 `time` uint, optional */
        @Nullable public final Long time;
        /** 6 `version` uint, optional */
        @Nullable public final Long version;
        /** 7 `by` text, optional */
        @Nullable public final String by;

        Version(@Nullable Boolean current, @NotNull String device, @Nullable Boolean here, @Nullable Long size, @Nullable Long time, @Nullable Long version, @Nullable String by) {
            super(Descs.R_VERSION);
            this.current = current;
            this.device = device;
            this.here = here;
            this.size = size;
            this.time = time;
            this.version = version;
            this.by = by;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {current, device, here, size, time, version, by};
        }
    }

    /** *voice* */
    public static final class Voice extends Typed {
        /** 1 `contact` bool */
        public final boolean contact;
        /** 2 `identity` bytes (8) */
        @NotNull public final byte[] identity;
        /** 3 `name` text */
        @NotNull public final String name;
        /** 4 `picture` text, optional */
        @Nullable public final String picture;
        /** 5 `voice` bytes (8) */
        @NotNull public final byte[] voice;
        /** 6 `you` bool */
        public final boolean you;
        /** 7 `camera` bool */
        public final boolean camera;

        Voice(boolean contact, @NotNull byte[] identity, @NotNull String name, @Nullable String picture, @NotNull byte[] voice, boolean you, boolean camera) {
            super(Descs.R_VOICE);
            this.contact = contact;
            this.identity = identity;
            this.name = name;
            this.picture = picture;
            this.voice = voice;
            this.you = you;
            this.camera = camera;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {contact, identity, name, picture, voice, you, camera};
        }
    }

    /** *weighed op* */
    public static final class WeighedOp extends Typed {
        /** 1 `bytes` uint */
        public final long bytes;
        /** 2 `kind` kind, optional */
        @Nullable public final Kind kind;
        /** 3 `op` kind, optional */
        @Nullable public final Kind op;
        /** 4 `reach` bool, optional */
        @Nullable public final Boolean reach;

        WeighedOp(long bytes, @Nullable Kind kind, @Nullable Kind op, @Nullable Boolean reach) {
            super(Descs.R_WEIGHED_OP);
            this.bytes = bytes;
            this.kind = kind;
            this.op = op;
            this.reach = reach;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {bytes, kind, op, reach};
        }
    }

    /** *weight* */
    public static final class Weight extends Typed {
        /** 1 `aead` uint */
        public final long aead;
        /** 2 `ciphertext` uint */
        public final long ciphertext;
        /** 3 `fields` uint, optional */
        @Nullable public final Long fields;
        /** 4 `header` uint */
        public final long header;
        /** 5 `ops` [*weighed op*], optional */
        @Nullable public final List<Records.WeighedOp> ops;
        /** 6 `sealed` uint */
        public final long sealed;
        /** 7 `signature` uint, optional */
        @Nullable public final Long signature;
        /** 8 `wraps` uint */
        public final long wraps;

        Weight(long aead, long ciphertext, @Nullable Long fields, long header, @Nullable List<Records.WeighedOp> ops, long sealed, @Nullable Long signature, long wraps) {
            super(Descs.R_WEIGHT);
            this.aead = aead;
            this.ciphertext = ciphertext;
            this.fields = fields;
            this.header = header;
            this.ops = ops;
            this.sealed = sealed;
            this.signature = signature;
            this.wraps = wraps;
        }

        @Override
        public @NotNull Object[] wireValues() {
            return new Object[] {aead, ciphertext, fields, header, ops, sealed, signature, wraps};
        }
    }

    /** What each request answers, from key 2, by the request's name. */
    public static final class Replies {
        private Replies() {}

        /** What `hello` answers. */
        public static final class Hello extends Typed {
            /** 2 `api` uint */
            public final long api;
            /** 3 `version` text */
            @NotNull public final String version;

            Hello(long api, @NotNull String version) {
                super(Descs.Q_HELLO_REPLY);
                this.api = api;
                this.version = version;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {api, version};
            }
        }

        /** What `status` answers. */
        public static final class Status extends Typed {
            /** 2 `bluetooth` *bluetooth* */
            @NotNull public final Records.Bluetooth bluetooth;
            /** 3 `carrying_calls` uint */
            public final long carryingCalls;
            /** 4 `conditions` *conditions* */
            @NotNull public final Records.Conditions conditions;
            /** 5 `conflicts` uint */
            public final long conflicts;
            /** 6 `copies` *copies*, optional */
            @Nullable public final Records.Copies copies;
            /** 7 `devices` [*device*] */
            @NotNull public final List<Records.Device> devices;
            /** 8 `files_ready` bool */
            public final boolean filesReady;
            /** 9 `home` text */
            @NotNull public final String home;
            /** 10 `hosts` uint, optional */
            @Nullable public final Long hosts;
            /** 11 `identity` bytes (8), optional */
            @Nullable public final byte[] identity;
            /** 12 `identity_id` bytes (32), optional */
            @Nullable public final byte[] identityId;
            /** 13 `inspection` *inspection* */
            @NotNull public final Records.Inspection inspection;
            /** 14 `left_behind` [text] */
            @NotNull public final List<String> leftBehind;
            /** 15 `listen` text */
            @NotNull public final String listen;
            /** 16 `mount` text, optional */
            @Nullable public final String mount;
            /** 17 `mount_unavailable` text, optional */
            @Nullable public final String mountUnavailable;
            /** 18 `mounted` text, optional */
            @Nullable public final String mounted;
            /** 19 `moved_from` uint, optional */
            @Nullable public final Long movedFrom;
            /** 20 `name` text */
            @NotNull public final String name;
            /** 21 `network` *network* */
            @NotNull public final Records.Network network;
            /** 22 `not_saved` uint */
            public final long notSaved;
            /** 23 `not_saved_undone` uint */
            public final long notSavedUndone;
            /** 24 `old` *old versions* */
            @NotNull public final Records.OldVersions old;
            /** 25 `pairing` *pairing*, optional */
            @Nullable public final Records.Pairing pairing;
            /** 26 `peers` [text] */
            @NotNull public final List<String> peers;
            /** 27 `pending_changes` bool */
            public final boolean pendingChanges;
            /** 28 `progress` *progress* */
            @NotNull public final Records.Progress progress;
            /** 29 `read_markers` bool */
            public final boolean readMarkers;
            /** 30 `removed` bool */
            public final boolean removed;
            /** 31 `retention` text */
            @NotNull public final String retention;
            /** 32 `router` *router* */
            @NotNull public final Records.Router router;
            /** 33 `spaces` [*space*] */
            @NotNull public final List<Records.Space> spaces;
            /** 34 `uptime_s` uint */
            public final long uptimeS;
            /** 35 `more` bool */
            public final boolean more;
            /** 36 `next` uint, optional */
            @Nullable public final Long next;
            /** 37 `redial` *redial* */
            @NotNull public final Records.Redial redial;
            /** 38 `always_on` [text] */
            @NotNull public final List<String> alwaysOn;
            /** 39 `writes_wait` text, optional */
            @Nullable public final String writesWait;
            /** 40 `secrets` *secrets*, optional */
            @Nullable public final Records.Secrets secrets;
            /** 41 `reviews_waiting` uint, optional */
            @Nullable public final Long reviewsWaiting;
            /** 42 `locked_out_notices` uint, optional */
            @Nullable public final Long lockedOutNotices;
            /** 43 `recovered_files` uint, optional */
            @Nullable public final Long recoveredFiles;

            Status(@NotNull Records.Bluetooth bluetooth, long carryingCalls, @NotNull Records.Conditions conditions, long conflicts, @Nullable Records.Copies copies, @NotNull List<Records.Device> devices, boolean filesReady, @NotNull String home, @Nullable Long hosts, @Nullable byte[] identity, @Nullable byte[] identityId, @NotNull Records.Inspection inspection, @NotNull List<String> leftBehind, @NotNull String listen, @Nullable String mount, @Nullable String mountUnavailable, @Nullable String mounted, @Nullable Long movedFrom, @NotNull String name, @NotNull Records.Network network, long notSaved, long notSavedUndone, @NotNull Records.OldVersions old, @Nullable Records.Pairing pairing, @NotNull List<String> peers, boolean pendingChanges, @NotNull Records.Progress progress, boolean readMarkers, boolean removed, @NotNull String retention, @NotNull Records.Router router, @NotNull List<Records.Space> spaces, long uptimeS, boolean more, @Nullable Long next, @NotNull Records.Redial redial, @NotNull List<String> alwaysOn, @Nullable String writesWait, @Nullable Records.Secrets secrets, @Nullable Long reviewsWaiting, @Nullable Long lockedOutNotices, @Nullable Long recoveredFiles) {
                super(Descs.Q_STATUS_REPLY);
                this.bluetooth = bluetooth;
                this.carryingCalls = carryingCalls;
                this.conditions = conditions;
                this.conflicts = conflicts;
                this.copies = copies;
                this.devices = devices;
                this.filesReady = filesReady;
                this.home = home;
                this.hosts = hosts;
                this.identity = identity;
                this.identityId = identityId;
                this.inspection = inspection;
                this.leftBehind = leftBehind;
                this.listen = listen;
                this.mount = mount;
                this.mountUnavailable = mountUnavailable;
                this.mounted = mounted;
                this.movedFrom = movedFrom;
                this.name = name;
                this.network = network;
                this.notSaved = notSaved;
                this.notSavedUndone = notSavedUndone;
                this.old = old;
                this.pairing = pairing;
                this.peers = peers;
                this.pendingChanges = pendingChanges;
                this.progress = progress;
                this.readMarkers = readMarkers;
                this.removed = removed;
                this.retention = retention;
                this.router = router;
                this.spaces = spaces;
                this.uptimeS = uptimeS;
                this.more = more;
                this.next = next;
                this.redial = redial;
                this.alwaysOn = alwaysOn;
                this.writesWait = writesWait;
                this.secrets = secrets;
                this.reviewsWaiting = reviewsWaiting;
                this.lockedOutNotices = lockedOutNotices;
                this.recoveredFiles = recoveredFiles;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {bluetooth, carryingCalls, conditions, conflicts, copies, devices, filesReady, home, hosts, identity, identityId, inspection, leftBehind, listen, mount, mountUnavailable, mounted, movedFrom, name, network, notSaved, notSavedUndone, old, pairing, peers, pendingChanges, progress, readMarkers, removed, retention, router, spaces, uptimeS, more, next, redial, alwaysOn, writesWait, secrets, reviewsWaiting, lockedOutNotices, recoveredFiles};
            }
        }

        /** What `conditions` answers. */
        public static final class Conditions extends Typed {
            /** 2 `helps` bool */
            public final boolean helps;
            /** 3 `metered` bool */
            public final boolean metered;
            /** 4 `plugged_in` bool, optional */
            @Nullable public final Boolean pluggedIn;

            Conditions(boolean helps, boolean metered, @Nullable Boolean pluggedIn) {
                super(Descs.Q_CONDITIONS_REPLY);
                this.helps = helps;
                this.metered = metered;
                this.pluggedIn = pluggedIn;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {helps, metered, pluggedIn};
            }
        }

        /** What `network-changed` answers. */
        public static final class NetworkChanged extends Typed {
            /** 2 `checking` uint */
            public final long checking;

            NetworkChanged(long checking) {
                super(Descs.Q_NETWORK_CHANGED_REPLY);
                this.checking = checking;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {checking};
            }
        }

        /** What `setup-begin` answers. */
        public static final class SetupBegin extends Typed {
            /** 2 `ask` [uint] */
            @NotNull public final List<Long> ask;
            /** 3 `words` [text] */
            @NotNull public final List<String> words;

            SetupBegin(@NotNull List<Long> ask, @NotNull List<String> words) {
                super(Descs.Q_SETUP_BEGIN_REPLY);
                this.ask = ask;
                this.words = words;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {ask, words};
            }
        }

        /** What `setup-finish` answers. */
        public static final class SetupFinish extends Typed {
            /** 2 `device` text */
            @NotNull public final String device;
            /** 3 `name` text */
            @NotNull public final String name;

            SetupFinish(@NotNull String device, @NotNull String name) {
                super(Descs.Q_SETUP_FINISH_REPLY);
                this.device = device;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {device, name};
            }
        }

        /** What `me` answers. */
        public static final class Me extends Typed {
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `set` bool */
            public final boolean set;

            Me(@NotNull String name, boolean set) {
                super(Descs.Q_ME_REPLY);
                this.name = name;
                this.set = set;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {name, set};
            }
        }

        /** What `devices` answers. */
        public static final class Devices extends Typed {
            /** 2 `devices` [*device*] */
            @NotNull public final List<Records.Device> devices;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            Devices(@NotNull List<Records.Device> devices, boolean more, @Nullable Long next) {
                super(Descs.Q_DEVICES_REPLY);
                this.devices = devices;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {devices, more, next};
            }
        }

        /** What `device-rename` answers. */
        public static final class DeviceRename extends Typed {
            /** 2 `key` bytes (8) */
            @NotNull public final byte[] key;
            /** 3 `name` text */
            @NotNull public final String name;

            DeviceRename(@NotNull byte[] key, @NotNull String name) {
                super(Descs.Q_DEVICE_RENAME_REPLY);
                this.key = key;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {key, name};
            }
        }

        /** What `remove-device` answers. */
        public static final class RemoveDevice extends Typed {
            /** 2 `dropped` uint */
            public final long dropped;
            /** 3 `name` text */
            @NotNull public final String name;
            /** 4 `keys_added` [text], optional */
            @Nullable public final List<String> keysAdded;
            /** 5 `members_added` [*members added*], optional */
            @Nullable public final List<Records.MembersAdded> membersAdded;
            /** 6 `carried` [*carried work*], optional */
            @Nullable public final List<Records.CarriedWork> carried;
            /** 7 `kept_changes` [*kept change*], optional */
            @Nullable public final List<Records.KeptChange> keptChanges;
            /** 8 `waiting_changes` [*group change*], optional */
            @Nullable public final List<Records.GroupChange> waitingChanges;
            /** 9 `kept_members` [*kept member*], optional */
            @Nullable public final List<Records.KeptMember> keptMembers;

            RemoveDevice(long dropped, @NotNull String name, @Nullable List<String> keysAdded, @Nullable List<Records.MembersAdded> membersAdded, @Nullable List<Records.CarriedWork> carried, @Nullable List<Records.KeptChange> keptChanges, @Nullable List<Records.GroupChange> waitingChanges, @Nullable List<Records.KeptMember> keptMembers) {
                super(Descs.Q_REMOVE_DEVICE_REPLY);
                this.dropped = dropped;
                this.name = name;
                this.keysAdded = keysAdded;
                this.membersAdded = membersAdded;
                this.carried = carried;
                this.keptChanges = keptChanges;
                this.waitingChanges = waitingChanges;
                this.keptMembers = keptMembers;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {dropped, name, keysAdded, membersAdded, carried, keptChanges, waitingChanges, keptMembers};
            }
        }

        /** What `pair-show` answers. */
        public static final class PairShow extends Typed {
            /** 2 `addrs` [text] */
            @NotNull public final List<String> addrs;
            /** 3 `code` text */
            @NotNull public final String code;

            PairShow(@NotNull List<String> addrs, @NotNull String code) {
                super(Descs.Q_PAIR_SHOW_REPLY);
                this.addrs = addrs;
                this.code = code;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {addrs, code};
            }
        }

        /** What `pair-status` answers. */
        public static final class PairStatus extends Typed {
            /** 2 `admin` text, optional */
            @Nullable public final String admin;
            /** 3 `code` text, optional */
            @Nullable public final String code;
            /** 4 `error` text, optional */
            @Nullable public final String error;
            /** 5 `files` bool, optional */
            @Nullable public final Boolean files;
            /** 6 `state` text, one of `idle`, `showing`, `joining`, `joined`, `failed` */
            @NotNull public final String state;
            /** 7 `power` text, optional, one of `device`, `admin` */
            @Nullable public final String power;
            /** 8 `addrs` [text], optional */
            @Nullable public final List<String> addrs;
            /** `state` "idle". */
            public static final String STATE_IDLE = "idle";
            /** `state` "showing". */
            public static final String STATE_SHOWING = "showing";
            /** `state` "joining". */
            public static final String STATE_JOINING = "joining";
            /** `state` "joined". */
            public static final String STATE_JOINED = "joined";
            /** `state` "failed". */
            public static final String STATE_FAILED = "failed";
            /** `power` "device". */
            public static final String POWER_DEVICE = "device";
            /** `power` "admin". */
            public static final String POWER_ADMIN = "admin";

            PairStatus(@Nullable String admin, @Nullable String code, @Nullable String error, @Nullable Boolean files, @NotNull String state, @Nullable String power, @Nullable List<String> addrs) {
                super(Descs.Q_PAIR_STATUS_REPLY);
                this.admin = admin;
                this.code = code;
                this.error = error;
                this.files = files;
                this.state = state;
                this.power = power;
                this.addrs = addrs;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {admin, code, error, files, state, power, addrs};
            }
        }

        /** What `pair-type` answers. */
        public static final class PairType extends Typed {
            /** 2 `name` text */
            @NotNull public final String name;

            PairType(@NotNull String name) {
                super(Descs.Q_PAIR_TYPE_REPLY);
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {name};
            }
        }

        /** What `starts-at-boot` answers. */
        public static final class StartsAtBoot extends Typed {
            /** 2 `on` bool */
            public final boolean on;
            /** 3 `secrets` *secrets*, optional */
            @Nullable public final Records.Secrets secrets;

            StartsAtBoot(boolean on, @Nullable Records.Secrets secrets) {
                super(Descs.Q_STARTS_AT_BOOT_REPLY);
                this.on = on;
                this.secrets = secrets;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {on, secrets};
            }
        }

        /** What `contacts` answers. */
        public static final class Contacts extends Typed {
            /** 2 `contacts` [*contact*] */
            @NotNull public final List<Records.Contact> contacts;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            Contacts(@NotNull List<Records.Contact> contacts, boolean more, @Nullable Long next) {
                super(Descs.Q_CONTACTS_REPLY);
                this.contacts = contacts;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {contacts, more, next};
            }
        }

        /** What `contact` answers. */
        public static final class Contact extends Typed {
            /** 2 `category` text, optional */
            @Nullable public final String category;
            /** 3 `name` text, optional */
            @Nullable public final String name;
            /** 4 `own` bool, optional */
            @Nullable public final Boolean own;
            /** 5 `picture` text, optional */
            @Nullable public final String picture;
            /** 6 `reach` [*group shown*], optional */
            @Nullable public final List<Records.GroupShown> reach;
            /** 7 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 8 `named` text, optional */
            @Nullable public final String named;
            /** 9 `public_name` text, optional */
            @Nullable public final String publicName;
            /** 10 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;
            /** 11 `own_picture` bool, optional */
            @Nullable public final Boolean ownPicture;
            /** 12 `their_picture` bool, optional */
            @Nullable public final Boolean theirPicture;

            Contact(@Nullable String category, @Nullable String name, @Nullable Boolean own, @Nullable String picture, @Nullable List<Records.GroupShown> reach, @Nullable String suggested, @Nullable String named, @Nullable String publicName, @Nullable List<Records.SameName> sameName, @Nullable Boolean ownPicture, @Nullable Boolean theirPicture) {
                super(Descs.Q_CONTACT_REPLY);
                this.category = category;
                this.name = name;
                this.own = own;
                this.picture = picture;
                this.reach = reach;
                this.suggested = suggested;
                this.named = named;
                this.publicName = publicName;
                this.sameName = sameName;
                this.ownPicture = ownPicture;
                this.theirPicture = theirPicture;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {category, name, own, picture, reach, suggested, named, publicName, sameName, ownPicture, theirPicture};
            }
        }

        /** What `contact-status` answers. */
        public static final class ContactStatus extends Typed {
            /** 2 `devices` [*contact's device*] */
            @NotNull public final List<Records.ContactsDevice> devices;
            /** 3 `direct_sessions` bool */
            public final boolean directSessions;
            /** 4 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 5 `in_use_for_s` uint, optional */
            @Nullable public final Long inUseForS;
            /** 6 `introductions` bool */
            public final boolean introductions;
            /** 7 `last_look` [*step*] */
            @NotNull public final List<Records.Step> lastLook;
            /** 8 `look_every_s` uint */
            public final long lookEveryS;
            /** 9 `looked_for` text */
            @NotNull public final String lookedFor;
            /** 10 `looked_s_ago` uint, optional */
            @Nullable public final Long lookedSAgo;
            /** 11 `looking` bool */
            public final boolean looking;
            /** 12 `looking_since` uint, optional */
            @Nullable public final Long lookingSince;
            /** 13 `looks_without_session` uint */
            public final long looksWithoutSession;
            /** 14 `name` text */
            @NotNull public final String name;
            /** 15 `nearby` *nearby* */
            @NotNull public final Records.Nearby nearby;
            /** 16 `nearby_tries` [*step*] */
            @NotNull public final List<Records.Step> nearbyTries;
            /** 17 `own` bool */
            public final boolean own;
            /** 18 `refused` bool */
            public final boolean refused;
            /** 19 `router` *router* */
            @NotNull public final Records.Router router;
            /** 20 `sessions` [*step*] */
            @NotNull public final List<Records.Step> sessions;
            /** 21 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 22 `their_reach` [*reach seen*] */
            @NotNull public final List<Records.ReachSeen> theirReach;
            /** 23 `trusted` bool */
            public final boolean trusted;
            /** 24 `your_reach` [*reach seen*] */
            @NotNull public final List<Records.ReachSeen> yourReach;
            /** 25 `more` bool */
            public final boolean more;
            /** 26 `next` uint, optional */
            @Nullable public final Long next;

            ContactStatus(@NotNull List<Records.ContactsDevice> devices, boolean directSessions, @NotNull byte[] identity, @Nullable Long inUseForS, boolean introductions, @NotNull List<Records.Step> lastLook, long lookEveryS, @NotNull String lookedFor, @Nullable Long lookedSAgo, boolean looking, @Nullable Long lookingSince, long looksWithoutSession, @NotNull String name, @NotNull Records.Nearby nearby, @NotNull List<Records.Step> nearbyTries, boolean own, boolean refused, @NotNull Records.Router router, @NotNull List<Records.Step> sessions, @Nullable String suggested, @NotNull List<Records.ReachSeen> theirReach, boolean trusted, @NotNull List<Records.ReachSeen> yourReach, boolean more, @Nullable Long next) {
                super(Descs.Q_CONTACT_STATUS_REPLY);
                this.devices = devices;
                this.directSessions = directSessions;
                this.identity = identity;
                this.inUseForS = inUseForS;
                this.introductions = introductions;
                this.lastLook = lastLook;
                this.lookEveryS = lookEveryS;
                this.lookedFor = lookedFor;
                this.lookedSAgo = lookedSAgo;
                this.looking = looking;
                this.lookingSince = lookingSince;
                this.looksWithoutSession = looksWithoutSession;
                this.name = name;
                this.nearby = nearby;
                this.nearbyTries = nearbyTries;
                this.own = own;
                this.refused = refused;
                this.router = router;
                this.sessions = sessions;
                this.suggested = suggested;
                this.theirReach = theirReach;
                this.trusted = trusted;
                this.yourReach = yourReach;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {devices, directSessions, identity, inUseForS, introductions, lastLook, lookEveryS, lookedFor, lookedSAgo, looking, lookingSince, looksWithoutSession, name, nearby, nearbyTries, own, refused, router, sessions, suggested, theirReach, trusted, yourReach, more, next};
            }
        }

        /** What `conversations` answers. */
        public static final class Conversations extends Typed {
            /** 2 `conversations` [*conversation*] */
            @NotNull public final List<Records.Conversation> conversations;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            Conversations(@NotNull List<Records.Conversation> conversations, boolean more, @Nullable Long next) {
                super(Descs.Q_CONVERSATIONS_REPLY);
                this.conversations = conversations;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {conversations, more, next};
            }
        }

        /** What `messages` answers. */
        public static final class Messages extends Typed {
            /** 2 `group` bytes (32), optional */
            @Nullable public final byte[] group;
            /** 3 `messages` [*message*] */
            @NotNull public final List<Records.Message> messages;
            /** 4 `name` text, optional */
            @Nullable public final String name;
            /** 5 `more` bool */
            public final boolean more;
            /** 6 `next` bytes (16), optional */
            @Nullable public final byte[] next;
            /** 7 `parts` [*conversation part*], optional */
            @Nullable public final List<Records.ConversationPart> parts;

            Messages(@Nullable byte[] group, @NotNull List<Records.Message> messages, @Nullable String name, boolean more, @Nullable byte[] next, @Nullable List<Records.ConversationPart> parts) {
                super(Descs.Q_MESSAGES_REPLY);
                this.group = group;
                this.messages = messages;
                this.name = name;
                this.more = more;
                this.next = next;
                this.parts = parts;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, messages, name, more, next, parts};
            }
        }

        /** What `say` answers. */
        public static final class Say extends Typed {
            /** 2 `reachable` bool, optional */
            @Nullable public final Boolean reachable;

            Say(@Nullable Boolean reachable) {
                super(Descs.Q_SAY_REPLY);
                this.reachable = reachable;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {reachable};
            }
        }

        /** What `save-attachment` answers. */
        public static final class SaveAttachment extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;
            /** 3 `size` uint */
            public final long size;

            SaveAttachment(@NotNull String path, long size) {
                super(Descs.Q_SAVE_ATTACHMENT_REPLY);
                this.path = path;
                this.size = size;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path, size};
            }
        }

        /** What `mark-read` answers. */
        public static final class MarkRead extends Typed {
            /** 2 `kept` bool */
            public final boolean kept;
            /** 3 `marked` bool */
            public final boolean marked;
            /** 4 `why` text, optional */
            @Nullable public final String why;

            MarkRead(boolean kept, boolean marked, @Nullable String why) {
                super(Descs.Q_MARK_READ_REPLY);
                this.kept = kept;
                this.marked = marked;
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {kept, marked, why};
            }
        }

        /** What `read-markers` answers. */
        public static final class ReadMarkers extends Typed {
            /** 2 `on` bool */
            public final boolean on;

            ReadMarkers(boolean on) {
                super(Descs.Q_READ_MARKERS_REPLY);
                this.on = on;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {on};
            }
        }

        /** What `invite` answers. */
        public static final class Invite extends Typed {
            /** 2 `code` text */
            @NotNull public final String code;
            /** 3 `suite` uint, optional */
            @Nullable public final Long suite;
            /** 4 `through` text, optional */
            @Nullable public final String through;
            /** 5 `could_pass_on` text, optional */
            @Nullable public final String couldPassOn;
            /** 6 `nearby` bool, optional */
            @Nullable public final Boolean nearby;

            Invite(@NotNull String code, @Nullable Long suite, @Nullable String through, @Nullable String couldPassOn, @Nullable Boolean nearby) {
                super(Descs.Q_INVITE_REPLY);
                this.code = code;
                this.suite = suite;
                this.through = through;
                this.couldPassOn = couldPassOn;
                this.nearby = nearby;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {code, suite, through, couldPassOn, nearby};
            }
        }

        /** What `accept` answers. */
        public static final class Accept extends Typed {
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `recovery_of` bytes (32), optional */
            @Nullable public final byte[] recoveryOf;
            /** 4 `again` bool, optional */
            @Nullable public final Boolean again;
            /** 5 `own` bool, optional */
            @Nullable public final Boolean own;
            /** 6 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 7 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            Accept(@NotNull String name, @Nullable byte[] recoveryOf, @Nullable Boolean again, @Nullable Boolean own, @Nullable String suggested, @Nullable List<Records.SameName> sameName) {
                super(Descs.Q_ACCEPT_REPLY);
                this.name = name;
                this.recoveryOf = recoveryOf;
                this.again = again;
                this.own = own;
                this.suggested = suggested;
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {name, recoveryOf, again, own, suggested, sameName};
            }
        }

        /** What `invitations` answers. */
        public static final class Invitations extends Typed {
            /** 2 `invitations` [*invitation*] */
            @NotNull public final List<Records.Invitation> invitations;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            Invitations(@NotNull List<Records.Invitation> invitations, boolean more, @Nullable Long next) {
                super(Descs.Q_INVITATIONS_REPLY);
                this.invitations = invitations;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {invitations, more, next};
            }
        }

        /** What `introductions` answers. */
        public static final class Introductions extends Typed {
            /** 2 `introductions` [*introduction*] */
            @NotNull public final List<Records.Introduction> introductions;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;
            /** 5 `requests` [*introduction request*], optional */
            @Nullable public final List<Records.IntroductionRequest> requests;

            Introductions(@NotNull List<Records.Introduction> introductions, boolean more, @Nullable Long next, @Nullable List<Records.IntroductionRequest> requests) {
                super(Descs.Q_INTRODUCTIONS_REPLY);
                this.introductions = introductions;
                this.more = more;
                this.next = next;
                this.requests = requests;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {introductions, more, next, requests};
            }
        }

        /** What `introduction-accept` answers. */
        public static final class IntroductionAccept extends Typed {
            /** 2 `name` text, optional */
            @Nullable public final String name;
            /** 3 `recovery_of` bytes (32), optional */
            @Nullable public final byte[] recoveryOf;
            /** 4 `own` bool, optional */
            @Nullable public final Boolean own;
            /** 5 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 6 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            IntroductionAccept(@Nullable String name, @Nullable byte[] recoveryOf, @Nullable Boolean own, @Nullable String suggested, @Nullable List<Records.SameName> sameName) {
                super(Descs.Q_INTRODUCTION_ACCEPT_REPLY);
                this.name = name;
                this.recoveryOf = recoveryOf;
                this.own = own;
                this.suggested = suggested;
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {name, recoveryOf, own, suggested, sameName};
            }
        }

        /** What `names` answers. */
        public static final class Names extends Typed {
            /** 2 `asked_as` [*claim*] */
            @NotNull public final List<Records.Claim> askedAs;
            /** 3 `contact` bool */
            public final boolean contact;
            /** 4 `groups` [*seen in*] */
            @NotNull public final List<Records.SeenIn> groups;
            /** 5 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 6 `introduced_as` [*claim*] */
            @NotNull public final List<Records.Claim> introducedAs;
            /** 7 `met` *met*, optional */
            @Nullable public final Records.Met met;
            /** 8 `name` text */
            @NotNull public final String name;
            /** 9 `passed_on` [*claim*] */
            @NotNull public final List<Records.Claim> passedOn;
            /** 10 `past_names` [*past name*] */
            @NotNull public final List<Records.PastName> pastNames;
            /** 11 `petname` text, optional */
            @Nullable public final String petname;
            /** 12 `public_name` text, optional */
            @Nullable public final String publicName;
            /** 13 `self_given` text, optional */
            @Nullable public final String selfGiven;
            /** 14 `more` bool */
            public final boolean more;
            /** 15 `next` uint, optional */
            @Nullable public final Long next;

            Names(@NotNull List<Records.Claim> askedAs, boolean contact, @NotNull List<Records.SeenIn> groups, @NotNull byte[] identity, @NotNull List<Records.Claim> introducedAs, @Nullable Records.Met met, @NotNull String name, @NotNull List<Records.Claim> passedOn, @NotNull List<Records.PastName> pastNames, @Nullable String petname, @Nullable String publicName, @Nullable String selfGiven, boolean more, @Nullable Long next) {
                super(Descs.Q_NAMES_REPLY);
                this.askedAs = askedAs;
                this.contact = contact;
                this.groups = groups;
                this.identity = identity;
                this.introducedAs = introducedAs;
                this.met = met;
                this.name = name;
                this.passedOn = passedOn;
                this.pastNames = pastNames;
                this.petname = petname;
                this.publicName = publicName;
                this.selfGiven = selfGiven;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {askedAs, contact, groups, identity, introducedAs, met, name, passedOn, pastNames, petname, publicName, selfGiven, more, next};
            }
        }

        /** What `contact-move` answers. */
        public static final class ContactMove extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `sent` bool */
            public final boolean sent;

            ContactMove(@NotNull byte[] space, boolean sent) {
                super(Descs.Q_CONTACT_MOVE_REPLY);
                this.space = space;
                this.sent = sent;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, sent};
            }
        }

        /** What `basic-nodes` answers. */
        public static final class BasicNodes extends Typed {
            /** 2 `nodes` [*basic node*] */
            @NotNull public final List<Records.BasicNode> nodes;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            BasicNodes(@NotNull List<Records.BasicNode> nodes, boolean more, @Nullable Long next) {
                super(Descs.Q_BASIC_NODES_REPLY);
                this.nodes = nodes;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {nodes, more, next};
            }
        }

        /** What `basic-set` answers. */
        public static final class BasicSet extends Typed {
            /** 2 `node` bytes (16) */
            @NotNull public final byte[] node;
            /** 3 `message` bytes (16), optional */
            @Nullable public final byte[] message;

            BasicSet(@NotNull byte[] node, @Nullable byte[] message) {
                super(Descs.Q_BASIC_SET_REPLY);
                this.node = node;
                this.message = message;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {node, message};
            }
        }

        /** What `space-invite` answers. */
        public static final class SpaceInvite extends Typed {
            /** 2 `id` bytes (16) */
            @NotNull public final byte[] id;

            SpaceInvite(@NotNull byte[] id) {
                super(Descs.Q_SPACE_INVITE_REPLY);
                this.id = id;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {id};
            }
        }

        /** What `space-invitations` answers. */
        public static final class SpaceInvitations extends Typed {
            /** 2 `invitations` [*space invitation*] */
            @NotNull public final List<Records.SpaceInvitation> invitations;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            SpaceInvitations(@NotNull List<Records.SpaceInvitation> invitations, boolean more, @Nullable Long next) {
                super(Descs.Q_SPACE_INVITATIONS_REPLY);
                this.invitations = invitations;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {invitations, more, next};
            }
        }

        /** What `space-invitation-accept` answers. */
        public static final class SpaceInvitationAccept extends Typed {
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `own` bool, optional */
            @Nullable public final Boolean own;
            /** 4 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 5 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            SpaceInvitationAccept(@NotNull String name, @Nullable Boolean own, @Nullable String suggested, @Nullable List<Records.SameName> sameName) {
                super(Descs.Q_SPACE_INVITATION_ACCEPT_REPLY);
                this.name = name;
                this.own = own;
                this.suggested = suggested;
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {name, own, suggested, sameName};
            }
        }

        /** What `groups` answers. */
        public static final class Groups extends Typed {
            /** 2 `groups` [*group*] */
            @NotNull public final List<Records.Group> groups;
            /** 3 `offers` [*offer*] */
            @NotNull public final List<Records.Offer> offers;
            /** 4 `more` bool */
            public final boolean more;
            /** 5 `next` uint, optional */
            @Nullable public final Long next;
            /** 6 `rejoin` [*rejoin*], optional */
            @Nullable public final List<Records.Rejoin> rejoin;

            Groups(@NotNull List<Records.Group> groups, @NotNull List<Records.Offer> offers, boolean more, @Nullable Long next, @Nullable List<Records.Rejoin> rejoin) {
                super(Descs.Q_GROUPS_REPLY);
                this.groups = groups;
                this.offers = offers;
                this.more = more;
                this.next = next;
                this.rejoin = rejoin;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {groups, offers, more, next, rejoin};
            }
        }

        /** What `group-create` answers. */
        public static final class GroupCreate extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `name` text */
            @NotNull public final String name;
            /** 4 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;
            /** 5 `shared` bool, optional */
            @Nullable public final Boolean shared;
            /** 6 `waiting` bool, optional */
            @Nullable public final Boolean waiting;
            /** 7 `suite` uint, optional */
            @Nullable public final Long suite;

            GroupCreate(@NotNull byte[] group, @NotNull String name, @Nullable List<Records.SameName> sameName, @Nullable Boolean shared, @Nullable Boolean waiting, @Nullable Long suite) {
                super(Descs.Q_GROUP_CREATE_REPLY);
                this.group = group;
                this.name = name;
                this.sameName = sameName;
                this.shared = shared;
                this.waiting = waiting;
                this.suite = suite;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, name, sameName, shared, waiting, suite};
            }
        }

        /** What `group-join` answers. */
        public static final class GroupJoin extends Typed {
            /** 2 `group` bytes (32), optional */
            @Nullable public final byte[] group;
            /** 3 `name` text, optional */
            @Nullable public final String name;
            /** 4 `shared` bool, optional */
            @Nullable public final Boolean shared;
            /** 5 `waiting` bool, optional */
            @Nullable public final Boolean waiting;

            GroupJoin(@Nullable byte[] group, @Nullable String name, @Nullable Boolean shared, @Nullable Boolean waiting) {
                super(Descs.Q_GROUP_JOIN_REPLY);
                this.group = group;
                this.name = name;
                this.shared = shared;
                this.waiting = waiting;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, name, shared, waiting};
            }
        }

        /** What `group-leave` answers. */
        public static final class GroupLeave extends Typed {
            /** 2 `admins` [text] */
            @NotNull public final List<String> admins;

            GroupLeave(@NotNull List<String> admins) {
                super(Descs.Q_GROUP_LEAVE_REPLY);
                this.admins = admins;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {admins};
            }
        }

        /** What `group-reach` answers. */
        public static final class GroupReach extends Typed {
            /** 2 `shared` bool, optional */
            @Nullable public final Boolean shared;
            /** 3 `waiting` bool, optional */
            @Nullable public final Boolean waiting;
            /** 4 `taken_out` bool, optional */
            @Nullable public final Boolean takenOut;

            GroupReach(@Nullable Boolean shared, @Nullable Boolean waiting, @Nullable Boolean takenOut) {
                super(Descs.Q_GROUP_REACH_REPLY);
                this.shared = shared;
                this.waiting = waiting;
                this.takenOut = takenOut;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {shared, waiting, takenOut};
            }
        }

        /** What `group-add` answers. */
        public static final class GroupAdd extends Typed {
            /** 2 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            GroupAdd(@Nullable List<Records.SameName> sameName) {
                super(Descs.Q_GROUP_ADD_REPLY);
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {sameName};
            }
        }

        /** What `group-remove` answers. */
        public static final class GroupRemove extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `left_out` [bytes (32)] */
            @NotNull public final List<byte[]> leftOut;
            /** 4 `was` bytes (32) */
            @NotNull public final byte[] was;

            GroupRemove(@NotNull byte[] group, @NotNull List<byte[]> leftOut, @NotNull byte[] was) {
                super(Descs.Q_GROUP_REMOVE_REPLY);
                this.group = group;
                this.leftOut = leftOut;
                this.was = was;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, leftOut, was};
            }
        }

        /** What `group-members` answers. */
        public static final class GroupMembers extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `members` [*member*] */
            @NotNull public final List<Records.Member> members;
            /** 4 `name` text */
            @NotNull public final String name;
            /** 5 `more` bool */
            public final boolean more;
            /** 6 `next` uint, optional */
            @Nullable public final Long next;

            GroupMembers(@NotNull byte[] group, @NotNull List<Records.Member> members, @NotNull String name, boolean more, @Nullable Long next) {
                super(Descs.Q_GROUP_MEMBERS_REPLY);
                this.group = group;
                this.members = members;
                this.name = name;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, members, name, more, next};
            }
        }

        /** What `group-connect` answers. */
        public static final class GroupConnect extends Typed {
            /** 2 `asked` bool, optional */
            @Nullable public final Boolean asked;

            GroupConnect(@Nullable Boolean asked) {
                super(Descs.Q_GROUP_CONNECT_REPLY);
                this.asked = asked;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {asked};
            }
        }

        /** What `group-role` answers. */
        public static final class GroupRole extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `was` bytes (32), optional */
            @Nullable public final byte[] was;

            GroupRole(@NotNull byte[] group, @Nullable byte[] was) {
                super(Descs.Q_GROUP_ROLE_REPLY);
                this.group = group;
                this.was = was;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, was};
            }
        }

        /** What `group-post-again` answers. */
        public static final class GroupPostAgain extends Typed {
            /** 2 `posted` uint */
            public final long posted;

            GroupPostAgain(long posted) {
                super(Descs.Q_GROUP_POST_AGAIN_REPLY);
                this.posted = posted;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {posted};
            }
        }

        /** What `group-confirm-move` answers. */
        public static final class GroupConfirmMove extends Typed {
            /** 2 `kept` uint */
            public final long kept;

            GroupConfirmMove(long kept) {
                super(Descs.Q_GROUP_CONFIRM_MOVE_REPLY);
                this.kept = kept;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {kept};
            }
        }

        /** What `group-leaving` answers. */
        public static final class GroupLeaving extends Typed {
            /** 2 `admins` [text] */
            @NotNull public final List<String> admins;
            /** 3 `choose_admin` bool */
            public final boolean chooseAdmin;
            /** 4 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 5 `name` text */
            @NotNull public final String name;
            /** 6 `relayed_for` [*relayed for*] */
            @NotNull public final List<Records.RelayedFor> relayedFor;

            GroupLeaving(@NotNull List<String> admins, boolean chooseAdmin, @NotNull byte[] group, @NotNull String name, @NotNull List<Records.RelayedFor> relayedFor) {
                super(Descs.Q_GROUP_LEAVING_REPLY);
                this.admins = admins;
                this.chooseAdmin = chooseAdmin;
                this.group = group;
                this.name = name;
                this.relayedFor = relayedFor;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {admins, chooseAdmin, group, name, relayedFor};
            }
        }

        /** What `group-rejoin` answers. */
        public static final class GroupRejoin extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `name` text */
            @NotNull public final String name;
            /** 4 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;
            /** 5 `shared` bool, optional */
            @Nullable public final Boolean shared;
            /** 6 `waiting` bool, optional */
            @Nullable public final Boolean waiting;
            /** 7 `suite` uint, optional */
            @Nullable public final Long suite;

            GroupRejoin(@NotNull byte[] group, @NotNull String name, @Nullable List<Records.SameName> sameName, @Nullable Boolean shared, @Nullable Boolean waiting, @Nullable Long suite) {
                super(Descs.Q_GROUP_REJOIN_REPLY);
                this.group = group;
                this.name = name;
                this.sameName = sameName;
                this.shared = shared;
                this.waiting = waiting;
                this.suite = suite;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, name, sameName, shared, waiting, suite};
            }
        }

        /** What `locked-out` answers. */
        public static final class LockedOut extends Typed {
            /** 2 `notices` [*locked out notice*] */
            @NotNull public final List<Records.LockedOutNotice> notices;
            /** 3 `you` [*locked out*] */
            @NotNull public final List<Records.LockedOut> you;

            LockedOut(@NotNull List<Records.LockedOutNotice> notices, @NotNull List<Records.LockedOut> you) {
                super(Descs.Q_LOCKED_OUT_REPLY);
                this.notices = notices;
                this.you = you;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {notices, you};
            }
        }

        /** What `refresh` answers. */
        public static final class Refresh extends Typed {
            /** 2 `epoch` bytes (16) */
            @NotNull public final byte[] epoch;
            /** 3 `left_out` [text] */
            @NotNull public final List<String> leftOut;
            /** 4 `space` bytes (32) */
            @NotNull public final byte[] space;

            Refresh(@NotNull byte[] epoch, @NotNull List<String> leftOut, @NotNull byte[] space) {
                super(Descs.Q_REFRESH_REPLY);
                this.epoch = epoch;
                this.leftOut = leftOut;
                this.space = space;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {epoch, leftOut, space};
            }
        }

        /** What `group-move` answers. */
        public static final class GroupMove extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `was` bytes (32) */
            @NotNull public final byte[] was;

            GroupMove(@NotNull byte[] group, @NotNull byte[] was) {
                super(Descs.Q_GROUP_MOVE_REPLY);
                this.group = group;
                this.was = was;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, was};
            }
        }

        /** What `group-start-fresh` answers. */
        public static final class GroupStartFresh extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;

            GroupStartFresh(@NotNull byte[] group) {
                super(Descs.Q_GROUP_START_FRESH_REPLY);
                this.group = group;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group};
            }
        }

        /** What `call` answers. */
        public static final class Call extends Typed {
            /** 2 `call` *call*, optional */
            @Nullable public final Records.Call call;
            /** 3 `ended` *call ended*, optional */
            @Nullable public final Records.CallEnded ended;

            Call(@Nullable Records.Call call, @Nullable Records.CallEnded ended) {
                super(Descs.Q_CALL_REPLY);
                this.call = call;
                this.ended = ended;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {call, ended};
            }
        }

        /** What `clip-copy` answers. */
        public static final class ClipCopy extends Typed {
            /** 2 `devices` uint */
            public final long devices;

            ClipCopy(long devices) {
                super(Descs.Q_CLIP_COPY_REPLY);
                this.devices = devices;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {devices};
            }
        }

        /** What `clip` answers. */
        public static final class Clip extends Typed {
            /** 2 `from` text, optional */
            @Nullable public final String from;
            /** 3 `here` bool, optional */
            @Nullable public final Boolean here;
            /** 4 `seconds` uint, optional */
            @Nullable public final Long seconds;
            /** 5 `text` text, optional */
            @Nullable public final String text;

            Clip(@Nullable String from, @Nullable Boolean here, @Nullable Long seconds, @Nullable String text) {
                super(Descs.Q_CLIP_REPLY);
                this.from = from;
                this.here = here;
                this.seconds = seconds;
                this.text = text;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {from, here, seconds, text};
            }
        }

        /** What `files` answers. */
        public static final class Files extends Typed {
            /** 2 `files` [*file*] */
            @NotNull public final List<Records.File> files;
            /** 3 `path` text */
            @NotNull public final String path;
            /** 4 `place` *place* */
            @NotNull public final Records.Place place;
            /** 5 `more` bool */
            public final boolean more;
            /** 6 `next` uint, optional */
            @Nullable public final Long next;

            Files(@NotNull List<Records.File> files, @NotNull String path, @NotNull Records.Place place, boolean more, @Nullable Long next) {
                super(Descs.Q_FILES_REPLY);
                this.files = files;
                this.path = path;
                this.place = place;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {files, path, place, more, next};
            }
        }

        /** What `mkdir` answers. */
        public static final class Mkdir extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Mkdir(@NotNull String path) {
                super(Descs.Q_MKDIR_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `move` answers. */
        public static final class Move extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Move(@NotNull String path) {
                super(Descs.Q_MOVE_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `remove` answers. */
        public static final class Remove extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Remove(@NotNull String path) {
                super(Descs.Q_REMOVE_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `copy` answers. */
        public static final class Copy extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Copy(@NotNull String path) {
                super(Descs.Q_COPY_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `put` answers. */
        public static final class Put extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Put(@NotNull String path) {
                super(Descs.Q_PUT_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `save` answers. */
        public static final class Save extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;
            /** 3 `size` uint */
            public final long size;

            Save(@NotNull String path, long size) {
                super(Descs.Q_SAVE_REPLY);
                this.path = path;
                this.size = size;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path, size};
            }
        }

        /** What `write` answers. */
        public static final class Write extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Write(@NotNull String path) {
                super(Descs.Q_WRITE_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `share` answers. */
        public static final class Share extends Typed {
            /** 2 `message` bool */
            public final boolean message;
            /** 3 `path` text */
            @NotNull public final String path;

            Share(boolean message, @NotNull String path) {
                super(Descs.Q_SHARE_REPLY);
                this.message = message;
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {message, path};
            }
        }

        /** What `mount` answers. */
        public static final class Mount extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;

            Mount(@NotNull String path) {
                super(Descs.Q_MOUNT_REPLY);
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path};
            }
        }

        /** What `flush` answers. */
        public static final class Flush extends Typed {
            /** 2 `entries` uint */
            public final long entries;

            Flush(long entries) {
                super(Descs.Q_FLUSH_REPLY);
                this.entries = entries;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {entries};
            }
        }

        /** What `conflicts` answers. */
        public static final class Conflicts extends Typed {
            /** 2 `conflicts` [*conflict*] */
            @NotNull public final List<Records.Conflict> conflicts;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            Conflicts(@NotNull List<Records.Conflict> conflicts, boolean more, @Nullable Long next) {
                super(Descs.Q_CONFLICTS_REPLY);
                this.conflicts = conflicts;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {conflicts, more, next};
            }
        }

        /** What `history` answers. */
        public static final class History extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;
            /** 3 `versions` [*version*] */
            @NotNull public final List<Records.Version> versions;
            /** 4 `more` bool */
            public final boolean more;
            /** 5 `next` uint, optional */
            @Nullable public final Long next;

            History(@NotNull String path, @NotNull List<Records.Version> versions, boolean more, @Nullable Long next) {
                super(Descs.Q_HISTORY_REPLY);
                this.path = path;
                this.versions = versions;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path, versions, more, next};
            }
        }

        /** What `restore` answers. */
        public static final class Restore extends Typed {
            /** 2 `path` text */
            @NotNull public final String path;
            /** 3 `version` uint */
            public final long version;

            Restore(@NotNull String path, long version) {
                super(Descs.Q_RESTORE_REPLY);
                this.path = path;
                this.version = version;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {path, version};
            }
        }

        /** What `pin` answers. */
        public static final class Pin extends Typed {
            /** 2 `on_demand` bool */
            public final boolean onDemand;
            /** 3 `path` text */
            @NotNull public final String path;

            Pin(boolean onDemand, @NotNull String path) {
                super(Descs.Q_PIN_REPLY);
                this.onDemand = onDemand;
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {onDemand, path};
            }
        }

        /** What `unpin` answers. */
        public static final class Unpin extends Typed {
            /** 2 `on_demand` bool */
            public final boolean onDemand;
            /** 3 `path` text */
            @NotNull public final String path;

            Unpin(boolean onDemand, @NotNull String path) {
                super(Descs.Q_UNPIN_REPLY);
                this.onDemand = onDemand;
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {onDemand, path};
            }
        }

        /** What `retention` answers. */
        public static final class Retention extends Typed {
            /** 2 `retention` text */
            @NotNull public final String retention;

            Retention(@NotNull String retention) {
                super(Descs.Q_RETENTION_REPLY);
                this.retention = retention;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {retention};
            }
        }

        /** What `keep-old` answers. */
        public static final class KeepOld extends Typed {
            /** 2 `keep` text */
            @NotNull public final String keep;

            KeepOld(@NotNull String keep) {
                super(Descs.Q_KEEP_OLD_REPLY);
                this.keep = keep;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {keep};
            }
        }

        /** What `free-space` answers. */
        public static final class FreeSpace extends Typed {
            /** 2 `bytes` uint */
            public final long bytes;
            /** 3 `deleted` bool, optional */
            @Nullable public final Boolean deleted;
            /** 4 `left` uint, optional */
            @Nullable public final Long left;
            /** 5 `objects` uint */
            public final long objects;
            /** 6 `only_here` *only here*, optional */
            @Nullable public final Records.OnlyHere onlyHere;
            /** 7 `unchecked` bool, optional */
            @Nullable public final Boolean unchecked;
            /** 8 `unsure` [text], optional */
            @Nullable public final List<String> unsure;

            FreeSpace(long bytes, @Nullable Boolean deleted, @Nullable Long left, long objects, @Nullable Records.OnlyHere onlyHere, @Nullable Boolean unchecked, @Nullable List<String> unsure) {
                super(Descs.Q_FREE_SPACE_REPLY);
                this.bytes = bytes;
                this.deleted = deleted;
                this.left = left;
                this.objects = objects;
                this.onlyHere = onlyHere;
                this.unchecked = unchecked;
                this.unsure = unsure;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {bytes, deleted, left, objects, onlyHere, unchecked, unsure};
            }
        }

        /** What `space-usage` answers. */
        public static final class SpaceUsage extends Typed {
            /** 2 `spaces` [*space usage*] */
            @NotNull public final List<Records.SpaceUsage> spaces;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            SpaceUsage(@NotNull List<Records.SpaceUsage> spaces, boolean more, @Nullable Long next) {
                super(Descs.Q_SPACE_USAGE_REPLY);
                this.spaces = spaces;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {spaces, more, next};
            }
        }

        /** What `history-empty` answers. */
        public static final class HistoryEmpty extends Typed {
            /** 2 `bytes` uint */
            public final long bytes;
            /** 3 `left` uint */
            public final long left;
            /** 4 `objects` uint */
            public final long objects;

            HistoryEmpty(long bytes, long left, long objects) {
                super(Descs.Q_HISTORY_EMPTY_REPLY);
                this.bytes = bytes;
                this.left = left;
                this.objects = objects;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {bytes, left, objects};
            }
        }

        /** What `light` answers. */
        public static final class Light extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `light` bool */
            public final boolean light;
            /** 4 `started` bool */
            public final boolean started;
            /** 5 `checkpoint` bytes (32), optional */
            @Nullable public final byte[] checkpoint;
            /** 6 `entries` uint */
            public final long entries;
            /** 7 `skeletons` uint */
            public final long skeletons;
            /** 8 `by_id` uint */
            public final long byId;
            /** 9 `bytes` uint */
            public final long bytes;
            /** 10 `stale` text, optional */
            @Nullable public final String stale;
            /** 11 `fetching` bool */
            public final boolean fetching;
            /** 12 `full_holders` [text] */
            @NotNull public final List<String> fullHolders;
            /** 13 `no_full_holder` bool */
            public final boolean noFullHolder;

            Light(@NotNull byte[] space, boolean light, boolean started, @Nullable byte[] checkpoint, long entries, long skeletons, long byId, long bytes, @Nullable String stale, boolean fetching, @NotNull List<String> fullHolders, boolean noFullHolder) {
                super(Descs.Q_LIGHT_REPLY);
                this.space = space;
                this.light = light;
                this.started = started;
                this.checkpoint = checkpoint;
                this.entries = entries;
                this.skeletons = skeletons;
                this.byId = byId;
                this.bytes = bytes;
                this.stale = stale;
                this.fetching = fetching;
                this.fullHolders = fullHolders;
                this.noFullHolder = noFullHolder;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, light, started, checkpoint, entries, skeletons, byId, bytes, stale, fetching, fullHolders, noFullHolder};
            }
        }

        /** What `copies` answers. */
        public static final class Copies extends Typed {
            /** 2 `away` uint */
            public final long away;
            /** 3 `away_chosen` bool */
            public final boolean awayChosen;
            /** 4 `copies` uint */
            public final long copies;
            /** 5 `copies_chosen` bool */
            public final boolean copiesChosen;
            /** 6 `space_copies` uint, optional */
            @Nullable public final Long spaceCopies;

            Copies(long away, boolean awayChosen, long copies, boolean copiesChosen, @Nullable Long spaceCopies) {
                super(Descs.Q_COPIES_REPLY);
                this.away = away;
                this.awayChosen = awayChosen;
                this.copies = copies;
                this.copiesChosen = copiesChosen;
                this.spaceCopies = spaceCopies;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {away, awayChosen, copies, copiesChosen, spaceCopies};
            }
        }

        /** What `guardians` answers. */
        public static final class Guardians extends Typed {
            /** 2 `asked` [text] */
            @NotNull public final List<String> asked;
            /** 3 `changes` [*guardian change*] */
            @NotNull public final List<Records.GuardianChange> changes;
            /** 4 `copy_full` [text] */
            @NotNull public final List<String> copyFull;
            /** 5 `data` bool */
            public final boolean data;
            /** 6 `delay` uint */
            public final long delay;
            /** 7 `delay_text` text */
            @NotNull public final String delayText;
            /** 8 `frozen` bool */
            public final boolean frozen;
            /** 9 `guardians` uint */
            public final long guardians;
            /** 10 `names` [text] */
            @NotNull public final List<String> names;
            /** 11 `ready` [text] */
            @NotNull public final List<String> ready;
            /** 12 `recoveries` [*recovery*] */
            @NotNull public final List<Records.Recovery> recoveries;
            /** 13 `threshold` uint */
            public final long threshold;
            /** 14 `asked_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> askedIds;
            /** 15 `ready_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> readyIds;
            /** 16 `ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> ids;

            Guardians(@NotNull List<String> asked, @NotNull List<Records.GuardianChange> changes, @NotNull List<String> copyFull, boolean data, long delay, @NotNull String delayText, boolean frozen, long guardians, @NotNull List<String> names, @NotNull List<String> ready, @NotNull List<Records.Recovery> recoveries, long threshold, @Nullable List<byte[]> askedIds, @Nullable List<byte[]> readyIds, @Nullable List<byte[]> ids) {
                super(Descs.Q_GUARDIANS_REPLY);
                this.asked = asked;
                this.changes = changes;
                this.copyFull = copyFull;
                this.data = data;
                this.delay = delay;
                this.delayText = delayText;
                this.frozen = frozen;
                this.guardians = guardians;
                this.names = names;
                this.ready = ready;
                this.recoveries = recoveries;
                this.threshold = threshold;
                this.askedIds = askedIds;
                this.readyIds = readyIds;
                this.ids = ids;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {asked, changes, copyFull, data, delay, delayText, frozen, guardians, names, ready, recoveries, threshold, askedIds, readyIds, ids};
            }
        }

        /** What `guardians-set` answers. */
        public static final class GuardiansSet extends Typed {
            /** 2 `delay` uint */
            public final long delay;
            /** 3 `delay_text` text */
            @NotNull public final String delayText;
            /** 4 `names` [text] */
            @NotNull public final List<String> names;
            /** 5 `pending` bool */
            public final boolean pending;
            /** 6 `threshold` uint */
            public final long threshold;

            GuardiansSet(long delay, @NotNull String delayText, @NotNull List<String> names, boolean pending, long threshold) {
                super(Descs.Q_GUARDIANS_SET_REPLY);
                this.delay = delay;
                this.delayText = delayText;
                this.names = names;
                this.pending = pending;
                this.threshold = threshold;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {delay, delayText, names, pending, threshold};
            }
        }

        /** What `guardians-ask` answers. */
        public static final class GuardiansAsk extends Typed {
            /** 2 `name` text */
            @NotNull public final String name;

            GuardiansAsk(@NotNull String name) {
                super(Descs.Q_GUARDIANS_ASK_REPLY);
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {name};
            }
        }

        /** What `guarding` answers. */
        public static final class Guarding extends Typed {
            /** 2 `accepted` [text] */
            @NotNull public final List<String> accepted;
            /** 3 `asked` [text] */
            @NotNull public final List<String> asked;
            /** 4 `guarding` [*guarded*] */
            @NotNull public final List<Records.Guarded> guarding;
            /** 5 `named_in_change` [text] */
            @NotNull public final List<String> namedInChange;
            /** 6 `now_ms` uint */
            public final long nowMs;
            /** 7 `no_longer_needed` [*no longer needed*] */
            @NotNull public final List<Records.NoLongerNeeded> noLongerNeeded;
            /** 8 `lost_held` [text], optional */
            @Nullable public final List<String> lostHeld;
            /** 9 `lost_held_words` text, optional */
            @Nullable public final String lostHeldWords;
            /** 10 `asked_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> askedIds;

            Guarding(@NotNull List<String> accepted, @NotNull List<String> asked, @NotNull List<Records.Guarded> guarding, @NotNull List<String> namedInChange, long nowMs, @NotNull List<Records.NoLongerNeeded> noLongerNeeded, @Nullable List<String> lostHeld, @Nullable String lostHeldWords, @Nullable List<byte[]> askedIds) {
                super(Descs.Q_GUARDING_REPLY);
                this.accepted = accepted;
                this.asked = asked;
                this.guarding = guarding;
                this.namedInChange = namedInChange;
                this.nowMs = nowMs;
                this.noLongerNeeded = noLongerNeeded;
                this.lostHeld = lostHeld;
                this.lostHeldWords = lostHeldWords;
                this.askedIds = askedIds;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {accepted, asked, guarding, namedInChange, nowMs, noLongerNeeded, lostHeld, lostHeldWords, askedIds};
            }
        }

        /** What `guarding-invite` answers. */
        public static final class GuardingInvite extends Typed {
            /** 2 `code` text */
            @NotNull public final String code;
            /** 3 `name` text */
            @NotNull public final String name;

            GuardingInvite(@NotNull String code, @NotNull String name) {
                super(Descs.Q_GUARDING_INVITE_REPLY);
                this.code = code;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {code, name};
            }
        }

        /** What `guarding-accept` answers. */
        public static final class GuardingAccept extends Typed {
            /** 2 `already` bool */
            public final boolean already;
            /** 3 `name` text */
            @NotNull public final String name;
            /** 4 `persona` bytes (32) */
            @NotNull public final byte[] persona;

            GuardingAccept(boolean already, @NotNull String name, @NotNull byte[] persona) {
                super(Descs.Q_GUARDING_ACCEPT_REPLY);
                this.already = already;
                this.name = name;
                this.persona = persona;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {already, name, persona};
            }
        }

        /** What `guarding-confirm-change` answers. */
        public static final class GuardingConfirmChange extends Typed {
            /** 2 `accepted` [text] */
            @NotNull public final List<String> accepted;
            /** 3 `asked` [text] */
            @NotNull public final List<String> asked;
            /** 4 `guarding` [*guarded*] */
            @NotNull public final List<Records.Guarded> guarding;
            /** 5 `named_in_change` [text] */
            @NotNull public final List<String> namedInChange;
            /** 6 `now_ms` uint */
            public final long nowMs;
            /** 7 `no_longer_needed` [*no longer needed*] */
            @NotNull public final List<Records.NoLongerNeeded> noLongerNeeded;
            /** 8 `lost_held` [text], optional */
            @Nullable public final List<String> lostHeld;
            /** 9 `lost_held_words` text, optional */
            @Nullable public final String lostHeldWords;
            /** 10 `asked_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> askedIds;

            GuardingConfirmChange(@NotNull List<String> accepted, @NotNull List<String> asked, @NotNull List<Records.Guarded> guarding, @NotNull List<String> namedInChange, long nowMs, @NotNull List<Records.NoLongerNeeded> noLongerNeeded, @Nullable List<String> lostHeld, @Nullable String lostHeldWords, @Nullable List<byte[]> askedIds) {
                super(Descs.Q_GUARDING_CONFIRM_CHANGE_REPLY);
                this.accepted = accepted;
                this.asked = asked;
                this.guarding = guarding;
                this.namedInChange = namedInChange;
                this.nowMs = nowMs;
                this.noLongerNeeded = noLongerNeeded;
                this.lostHeld = lostHeld;
                this.lostHeldWords = lostHeldWords;
                this.askedIds = askedIds;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {accepted, asked, guarding, namedInChange, nowMs, noLongerNeeded, lostHeld, lostHeldWords, askedIds};
            }
        }

        /** What `guarding-never` answers. */
        public static final class GuardingNever extends Typed {
            /** 2 `accepted` [text] */
            @NotNull public final List<String> accepted;
            /** 3 `asked` [text] */
            @NotNull public final List<String> asked;
            /** 4 `guarding` [*guarded*] */
            @NotNull public final List<Records.Guarded> guarding;
            /** 5 `named_in_change` [text] */
            @NotNull public final List<String> namedInChange;
            /** 6 `now_ms` uint */
            public final long nowMs;
            /** 7 `no_longer_needed` [*no longer needed*] */
            @NotNull public final List<Records.NoLongerNeeded> noLongerNeeded;
            /** 8 `lost_held` [text], optional */
            @Nullable public final List<String> lostHeld;
            /** 9 `lost_held_words` text, optional */
            @Nullable public final String lostHeldWords;
            /** 10 `asked_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> askedIds;

            GuardingNever(@NotNull List<String> accepted, @NotNull List<String> asked, @NotNull List<Records.Guarded> guarding, @NotNull List<String> namedInChange, long nowMs, @NotNull List<Records.NoLongerNeeded> noLongerNeeded, @Nullable List<String> lostHeld, @Nullable String lostHeldWords, @Nullable List<byte[]> askedIds) {
                super(Descs.Q_GUARDING_NEVER_REPLY);
                this.accepted = accepted;
                this.asked = asked;
                this.guarding = guarding;
                this.namedInChange = namedInChange;
                this.nowMs = nowMs;
                this.noLongerNeeded = noLongerNeeded;
                this.lostHeld = lostHeld;
                this.lostHeldWords = lostHeldWords;
                this.askedIds = askedIds;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {accepted, asked, guarding, namedInChange, nowMs, noLongerNeeded, lostHeld, lostHeldWords, askedIds};
            }
        }

        /** What `guarding-caution` answers. */
        public static final class GuardingCaution extends Typed {
            /** 2 `caution` text */
            @NotNull public final String caution;
            /** 3 `name` text */
            @NotNull public final String name;

            GuardingCaution(@NotNull String caution, @NotNull String name) {
                super(Descs.Q_GUARDING_CAUTION_REPLY);
                this.caution = caution;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {caution, name};
            }
        }

        /** What `guarding-endorse` answers. */
        public static final class GuardingEndorse extends Typed {
            /** 2 `accepted` [text] */
            @NotNull public final List<String> accepted;
            /** 3 `asked` [text] */
            @NotNull public final List<String> asked;
            /** 4 `guarding` [*guarded*] */
            @NotNull public final List<Records.Guarded> guarding;
            /** 5 `named_in_change` [text] */
            @NotNull public final List<String> namedInChange;
            /** 6 `now_ms` uint */
            public final long nowMs;
            /** 7 `no_longer_needed` [*no longer needed*] */
            @NotNull public final List<Records.NoLongerNeeded> noLongerNeeded;
            /** 8 `lost_held` [text], optional */
            @Nullable public final List<String> lostHeld;
            /** 9 `lost_held_words` text, optional */
            @Nullable public final String lostHeldWords;
            /** 10 `asked_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> askedIds;

            GuardingEndorse(@NotNull List<String> accepted, @NotNull List<String> asked, @NotNull List<Records.Guarded> guarding, @NotNull List<String> namedInChange, long nowMs, @NotNull List<Records.NoLongerNeeded> noLongerNeeded, @Nullable List<String> lostHeld, @Nullable String lostHeldWords, @Nullable List<byte[]> askedIds) {
                super(Descs.Q_GUARDING_ENDORSE_REPLY);
                this.accepted = accepted;
                this.asked = asked;
                this.guarding = guarding;
                this.namedInChange = namedInChange;
                this.nowMs = nowMs;
                this.noLongerNeeded = noLongerNeeded;
                this.lostHeld = lostHeld;
                this.lostHeldWords = lostHeldWords;
                this.askedIds = askedIds;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {accepted, asked, guarding, namedInChange, nowMs, noLongerNeeded, lostHeld, lostHeldWords, askedIds};
            }
        }

        /** What `guarding-confirm` answers. */
        public static final class GuardingConfirm extends Typed {
            /** 2 `accepted` [text] */
            @NotNull public final List<String> accepted;
            /** 3 `asked` [text] */
            @NotNull public final List<String> asked;
            /** 4 `guarding` [*guarded*] */
            @NotNull public final List<Records.Guarded> guarding;
            /** 5 `named_in_change` [text] */
            @NotNull public final List<String> namedInChange;
            /** 6 `now_ms` uint */
            public final long nowMs;
            /** 7 `no_longer_needed` [*no longer needed*] */
            @NotNull public final List<Records.NoLongerNeeded> noLongerNeeded;
            /** 8 `lost_held` [text], optional */
            @Nullable public final List<String> lostHeld;
            /** 9 `lost_held_words` text, optional */
            @Nullable public final String lostHeldWords;
            /** 10 `asked_ids` [bytes (8)], optional */
            @Nullable public final List<byte[]> askedIds;

            GuardingConfirm(@NotNull List<String> accepted, @NotNull List<String> asked, @NotNull List<Records.Guarded> guarding, @NotNull List<String> namedInChange, long nowMs, @NotNull List<Records.NoLongerNeeded> noLongerNeeded, @Nullable List<String> lostHeld, @Nullable String lostHeldWords, @Nullable List<byte[]> askedIds) {
                super(Descs.Q_GUARDING_CONFIRM_REPLY);
                this.accepted = accepted;
                this.asked = asked;
                this.guarding = guarding;
                this.namedInChange = namedInChange;
                this.nowMs = nowMs;
                this.noLongerNeeded = noLongerNeeded;
                this.lostHeld = lostHeld;
                this.lostHeldWords = lostHeldWords;
                this.askedIds = askedIds;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {accepted, asked, guarding, namedInChange, nowMs, noLongerNeeded, lostHeld, lostHeldWords, askedIds};
            }
        }

        /** What `recover` answers. */
        public static final class Recover extends Typed {
            // 11 `lost_at` uint: no longer used, never sent, passed over when read
            // 15 `successions` [*succession*]: no longer used, never sent, passed over when read
            /** 2 `asked` bool, optional */
            @Nullable public final Boolean asked;
            /** 3 `confirmed` uint, optional */
            @Nullable public final Long confirmed;
            /** 4 `endorsed` uint, optional */
            @Nullable public final Long endorsed;
            /** 5 `fingerprint` text, optional */
            @Nullable public final String fingerprint;
            /** 6 `guardians` uint, optional */
            @Nullable public final Long guardians;
            /** 7 `held` uint, optional */
            @Nullable public final Long held;
            /** 8 `helper` bool, optional */
            @Nullable public final Boolean helper;
            /** 9 `identity` bytes (32), optional */
            @Nullable public final byte[] identity;
            /** 10 `in_effect` bool, optional */
            @Nullable public final Boolean inEffect;
            /** 12 `lost_devices` [*lost device*], optional */
            @Nullable public final List<Records.LostDevice> lostDevices;
            /** 13 `pair_again` [*pair again*], optional */
            @Nullable public final List<Records.PairAgain> pairAgain;
            /** 14 `proposed` uint, optional */
            @Nullable public final Long proposed;
            /** 16 `threshold` uint, optional */
            @Nullable public final Long threshold;
            /** 17 `under_way` bool */
            public final boolean underWay;
            /** 18 `finished` bool, optional */
            @Nullable public final Boolean finished;
            /** 19 `words` text, optional */
            @Nullable public final String words;
            /** 20 `kept_changes` [*kept change*], optional */
            @Nullable public final List<Records.KeptChange> keptChanges;
            /** 21 `not_heard` [text], optional */
            @Nullable public final List<String> notHeard;
            /** 22 `confirm_from_ms` uint, optional */
            @Nullable public final Long confirmFromMs;
            /** 23 `now_ms` uint, optional */
            @Nullable public final Long nowMs;
            /** 24 `set_aside` [uint], optional */
            @Nullable public final List<Long> setAside;
            /** 25 `no_longer_had` [bytes (8)], optional */
            @Nullable public final List<byte[]> noLongerHad;
            /** 26 `still_had` [bytes (8)], optional */
            @Nullable public final List<byte[]> stillHad;
            /** 27 `restored` bool, optional */
            @Nullable public final Boolean restored;
            /** 28 `words_unreadable` text, optional */
            @Nullable public final String wordsUnreadable;
            /** 29 `kept_members` [*kept member*], optional */
            @Nullable public final List<Records.KeptMember> keptMembers;

            Recover(@Nullable Boolean asked, @Nullable Long confirmed, @Nullable Long endorsed, @Nullable String fingerprint, @Nullable Long guardians, @Nullable Long held, @Nullable Boolean helper, @Nullable byte[] identity, @Nullable Boolean inEffect, @Nullable List<Records.LostDevice> lostDevices, @Nullable List<Records.PairAgain> pairAgain, @Nullable Long proposed, @Nullable Long threshold, boolean underWay, @Nullable Boolean finished, @Nullable String words, @Nullable List<Records.KeptChange> keptChanges, @Nullable List<String> notHeard, @Nullable Long confirmFromMs, @Nullable Long nowMs, @Nullable List<Long> setAside, @Nullable List<byte[]> noLongerHad, @Nullable List<byte[]> stillHad, @Nullable Boolean restored, @Nullable String wordsUnreadable, @Nullable List<Records.KeptMember> keptMembers) {
                super(Descs.Q_RECOVER_REPLY);
                this.asked = asked;
                this.confirmed = confirmed;
                this.endorsed = endorsed;
                this.fingerprint = fingerprint;
                this.guardians = guardians;
                this.held = held;
                this.helper = helper;
                this.identity = identity;
                this.inEffect = inEffect;
                this.lostDevices = lostDevices;
                this.pairAgain = pairAgain;
                this.proposed = proposed;
                this.threshold = threshold;
                this.underWay = underWay;
                this.finished = finished;
                this.words = words;
                this.keptChanges = keptChanges;
                this.notHeard = notHeard;
                this.confirmFromMs = confirmFromMs;
                this.nowMs = nowMs;
                this.setAside = setAside;
                this.noLongerHad = noLongerHad;
                this.stillHad = stillHad;
                this.restored = restored;
                this.wordsUnreadable = wordsUnreadable;
                this.keptMembers = keptMembers;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {asked, confirmed, endorsed, fingerprint, guardians, held, helper, identity, inEffect, lostDevices, pairAgain, proposed, threshold, underWay, finished, words, keptChanges, notHeard, confirmFromMs, nowMs, setAside, noLongerHad, stillHad, restored, wordsUnreadable, keptMembers};
            }
        }

        /** What `recover-start` answers. */
        public static final class RecoverStart extends Typed {
            /** 2 `fingerprint` text */
            @NotNull public final String fingerprint;
            /** 3 `identity` bytes (32), optional */
            @Nullable public final byte[] identity;

            RecoverStart(@NotNull String fingerprint, @Nullable byte[] identity) {
                super(Descs.Q_RECOVER_START_REPLY);
                this.fingerprint = fingerprint;
                this.identity = identity;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {fingerprint, identity};
            }
        }

        /** What `recover-invite` answers. */
        public static final class RecoverInvite extends Typed {
            /** 2 `code` text */
            @NotNull public final String code;
            /** 3 `fingerprint` text */
            @NotNull public final String fingerprint;

            RecoverInvite(@NotNull String code, @NotNull String fingerprint) {
                super(Descs.Q_RECOVER_INVITE_REPLY);
                this.code = code;
                this.fingerprint = fingerprint;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {code, fingerprint};
            }
        }

        /** What `recover-cancel` answers. */
        public static final class RecoverCancel extends Typed {
            /** 2 `fingerprint` text, optional */
            @Nullable public final String fingerprint;

            RecoverCancel(@Nullable String fingerprint) {
                super(Descs.Q_RECOVER_CANCEL_REPLY);
                this.fingerprint = fingerprint;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {fingerprint};
            }
        }

        /** What `recover-finish` answers. */
        public static final class RecoverFinish extends Typed {
            /** 2 `account` bool */
            public final boolean account;
            /** 3 `lost_devices` [*lost device*] */
            @NotNull public final List<Records.LostDevice> lostDevices;
            /** 4 `pair_again` [*pair again*] */
            @NotNull public final List<Records.PairAgain> pairAgain;
            /** 5 `words` text */
            @NotNull public final String words;
            /** 6 `not_heard` [text], optional */
            @Nullable public final List<String> notHeard;

            RecoverFinish(boolean account, @NotNull List<Records.LostDevice> lostDevices, @NotNull List<Records.PairAgain> pairAgain, @NotNull String words, @Nullable List<String> notHeard) {
                super(Descs.Q_RECOVER_FINISH_REPLY);
                this.account = account;
                this.lostDevices = lostDevices;
                this.pairAgain = pairAgain;
                this.words = words;
                this.notHeard = notHeard;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {account, lostDevices, pairAgain, words, notHeard};
            }
        }

        /** What `recovery-sheet` answers. */
        public static final class RecoverySheet extends Typed {
            /** 2 `hosts` [*host*] */
            @NotNull public final List<Records.Host> hosts;

            RecoverySheet(@NotNull List<Records.Host> hosts) {
                super(Descs.Q_RECOVERY_SHEET_REPLY);
                this.hosts = hosts;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {hosts};
            }
        }

        /** What `restore-from-host` answers. */
        public static final class RestoreFromHost extends Typed {
            /** 2 `at` text */
            @NotNull public final String at;

            RestoreFromHost(@NotNull String at) {
                super(Descs.Q_RESTORE_FROM_HOST_REPLY);
                this.at = at;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {at};
            }
        }

        /** What `recover-undo` answers. */
        public static final class RecoverUndo extends Typed {
            /** 2 `group` bytes (32) */
            @NotNull public final byte[] group;
            /** 3 `kept_changes` [*kept change*] */
            @NotNull public final List<Records.KeptChange> keptChanges;

            RecoverUndo(@NotNull byte[] group, @NotNull List<Records.KeptChange> keptChanges) {
                super(Descs.Q_RECOVER_UNDO_REPLY);
                this.group = group;
                this.keptChanges = keptChanges;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {group, keptChanges};
            }
        }

        /** What `recover-kept-seen` answers. */
        public static final class RecoverKeptSeen extends Typed {
            /** 2 `kept_changes` [*kept change*] */
            @NotNull public final List<Records.KeptChange> keptChanges;
            /** 3 `kept_members` [*kept member*], optional */
            @Nullable public final List<Records.KeptMember> keptMembers;

            RecoverKeptSeen(@NotNull List<Records.KeptChange> keptChanges, @Nullable List<Records.KeptMember> keptMembers) {
                super(Descs.Q_RECOVER_KEPT_SEEN_REPLY);
                this.keptChanges = keptChanges;
                this.keptMembers = keptMembers;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {keptChanges, keptMembers};
            }
        }

        /** What `recover-stop-waiting` answers. */
        public static final class RecoverStopWaiting extends Typed {
            /** 2 `not_heard` [text] */
            @NotNull public final List<String> notHeard;
            /** 3 `stopped` [text] */
            @NotNull public final List<String> stopped;

            RecoverStopWaiting(@NotNull List<String> notHeard, @NotNull List<String> stopped) {
                super(Descs.Q_RECOVER_STOP_WAITING_REPLY);
                this.notHeard = notHeard;
                this.stopped = stopped;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {notHeard, stopped};
            }
        }

        /** What `review` answers. */
        public static final class Review extends Typed {
            /** 2 `spaces` [*review*] */
            @NotNull public final List<Records.Review> spaces;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            Review(@NotNull List<Records.Review> spaces, boolean more, @Nullable Long next) {
                super(Descs.Q_REVIEW_REPLY);
                this.spaces = spaces;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {spaces, more, next};
            }
        }

        /** What `review-keep` answers. */
        public static final class ReviewKeep extends Typed {
            /** 2 `kept` uint */
            public final long kept;

            ReviewKeep(long kept) {
                super(Descs.Q_REVIEW_KEEP_REPLY);
                this.kept = kept;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {kept};
            }
        }

        /** What `recover-steps` answers. */
        public static final class RecoverSteps extends Typed {
            /** 2 `set_aside` [uint] */
            @NotNull public final List<Long> setAside;
            /** 3 `no_longer_had` [bytes (8)] */
            @NotNull public final List<byte[]> noLongerHad;
            /** 4 `still_had` [bytes (8)] */
            @NotNull public final List<byte[]> stillHad;

            RecoverSteps(@NotNull List<Long> setAside, @NotNull List<byte[]> noLongerHad, @NotNull List<byte[]> stillHad) {
                super(Descs.Q_RECOVER_STEPS_REPLY);
                this.setAside = setAside;
                this.noLongerHad = noLongerHad;
                this.stillHad = stillHad;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {setAside, noLongerHad, stillHad};
            }
        }

        /** What `router` answers. */
        public static final class Router extends Typed {
            /** 2 `error` text, optional */
            @Nullable public final String error;
            /** 3 `everywhere` bool */
            public final boolean everywhere;
            /** 4 `external` text, optional */
            @Nullable public final String external;
            /** 5 `named` [text] */
            @NotNull public final List<String> named;
            /** 6 `network` *network* */
            @NotNull public final Records.Network network;
            /** 7 `on` bool */
            public final boolean on;
            /** 8 `protocol` text, optional */
            @Nullable public final String protocol;
            /** 9 `seconds_left` uint, optional */
            @Nullable public final Long secondsLeft;
            /** 10 `this_device` bool */
            public final boolean thisDevice;

            Router(@Nullable String error, boolean everywhere, @Nullable String external, @NotNull List<String> named, @NotNull Records.Network network, boolean on, @Nullable String protocol, @Nullable Long secondsLeft, boolean thisDevice) {
                super(Descs.Q_ROUTER_REPLY);
                this.error = error;
                this.everywhere = everywhere;
                this.external = external;
                this.named = named;
                this.network = network;
                this.on = on;
                this.protocol = protocol;
                this.secondsLeft = secondsLeft;
                this.thisDevice = thisDevice;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {error, everywhere, external, named, network, on, protocol, secondsLeft, thisDevice};
            }
        }

        /** What `bluetooth` answers. */
        public static final class Bluetooth extends Typed {
            /** 2 `available` bool, optional */
            @Nullable public final Boolean available;
            /** 3 `channels_in` uint */
            public final long channelsIn;
            /** 4 `error` text, optional */
            @Nullable public final String error;
            /** 5 `mode` text */
            @NotNull public final String mode;
            /** 6 `on` bool */
            public final boolean on;
            /** 7 `psm` uint, optional */
            @Nullable public final Long psm;
            /** 8 `radio` text, optional */
            @Nullable public final String radio;
            /** 9 `recognized` uint */
            public final long recognized;
            /** 10 `seen` uint */
            public final long seen;
            /** 11 `why_not` text, optional */
            @Nullable public final String whyNot;
            /** 12 `windows` uint */
            public final long windows;
            /** 13 `too_old` bool, optional */
            @Nullable public final Boolean tooOld;

            Bluetooth(@Nullable Boolean available, long channelsIn, @Nullable String error, @NotNull String mode, boolean on, @Nullable Long psm, @Nullable String radio, long recognized, long seen, @Nullable String whyNot, long windows, @Nullable Boolean tooOld) {
                super(Descs.Q_BLUETOOTH_REPLY);
                this.available = available;
                this.channelsIn = channelsIn;
                this.error = error;
                this.mode = mode;
                this.on = on;
                this.psm = psm;
                this.radio = radio;
                this.recognized = recognized;
                this.seen = seen;
                this.whyNot = whyNot;
                this.windows = windows;
                this.tooOld = tooOld;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {available, channelsIn, error, mode, on, psm, radio, recognized, seen, whyNot, windows, tooOld};
            }
        }

        /** What `network` answers. */
        public static final class Network extends Typed {
            /** 2 `answered` bool, optional */
            @Nullable public final Boolean answered;
            /** 3 `ask` bool */
            public final boolean ask;
            /** 4 `known` bool */
            public final boolean known;
            /** 5 `mine` bool */
            public final boolean mine;
            /** 6 `name` text, optional */
            @Nullable public final String name;
            /** 7 `router` text, optional */
            @Nullable public final String router;
            /** 8 `routers` bool */
            public final boolean routers;

            Network(@Nullable Boolean answered, boolean ask, boolean known, boolean mine, @Nullable String name, @Nullable String router, boolean routers) {
                super(Descs.Q_NETWORK_REPLY);
                this.answered = answered;
                this.ask = ask;
                this.known = known;
                this.mine = mine;
                this.name = name;
                this.router = router;
                this.routers = routers;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {answered, ask, known, mine, name, router, routers};
            }
        }

        /** What `host` answers. */
        public static final class Host extends Typed {
            /** 2 `hosts` [*host*] */
            @NotNull public final List<Records.Host> hosts;
            /** 3 `warnings` [text] */
            @NotNull public final List<String> warnings;

            Host(@NotNull List<Records.Host> hosts, @NotNull List<String> warnings) {
                super(Descs.Q_HOST_REPLY);
                this.hosts = hosts;
                this.warnings = warnings;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {hosts, warnings};
            }
        }

        /** What `host-off` answers. */
        public static final class HostOff extends Typed {
            /** 2 `hosts` [*host*] */
            @NotNull public final List<Records.Host> hosts;

            HostOff(@NotNull List<Records.Host> hosts) {
                super(Descs.Q_HOST_OFF_REPLY);
                this.hosts = hosts;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {hosts};
            }
        }

        /** What `peer-add` answers. */
        public static final class PeerAdd extends Typed {
            /** 2 `addr` text */
            @NotNull public final String addr;

            PeerAdd(@NotNull String addr) {
                super(Descs.Q_PEER_ADD_REPLY);
                this.addr = addr;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {addr};
            }
        }

        /** What `peer-list` answers. */
        public static final class PeerList extends Typed {
            /** 2 `peers` [*peer*] */
            @NotNull public final List<Records.Peer> peers;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            PeerList(@NotNull List<Records.Peer> peers, boolean more, @Nullable Long next) {
                super(Descs.Q_PEER_LIST_REPLY);
                this.peers = peers;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {peers, more, next};
            }
        }

        /** What `host-offer` answers. */
        public static final class HostOffer extends Typed {
            /** 2 `devices` [text] */
            @NotNull public final List<String> devices;
            /** 3 `sees` text */
            @NotNull public final String sees;
            /** 4 `on` [*hostable*] */
            @NotNull public final List<Records.Hostable> on;

            HostOffer(@NotNull List<String> devices, @NotNull String sees, @NotNull List<Records.Hostable> on) {
                super(Descs.Q_HOST_OFFER_REPLY);
                this.devices = devices;
                this.sees = sees;
                this.on = on;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {devices, sees, on};
            }
        }

        /** What `host-accept` answers. */
        public static final class HostAccept extends Typed {
            /** 2 `sees` text */
            @NotNull public final String sees;

            HostAccept(@NotNull String sees) {
                super(Descs.Q_HOST_ACCEPT_REPLY);
                this.sees = sees;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {sees};
            }
        }

        /** What `host-end` answers. */
        public static final class HostEnd extends Typed {
            /** 2 `ended` bool */
            public final boolean ended;

            HostEnd(boolean ended) {
                super(Descs.Q_HOST_END_REPLY);
                this.ended = ended;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {ended};
            }
        }

        /** What `hosting` answers. */
        public static final class Hosting extends Typed {
            /** 2 `can` [text] */
            @NotNull public final List<String> can;
            /** 3 `hosting` [*hosting*] */
            @NotNull public final List<Records.Hosting> hosting;
            /** 4 `why_not` text, optional */
            @Nullable public final String whyNot;
            /** 5 `devices` [*hostable*] */
            @NotNull public final List<Records.Hostable> devices;

            Hosting(@NotNull List<String> can, @NotNull List<Records.Hosting> hosting, @Nullable String whyNot, @NotNull List<Records.Hostable> devices) {
                super(Descs.Q_HOSTING_REPLY);
                this.can = can;
                this.hosting = hosting;
                this.whyNot = whyNot;
                this.devices = devices;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {can, hosting, whyNot, devices};
            }
        }

        /** What `store-offer` answers. */
        public static final class StoreOffer extends Typed {
            /** 2 `on` [*storing device*] */
            @NotNull public final List<Records.StoringDevice> on;
            /** 3 `sees` text */
            @NotNull public final String sees;
            /** 4 `keeps` text */
            @NotNull public final String keeps;
            /** 5 `bytes` uint */
            public final long bytes;
            /** 6 `days` uint */
            public final long days;

            StoreOffer(@NotNull List<Records.StoringDevice> on, @NotNull String sees, @NotNull String keeps, long bytes, long days) {
                super(Descs.Q_STORE_OFFER_REPLY);
                this.on = on;
                this.sees = sees;
                this.keeps = keeps;
                this.bytes = bytes;
                this.days = days;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {on, sees, keeps, bytes, days};
            }
        }

        /** What `store-accept` answers. */
        public static final class StoreAccept extends Typed {
            /** 2 `sees` text */
            @NotNull public final String sees;

            StoreAccept(@NotNull String sees) {
                super(Descs.Q_STORE_ACCEPT_REPLY);
                this.sees = sees;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {sees};
            }
        }

        /** What `store-end` answers. */
        public static final class StoreEnd extends Typed {
            /** 2 `ended` bool */
            public final boolean ended;
            /** 3 `deleted` uint, optional */
            @Nullable public final Long deleted;

            StoreEnd(boolean ended, @Nullable Long deleted) {
                super(Descs.Q_STORE_END_REPLY);
                this.ended = ended;
                this.deleted = deleted;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {ended, deleted};
            }
        }

        /** What `storing` answers. */
        public static final class Storing extends Typed {
            /** 2 `storing` [*storing*] */
            @NotNull public final List<Records.Storing> storing;
            /** 3 `can` [text] */
            @NotNull public final List<String> can;
            /** 4 `why_not` text, optional */
            @Nullable public final String whyNot;
            /** 5 `sees` text, optional */
            @Nullable public final String sees;
            /** 6 `keeps` text, optional */
            @Nullable public final String keeps;

            Storing(@NotNull List<Records.Storing> storing, @NotNull List<String> can, @Nullable String whyNot, @Nullable String sees, @Nullable String keeps) {
                super(Descs.Q_STORING_REPLY);
                this.storing = storing;
                this.can = can;
                this.whyNot = whyNot;
                this.sees = sees;
                this.keeps = keeps;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {storing, can, whyNot, sees, keeps};
            }
        }

        /** What `store-sheet` answers. */
        public static final class StoreSheet extends Typed {
            /** 2 `devices` [*host*] */
            @NotNull public final List<Records.Host> devices;

            StoreSheet(@NotNull List<Records.Host> devices) {
                super(Descs.Q_STORE_SHEET_REPLY);
                this.devices = devices;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {devices};
            }
        }

        /** What `inspect-on` answers. */
        public static final class InspectOn extends Typed {
            /** 2 `token` bytes (32) */
            @NotNull public final byte[] token;
            /** 3 `until` uint */
            public final long until;

            InspectOn(@NotNull byte[] token, long until) {
                super(Descs.Q_INSPECT_ON_REPLY);
                this.token = token;
                this.until = until;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {token, until};
            }
        }

        /** What `inspect-off` answers. */
        public static final class InspectOff extends Typed {
            /** 2 `was_on` bool */
            public final boolean wasOn;

            InspectOff(boolean wasOn) {
                super(Descs.Q_INSPECT_OFF_REPLY);
                this.wasOn = wasOn;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {wasOn};
            }
        }

        /** What `inspect` answers. */
        public static final class Inspect extends Typed {
            /** 2 `device` *this device* */
            @NotNull public final Records.ThisDevice device;
            /** 3 `identity` *identity*, optional */
            @Nullable public final Records.Identity identity;
            /** 4 `others` [*other log*] */
            @NotNull public final List<Records.OtherLog> others;
            /** 5 `spaces` [*space held*] */
            @NotNull public final List<Records.SpaceHeld> spaces;
            /** 6 `store` *store* */
            @NotNull public final Records.Store store;
            /** 7 `version` text */
            @NotNull public final String version;
            /** 8 `more` bool */
            public final boolean more;
            /** 9 `next` uint, optional */
            @Nullable public final Long next;

            Inspect(@NotNull Records.ThisDevice device, @Nullable Records.Identity identity, @NotNull List<Records.OtherLog> others, @NotNull List<Records.SpaceHeld> spaces, @NotNull Records.Store store, @NotNull String version, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_REPLY);
                this.device = device;
                this.identity = identity;
                this.others = others;
                this.spaces = spaces;
                this.store = store;
                this.version = version;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {device, identity, others, spaces, store, version, more, next};
            }
        }

        /** What `inspect-identity` answers. */
        public static final class InspectIdentity extends Typed {
            /** 2 `attached` [*attached log*], optional */
            @Nullable public final List<Records.AttachedLog> attached;
            /** 3 `entries` [*identity entry*], optional */
            @Nullable public final List<Records.IdentityEntry> entries;
            /** 4 `id` bytes (32), optional */
            @Nullable public final byte[] id;
            /** 5 `stalled` [bytes (32)], optional */
            @Nullable public final List<byte[]> stalled;
            /** 6 `value` *value*, optional */
            @Nullable public final Records.Value value;
            /** 7 `more` bool */
            public final boolean more;
            /** 8 `next` uint, optional */
            @Nullable public final Long next;

            InspectIdentity(@Nullable List<Records.AttachedLog> attached, @Nullable List<Records.IdentityEntry> entries, @Nullable byte[] id, @Nullable List<byte[]> stalled, @Nullable Records.Value value, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_IDENTITY_REPLY);
                this.attached = attached;
                this.entries = entries;
                this.id = id;
                this.stalled = stalled;
                this.value = value;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {attached, entries, id, stalled, value, more, next};
            }
        }

        /** What `inspect-space` answers. */
        public static final class InspectSpace extends Typed {
            // 21 `policy` *policy*: no longer used, never sent, passed over when read
            /** 2 `account` bool */
            public final boolean account;
            /** 3 `bytes` uint */
            public final long bytes;
            /** 4 `conflicts` uint, optional */
            @Nullable public final Long conflicts;
            /** 5 `created` uint, optional */
            @Nullable public final Long created;
            /** 6 `creator` bytes (32), optional */
            @Nullable public final byte[] creator;
            /** 7 `current_epoch` bytes (16), optional */
            @Nullable public final byte[] currentEpoch;
            /** 8 `entries` uint, optional */
            @Nullable public final Long entries;
            /** 9 `epochs` [*epoch*], optional */
            @Nullable public final List<Records.Epoch> epochs;
            /** 10 `files` bool */
            public final boolean files;
            /** 11 `heads` [bytes (32)], optional */
            @Nullable public final List<byte[]> heads;
            /** 12 `id` bytes (32) */
            @NotNull public final byte[] id;
            /** 13 `kinds` [*kind count*], optional */
            @Nullable public final List<Records.KindCount> kinds;
            /** 14 `label` text, optional */
            @Nullable public final String label;
            /** 15 `members` [*space member*], optional */
            @Nullable public final List<Records.SpaceMember> members;
            /** 16 `my_role` uint, optional */
            @Nullable public final Long myRole;
            /** 17 `nodes` uint, optional */
            @Nullable public final Long nodes;
            /** 18 `opened` bool */
            public final boolean opened;
            /** 19 `owner` bytes (32), optional */
            @Nullable public final byte[] owner;
            /** 20 `pending` uint */
            public final long pending;
            /** 22 `profile` kind, optional */
            @Nullable public final Kind profile;
            /** 23 `reach` [*reach node*], optional */
            @Nullable public final List<Records.ReachNode> reach;
            /** 24 `rejected` uint, optional */
            @Nullable public final Long rejected;
            /** 25 `root` *root*, optional */
            @Nullable public final Records.Root root;
            /** 26 `sealed` uint */
            public final long sealed;
            /** 27 `stats` *stats*, optional */
            @Nullable public final Records.Stats stats;
            /** 28 `successor` bytes (32), optional */
            @Nullable public final byte[] successor;
            /** 29 `unwitnessed` uint, optional */
            @Nullable public final Long unwitnessed;
            /** 30 `valid` uint, optional */
            @Nullable public final Long valid;
            /** 31 `more` bool */
            public final boolean more;
            /** 32 `next` uint, optional */
            @Nullable public final Long next;

            InspectSpace(boolean account, long bytes, @Nullable Long conflicts, @Nullable Long created, @Nullable byte[] creator, @Nullable byte[] currentEpoch, @Nullable Long entries, @Nullable List<Records.Epoch> epochs, boolean files, @Nullable List<byte[]> heads, @NotNull byte[] id, @Nullable List<Records.KindCount> kinds, @Nullable String label, @Nullable List<Records.SpaceMember> members, @Nullable Long myRole, @Nullable Long nodes, boolean opened, @Nullable byte[] owner, long pending, @Nullable Kind profile, @Nullable List<Records.ReachNode> reach, @Nullable Long rejected, @Nullable Records.Root root, long sealed, @Nullable Records.Stats stats, @Nullable byte[] successor, @Nullable Long unwitnessed, @Nullable Long valid, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_SPACE_REPLY);
                this.account = account;
                this.bytes = bytes;
                this.conflicts = conflicts;
                this.created = created;
                this.creator = creator;
                this.currentEpoch = currentEpoch;
                this.entries = entries;
                this.epochs = epochs;
                this.files = files;
                this.heads = heads;
                this.id = id;
                this.kinds = kinds;
                this.label = label;
                this.members = members;
                this.myRole = myRole;
                this.nodes = nodes;
                this.opened = opened;
                this.owner = owner;
                this.pending = pending;
                this.profile = profile;
                this.reach = reach;
                this.rejected = rejected;
                this.root = root;
                this.sealed = sealed;
                this.stats = stats;
                this.successor = successor;
                this.unwitnessed = unwitnessed;
                this.valid = valid;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {account, bytes, conflicts, created, creator, currentEpoch, entries, epochs, files, heads, id, kinds, label, members, myRole, nodes, opened, owner, pending, profile, reach, rejected, root, sealed, stats, successor, unwitnessed, valid, more, next};
            }
        }

        /** What `inspect-entries` answers. */
        public static final class InspectEntries extends Typed {
            // 3 `offset` uint: no longer used, never sent, passed over when read
            /** 2 `entries` [*entry*] */
            @NotNull public final List<Records.Entry> entries;
            /** 4 `pending` uint, optional */
            @Nullable public final Long pending;
            /** 5 `total` uint */
            public final long total;
            /** 6 `more` bool */
            public final boolean more;
            /** 7 `next` uint, optional */
            @Nullable public final Long next;

            InspectEntries(@NotNull List<Records.Entry> entries, @Nullable Long pending, long total, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_ENTRIES_REPLY);
                this.entries = entries;
                this.pending = pending;
                this.total = total;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {entries, pending, total, more, next};
            }
        }

        /** What `inspect-entry` answers. */
        public static final class InspectEntry extends Typed {
            /** 2 `accepted` bool, optional */
            @Nullable public final Boolean accepted;
            /** 3 `children` [bytes (32)], optional */
            @Nullable public final List<byte[]> children;
            /** 4 `entry` bytes (32), optional */
            @Nullable public final byte[] entry;
            /** 5 `header` *value*, optional */
            @Nullable public final Records.Value header;
            /** 6 `ops` [*op*], optional */
            @Nullable public final List<Records.Op> ops;
            /** 7 `position` uint, optional */
            @Nullable public final Long position;
            /** 8 `sealed` *value*, optional */
            @Nullable public final Records.Value sealed;
            /** 9 `sealed_id` bytes (32), optional */
            @Nullable public final byte[] sealedId;
            /** 10 `signatures` [*signature*], optional */
            @Nullable public final List<Records.Signature> signatures;
            /** 11 `valid` bool, optional */
            @Nullable public final Boolean valid;
            /** 12 `weigh` *weight*, optional */
            @Nullable public final Records.Weight weigh;
            /** 13 `value` *value*, optional */
            @Nullable public final Records.Value value;
            /** 14 `more` bool */
            public final boolean more;
            /** 15 `next` uint, optional */
            @Nullable public final Long next;

            InspectEntry(@Nullable Boolean accepted, @Nullable List<byte[]> children, @Nullable byte[] entry, @Nullable Records.Value header, @Nullable List<Records.Op> ops, @Nullable Long position, @Nullable Records.Value sealed, @Nullable byte[] sealedId, @Nullable List<Records.Signature> signatures, @Nullable Boolean valid, @Nullable Records.Weight weigh, @Nullable Records.Value value, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_ENTRY_REPLY);
                this.accepted = accepted;
                this.children = children;
                this.entry = entry;
                this.header = header;
                this.ops = ops;
                this.position = position;
                this.sealed = sealed;
                this.sealedId = sealedId;
                this.signatures = signatures;
                this.valid = valid;
                this.weigh = weigh;
                this.value = value;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {accepted, children, entry, header, ops, position, sealed, sealedId, signatures, valid, weigh, value, more, next};
            }
        }

        /** What `inspect-nodes` answers. */
        public static final class InspectNodes extends Typed {
            // 3 `offset` uint: no longer used, never sent, passed over when read
            /** 2 `nodes` [*node*] */
            @NotNull public final List<Records.Node> nodes;
            /** 4 `total` uint */
            public final long total;
            /** 5 `more` bool */
            public final boolean more;
            /** 6 `next` uint, optional */
            @Nullable public final Long next;

            InspectNodes(@NotNull List<Records.Node> nodes, long total, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_NODES_REPLY);
                this.nodes = nodes;
                this.total = total;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {nodes, total, more, next};
            }
        }

        /** What `inspect-node` answers. */
        public static final class InspectNode extends Typed {
            /** 2 `bytes` uint, optional */
            @Nullable public final Long bytes;
            /** 3 `children` uint, optional */
            @Nullable public final Long children;
            /** 4 `created` uint, optional */
            @Nullable public final Long created;
            /** 5 `created_in` bytes (32), optional */
            @Nullable public final byte[] createdIn;
            /** 6 `creator` bytes (32), optional */
            @Nullable public final byte[] creator;
            /** 7 `delete_conflict` bool, optional */
            @Nullable public final Boolean deleteConflict;
            /** 8 `deleted` bool, optional */
            @Nullable public final Boolean deleted;
            /** 9 `fields` [[uint]], optional */
            @Nullable public final List<List<Long>> fields;
            /** 10 `history` [*node history*], optional */
            @Nullable public final List<Records.NodeHistory> history;
            /** 11 `id` bytes (16), optional */
            @Nullable public final byte[] id;
            /** 12 `kind` kind, optional */
            @Nullable public final Kind kind;
            /** 13 `name` text, optional */
            @Nullable public final String name;
            /** 14 `parent` bytes (16), optional */
            @Nullable public final byte[] parent;
            /** 15 `position` uint, optional */
            @Nullable public final Long position;
            /** 16 `special` text, optional */
            @Nullable public final String special;
            /** 17 `values` [*node field*], optional */
            @Nullable public final List<Records.NodeField> values;
            /** 18 `value` *value*, optional */
            @Nullable public final Records.Value value;
            /** 19 `more` bool */
            public final boolean more;
            /** 20 `next` uint, optional */
            @Nullable public final Long next;

            InspectNode(@Nullable Long bytes, @Nullable Long children, @Nullable Long created, @Nullable byte[] createdIn, @Nullable byte[] creator, @Nullable Boolean deleteConflict, @Nullable Boolean deleted, @Nullable List<List<Long>> fields, @Nullable List<Records.NodeHistory> history, @Nullable byte[] id, @Nullable Kind kind, @Nullable String name, @Nullable byte[] parent, @Nullable Long position, @Nullable String special, @Nullable List<Records.NodeField> values, @Nullable Records.Value value, boolean more, @Nullable Long next) {
                super(Descs.Q_INSPECT_NODE_REPLY);
                this.bytes = bytes;
                this.children = children;
                this.created = created;
                this.createdIn = createdIn;
                this.creator = creator;
                this.deleteConflict = deleteConflict;
                this.deleted = deleted;
                this.fields = fields;
                this.history = history;
                this.id = id;
                this.kind = kind;
                this.name = name;
                this.parent = parent;
                this.position = position;
                this.special = special;
                this.values = values;
                this.value = value;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {bytes, children, created, createdIn, creator, deleteConflict, deleted, fields, history, id, kind, name, parent, position, special, values, value, more, next};
            }
        }

        /** What `debug-tree` answers. */
        public static final class DebugTree extends Typed {
            /** 2 `deleted` uint, optional */
            @Nullable public final Long deleted;
            /** 3 `epoch` bytes (16), optional */
            @Nullable public final byte[] epoch;
            /** 4 `heads` bytes (16) */
            @NotNull public final byte[] heads;
            /** 5 `items` [*tree item*], optional */
            @Nullable public final List<Records.TreeItem> items;
            /** 6 `mounted` bool */
            public final boolean mounted;
            /** 7 `pending` bool, optional */
            @Nullable public final Boolean pending;
            /** 8 `settle` uint, optional */
            @Nullable public final Long settle;
            /** 9 `state` bytes (8), optional */
            @Nullable public final byte[] state;
            /** 10 `stuck` [*stuck item*], optional */
            @Nullable public final List<Records.StuckItem> stuck;
            /** 11 `unshown` [*unshown node*], optional */
            @Nullable public final List<Records.UnshownNode> unshown;
            /** 12 `more` bool */
            public final boolean more;
            /** 13 `next` uint, optional */
            @Nullable public final Long next;

            DebugTree(@Nullable Long deleted, @Nullable byte[] epoch, @NotNull byte[] heads, @Nullable List<Records.TreeItem> items, boolean mounted, @Nullable Boolean pending, @Nullable Long settle, @Nullable byte[] state, @Nullable List<Records.StuckItem> stuck, @Nullable List<Records.UnshownNode> unshown, boolean more, @Nullable Long next) {
                super(Descs.Q_DEBUG_TREE_REPLY);
                this.deleted = deleted;
                this.epoch = epoch;
                this.heads = heads;
                this.items = items;
                this.mounted = mounted;
                this.pending = pending;
                this.settle = settle;
                this.state = state;
                this.stuck = stuck;
                this.unshown = unshown;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {deleted, epoch, heads, items, mounted, pending, settle, state, stuck, unshown, more, next};
            }
        }

        /** What `speedtest` answers. */
        public static final class Speedtest extends Typed {
            /** 2 `device` text */
            @NotNull public final String device;
            /** 3 `ms` uint */
            public final long ms;
            /** 4 `receive` uint */
            public final long receive;
            /** 5 `received_bytes` uint */
            public final long receivedBytes;
            /** 6 `rtt_median_us` uint */
            public final long rttMedianUs;
            /** 7 `rtt_min_us` uint */
            public final long rttMinUs;
            /** 8 `send` uint */
            public final long send;
            /** 9 `sent_bytes` uint */
            public final long sentBytes;

            Speedtest(@NotNull String device, long ms, long receive, long receivedBytes, long rttMedianUs, long rttMinUs, long send, long sentBytes) {
                super(Descs.Q_SPEEDTEST_REPLY);
                this.device = device;
                this.ms = ms;
                this.receive = receive;
                this.receivedBytes = receivedBytes;
                this.rttMedianUs = rttMedianUs;
                this.rttMinUs = rttMinUs;
                this.send = send;
                this.sentBytes = sentBytes;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {device, ms, receive, receivedBytes, rttMedianUs, rttMinUs, send, sentBytes};
            }
        }

        /** What `app-questions` answers. */
        public static final class AppQuestions extends Typed {
            /** 2 `questions` [*app question*] */
            @NotNull public final List<Records.AppQuestion> questions;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            AppQuestions(@NotNull List<Records.AppQuestion> questions, boolean more, @Nullable Long next) {
                super(Descs.Q_APP_QUESTIONS_REPLY);
                this.questions = questions;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {questions, more, next};
            }
        }

        /** What `approvals` answers. */
        public static final class Approvals extends Typed {
            /** 2 `approvals` [*approval*] */
            @NotNull public final List<Records.Approval> approvals;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;
            /** 5 `refused` [*refused program*], optional */
            @Nullable public final List<Records.RefusedProgram> refused;

            Approvals(@NotNull List<Records.Approval> approvals, boolean more, @Nullable Long next, @Nullable List<Records.RefusedProgram> refused) {
                super(Descs.Q_APPROVALS_REPLY);
                this.approvals = approvals;
                this.more = more;
                this.next = next;
                this.refused = refused;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {approvals, more, next, refused};
            }
        }

        /** What `app-offers` answers. */
        public static final class AppOffers extends Typed {
            /** 2 `offers` [*app offer*] */
            @NotNull public final List<Records.AppOffer> offers;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            AppOffers(@NotNull List<Records.AppOffer> offers, boolean more, @Nullable Long next) {
                super(Descs.Q_APP_OFFERS_REPLY);
                this.offers = offers;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {offers, more, next};
            }
        }

        /** What `app-join` answers. */
        public static final class AppJoin extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `name` text */
            @NotNull public final String name;
            /** 4 `shared` bool, optional */
            @Nullable public final Boolean shared;
            /** 5 `waiting` bool, optional */
            @Nullable public final Boolean waiting;

            AppJoin(@NotNull byte[] space, @NotNull String name, @Nullable Boolean shared, @Nullable Boolean waiting) {
                super(Descs.Q_APP_JOIN_REPLY);
                this.space = space;
                this.name = name;
                this.shared = shared;
                this.waiting = waiting;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, name, shared, waiting};
            }
        }

        /** What `wake` answers. */
        public static final class Wake extends Typed {
            /** 2 `checking` uint */
            public final long checking;

            Wake(long checking) {
                super(Descs.Q_WAKE_REPLY);
                this.checking = checking;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {checking};
            }
        }

        /** What `deleted` answers. */
        public static final class Deleted extends Typed {
            /** 2 `files` [*deleted file*] */
            @NotNull public final List<Records.DeletedFile> files;
            /** 3 `path` text */
            @NotNull public final String path;
            /** 4 `more` bool */
            public final boolean more;
            /** 5 `next` uint, optional */
            @Nullable public final Long next;

            Deleted(@NotNull List<Records.DeletedFile> files, @NotNull String path, boolean more, @Nullable Long next) {
                super(Descs.Q_DELETED_REPLY);
                this.files = files;
                this.path = path;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {files, path, more, next};
            }
        }

        /** What `undelete` answers. */
        public static final class Undelete extends Typed {
            /** 2 `id` bytes (16) */
            @NotNull public final byte[] id;
            /** 3 `path` text */
            @NotNull public final String path;

            Undelete(@NotNull byte[] id, @NotNull String path) {
                super(Descs.Q_UNDELETE_REPLY);
                this.id = id;
                this.path = path;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {id, path};
            }
        }

        /** What `journal-replace` answers. */
        public static final class JournalReplace extends Typed {
            /** 2 `journal` bytes (32) */
            @NotNull public final byte[] journal;

            JournalReplace(@NotNull byte[] journal) {
                super(Descs.Q_JOURNAL_REPLACE_REPLY);
                this.journal = journal;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {journal};
            }
        }

        /** What `app-taken` answers. */
        public static final class AppTaken extends Typed {
            /** 2 `taken` [*app taken*] */
            @NotNull public final List<Records.AppTaken> taken;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            AppTaken(@NotNull List<Records.AppTaken> taken, boolean more, @Nullable Long next) {
                super(Descs.Q_APP_TAKEN_REPLY);
                this.taken = taken;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {taken, more, next};
            }
        }

        /** What `app-leave` answers. */
        public static final class AppLeave extends Typed {
            /** 2 `admins` [text] */
            @NotNull public final List<String> admins;

            AppLeave(@NotNull List<String> admins) {
                super(Descs.Q_APP_LEAVE_REPLY);
                this.admins = admins;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {admins};
            }
        }

        /** What `app-members` answers. */
        public static final class AppMembers extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `members` [*member*] */
            @NotNull public final List<Records.Member> members;
            /** 4 `name` text */
            @NotNull public final String name;
            /** 5 `more` bool */
            public final boolean more;
            /** 6 `next` uint, optional */
            @Nullable public final Long next;
            /** 7 `leaving` *leaving* */
            @NotNull public final Records.Leaving leaving;

            AppMembers(@NotNull byte[] space, @NotNull List<Records.Member> members, @NotNull String name, boolean more, @Nullable Long next, @NotNull Records.Leaving leaving) {
                super(Descs.Q_APP_MEMBERS_REPLY);
                this.space = space;
                this.members = members;
                this.name = name;
                this.more = more;
                this.next = next;
                this.leaving = leaving;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, members, name, more, next, leaving};
            }
        }

        /** What `help-back` answers. */
        public static final class HelpBack extends Typed {
            /** 2 `code` text */
            @NotNull public final String code;
            /** 3 `id` bytes (16) */
            @NotNull public final byte[] id;
            /** 4 `name` text */
            @NotNull public final String name;
            /** 5 `through` text, optional */
            @Nullable public final String through;

            HelpBack(@NotNull String code, @NotNull byte[] id, @NotNull String name, @Nullable String through) {
                super(Descs.Q_HELP_BACK_REPLY);
                this.code = code;
                this.id = id;
                this.name = name;
                this.through = through;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {code, id, name, through};
            }
        }

        /** What `restore-with-help` answers. */
        public static final class RestoreWithHelp extends Typed {
            /** 2 `account` bool */
            public final boolean account;
            /** 3 `from` text, optional */
            @Nullable public final String from;
            /** 4 `others` uint */
            public final long others;
            /** 5 `started` bool */
            public final boolean started;
            /** 6 `name` text, optional */
            @Nullable public final String name;
            /** 7 `reached` bool */
            public final boolean reached;
            /** 8 `why` text, optional */
            @Nullable public final String why;

            RestoreWithHelp(boolean account, @Nullable String from, long others, boolean started, @Nullable String name, boolean reached, @Nullable String why) {
                super(Descs.Q_RESTORE_WITH_HELP_REPLY);
                this.account = account;
                this.from = from;
                this.others = others;
                this.started = started;
                this.name = name;
                this.reached = reached;
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {account, from, others, started, name, reached, why};
            }
        }

        /** What `copy-keep` answers. */
        public static final class CopyKeep extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `name` text */
            @NotNull public final String name;
            /** 4 `already` bool, optional */
            @Nullable public final Boolean already;
            /** 5 `node` bytes (16), optional */
            @Nullable public final byte[] node;

            CopyKeep(@NotNull byte[] space, @NotNull String name, @Nullable Boolean already, @Nullable byte[] node) {
                super(Descs.Q_COPY_KEEP_REPLY);
                this.space = space;
                this.name = name;
                this.already = already;
                this.node = node;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, name, already, node};
            }
        }

        /** What `deleted-spaces` answers. */
        public static final class DeletedSpaces extends Typed {
            /** 2 `spaces` [*deleted space*] */
            @NotNull public final List<Records.DeletedSpace> spaces;
            /** 3 `more` bool */
            public final boolean more;
            /** 4 `next` uint, optional */
            @Nullable public final Long next;

            DeletedSpaces(@NotNull List<Records.DeletedSpace> spaces, boolean more, @Nullable Long next) {
                super(Descs.Q_DELETED_SPACES_REPLY);
                this.spaces = spaces;
                this.more = more;
                this.next = next;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {spaces, more, next};
            }
        }

        /** What `space-bring-back` answers. */
        public static final class SpaceBringBack extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `name` text */
            @NotNull public final String name;

            SpaceBringBack(@NotNull byte[] space, @NotNull String name) {
                super(Descs.Q_SPACE_BRING_BACK_REPLY);
                this.space = space;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, name};
            }
        }

        /** What `space-erase` answers. */
        public static final class SpaceErase extends Typed {
            /** 2 `host_days` uint, optional */
            @Nullable public final Long hostDays;

            SpaceErase(@Nullable Long hostDays) {
                super(Descs.Q_SPACE_ERASE_REPLY);
                this.hostDays = hostDays;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {hostDays};
            }
        }

        /** What `app-rename` answers. */
        public static final class AppRename extends Typed {
            /** 2 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 3 `name` text */
            @NotNull public final String name;

            AppRename(@NotNull byte[] space, @NotNull String name) {
                super(Descs.Q_APP_RENAME_REPLY);
                this.space = space;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {space, name};
            }
        }

        /** What `my-picture` answers. */
        public static final class MyPicture extends Typed {
            /** 2 `picture` text, optional */
            @Nullable public final String picture;

            MyPicture(@Nullable String picture) {
                super(Descs.Q_MY_PICTURE_REPLY);
                this.picture = picture;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {picture};
            }
        }

        /** What `app-check` answers. */
        public static final class AppCheck extends Typed {
            /** 2 `application` bytes (32) */
            @NotNull public final byte[] application;
            /** 3 `title` text */
            @NotNull public final String title;
            /** 4 `sentence` text */
            @NotNull public final String sentence;

            AppCheck(@NotNull byte[] application, @NotNull String title, @NotNull String sentence) {
                super(Descs.Q_APP_CHECK_REPLY);
                this.application = application;
                this.title = title;
                this.sentence = sentence;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {application, title, sentence};
            }
        }
    }

    /** `call-media`'s frames, by what key 0 says. */
    public static final class CallMedia {
        private CallMedia() {}

        /** `audio` (1) */
        public static final class Audio extends Typed {
            /** 1 `audio` bytes */
            @NotNull public final byte[] audio;
            /** 3 `from` bytes (8), optional */
            @Nullable public final byte[] from;

            public Audio(@NotNull byte[] audio, @Nullable byte[] from) {
                super(Descs.F_AUDIO);
                this.audio = audio;
                this.from = from;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {audio, from};
            }
        }

        /** `frame` (2) */
        public static final class Frame extends Typed {
            /** 1 `frame` bytes */
            @NotNull public final byte[] frame;
            /** 2 `format` bytes (32) */
            @NotNull public final byte[] format;
            /** 3 `from` bytes (8), optional */
            @Nullable public final byte[] from;
            /** 4 `size` uint, optional */
            @Nullable public final Long size;

            public Frame(@NotNull byte[] frame, @NotNull byte[] format, @Nullable byte[] from, @Nullable Long size) {
                super(Descs.F_FRAME);
                this.frame = frame;
                this.format = format;
                this.from = from;
                this.size = size;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {frame, format, from, size};
            }
        }

        /** `viewport` (3) */
        public static final class Viewport extends Typed {
            /** 1 `width` uint */
            public final long width;
            /** 2 `height` uint */
            public final long height;
            /** 3 `from` bytes (8), optional */
            @Nullable public final byte[] from;

            public Viewport(long width, long height, @Nullable byte[] from) {
                super(Descs.F_VIEWPORT);
                this.width = width;
                this.height = height;
                this.from = from;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {width, height, from};
            }
        }

        /** `level` (4) */
        public static final class Level extends Typed {
            /** 1 `level` uint */
            public final long level;
            /** 3 `from` bytes (8), optional */
            @Nullable public final byte[] from;

            public Level(long level, @Nullable byte[] from) {
                super(Descs.F_LEVEL);
                this.level = level;
                this.from = from;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {level, from};
            }
        }

        /** `asked` (5) */
        public static final class Asked extends Typed {
            /** 1 `small` bool */
            public final boolean small;
            /** 2 `large` bool */
            public final boolean large;

            public Asked(boolean small, boolean large) {
                super(Descs.F_ASKED);
                this.small = small;
                this.large = large;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {small, large};
            }
        }

        /** `key` (6) */
        public static final class Key extends Typed {
            /** 3 `from` bytes (8), optional */
            @Nullable public final byte[] from;
            /** 4 `size` uint */
            public final long size;

            public Key(@Nullable byte[] from, long size) {
                super(Descs.F_KEY);
                this.from = from;
                this.size = size;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {from, size};
            }
        }

        /** `camera` (7) */
        public static final class Camera extends Typed {
            /** 1 `camera` bool */
            public final boolean camera;

            public Camera(boolean camera) {
                super(Descs.F_CAMERA);
                this.camera = camera;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {camera};
            }
        }

        /** Every kind, to read one by. */
        public static final MessageDesc<?>[] KINDS = {Descs.F_AUDIO, Descs.F_FRAME, Descs.F_VIEWPORT, Descs.F_LEVEL, Descs.F_ASKED, Descs.F_KEY, Descs.F_CAMERA};
    }

    /** `watch`'s events, by what key 0 says. */
    public static final class Watch {
        private Watch() {}

        /** `changed` (1) */
        public static final class Changed extends Typed {
            /** 1 `seq` uint */
            public final long seq;

            public Changed(long seq) {
                super(Descs.E_CHANGED);
                this.seq = seq;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {seq};
            }
        }

        /** `reached` (2) */
        public static final class Reached extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `own` bool, optional */
            @Nullable public final Boolean own;
            /** 4 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 5 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            public Reached(@NotNull byte[] identity, @NotNull String name, @Nullable Boolean own, @Nullable String suggested, @Nullable List<Records.SameName> sameName) {
                super(Descs.E_REACHED);
                this.identity = identity;
                this.name = name;
                this.own = own;
                this.suggested = suggested;
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, name, own, suggested, sameName};
            }
        }

        /** `new contact` (3) */
        public static final class NewContact extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `suggested` text, optional */
            @Nullable public final String suggested;
            /** 4 `meant_for` text, optional */
            @Nullable public final String meantFor;
            /** 5 `own` bool, optional */
            @Nullable public final Boolean own;
            /** 6 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            public NewContact(@NotNull byte[] identity, @NotNull String name, @Nullable String suggested, @Nullable String meantFor, @Nullable Boolean own, @Nullable List<Records.SameName> sameName) {
                super(Descs.E_NEW_CONTACT);
                this.identity = identity;
                this.name = name;
                this.suggested = suggested;
                this.meantFor = meantFor;
                this.own = own;
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, name, suggested, meantFor, own, sameName};
            }
        }

        /** `renamed` (4) */
        public static final class Renamed extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `same_name` [*same name*], optional */
            @Nullable public final List<Records.SameName> sameName;

            public Renamed(@NotNull byte[] identity, @NotNull String name, @Nullable List<Records.SameName> sameName) {
                super(Descs.E_RENAMED);
                this.identity = identity;
                this.name = name;
                this.sameName = sameName;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, name, sameName};
            }
        }

        /** `invitation refused` (5) */
        public static final class InvitationRefused extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `text` text */
            @NotNull public final String text;

            public InvitationRefused(@NotNull byte[] identity, @NotNull String text) {
                super(Descs.E_INVITATION_REFUSED);
                this.identity = identity;
                this.text = text;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, text};
            }
        }

        /** `space key refused` (6) */
        public static final class SpaceKeyRefused extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `device` bytes (32) */
            @NotNull public final byte[] device;
            /** 4 `suite` uint */
            public final long suite;

            public SpaceKeyRefused(@NotNull byte[] identity, @NotNull String name, @NotNull byte[] device, long suite) {
                super(Descs.E_SPACE_KEY_REFUSED);
                this.identity = identity;
                this.name = name;
                this.device = device;
                this.suite = suite;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, name, device, suite};
            }
        }

        /** `moved at once` (7) */
        public static final class MovedAtOnce extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `name` text */
            @NotNull public final String name;

            public MovedAtOnce(@NotNull byte[] identity, @NotNull String name) {
                super(Descs.E_MOVED_AT_ONCE);
                this.identity = identity;
                this.name = name;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, name};
            }
        }

        /** `invited` (8) */
        public static final class Invited extends Typed {
            /** 1 `identity` bytes (8) */
            @NotNull public final byte[] identity;
            /** 2 `name` text */
            @NotNull public final String name;
            /** 3 `space` bytes (32) */
            @NotNull public final byte[] space;
            /** 4 `space_name` text */
            @NotNull public final String spaceName;
            /** 5 `id` bytes (16) */
            @NotNull public final byte[] id;

            public Invited(@NotNull byte[] identity, @NotNull String name, @NotNull byte[] space, @NotNull String spaceName, @NotNull byte[] id) {
                super(Descs.E_INVITED);
                this.identity = identity;
                this.name = name;
                this.space = space;
                this.spaceName = spaceName;
                this.id = id;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {identity, name, space, spaceName, id};
            }
        }

        /** Every kind, to read one by. */
        public static final MessageDesc<?>[] KINDS = {Descs.E_CHANGED, Descs.E_REACHED, Descs.E_NEW_CONTACT, Descs.E_RENAMED, Descs.E_INVITATION_REFUSED, Descs.E_SPACE_KEY_REFUSED, Descs.E_MOVED_AT_ONCE, Descs.E_INVITED};
    }

    /** What the app says to the service on the Bluetooth bridge, by what key 0 says. */
    public static final class BridgeSays {
        private BridgeSays() {}

        /** `control` (1) */
        public static final class Control extends Typed {
            /** 1 `version` uint */
            public final long version;

            public Control(long version) {
                super(Descs.BS_CONTROL);
                this.version = version;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {version};
            }
        }

        /** `channel` (2) */
        public static final class Channel extends Typed {
            /** 1 `id` uint */
            public final long id;

            public Channel(long id) {
                super(Descs.BS_CHANNEL);
                this.id = id;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {id};
            }
        }

        /** `incoming` (3) */
        public static final class Incoming extends Typed {
            /** 1 `addr` bytes (6) */
            @NotNull public final byte[] addr;
            /** 2 `random` bool */
            public final boolean random;

            public Incoming(@NotNull byte[] addr, boolean random) {
                super(Descs.BS_INCOMING);
                this.addr = addr;
                this.random = random;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {addr, random};
            }
        }

        /** `state` (4) */
        public static final class State extends Typed {
            /** 1 `extended` bool */
            public final boolean extended;
            /** 2 `why_not` text, optional */
            @Nullable public final String whyNot;

            public State(boolean extended, @Nullable String whyNot) {
                super(Descs.BS_STATE);
                this.extended = extended;
                this.whyNot = whyNot;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {extended, whyNot};
            }
        }

        /** `listening` (5) */
        public static final class Listening extends Typed {
            /** 1 `psm` uint */
            public final long psm;

            public Listening(long psm) {
                super(Descs.BS_LISTENING);
                this.psm = psm;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {psm};
            }
        }

        /** `listen-failed` (6) */
        public static final class ListenFailed extends Typed {
            /** 1 `why` text */
            @NotNull public final String why;

            public ListenFailed(@NotNull String why) {
                super(Descs.BS_LISTEN_FAILED);
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {why};
            }
        }

        /** `seen` (7) */
        public static final class Seen extends Typed {
            /** 1 `addr` bytes (6) */
            @NotNull public final byte[] addr;
            /** 2 `data` bytes */
            @NotNull public final byte[] data;
            /** 3 `random` bool */
            public final boolean random;

            public Seen(@NotNull byte[] addr, @NotNull byte[] data, boolean random) {
                super(Descs.BS_SEEN);
                this.addr = addr;
                this.data = data;
                this.random = random;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {addr, data, random};
            }
        }

        /** `connect-failed` (8) */
        public static final class ConnectFailed extends Typed {
            /** 1 `id` uint */
            public final long id;
            /** 2 `why` text */
            @NotNull public final String why;

            public ConnectFailed(long id, @NotNull String why) {
                super(Descs.BS_CONNECT_FAILED);
                this.id = id;
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {id, why};
            }
        }

        /** `advertise-failed` (9) */
        public static final class AdvertiseFailed extends Typed {
            /** 1 `why` text */
            @NotNull public final String why;

            public AdvertiseFailed(@NotNull String why) {
                super(Descs.BS_ADVERTISE_FAILED);
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {why};
            }
        }

        /** `scan-failed` (10) */
        public static final class ScanFailed extends Typed {
            /** 1 `why` text */
            @NotNull public final String why;

            public ScanFailed(@NotNull String why) {
                super(Descs.BS_SCAN_FAILED);
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {why};
            }
        }

        /** Every kind, to read one by. */
        public static final MessageDesc<?>[] KINDS = {Descs.BS_CONTROL, Descs.BS_CHANNEL, Descs.BS_INCOMING, Descs.BS_STATE, Descs.BS_LISTENING, Descs.BS_LISTEN_FAILED, Descs.BS_SEEN, Descs.BS_CONNECT_FAILED, Descs.BS_ADVERTISE_FAILED, Descs.BS_SCAN_FAILED};
    }

    /** What the service says to the app on the Bluetooth bridge, by what key 0 says. */
    public static final class BridgeAsks {
        private BridgeAsks() {}

        /** `accepted` (33) */
        public static final class Accepted extends Typed {
            /** 1 `version` uint */
            public final long version;

            public Accepted(long version) {
                super(Descs.BA_ACCEPTED);
                this.version = version;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {version};
            }
        }

        /** `refused` (34) */
        public static final class Refused extends Typed {
            /** 1 `version` uint */
            public final long version;
            /** 2 `why` text */
            @NotNull public final String why;

            public Refused(long version, @NotNull String why) {
                super(Descs.BA_REFUSED);
                this.version = version;
                this.why = why;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {version, why};
            }
        }

        /** `listen` (35) */
        public static final class Listen extends Typed {

            public Listen() {
                super(Descs.BA_LISTEN);
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {};
            }
        }

        /** `unlisten` (36) */
        public static final class Unlisten extends Typed {

            public Unlisten() {
                super(Descs.BA_UNLISTEN);
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {};
            }
        }

        /** `advertise` (37) */
        public static final class Advertise extends Typed {
            /** 1 `data` bytes */
            @NotNull public final byte[] data;

            public Advertise(@NotNull byte[] data) {
                super(Descs.BA_ADVERTISE);
                this.data = data;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {data};
            }
        }

        /** `unadvertise` (38) */
        public static final class Unadvertise extends Typed {

            public Unadvertise() {
                super(Descs.BA_UNADVERTISE);
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {};
            }
        }

        /** `scan` (39) */
        public static final class Scan extends Typed {

            public Scan() {
                super(Descs.BA_SCAN);
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {};
            }
        }

        /** `unscan` (40) */
        public static final class Unscan extends Typed {

            public Unscan() {
                super(Descs.BA_UNSCAN);
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {};
            }
        }

        /** `connect` (41) */
        public static final class Connect extends Typed {
            /** 1 `addr` bytes (6) */
            @NotNull public final byte[] addr;
            /** 2 `id` uint */
            public final long id;
            /** 3 `psm` uint */
            public final long psm;
            /** 4 `random` bool */
            public final boolean random;

            public Connect(@NotNull byte[] addr, long id, long psm, boolean random) {
                super(Descs.BA_CONNECT);
                this.addr = addr;
                this.id = id;
                this.psm = psm;
                this.random = random;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {addr, id, psm, random};
            }
        }

        /** Every kind, to read one by. */
        public static final MessageDesc<?>[] KINDS = {Descs.BA_ACCEPTED, Descs.BA_REFUSED, Descs.BA_LISTEN, Descs.BA_UNLISTEN, Descs.BA_ADVERTISE, Descs.BA_UNADVERTISE, Descs.BA_SCAN, Descs.BA_UNSCAN, Descs.BA_CONNECT};
    }

    /** What the service's program writes when asked with an option, numbered as a reply is. */
    public static final class Program {
        private Program() {}

        /** `--store` */
        public static final class Store extends Typed {
            /** 2 `holds` *data held* */
            @NotNull public final Records.DataHeld holds;
            /** 3 `refusal` text, optional */
            @Nullable public final String refusal;
            /** 4 `store` text, one of `empty`, `current`, `other`, `unreadable` */
            @NotNull public final String store;
            /** 5 `written_by` text, optional */
            @Nullable public final String writtenBy;
            /** `store` "empty". */
            public static final String STORE_EMPTY = "empty";
            /** `store` "current". */
            public static final String STORE_CURRENT = "current";
            /** `store` "other". */
            public static final String STORE_OTHER = "other";
            /** `store` "unreadable". */
            public static final String STORE_UNREADABLE = "unreadable";

            Store(@NotNull Records.DataHeld holds, @Nullable String refusal, @NotNull String store, @Nullable String writtenBy) {
                super(Descs.P_STORE);
                this.holds = holds;
                this.refusal = refusal;
                this.store = store;
                this.writtenBy = writtenBy;
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {holds, refusal, store, writtenBy};
            }
        }

        /** `--clear` */
        public static final class Clear extends Typed {

            Clear() {
                super(Descs.P_CLEAR);
            }

            @Override
            public @NotNull Object[] wireValues() {
                return new Object[] {};
            }
        }
    }
}

/** Every record's list of fields, as `Desc` reads it: `number:name:type`, `?` before a type a message may leave out. */
final class Descs {
    private Descs() {}

    /** What an error's reply holds after its status: why, always; of error 4 where; of a leaving that asks first, whom. */
    static final String ERROR_LAYOUT = "1:why:T|2:at:?U|3:id:?B|4:choose_admins:?L@someone|5:relayed_for:?L@relayed for";
    static final Desc<Records.AppOffer> R_APP_OFFER = new Desc<>("app offer", "1:application:?T|2:from:T|3:name:T|4:sentence:?T|5:space:B32|6:handed_on:?T", RecordMaker.ONE, 0);
    static final Desc<Records.AppQuestion> R_APP_QUESTION = new Desc<>("app question", "1:asks:T|2:id:U|3:name:T|4:program:T|5:role:?T|6:what:T|7:spaces:?L@app space|8:space_name:?T|9:who:?T|10:text:?T|11:files:?LT|12:kind:?B32|13:fields:?L@basic field|14:applications:?L@asked application|15:change:?O|16:leaving:?@leaving|17:choose_admins:?L@someone|18:relayed_for:?L@relayed for|19:copy:?@copy asked", RecordMaker.ONE, 1);
    static final Desc<Records.AppSpace> R_APP_SPACE = new Desc<>("app space", "1:name:T|2:space:B32|3:group:?O|4:given:?O", RecordMaker.ONE, 2);
    static final Desc<Records.AppTaken> R_APP_TAKEN = new Desc<>("app taken", "1:id:B16|2:space:B32|3:name:T|4:application:?T|5:revoked:O|6:programs:LT|7:left:?O|8:take_on_from:?T|9:owner_leaves:?O", RecordMaker.ONE, 3);
    static final Desc<Records.Approval> R_APPROVAL = new Desc<>("approval", "1:change:O|2:covers:T|3:device:?T|5:id:B16|6:name:T|7:program:T|8:revoked:O|9:this_device:O|10:space:?B32|11:application:?B32|12:title:?T|13:all:?O|14:spaces:?L@app space|15:under:?B16", RecordMaker.ONE, 4);
    static final Desc<Records.AskedApplication> R_ASKED_APPLICATION = new Desc<>("asked application", "1:application:B32|2:title:T|3:sentence:T|4:spaces:L@app space", RecordMaker.ONE, 5);
    static final Desc<Records.AttachedLog> R_ATTACHED_LOG = new Desc<>("attached log", "1:bytes:U|2:entries:U|3:id:B32", RecordMaker.ONE, 6);
    static final Desc<Records.Attachment> R_ATTACHMENT = new Desc<>("attachment", "1:name:T|2:size:?U|3:type:T", RecordMaker.ONE, 7);
    static final Desc<Records.BasicField> R_BASIC_FIELD = new Desc<>("basic field", "1:key:U|2:value:B", RecordMaker.ONE, 8);
    static final Desc<Records.BasicNode> R_BASIC_NODE = new Desc<>("basic node", "1:id:B16|2:parent:B16|3:author:B8|4:mine:O|5:fields:L@basic field", RecordMaker.ONE, 9);
    static final Desc<Records.Bluetooth> R_BLUETOOTH = new Desc<>("bluetooth", "1:available:?O|2:channels_in:U|3:error:?T|4:mode:T|5:on:O|6:psm:?U|7:radio:?T|8:recognized:U|9:seen:U|10:why_not:?T|11:windows:U|12:too_old:?O", RecordMaker.ONE, 10);
    static final Desc<Records.Call> R_CALL = new Desc<>("call", "1:frames:?@frames|2:group:?B32|3:id:B16|4:linked:?U|5:name:T|6:offered:?LB32|7:people:?U|8:picture:?T|9:seconds:?U|10:state:T|11:taken:?LB32|12:who:B8|13:voices:?L@voice|14:they_take:?LB32|15:camera:?O|16:caller:?@member|17:admins:?L@member|18:joins:?O|19:reach:?@group reach|20:for_call:?O", RecordMaker.ONE, 11);
    static final Desc<Records.CallEnded> R_CALL_ENDED = new Desc<>("call ended", "1:group:?B32|2:how:T|3:id:B16|4:name:T|5:who:B8|6:at:?U", RecordMaker.ONE, 12);
    static final Desc<Records.CarriedWork> R_CARRIED_WORK = new Desc<>("carried work", "1:group:B32|2:name:T|3:messages:LB16|4:other:U", RecordMaker.ONE, 13);
    static final Desc<Records.Claim> R_CLAIM = new Desc<>("claim", "1:by:T|2:by_id:B8|3:name:T", RecordMaker.ONE, 14);
    static final Desc<Records.Conditions> R_CONDITIONS = new Desc<>("conditions", "1:helps:O|2:metered:O|3:plugged_in:?O", RecordMaker.ONE, 15);
    static final Desc<Records.Conflict> R_CONFLICT = new Desc<>("conflict", "1:copies:LT|2:delete_conflict:O|3:path:T|4:versions:L@version", RecordMaker.ONE, 16);
    static final Desc<Records.Contact> R_CONTACT = new Desc<>("contact", "1:category:T|2:connected:O|3:identity:B8|4:introductions:O|5:met:?@met|6:name:T|7:nearby:O|8:own:O|9:picture:?T|10:recovered:?T|11:refused:O|12:relayed:O|13:suggested:?T|14:trusted:O|15:recovered_seen:?U|16:recovered_new_guardians:?O|17:recovered_delay:?U|18:unreadable:?T|19:public_name:?T|20:same_name:?L@same name|21:untrusted:?T|22:contested:?O|23:frozen:?O|24:not_contact:?O|25:seen_in:?L@seen in|26:introduced:?L@met|27:heard:?L@past name|28:met_device_removed:?O|29:suite:?U|30:unreached:?O|31:added_by:?T|32:old_devices:?O|33:move_to:?U|34:own_picture:?O|35:their_picture:?O", RecordMaker.ONE, 17);
    static final Desc<Records.ContactReach> R_CONTACT_REACH = new Desc<>("contact reach", "1:named:LT|2:said_no:O|3:shared:O|4:waiting:O", RecordMaker.ONE, 18);
    static final Desc<Records.ContactsDevice> R_CONTACT_S_DEVICE = new Desc<>("contact's device", "1:addr:?T|2:bytes_received:?U|3:bytes_sent:?U|4:carrier:?T|5:heard_ms_ago:?U|6:kept_in_touch:O|7:key:B8|8:online:O|9:open_for_s:?U|10:opened_by:?T|11:packets_dropped:?U|12:packets_lost:?U|13:route:?T|14:rtt_ms:?U|15:they_see_you_at:?T|16:through:?T|17:unreadable:?@unreadable|18:kept_alive_s:?U|19:path:?@known path|20:neighbour:O", RecordMaker.ONE, 19);
    static final Desc<Records.Conversation> R_CONVERSATION = new Desc<>("conversation", "1:connected:O|2:id:B8|3:introductions:O|4:last:?@last message|5:name:T|6:nearby:O|7:own:O|8:picture:?T|9:reach:@contact reach|10:relayed:O|11:suggested:?T|12:trusted:O|13:unread:U|14:untrusted:?T|15:contested:?O|16:frozen:?O|17:since:?U", RecordMaker.ONE, 20);
    static final Desc<Records.ConversationPart> R_CONVERSATION_PART = new Desc<>("conversation part", "1:space:B32|2:suite:?U|3:first:?B16|4:cut:?U", RecordMaker.ONE, 21);
    static final Desc<Records.Copies> R_COPIES = new Desc<>("copies", "1:blobs:U|2:count:U|3:eligible:U|4:holders:L@holder|5:interval_ms:U|6:now:U|7:older_than_ms:U|8:wanted:?U|9:wanted_away:?U|10:tally:?@tally|11:partly:?L@keeper", RecordMaker.ONE, 22);
    static final Desc<Records.CopyAsked> R_COPY_ASKED = new Desc<>("copy asked", "1:called:T|2:holds:?T|3:thing:O|4:files:U|5:size:U", RecordMaker.ONE, 23);
    static final Desc<Records.DataHeld> R_DATA_HELD = new Desc<>("data held", "1:bytes:U|2:identity:O|3:local:U|4:local_bytes:U|5:objects:U|6:other:O|7:spaces:U|8:unsaved:U|9:unsaved_bytes:U|10:stored_for:?U|11:stored_bytes:?U", RecordMaker.ONE, 24);
    static final Desc<Records.DeletedFile> R_DELETED_FILE = new Desc<>("deleted file", "1:by:?T|2:folder:O|3:id:B16|4:mine:?O|5:name:T|6:size:?U|7:time:?U", RecordMaker.ONE, 25);
    static final Desc<Records.DeletedSpace> R_DELETED_SPACE = new Desc<>("deleted space", "1:space:B32|2:name:T|3:application:?T|4:days:?U|5:waits:?O|6:back:T|7:who:?LT", RecordMaker.ONE, 26);
    static final Desc<Records.Device> R_DEVICE = new Desc<>("device", "1:addr:?T|2:carrier:?T|3:fetch:?@fetch|4:key:B8|5:name:T|6:online:O|7:power:T|8:this:O|9:through:?T|10:unreadable:?@unreadable|11:dials:?U|12:redial_s:?U|13:old_software:?O", RecordMaker.ONE, 27);
    static final Desc<Records.EncryptionKey> R_ENCRYPTION_KEY = new Desc<>("encryption key", "1:entry:B32|2:len:U|3:x25519:B32", RecordMaker.ONE, 28);
    static final Desc<Records.Endpoint> R_ENDPOINT = new Desc<>("endpoint", "1:endpoint:T|2:local:O|3:tried:O|4:why_not:?T", RecordMaker.ONE, 29);
    static final Desc<Records.Entry> R_ENTRY = new Desc<>("entry", "1:accepted:?O|2:author:?B32|3:author_ok:?O|4:bytes:?U|5:entry:?B32|6:epoch:?B16|7:genesis:?O|8:open_key:?O|9:parents:?LB32|10:position:?U|11:sealed_id:?B32|12:signer:?B32|13:starts_epoch:?O|14:time:?U|15:unwitnessed:?O|16:valid:?O|17:weigh:@weight|18:wraps:?U", RecordMaker.ONE, 30);
    static final Desc<Records.Epoch> R_EPOCH = new Desc<>("epoch", "1:entries:U|2:held:O|3:id:B16|4:started_by:?@started by", RecordMaker.ONE, 31);
    static final Desc<Records.Fetch> R_FETCH = new Desc<>("fetch", "1:latency_ms:U|2:rate:U|3:received:U|4:replies:U", RecordMaker.ONE, 32);
    static final Desc<Records.File> R_FILE = new Desc<>("file", "1:added_by:?T|2:category:?O|3:folder:O|4:mine:?O|5:name:T|6:size:?U|7:time:?U|8:versions:?U|9:who:?B8|10:group:?B32|11:carried:?O", RecordMaker.ONE, 33);
    static final Desc<Records.Frames> R_FRAMES = new Desc<>("frames", "1:in:U|2:new:U", RecordMaker.ONE, 34);
    static final Desc<Records.FrozenMember> R_FROZEN_MEMBER = new Desc<>("frozen member", "1:added:LT|2:id:B8|3:name:T|4:owner:O", RecordMaker.ONE, 35);
    static final Desc<Records.Group> R_GROUP = new Desc<>("group", "1:admin:O|2:did_not_stand:LB32|3:did_not_stand_changes:L@group change|4:ended:?T|5:group:B32|6:held_back:U|7:introductions:O|8:last:?@last message|9:members:U|10:moved:?@group change|11:name:T|12:not_posted:U|14:reach:@group reach|15:role:?T|16:unread:U|17:was:?B32|18:confirm:?LB32|19:to_confirm:?L@group change|20:for_call:?O|21:last_call:?@call ended|22:frozen:?L@frozen member|23:refused:?U|24:moved_by_frozen:?O|25:carried_by:?T|26:refused_added:?U|27:introduce_unasked:?O|28:suite:?U|29:move_to:?U|30:not_added:?LT|31:not_added_ids:?LB8|32:take_on:?T|33:asked_take_on:?LT|34:asked_take_on_ids:?LB8|35:since:?U", RecordMaker.ONE, 36);
    static final Desc<Records.GroupChange> R_GROUP_CHANGE = new Desc<>("group change", "1:at:?U|2:by:?T|3:group:?B32|4:roles:L@role change|5:seen:?U|6:taken_out:LT|7:device:?T|8:to:?B32|9:lost:?O|10:fresh:?O|11:id:?B32|12:waits:?O|13:handed_to:?T|14:name:?T", RecordMaker.ONE, 37);
    static final Desc<Records.GroupReach> R_GROUP_REACH = new Desc<>("group reach", "1:added:LT|2:ask:O|4:said_no:O|5:set:O|6:shared:O|7:waiting:O|8:what:LT|9:who:LT", RecordMaker.ONE, 38);
    static final Desc<Records.GroupShown> R_GROUP_SHOWN = new Desc<>("group shown", "1:group:B32|2:name:T|3:what:LT", RecordMaker.ONE, 39);
    static final Desc<Records.Guarded> R_GUARDED = new Desc<>("guarded", "1:account_copy:O|2:changes:L@guardian change|3:delay:U|4:delay_text:T|5:guardians:U|6:helpers:U|7:id:B32|8:name:T|9:never:LT|10:persona:B32|11:persona_at:?T|12:recoveries:L@recovery|13:threshold:U|14:waiting:U|15:warning:?T|16:persona_devices:?U", RecordMaker.ONE, 40);
    static final Desc<Records.GuardianChange> R_GUARDIAN_CHANGE = new Desc<>("guardian change", "1:caution:?T|2:confirm_delay:U|3:confirm_delay_text:T|4:confirm_from_ms:?U|5:confirmed:U|6:confirmed_by_me:?O|7:delay:U|8:delay_text:T|9:fingerprint:T|10:guardians:U|11:id:B|12:in_effect:?O|13:names:?LT|14:needed:?U|15:never:?O|16:objected:O|17:threshold:U|18:waits_until_ms:?U|19:device:?T", RecordMaker.ONE, 41);
    static final Desc<Records.Holder> R_HOLDER = new Desc<>("holder", "1:checking:O|2:counted:O|3:key:B8|4:last_check:?U|5:last_fail:?U|6:last_pass:?U|7:missed:U|8:name:T|9:online:O|10:reason:?T|11:state:T|12:this:O", RecordMaker.ONE, 42);
    static final Desc<Records.Host> R_HOST = new Desc<>("host", "1:addresses:LT|3:name:T|4:key:B32|5:who:?B32", RecordMaker.ONE, 43);
    static final Desc<Records.Hostable> R_HOSTABLE = new Desc<>("hostable", "1:name:T|2:outside:O|3:sees:T|4:services:LT", RecordMaker.ONE, 44);
    static final Desc<Records.Hosting> R_HOSTING = new Desc<>("hosting", "1:accepted:O|2:devices:LT|3:ended:O|4:envelopes:?U|5:mine:O|6:name:T|7:relay_bytes:?U|8:sees:T|9:waiting:?U|10:who:B32|11:serving:L@hostable|12:offered_at:?U|13:after:?B16|14:accepted_at:?U|15:ended_at:?U|16:ended_by:?B32|17:declined:O", RecordMaker.ONE, 45);
    static final Desc<Records.Identity> R_IDENTITY = new Desc<>("identity", "1:bytes:U|2:contested:O|3:encryption_key:?@encryption key|4:encryption_keys_held:U|5:entries:U|6:frozen:O|7:heads:LB32|8:id:B32|9:keys:L@key|10:recovery_policies:U|11:removed:LB32", RecordMaker.ONE, 46);
    static final Desc<Records.IdentityEntry> R_IDENTITY_ENTRY = new Desc<>("identity entry", "1:body:U|2:bytes:U|3:header:@value|4:id:B32|5:in_effect:O|6:ops:L@op|7:parents:LB32|8:signatures:U|9:signer:B32|10:signer_power:?T|11:valid:O", RecordMaker.ONE, 47);
    static final Desc<Records.Inspection> R_INSPECTION = new Desc<>("inspection", "1:on:O|2:until:?U", RecordMaker.ONE, 48);
    static final Desc<Records.Introduction> R_INTRODUCTION = new Desc<>("introduction", "1:from:T|2:group:?T|3:id:B16|4:kind:T|5:name:T|6:note:?T|7:self_given:?T|8:same_name:?L@same name|9:contact:?O|10:contact_name:?T|11:contact_own:?O", RecordMaker.ONE, 49);
    static final Desc<Records.IntroductionRequest> R_INTRODUCTION_REQUEST = new Desc<>("introduction request", "1:from:T|2:group:?T|3:id:B16|4:asked_for:T|5:identity:B8|6:name:T|7:own:O|8:contact:O|9:note:?T|10:same_name:?L@same name|11:introduced:?O|12:refused:?O", RecordMaker.ONE, 50);
    static final Desc<Records.Invitation> R_INVITATION = new Desc<>("invitation", "1:cancelled:O|2:expired:O|3:hosts_only:O|4:id:B16|5:made:?U|6:name:?T|7:outstanding:O|8:used:U|9:uses:U|10:meant_for:?T", RecordMaker.ONE, 51);
    static final Desc<Records.Keeper> R_KEEPER = new Desc<>("keeper", "1:key:B8|2:name:T|3:this:O|4:online:O|5:files:U|6:last_heard:?U|7:last_pass:?U|8:last_fail:?U|9:reason:?T|10:contact:?B32", RecordMaker.ONE, 52);
    static final Desc<Records.KeptChange> R_KEPT_CHANGE = new Desc<>("kept change", "1:at:?U|2:by:T|3:can_undo:O|4:device:?T|5:group:B32|6:handed_to:?T|7:name:T|8:roles:L@role change|9:taken_out:LT|10:to:B32|11:undo:T|12:undone:?B32", RecordMaker.ONE, 53);
    static final Desc<Records.KeptMember> R_KEPT_MEMBER = new Desc<>("kept member", "1:space:B32|2:name:T|3:who:B32|4:member:T|5:role:T|6:mine:O|7:owner:?T|8:device:?T", RecordMaker.ONE, 54);
    static final Desc<Records.KeptMemberSeen> R_KEPT_MEMBER_SEEN = new Desc<>("kept member seen", "1:space:B32|2:who:B32", RecordMaker.ONE, 55);
    static final Desc<Records.Key> R_KEY = new Desc<>("key", "1:added_in:B32|2:key:B32|3:link_key:?@link key|4:name:?T|5:power:T|6:recovery_key:?U|7:this_device:O", RecordMaker.ONE, 56);
    static final Desc<Records.KindCount> R_KIND_COUNT = new Desc<>("kind count", "1:bytes:U|2:conflicts:U|3:deleted:U|4:kind:K|5:nodes:U", RecordMaker.ONE, 57);
    static final Desc<Records.KnownPath> R_KNOWN_PATH = new Desc<>("known path", "1:addr:T|2:checking:O|3:confirmed_s_ago:?U|4:misses:U|5:next_check_s:U|6:probes:U|7:wait_s:U", RecordMaker.ONE, 58);
    static final Desc<Records.LastMessage> R_LAST_MESSAGE = new Desc<>("last message", "1:from:?T|2:mine:O|3:text:T|4:time:?U|5:author:?B8", RecordMaker.ONE, 59);
    static final Desc<Records.Leaving> R_LEAVING = new Desc<>("leaving", "1:alone:O|2:ended:O|3:days:?U|4:ask:?LT", RecordMaker.ONE, 60);
    static final Desc<Records.LinkKey> R_LINK_KEY = new Desc<>("link key", "1:len:U|2:x25519:B32", RecordMaker.ONE, 61);
    static final Desc<Records.LockedOut> R_LOCKED_OUT = new Desc<>("locked out", "1:epoch:B16|2:name:T|3:since:U|4:space:B32", RecordMaker.ONE, 62);
    static final Desc<Records.LockedOutNotice> R_LOCKED_OUT_NOTICE = new Desc<>("locked out notice", "1:contested:O|2:current:O|3:epoch:B16|4:frozen:O|5:identity:B32|6:may_rotate:O|7:name:T|8:owner:O|9:said_at:?U|10:space:B32|11:space_name:T|12:started_at:?U|13:started_by:?B32|14:started_by_name:?T|15:why_not:?T", RecordMaker.ONE, 63);
    static final Desc<Records.LostDevice> R_LOST_DEVICE = new Desc<>("lost device", "1:key:B8|2:name:?T|3:set_aside:?U", RecordMaker.ONE, 64);
    static final Desc<Records.Member> R_MEMBER = new Desc<>("member", "1:contact:O|2:id:B8|3:introduce:O|4:left:O|5:name:T|6:own:?O|7:picture:?T|8:role:T|9:shown:?T|10:suggested:?T|11:taken_out:?O|12:you:O|13:reach:?T|14:reaches_you:?O|15:through:?T|16:same_name:?L@same name|17:untrusted:?T|18:public_name:?T|19:contested:?O|20:frozen:?O", RecordMaker.ONE, 65);
    static final Desc<Records.MembersAdded> R_MEMBERS_ADDED = new Desc<>("members added", "1:members:LT|2:name:T|3:space:B32", RecordMaker.ONE, 66);
    static final Desc<Records.Message> R_MESSAGE = new Desc<>("message", "1:attachments:L@attachment|2:edited:O|3:from:?T|4:id:B16|5:mine:O|6:picture:?T|7:reactions:L@reaction|8:read_by:?U|9:reply_to:?B16|10:state:?T|11:text:T|12:time:?U|13:carried:?O|14:unconfirmed:?O|15:not_theirs:?O|16:author:?B8|17:taken_down:?O|18:copy:?@message copy", RecordMaker.ONE, 67);
    static final Desc<Records.MessageCopy> R_MESSAGE_COPY = new Desc<>("message copy", "1:called:T|2:holds:?T|3:thing:O|4:size:U|5:application:B32|6:kept:?@app space|7:spaces:?L@app space", RecordMaker.ONE, 68);
    static final Desc<Records.Met> R_MET = new Desc<>("met", "1:by:?T|2:group:?T|3:how:T|4:via:?T", RecordMaker.ONE, 69);
    static final Desc<Records.Nearby> R_NEARBY = new Desc<>("nearby", "1:they_give_secret:O|2:you_give_secret:O", RecordMaker.ONE, 70);
    static final Desc<Records.Network> R_NETWORK = new Desc<>("network", "1:answered:?O|2:ask:O|3:known:O|4:mine:O|5:name:?T|6:router:?T|7:routers:O", RecordMaker.ONE, 71);
    static final Desc<Records.NoLongerNeeded> R_NO_LONGER_NEEDED = new Desc<>("no longer needed", "1:at_ms:U|2:id:B32|3:name:T|4:text:T", RecordMaker.ONE, 72);
    static final Desc<Records.Node> R_NODE = new Desc<>("node", "1:bytes:U|2:children:U|3:created:?U|4:created_in:B32|5:creator:B32|6:delete_conflict:O|7:deleted:O|8:fields:LLU|9:id:B16|10:kind:K|11:name:T|12:parent:B16|13:position:?U", RecordMaker.ONE, 73);
    static final Desc<Records.NodeField> R_NODE_FIELD = new Desc<>("node field", "1:conflict:O|2:k:U|3:values:L@node value", RecordMaker.ONE, 74);
    static final Desc<Records.NodeHistory> R_NODE_HISTORY = new Desc<>("node history", "1:accepted:O|2:author:B32|3:bytes:U|4:entry:B32|5:index:U|6:op:?U|7:time:?U|8:valid:O", RecordMaker.ONE, 75);
    static final Desc<Records.NodeValue> R_NODE_VALUE = new Desc<>("node value", "1:entry:B32|2:op:U|3:v:@value", RecordMaker.ONE, 76);
    static final Desc<Records.Offer> R_OFFER = new Desc<>("offer", "1:from:T|2:group:B32|3:members:U|4:name:T|6:reach:@group reach|7:for_call:?O|8:last_call:?@call ended|9:handed_on:?T|10:was:?B32", RecordMaker.ONE, 77);
    static final Desc<Records.OldVersions> R_OLD_VERSIONS = new Desc<>("old versions", "1:at:?U|2:bytes:?U|3:keep:T|4:only_here:?@only here|5:unchecked:?O", RecordMaker.ONE, 78);
    static final Desc<Records.OnlyHere> R_ONLY_HERE = new Desc<>("only here", "1:bytes:U|2:files:U", RecordMaker.ONE, 79);
    static final Desc<Records.Op> R_OP = new Desc<>("op", "1:bytes:U|2:creates:?B16|3:index:?U|4:kind:?K|5:op:@value|6:reach:?O", RecordMaker.ONE, 80);
    static final Desc<Records.OtherLog> R_OTHER_LOG = new Desc<>("other log", "1:bytes:U|2:entries:U|3:id:B32|4:name:?T", RecordMaker.ONE, 81);
    static final Desc<Records.PairAgain> R_PAIR_AGAIN = new Desc<>("pair again", "1:key:B8|2:name:?T|3:back:?O", RecordMaker.ONE, 82);
    static final Desc<Records.Pairing> R_PAIRING = new Desc<>("pairing", "1:admin:?T|2:code:?T|3:error:?T|4:state:T|5:power:?T|6:addrs:?LT", RecordMaker.ONE, 83);
    static final Desc<Records.PastName> R_PAST_NAME = new Desc<>("past name", "1:first_seen:U|2:heard:T|3:name:T|5:old_devices:?O", RecordMaker.ONE, 84);
    static final Desc<Records.Peer> R_PEER = new Desc<>("peer", "1:addr:T|2:device:?T", RecordMaker.ONE, 85);
    static final Desc<Records.Place> R_PLACE = new Desc<>("place", "1:kind:T|2:name:?T|3:who:?B8|4:group:?B32", RecordMaker.ONE, 86);
    static final Desc<Records.Policy> R_POLICY = new Desc<>("policy", "", RecordMaker.ONE, 87);
    static final Desc<Records.Progress> R_PROGRESS = new Desc<>("progress", "1:bytes_fetched:U|2:bytes_pending:U|3:bytes_wanted:U|4:files_pending:U|5:last_error:?T|6:rate:U", RecordMaker.ONE, 88);
    static final Desc<Records.ReachNode> R_REACH_NODE = new Desc<>("reach node", "1:bytes:U|2:fields:L@node field|3:id:B16|4:identity:?B32", RecordMaker.ONE, 89);
    static final Desc<Records.ReachSeen> R_REACH_SEEN = new Desc<>("reach seen", "1:device:?B8|2:endpoints:L@endpoint|3:host:B8|4:session:O|5:this_device:O", RecordMaker.ONE, 90);
    static final Desc<Records.Reaction> R_REACTION = new Desc<>("reaction", "1:count:U|2:mine:O|3:text:T", RecordMaker.ONE, 91);
    static final Desc<Records.Recovery> R_RECOVERY = new Desc<>("recovery", "1:caution:?T|2:confirm_from_ms:?U|3:confirmed:U|4:confirmed_by_me:?O|5:endorsed:U|6:endorsed_by_me:?O|7:fingerprint:T|8:id:?B32|9:in_effect:O|10:keeps_keys:?O|11:objected:O|12:pending:?O", RecordMaker.ONE, 92);
    static final Desc<Records.Redial> R_REDIAL = new Desc<>("redial", "1:alone:O|2:helps:O|3:sparing:?@sparing", RecordMaker.ONE, 93);
    static final Desc<Records.RefusedProgram> R_REFUSED_PROGRAM = new Desc<>("refused program", "1:id:B16|2:program:T|3:name:T|4:application:B32|5:title:T|6:change:O|7:spaces:L@app space", RecordMaker.ONE, 94);
    static final Desc<Records.Rejoin> R_REJOIN = new Desc<>("rejoin", "1:group:B32|2:members:U|3:name:T", RecordMaker.ONE, 95);
    static final Desc<Records.RelayedFor> R_RELAYED_FOR = new Desc<>("relayed for", "1:a:T|2:a_id:B8|3:b:T|4:b_id:B8", RecordMaker.ONE, 96);
    static final Desc<Records.Review> R_REVIEW = new Desc<>("review", "1:space:B32|2:name:T|3:group:O|4:latest:L@message|5:held:O|6:who:?B8|7:changes:?L@group change", RecordMaker.ONE, 97);
    static final Desc<Records.RoleChange> R_ROLE_CHANGE = new Desc<>("role change", "1:from:T|2:name:T|3:to:T", RecordMaker.ONE, 98);
    static final Desc<Records.Root> R_ROOT = new Desc<>("root", "1:children:U|2:id:B16", RecordMaker.ONE, 99);
    static final Desc<Records.Router> R_ROUTER = new Desc<>("router", "1:error:?T|2:everywhere:O|3:external:?T|4:named:LT|5:network:@network|6:on:O|7:protocol:?T|8:seconds_left:?U|9:this_device:O", RecordMaker.ONE, 100);
    static final Desc<Records.SameName> R_SAME_NAME = new Desc<>("same name", "1:group:?B32|2:identity:B8|3:introducer:?B8|4:name:T|5:source:T|6:asker:?B8", RecordMaker.ONE, 101);
    static final Desc<Records.Secrets> R_SECRETS = new Desc<>("secrets", "1:key_in:?T|2:why:?T|3:disk:?T|4:why_words:?T", RecordMaker.ONE, 102);
    static final Desc<Records.SeenIn> R_SEEN_IN = new Desc<>("seen in", "1:group:B32|2:group_name:T|3:name:?T", RecordMaker.ONE, 103);
    static final Desc<Records.SetAside> R_SET_ASIDE = new Desc<>("set aside", "1:entry:B8|2:space:B8|3:time_ms:?U", RecordMaker.ONE, 104);
    static final Desc<Records.Shape> R_SHAPE = new Desc<>("shape", "1:here:?O|2:id:?B32|3:is:T|4:levels:?U|5:size:?U", RecordMaker.ONE, 105);
    static final Desc<Records.Signature> R_SIGNATURE = new Desc<>("signature", "1:key:B32|3:signature:B", RecordMaker.ONE, 106);
    static final Desc<Records.Someone> R_SOMEONE = new Desc<>("someone", "1:id:B8|2:name:T", RecordMaker.ONE, 107);
    static final Desc<Records.Space> R_SPACE = new Desc<>("space", "1:entries:U|2:id:B8|3:kind:T|4:set_aside:U|5:valid:U|6:locked_out:?B16|7:locked_out_since:?U|8:name:?T|9:held:?U|10:succeed_without:?LT", RecordMaker.ONE, 108);
    static final Desc<Records.SpaceHeld> R_SPACE_HELD = new Desc<>("space held", "1:account:O|2:bytes:U|3:entries:?U|4:epochs:?U|5:files:O|6:id:B32|7:label:?T|8:members:?U|9:my_role:?U|10:nodes:?U|11:opened:O|12:pending:U|13:profile:?K|14:sealed:U|15:successor:?B32|16:valid:?U", RecordMaker.ONE, 109);
    static final Desc<Records.SpaceInvitation> R_SPACE_INVITATION = new Desc<>("space invitation", "1:id:B16|2:space:B32|3:space_name:T|4:identity:B32|5:name:T|6:mine:O|7:declined:?O|8:told:?U|9:shared:?LT", RecordMaker.ONE, 110);
    static final Desc<Records.SpaceMember> R_SPACE_MEMBER = new Desc<>("space member", "1:added_by:?B32|2:identity:B32|3:left:O|4:log_held:O|5:name:?T|6:reach_node:B16|7:role:U", RecordMaker.ONE, 111);
    static final Desc<Records.SpaceUsage> R_SPACE_USAGE = new Desc<>("space usage", "1:full:O|2:history_bytes:U|3:history_days:?U|4:live_bytes:U|5:log_bytes:U|6:name:T|7:retention:T|8:space:B32|9:kind:?T", RecordMaker.ONE, 112);
    static final Desc<Records.Sparing> R_SPARING = new Desc<>("sparing", "1:next_s:U|2:wait_s:U", RecordMaker.ONE, 113);
    static final Desc<Records.StartedBy> R_STARTED_BY = new Desc<>("started by", "1:author:B32|2:entry:B32|3:time:?U", RecordMaker.ONE, 114);
    static final Desc<Records.Stats> R_STATS = new Desc<>("stats", "1:appended:U|2:recomputed:U", RecordMaker.ONE, 115);
    static final Desc<Records.Step> R_STEP = new Desc<>("step", "1:at:U|2:ok:?O|3:text:T", RecordMaker.ONE, 116);
    static final Desc<Records.Store> R_STORE = new Desc<>("store", "1:bytes:U|2:objects:U", RecordMaker.ONE, 117);
    static final Desc<Records.Storing> R_STORING = new Desc<>("storing", "1:who:B32|2:name:T|3:mine:O|4:accepted:O|5:ended:O|6:declined:O|7:bytes:?U|8:days:?U|9:serve_bytes:?U|10:devices:L@storing device|11:sees:T|12:keeps:T|13:offered_at:?U|14:accepted_at:?U|15:ended_at:?U|16:ended_by:?B32|17:after:?B16", RecordMaker.ONE, 118);
    static final Desc<Records.StoringDevice> R_STORING_DEVICE = new Desc<>("storing device", "1:name:T|2:outside:O|3:held:?U", RecordMaker.ONE, 119);
    static final Desc<Records.StuckItem> R_STUCK_ITEM = new Desc<>("stuck item", "1:dirty:T|2:kind:T|3:opens:U|4:path:T|5:staged:O", RecordMaker.ONE, 120);
    static final Desc<Records.Succession> R_SUCCESSION = new Desc<>("succession", "1:id:T|2:space:T", RecordMaker.ONE, 121);
    static final Desc<Records.Tally> R_TALLY = new Desc<>("tally", "1:files:U|2:bytes:U|3:fewer:U|4:missing_bytes:U|5:one:U|6:one_bytes:U|7:none:U|8:fewer_away:U|9:room:U|10:young:?U", RecordMaker.ONE, 122);
    static final Desc<Records.ThisDevice> R_THIS_DEVICE = new Desc<>("this device", "1:key:B32|2:link_x25519:B32|3:name:?T", RecordMaker.ONE, 123);
    static final Desc<Records.TreeItem> R_TREE_ITEM = new Desc<>("tree item", "1:dirty:O|2:ino:U|3:kind:T|4:local:O|5:node:?B6|6:path:T|7:size:U", RecordMaker.ONE, 124);
    static final Desc<Records.Unreadable> R_UNREADABLE = new Desc<>("unreadable", "1:reason:T|2:retry_in_s:U|3:says:T|4:since:U|5:theirs:O|6:version:?T", RecordMaker.ONE, 125);
    static final Desc<Records.UnshownNode> R_UNSHOWN_NODE = new Desc<>("unshown node", "1:name:T|2:node:B6", RecordMaker.ONE, 126);
    static final Desc<Records.Value> R_VALUE = new Desc<>("value", "1:cut:?O|2:fields:?L@value field|3:data:?B|4:inner:?@value|5:items:?L@value|6:len:?U|7:n:?U|8:shape:?@shape|9:t:T|10:v:?S|11:what:?T|12:withheld:?T", RecordMaker.ONE, 127);
    static final Desc<Records.ValueField> R_VALUE_FIELD = new Desc<>("value field", "1:k:U|2:v:@value", RecordMaker.ONE, 128);
    static final Desc<Records.Version> R_VERSION = new Desc<>("version", "1:current:?O|2:device:T|3:here:?O|4:size:?U|5:time:?U|6:version:?U|7:by:?T", RecordMaker.ONE, 129);
    static final Desc<Records.Voice> R_VOICE = new Desc<>("voice", "1:contact:O|2:identity:B8|3:name:T|4:picture:?T|5:voice:B8|6:you:O|7:camera:O", RecordMaker.ONE, 130);
    static final Desc<Records.WeighedOp> R_WEIGHED_OP = new Desc<>("weighed op", "1:bytes:U|2:kind:?K|3:op:?K|4:reach:?O", RecordMaker.ONE, 131);
    static final Desc<Records.Weight> R_WEIGHT = new Desc<>("weight", "1:aead:U|2:ciphertext:U|3:fields:?U|4:header:U|5:ops:?L@weighed op|6:sealed:U|7:signature:?U|8:wraps:U", RecordMaker.ONE, 132);
    static final Desc<Records.Replies.Hello> Q_HELLO_REPLY = new Desc<>("hello reply", "2:api:U|3:version:T", ReplyMaker.ONE, 0);
    static final Request<Records.Replies.Hello> Q_HELLO = new Request<>(1L, "hello", Page.Whole, "", "", Q_HELLO_REPLY, false, "", ArgsMaker.ONE, 0);
    static final Desc<Records.Replies.Status> Q_STATUS_REPLY = new Desc<>("status reply", "2:bluetooth:@bluetooth|3:carrying_calls:U|4:conditions:@conditions|5:conflicts:U|6:copies:?@copies|7:devices:L@device|8:files_ready:O|9:home:T|10:hosts:?U|11:identity:?B8|12:identity_id:?B32|13:inspection:@inspection|14:left_behind:LT|15:listen:T|16:mount:?T|17:mount_unavailable:?T|18:mounted:?T|19:moved_from:?U|20:name:T|21:network:@network|22:not_saved:U|23:not_saved_undone:U|24:old:@old versions|25:pairing:?@pairing|26:peers:LT|27:pending_changes:O|28:progress:@progress|29:read_markers:O|30:removed:O|31:retention:T|32:router:@router|33:spaces:L@space|34:uptime_s:U|35:more:O|36:next:?U|37:redial:@redial|38:always_on:LT|39:writes_wait:?T|40:secrets:?@secrets|41:reviews_waiting:?U|42:locked_out_notices:?U|43:recovered_files:?U", ReplyMaker.ONE, 1);
    static final Request<Records.Replies.Status> Q_STATUS = new Request<>(2L, "status", Page.After, "devices,left_behind,peers,spaces,always_on", "after,limit", Q_STATUS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 1);
    static final Request<Done> Q_WATCH = new Request<>(3L, "watch", Page.Whole, "", "", WireKt.DONE, true, "1:window:?O", ArgsMaker.ONE, 2);
    static final Request<Done> Q_STOP = new Request<>(4L, "stop", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 3);
    static final Request<Done> Q_RELOAD = new Request<>(5L, "reload", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 4);
    static final Desc<Records.Replies.Conditions> Q_CONDITIONS_REPLY = new Desc<>("conditions reply", "2:helps:O|3:metered:O|4:plugged_in:?O", ReplyMaker.ONE, 2);
    static final Request<Records.Replies.Conditions> Q_CONDITIONS = new Request<>(6L, "conditions", Page.Whole, "", "", Q_CONDITIONS_REPLY, false, "1:plugged_in:?O|2:metered:?O", ArgsMaker.ONE, 5);
    static final Desc<Records.Replies.NetworkChanged> Q_NETWORK_CHANGED_REPLY = new Desc<>("network-changed reply", "2:checking:U", ReplyMaker.ONE, 3);
    static final Request<Records.Replies.NetworkChanged> Q_NETWORK_CHANGED = new Request<>(7L, "network-changed", Page.Whole, "", "", Q_NETWORK_CHANGED_REPLY, false, "1:why:?T", ArgsMaker.ONE, 6);
    static final Desc<Records.Replies.SetupBegin> Q_SETUP_BEGIN_REPLY = new Desc<>("setup-begin reply", "2:ask:LU|3:words:LT", ReplyMaker.ONE, 4);
    static final Request<Records.Replies.SetupBegin> Q_SETUP_BEGIN = new Request<>(8L, "setup-begin", Page.Whole, "", "", Q_SETUP_BEGIN_REPLY, false, "", ArgsMaker.ONE, 7);
    static final Desc<Records.Replies.SetupFinish> Q_SETUP_FINISH_REPLY = new Desc<>("setup-finish reply", "2:device:T|3:name:T", ReplyMaker.ONE, 5);
    static final Request<Records.Replies.SetupFinish> Q_SETUP_FINISH = new Request<>(9L, "setup-finish", Page.Whole, "", "", Q_SETUP_FINISH_REPLY, false, "1:name:?T|2:answers:?LT|3:device:?T", ArgsMaker.ONE, 8);
    static final Desc<Records.Replies.Me> Q_ME_REPLY = new Desc<>("me reply", "2:name:T|3:set:O", ReplyMaker.ONE, 6);
    static final Request<Records.Replies.Me> Q_ME = new Request<>(10L, "me", Page.Whole, "", "", Q_ME_REPLY, false, "1:name:?T", ArgsMaker.ONE, 9);
    static final Desc<Records.Replies.Devices> Q_DEVICES_REPLY = new Desc<>("devices reply", "2:devices:L@device|3:more:O|4:next:?U", ReplyMaker.ONE, 7);
    static final Request<Records.Replies.Devices> Q_DEVICES = new Request<>(11L, "devices", Page.After, "devices", "after,limit", Q_DEVICES_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 10);
    static final Desc<Records.Replies.DeviceRename> Q_DEVICE_RENAME_REPLY = new Desc<>("device-rename reply", "2:key:B8|3:name:T", ReplyMaker.ONE, 8);
    static final Request<Records.Replies.DeviceRename> Q_DEVICE_RENAME = new Request<>(12L, "device-rename", Page.Whole, "", "", Q_DEVICE_RENAME_REPLY, false, "1:device:?R|2:name:?T", ArgsMaker.ONE, 11);
    static final Desc<Records.Replies.RemoveDevice> Q_REMOVE_DEVICE_REPLY = new Desc<>("remove-device reply", "2:dropped:U|3:name:T|4:keys_added:?LT|5:members_added:?L@members added|6:carried:?L@carried work|7:kept_changes:?L@kept change|8:waiting_changes:?L@group change|9:kept_members:?L@kept member", ReplyMaker.ONE, 9);
    static final Request<Records.Replies.RemoveDevice> Q_REMOVE_DEVICE = new Request<>(13L, "remove-device", Page.Whole, "", "", Q_REMOVE_DEVICE_REPLY, false, "1:who:?R|2:lost:?O|3:words:?T|4:preview:?O", ArgsMaker.ONE, 12);
    static final Desc<Records.Replies.PairShow> Q_PAIR_SHOW_REPLY = new Desc<>("pair-show reply", "2:addrs:LT|3:code:T", ReplyMaker.ONE, 10);
    static final Request<Records.Replies.PairShow> Q_PAIR_SHOW = new Request<>(14L, "pair-show", Page.Whole, "", "", Q_PAIR_SHOW_REPLY, false, "2:device:?T", ArgsMaker.ONE, 13);
    static final Desc<Records.Replies.PairStatus> Q_PAIR_STATUS_REPLY = new Desc<>("pair-status reply", "2:admin:?T|3:code:?T|4:error:?T|5:files:?O|6:state:T|7:power:?T|8:addrs:?LT", ReplyMaker.ONE, 11);
    static final Request<Records.Replies.PairStatus> Q_PAIR_STATUS = new Request<>(15L, "pair-status", Page.Whole, "", "", Q_PAIR_STATUS_REPLY, false, "", ArgsMaker.ONE, 14);
    static final Desc<Records.Replies.PairType> Q_PAIR_TYPE_REPLY = new Desc<>("pair-type reply", "2:name:T", ReplyMaker.ONE, 12);
    static final Request<Records.Replies.PairType> Q_PAIR_TYPE = new Request<>(16L, "pair-type", Page.Whole, "", "", Q_PAIR_TYPE_REPLY, false, "1:code:?T|2:at:?T|3:admin:?O|4:words:?T|5:device:?T", ArgsMaker.ONE, 15);
    static final Desc<Records.Replies.StartsAtBoot> Q_STARTS_AT_BOOT_REPLY = new Desc<>("starts-at-boot reply", "2:on:O|3:secrets:?@secrets", ReplyMaker.ONE, 13);
    static final Request<Records.Replies.StartsAtBoot> Q_STARTS_AT_BOOT = new Request<>(17L, "starts-at-boot", Page.Whole, "", "", Q_STARTS_AT_BOOT_REPLY, false, "1:on:?O", ArgsMaker.ONE, 16);
    static final Request<Done> Q_PAIR_AGAIN = new Request<>(18L, "pair-again", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 17);
    static final Request<Done> Q_PAIR_STOP = new Request<>(19L, "pair-stop", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 18);
    static final Desc<Records.Replies.Contacts> Q_CONTACTS_REPLY = new Desc<>("contacts reply", "2:contacts:L@contact|3:more:O|4:next:?U", ReplyMaker.ONE, 14);
    static final Request<Records.Replies.Contacts> Q_CONTACTS = new Request<>(30L, "contacts", Page.After, "contacts", "after,limit", Q_CONTACTS_REPLY, false, "1:all:?O|2:after:?U|3:limit:?U|4:seen:?O", ArgsMaker.ONE, 19);
    static final Desc<Records.Replies.Contact> Q_CONTACT_REPLY = new Desc<>("contact reply", "2:category:?T|3:name:?T|4:own:?O|5:picture:?T|6:reach:?L@group shown|7:suggested:?T|8:named:?T|9:public_name:?T|10:same_name:?L@same name|11:own_picture:?O|12:their_picture:?O", ReplyMaker.ONE, 15);
    static final Request<Records.Replies.Contact> Q_CONTACT = new Request<>(31L, "contact", Page.Whole, "", "", Q_CONTACT_REPLY, false, "1:who:?R|2:setting:?T|3:name:?T|4:picture:?T|5:category:?T|6:host:?T|7:public_name:?T", ArgsMaker.ONE, 20);
    static final Desc<Records.Replies.ContactStatus> Q_CONTACT_STATUS_REPLY = new Desc<>("contact-status reply", "2:devices:L@contact's device|3:direct_sessions:O|4:identity:B8|5:in_use_for_s:?U|6:introductions:O|7:last_look:L@step|8:look_every_s:U|9:looked_for:T|10:looked_s_ago:?U|11:looking:O|12:looking_since:?U|13:looks_without_session:U|14:name:T|15:nearby:@nearby|16:nearby_tries:L@step|17:own:O|18:refused:O|19:router:@router|20:sessions:L@step|21:suggested:?T|22:their_reach:L@reach seen|23:trusted:O|24:your_reach:L@reach seen|25:more:O|26:next:?U", ReplyMaker.ONE, 16);
    static final Request<Records.Replies.ContactStatus> Q_CONTACT_STATUS = new Request<>(32L, "contact-status", Page.After, "devices,last_look,nearby_tries,sessions,their_reach,your_reach", "after,limit", Q_CONTACT_STATUS_REPLY, false, "1:who:?R|2:look:?O|3:at:?T|4:after:?U|5:limit:?U", ArgsMaker.ONE, 21);
    static final Desc<Records.Replies.Conversations> Q_CONVERSATIONS_REPLY = new Desc<>("conversations reply", "2:conversations:L@conversation|3:more:O|4:next:?U", ReplyMaker.ONE, 17);
    static final Request<Records.Replies.Conversations> Q_CONVERSATIONS = new Request<>(33L, "conversations", Page.After, "conversations", "after,limit", Q_CONVERSATIONS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 22);
    static final Desc<Records.Replies.Messages> Q_MESSAGES_REPLY = new Desc<>("messages reply", "2:group:?B32|3:messages:L@message|4:name:?T|5:more:O|6:next:?B16|7:parts:?L@conversation part", ReplyMaker.ONE, 18);
    static final Request<Records.Replies.Messages> Q_MESSAGES = new Request<>(34L, "messages", Page.Before, "messages", "before,limit", Q_MESSAGES_REPLY, false, "1:who:?R|2:group:?R|3:before:?R|4:limit:?U", ArgsMaker.ONE, 23);
    static final Desc<Records.Replies.Say> Q_SAY_REPLY = new Desc<>("say reply", "2:reachable:?O", ReplyMaker.ONE, 19);
    static final Request<Records.Replies.Say> Q_SAY = new Request<>(35L, "say", Page.Whole, "", "", Q_SAY_REPLY, false, "1:who:?R|2:text:?T|3:reply_to:?R|4:attach:?LT|5:group:?R", ArgsMaker.ONE, 24);
    static final Desc<Records.Replies.SaveAttachment> Q_SAVE_ATTACHMENT_REPLY = new Desc<>("save-attachment reply", "2:path:T|3:size:U", ReplyMaker.ONE, 20);
    static final Request<Records.Replies.SaveAttachment> Q_SAVE_ATTACHMENT = new Request<>(36L, "save-attachment", Page.Whole, "", "", Q_SAVE_ATTACHMENT_REPLY, false, "1:who:?R|2:id:?R|3:index:?U|4:to:?T|5:group:?R", ArgsMaker.ONE, 25);
    static final Request<Done> Q_EDIT_MESSAGE = new Request<>(37L, "edit-message", Page.Whole, "", "", WireKt.DONE, false, "1:who:?R|2:id:?R|3:text:?T|4:group:?R", ArgsMaker.ONE, 26);
    static final Request<Done> Q_DELETE_MESSAGE = new Request<>(38L, "delete-message", Page.Whole, "", "", WireKt.DONE, false, "1:who:?R|2:id:?R|3:group:?R|4:back:?O", ArgsMaker.ONE, 27);
    static final Request<Done> Q_REACT = new Request<>(39L, "react", Page.Whole, "", "", WireKt.DONE, false, "1:who:?R|2:id:?R|3:text:?T|4:group:?R", ArgsMaker.ONE, 28);
    static final Desc<Records.Replies.MarkRead> Q_MARK_READ_REPLY = new Desc<>("mark-read reply", "2:kept:O|3:marked:O|4:why:?T", ReplyMaker.ONE, 21);
    static final Request<Records.Replies.MarkRead> Q_MARK_READ = new Request<>(40L, "mark-read", Page.Whole, "", "", Q_MARK_READ_REPLY, false, "1:who:?R|2:group:?R", ArgsMaker.ONE, 29);
    static final Desc<Records.Replies.ReadMarkers> Q_READ_MARKERS_REPLY = new Desc<>("read-markers reply", "2:on:O", ReplyMaker.ONE, 22);
    static final Request<Records.Replies.ReadMarkers> Q_READ_MARKERS = new Request<>(41L, "read-markers", Page.Whole, "", "", Q_READ_MARKERS_REPLY, false, "1:on:?O", ArgsMaker.ONE, 30);
    static final Desc<Records.Replies.Invite> Q_INVITE_REPLY = new Desc<>("invite reply", "2:code:T|3:suite:?U|4:through:?T|5:could_pass_on:?T|6:nearby:?O", ReplyMaker.ONE, 23);
    static final Request<Records.Replies.Invite> Q_INVITE = new Request<>(42L, "invite", Page.Whole, "", "", Q_INVITE_REPLY, false, "1:address:?T|2:name:?T|3:hosts_only:?O|4:no_introductions:?O|5:meant_for:?T|6:suite:?U|7:from_afar:?O", ArgsMaker.ONE, 31);
    static final Desc<Records.Replies.Accept> Q_ACCEPT_REPLY = new Desc<>("accept reply", "2:name:T|3:recovery_of:?B32|4:again:?O|5:own:?O|6:suggested:?T|7:same_name:?L@same name", ReplyMaker.ONE, 24);
    static final Request<Records.Replies.Accept> Q_ACCEPT = new Request<>(43L, "accept", Page.Whole, "", "", Q_ACCEPT_REPLY, false, "1:code:?T|2:name:?T|3:via:?T|4:hosts_only:?O|5:no_introductions:?O|6:for:?R", ArgsMaker.ONE, 32);
    static final Desc<Records.Replies.Invitations> Q_INVITATIONS_REPLY = new Desc<>("invitations reply", "2:invitations:L@invitation|3:more:O|4:next:?U", ReplyMaker.ONE, 25);
    static final Request<Records.Replies.Invitations> Q_INVITATIONS = new Request<>(44L, "invitations", Page.After, "invitations", "after,limit", Q_INVITATIONS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 33);
    static final Request<Done> Q_CANCEL_INVITATION = new Request<>(45L, "cancel-invitation", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R", ArgsMaker.ONE, 34);
    static final Desc<Records.Replies.Introductions> Q_INTRODUCTIONS_REPLY = new Desc<>("introductions reply", "2:introductions:L@introduction|3:more:O|4:next:?U|5:requests:?L@introduction request", ReplyMaker.ONE, 26);
    static final Request<Records.Replies.Introductions> Q_INTRODUCTIONS = new Request<>(46L, "introductions", Page.After, "introductions,requests", "after,limit", Q_INTRODUCTIONS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 35);
    static final Request<Done> Q_INTRODUCE = new Request<>(47L, "introduce", Page.Whole, "", "", WireKt.DONE, false, "1:who:?R|2:to:?R|3:note:?T|4:name:?T", ArgsMaker.ONE, 36);
    static final Desc<Records.Replies.IntroductionAccept> Q_INTRODUCTION_ACCEPT_REPLY = new Desc<>("introduction-accept reply", "2:name:?T|3:recovery_of:?B32|4:own:?O|5:suggested:?T|6:same_name:?L@same name", ReplyMaker.ONE, 27);
    static final Request<Records.Replies.IntroductionAccept> Q_INTRODUCTION_ACCEPT = new Request<>(48L, "introduction-accept", Page.Whole, "", "", Q_INTRODUCTION_ACCEPT_REPLY, false, "1:id:?R", ArgsMaker.ONE, 37);
    static final Request<Done> Q_INTRODUCTION_DECLINE = new Request<>(49L, "introduction-decline", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R", ArgsMaker.ONE, 38);
    static final Desc<Records.Replies.Names> Q_NAMES_REPLY = new Desc<>("names reply", "2:asked_as:L@claim|3:contact:O|4:groups:L@seen in|5:identity:B8|6:introduced_as:L@claim|7:met:?@met|8:name:T|9:passed_on:L@claim|10:past_names:L@past name|11:petname:?T|12:public_name:?T|13:self_given:?T|14:more:O|15:next:?U", ReplyMaker.ONE, 28);
    static final Request<Records.Replies.Names> Q_NAMES = new Request<>(50L, "names", Page.After, "asked_as,groups,introduced_as,passed_on,past_names", "after,limit", Q_NAMES_REPLY, false, "1:who:?R|2:group:?R|3:after:?U|4:limit:?U", ArgsMaker.ONE, 39);
    static final Desc<Records.Replies.ContactMove> Q_CONTACT_MOVE_REPLY = new Desc<>("contact-move reply", "2:space:B32|3:sent:O", ReplyMaker.ONE, 29);
    static final Request<Records.Replies.ContactMove> Q_CONTACT_MOVE = new Request<>(51L, "contact-move", Page.Whole, "", "", Q_CONTACT_MOVE_REPLY, false, "1:who:?R|2:suite:?U", ArgsMaker.ONE, 40);
    static final Desc<Records.Replies.BasicNodes> Q_BASIC_NODES_REPLY = new Desc<>("basic-nodes reply", "2:nodes:L@basic node|3:more:O|4:next:?U", ReplyMaker.ONE, 30);
    static final Request<Records.Replies.BasicNodes> Q_BASIC_NODES = new Request<>(52L, "basic-nodes", Page.After, "nodes", "after,limit", Q_BASIC_NODES_REPLY, false, "1:space:?R|2:kind:?B|3:after:?U|4:limit:?U", ArgsMaker.ONE, 41);
    static final Desc<Records.Replies.BasicSet> Q_BASIC_SET_REPLY = new Desc<>("basic-set reply", "2:node:B16|3:message:?B16", ReplyMaker.ONE, 31);
    static final Request<Records.Replies.BasicSet> Q_BASIC_SET = new Request<>(53L, "basic-set", Page.Whole, "", "", Q_BASIC_SET_REPLY, false, "1:space:?R|2:kind:?B|3:node:?B16|4:parent:?B16|5:fields:?L@basic field|6:text:?T|7:reply_to:?B16", ArgsMaker.ONE, 42);
    static final Request<Done> Q_BASIC_DELETE = new Request<>(54L, "basic-delete", Page.Whole, "", "", WireKt.DONE, false, "1:space:?R|2:node:?B16", ArgsMaker.ONE, 43);
    static final Desc<Records.Replies.SpaceInvite> Q_SPACE_INVITE_REPLY = new Desc<>("space-invite reply", "2:id:B16", ReplyMaker.ONE, 32);
    static final Request<Records.Replies.SpaceInvite> Q_SPACE_INVITE = new Request<>(55L, "space-invite", Page.Whole, "", "", Q_SPACE_INVITE_REPLY, false, "1:space:?R|2:who:?R", ArgsMaker.ONE, 44);
    static final Desc<Records.Replies.SpaceInvitations> Q_SPACE_INVITATIONS_REPLY = new Desc<>("space-invitations reply", "2:invitations:L@space invitation|3:more:O|4:next:?U", ReplyMaker.ONE, 33);
    static final Request<Records.Replies.SpaceInvitations> Q_SPACE_INVITATIONS = new Request<>(56L, "space-invitations", Page.After, "invitations", "after,limit", Q_SPACE_INVITATIONS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 45);
    static final Desc<Records.Replies.SpaceInvitationAccept> Q_SPACE_INVITATION_ACCEPT_REPLY = new Desc<>("space-invitation-accept reply", "2:name:T|3:own:?O|4:suggested:?T|5:same_name:?L@same name", ReplyMaker.ONE, 34);
    static final Request<Records.Replies.SpaceInvitationAccept> Q_SPACE_INVITATION_ACCEPT = new Request<>(57L, "space-invitation-accept", Page.Whole, "", "", Q_SPACE_INVITATION_ACCEPT_REPLY, false, "1:id:?R|2:name:?T", ArgsMaker.ONE, 46);
    static final Request<Done> Q_SPACE_INVITATION_DECLINE = new Request<>(58L, "space-invitation-decline", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R", ArgsMaker.ONE, 47);
    static final Request<Done> Q_SPACE_INVITATION_WITHDRAW = new Request<>(59L, "space-invitation-withdraw", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R", ArgsMaker.ONE, 48);
    static final Desc<Records.Replies.Groups> Q_GROUPS_REPLY = new Desc<>("groups reply", "2:groups:L@group|3:offers:L@offer|4:more:O|5:next:?U|6:rejoin:?L@rejoin", ReplyMaker.ONE, 35);
    static final Request<Records.Replies.Groups> Q_GROUPS = new Request<>(70L, "groups", Page.After, "groups,offers,rejoin", "after,limit", Q_GROUPS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 49);
    static final Desc<Records.Replies.GroupCreate> Q_GROUP_CREATE_REPLY = new Desc<>("group-create reply", "2:group:B32|3:name:T|4:same_name:?L@same name|5:shared:?O|6:waiting:?O|7:suite:?U", ReplyMaker.ONE, 36);
    static final Request<Records.Replies.GroupCreate> Q_GROUP_CREATE = new Request<>(71L, "group-create", Page.Whole, "", "", Q_GROUP_CREATE_REPLY, false, "1:name:?T|2:people:?LR|3:for_call:?O|5:reach:?O|6:suite:?U", ArgsMaker.ONE, 50);
    static final Desc<Records.Replies.GroupJoin> Q_GROUP_JOIN_REPLY = new Desc<>("group-join reply", "2:group:?B32|3:name:?T|4:shared:?O|5:waiting:?O", ReplyMaker.ONE, 37);
    static final Request<Records.Replies.GroupJoin> Q_GROUP_JOIN = new Request<>(72L, "group-join", Page.Whole, "", "", Q_GROUP_JOIN_REPLY, false, "1:group:?R|2:reach:?O", ArgsMaker.ONE, 51);
    static final Request<Done> Q_GROUP_DECLINE = new Request<>(73L, "group-decline", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R", ArgsMaker.ONE, 52);
    static final Desc<Records.Replies.GroupLeave> Q_GROUP_LEAVE_REPLY = new Desc<>("group-leave reply", "2:admins:LT", ReplyMaker.ONE, 38);
    static final Request<Records.Replies.GroupLeave> Q_GROUP_LEAVE = new Request<>(74L, "group-leave", Page.Whole, "", "", Q_GROUP_LEAVE_REPLY, false, "1:group:?R|2:admins:?LR|3:anyway:?O", ArgsMaker.ONE, 53);
    static final Desc<Records.Replies.GroupReach> Q_GROUP_REACH_REPLY = new Desc<>("group-reach reply", "2:shared:?O|3:waiting:?O|4:taken_out:?O", ReplyMaker.ONE, 39);
    static final Request<Records.Replies.GroupReach> Q_GROUP_REACH = new Request<>(75L, "group-reach", Page.Whole, "", "", Q_GROUP_REACH_REPLY, false, "1:group:?R|2:share:?O|3:host:?T", ArgsMaker.ONE, 54);
    static final Desc<Records.Replies.GroupAdd> Q_GROUP_ADD_REPLY = new Desc<>("group-add reply", "2:same_name:?L@same name", ReplyMaker.ONE, 40);
    static final Request<Records.Replies.GroupAdd> Q_GROUP_ADD = new Request<>(76L, "group-add", Page.Whole, "", "", Q_GROUP_ADD_REPLY, false, "1:group:?R|2:people:?LR|3:shown:?T", ArgsMaker.ONE, 55);
    static final Desc<Records.Replies.GroupRemove> Q_GROUP_REMOVE_REPLY = new Desc<>("group-remove reply", "2:group:B32|3:left_out:LB32|4:was:B32", ReplyMaker.ONE, 41);
    static final Request<Records.Replies.GroupRemove> Q_GROUP_REMOVE = new Request<>(77L, "group-remove", Page.Whole, "", "", Q_GROUP_REMOVE_REPLY, false, "1:group:?R|2:who:?R", ArgsMaker.ONE, 56);
    static final Desc<Records.Replies.GroupMembers> Q_GROUP_MEMBERS_REPLY = new Desc<>("group-members reply", "2:group:B32|3:members:L@member|4:name:T|5:more:O|6:next:?U", ReplyMaker.ONE, 42);
    static final Request<Records.Replies.GroupMembers> Q_GROUP_MEMBERS = new Request<>(78L, "group-members", Page.After, "members", "after,limit", Q_GROUP_MEMBERS_REPLY, false, "1:group:?R|2:after:?U|3:limit:?U", ArgsMaker.ONE, 57);
    static final Request<Done> Q_GROUP_SET = new Request<>(79L, "group-set", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R|2:name:?T|3:introductions:?O|4:for_call:?O|5:introduce_unasked:?O", ArgsMaker.ONE, 58);
    static final Request<Done> Q_GROUP_MEMBER = new Request<>(80L, "group-member", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R|2:who:?R|3:shown:?T|4:introduce:?O", ArgsMaker.ONE, 59);
    static final Desc<Records.Replies.GroupConnect> Q_GROUP_CONNECT_REPLY = new Desc<>("group-connect reply", "2:asked:?O", ReplyMaker.ONE, 43);
    static final Request<Records.Replies.GroupConnect> Q_GROUP_CONNECT = new Request<>(81L, "group-connect", Page.Whole, "", "", Q_GROUP_CONNECT_REPLY, false, "1:group:?R|2:who:?R|3:note:?T|4:via:?R", ArgsMaker.ONE, 60);
    static final Desc<Records.Replies.GroupRole> Q_GROUP_ROLE_REPLY = new Desc<>("group-role reply", "2:group:B32|3:was:?B32", ReplyMaker.ONE, 44);
    static final Request<Records.Replies.GroupRole> Q_GROUP_ROLE = new Request<>(82L, "group-role", Page.Whole, "", "", Q_GROUP_ROLE_REPLY, false, "1:group:?R|2:who:?R|3:role:?T", ArgsMaker.ONE, 61);
    static final Desc<Records.Replies.GroupPostAgain> Q_GROUP_POST_AGAIN_REPLY = new Desc<>("group-post-again reply", "2:posted:U", ReplyMaker.ONE, 45);
    static final Request<Records.Replies.GroupPostAgain> Q_GROUP_POST_AGAIN = new Request<>(83L, "group-post-again", Page.Whole, "", "", Q_GROUP_POST_AGAIN_REPLY, false, "1:group:?R", ArgsMaker.ONE, 62);
    static final Request<Done> Q_GROUP_MOVED_SEEN = new Request<>(84L, "group-moved-seen", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R", ArgsMaker.ONE, 63);
    static final Desc<Records.Replies.GroupConfirmMove> Q_GROUP_CONFIRM_MOVE_REPLY = new Desc<>("group-confirm-move reply", "2:kept:U", ReplyMaker.ONE, 46);
    static final Request<Records.Replies.GroupConfirmMove> Q_GROUP_CONFIRM_MOVE = new Request<>(85L, "group-confirm-move", Page.Whole, "", "", Q_GROUP_CONFIRM_MOVE_REPLY, false, "1:group:?R|2:moves:?LB|3:to:?LB", ArgsMaker.ONE, 64);
    static final Desc<Records.Replies.GroupLeaving> Q_GROUP_LEAVING_REPLY = new Desc<>("group-leaving reply", "2:admins:LT|3:choose_admin:O|4:group:B32|5:name:T|6:relayed_for:L@relayed for", ReplyMaker.ONE, 47);
    static final Request<Records.Replies.GroupLeaving> Q_GROUP_LEAVING = new Request<>(86L, "group-leaving", Page.Whole, "", "", Q_GROUP_LEAVING_REPLY, false, "1:group:?R", ArgsMaker.ONE, 65);
    static final Desc<Records.Replies.GroupRejoin> Q_GROUP_REJOIN_REPLY = new Desc<>("group-rejoin reply", "2:group:B32|3:name:T|4:same_name:?L@same name|5:shared:?O|6:waiting:?O|7:suite:?U", ReplyMaker.ONE, 48);
    static final Request<Records.Replies.GroupRejoin> Q_GROUP_REJOIN = new Request<>(87L, "group-rejoin", Page.Whole, "", "", Q_GROUP_REJOIN_REPLY, false, "1:group:?R", ArgsMaker.ONE, 66);
    static final Desc<Records.Replies.LockedOut> Q_LOCKED_OUT_REPLY = new Desc<>("locked-out reply", "2:notices:L@locked out notice|3:you:L@locked out", ReplyMaker.ONE, 49);
    static final Request<Records.Replies.LockedOut> Q_LOCKED_OUT = new Request<>(88L, "locked-out", Page.Whole, "", "", Q_LOCKED_OUT_REPLY, false, "1:space:?R", ArgsMaker.ONE, 67);
    static final Desc<Records.Replies.Refresh> Q_REFRESH_REPLY = new Desc<>("refresh reply", "2:epoch:B16|3:left_out:LT|4:space:B32", ReplyMaker.ONE, 50);
    static final Request<Records.Replies.Refresh> Q_REFRESH = new Request<>(89L, "refresh", Page.Whole, "", "", Q_REFRESH_REPLY, false, "1:space:?R", ArgsMaker.ONE, 68);
    static final Request<Done> Q_GROUP_REFUSED_SEEN = new Request<>(90L, "group-refused-seen", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R", ArgsMaker.ONE, 69);
    static final Desc<Records.Replies.GroupMove> Q_GROUP_MOVE_REPLY = new Desc<>("group-move reply", "2:group:B32|3:was:B32", ReplyMaker.ONE, 51);
    static final Request<Records.Replies.GroupMove> Q_GROUP_MOVE = new Request<>(91L, "group-move", Page.Whole, "", "", Q_GROUP_MOVE_REPLY, false, "1:group:?R|2:suite:?U", ArgsMaker.ONE, 70);
    static final Request<Done> Q_GROUP_HAND_ON = new Request<>(92L, "group-hand-on", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R|2:who:?R|3:ask:?O", ArgsMaker.ONE, 71);
    static final Request<Done> Q_GROUP_TAKE_ON = new Request<>(93L, "group-take-on", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R|2:yes:?O", ArgsMaker.ONE, 72);
    static final Desc<Records.Replies.GroupStartFresh> Q_GROUP_START_FRESH_REPLY = new Desc<>("group-start-fresh reply", "2:group:B32", ReplyMaker.ONE, 52);
    static final Request<Records.Replies.GroupStartFresh> Q_GROUP_START_FRESH = new Request<>(94L, "group-start-fresh", Page.Whole, "", "", Q_GROUP_START_FRESH_REPLY, false, "1:group:?R", ArgsMaker.ONE, 73);
    static final Desc<Records.Replies.Call> Q_CALL_REPLY = new Desc<>("call reply", "2:call:?@call|3:ended:?@call ended", ReplyMaker.ONE, 53);
    static final Request<Records.Replies.Call> Q_CALL = new Request<>(100L, "call", Page.Whole, "", "", Q_CALL_REPLY, false, "", ArgsMaker.ONE, 74);
    static final Request<Done> Q_CALL_START = new Request<>(101L, "call-start", Page.Whole, "", "", WireKt.DONE, false, "1:who:?R|2:group:?R|3:formats:?LB|4:format_names:?LT|5:ring:?LR", ArgsMaker.ONE, 75);
    static final Request<Done> Q_CALL_ANSWER = new Request<>(102L, "call-answer", Page.Whole, "", "", WireKt.DONE, false, "1:formats:?LB|2:format_names:?LT|3:reach:?O|4:join:?O", ArgsMaker.ONE, 76);
    static final Request<Done> Q_CALL_END = new Request<>(103L, "call-end", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 77);
    static final Request<Done> Q_CALL_MEDIA = new Request<>(104L, "call-media", Page.Whole, "", "", WireKt.DONE, true, "", ArgsMaker.ONE, 78);
    static final Desc<Records.Replies.ClipCopy> Q_CLIP_COPY_REPLY = new Desc<>("clip-copy reply", "2:devices:U", ReplyMaker.ONE, 54);
    static final Request<Records.Replies.ClipCopy> Q_CLIP_COPY = new Request<>(105L, "clip-copy", Page.Whole, "", "", Q_CLIP_COPY_REPLY, false, "1:text:?T", ArgsMaker.ONE, 79);
    static final Desc<Records.Replies.Clip> Q_CLIP_REPLY = new Desc<>("clip reply", "2:from:?T|3:here:?O|4:seconds:?U|5:text:?T", ReplyMaker.ONE, 55);
    static final Request<Records.Replies.Clip> Q_CLIP = new Request<>(106L, "clip", Page.Whole, "", "", Q_CLIP_REPLY, false, "", ArgsMaker.ONE, 80);
    static final Desc<Records.Replies.Files> Q_FILES_REPLY = new Desc<>("files reply", "2:files:L@file|3:path:T|4:place:@place|5:more:O|6:next:?U", ReplyMaker.ONE, 56);
    static final Request<Records.Replies.Files> Q_FILES = new Request<>(120L, "files", Page.After, "files", "after,limit", Q_FILES_REPLY, false, "1:path:?T|2:after:?U|3:limit:?U", ArgsMaker.ONE, 81);
    static final Desc<Records.Replies.Mkdir> Q_MKDIR_REPLY = new Desc<>("mkdir reply", "2:path:T", ReplyMaker.ONE, 57);
    static final Request<Records.Replies.Mkdir> Q_MKDIR = new Request<>(121L, "mkdir", Page.Whole, "", "", Q_MKDIR_REPLY, false, "1:path:?T", ArgsMaker.ONE, 82);
    static final Desc<Records.Replies.Move> Q_MOVE_REPLY = new Desc<>("move reply", "2:path:T", ReplyMaker.ONE, 58);
    static final Request<Records.Replies.Move> Q_MOVE = new Request<>(122L, "move", Page.Whole, "", "", Q_MOVE_REPLY, false, "1:from:?T|2:to:?T", ArgsMaker.ONE, 83);
    static final Desc<Records.Replies.Remove> Q_REMOVE_REPLY = new Desc<>("remove reply", "2:path:T", ReplyMaker.ONE, 59);
    static final Request<Records.Replies.Remove> Q_REMOVE = new Request<>(123L, "remove", Page.Whole, "", "", Q_REMOVE_REPLY, false, "1:path:?T", ArgsMaker.ONE, 84);
    static final Desc<Records.Replies.Copy> Q_COPY_REPLY = new Desc<>("copy reply", "2:path:T", ReplyMaker.ONE, 60);
    static final Request<Records.Replies.Copy> Q_COPY = new Request<>(124L, "copy", Page.Whole, "", "", Q_COPY_REPLY, false, "1:from:?T|2:to:?T", ArgsMaker.ONE, 85);
    static final Desc<Records.Replies.Put> Q_PUT_REPLY = new Desc<>("put reply", "2:path:T", ReplyMaker.ONE, 61);
    static final Request<Records.Replies.Put> Q_PUT = new Request<>(125L, "put", Page.Whole, "", "", Q_PUT_REPLY, false, "1:from:?T|2:to:?T", ArgsMaker.ONE, 86);
    static final Desc<Records.Replies.Save> Q_SAVE_REPLY = new Desc<>("save reply", "2:path:T|3:size:U", ReplyMaker.ONE, 62);
    static final Request<Records.Replies.Save> Q_SAVE = new Request<>(126L, "save", Page.Whole, "", "", Q_SAVE_REPLY, false, "1:path:?T|2:to:?T|3:version:?U", ArgsMaker.ONE, 87);
    static final Desc<Records.Replies.Write> Q_WRITE_REPLY = new Desc<>("write reply", "2:path:T", ReplyMaker.ONE, 63);
    static final Request<Records.Replies.Write> Q_WRITE = new Request<>(127L, "write", Page.Whole, "", "", Q_WRITE_REPLY, false, "1:from:?T|2:path:?T", ArgsMaker.ONE, 88);
    static final Desc<Records.Replies.Share> Q_SHARE_REPLY = new Desc<>("share reply", "2:message:O|3:path:T", ReplyMaker.ONE, 64);
    static final Request<Records.Replies.Share> Q_SHARE = new Request<>(128L, "share", Page.Whole, "", "", Q_SHARE_REPLY, false, "1:who:?R|2:paths:?LT|3:text:?T|4:group:?R", ArgsMaker.ONE, 89);
    static final Desc<Records.Replies.Mount> Q_MOUNT_REPLY = new Desc<>("mount reply", "2:path:T", ReplyMaker.ONE, 65);
    static final Request<Records.Replies.Mount> Q_MOUNT = new Request<>(129L, "mount", Page.Whole, "", "", Q_MOUNT_REPLY, false, "1:path:?T", ArgsMaker.ONE, 90);
    static final Request<Done> Q_UNMOUNT = new Request<>(130L, "unmount", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 91);
    static final Desc<Records.Replies.Flush> Q_FLUSH_REPLY = new Desc<>("flush reply", "2:entries:U", ReplyMaker.ONE, 66);
    static final Request<Records.Replies.Flush> Q_FLUSH = new Request<>(131L, "flush", Page.Whole, "", "", Q_FLUSH_REPLY, false, "", ArgsMaker.ONE, 92);
    static final Desc<Records.Replies.Conflicts> Q_CONFLICTS_REPLY = new Desc<>("conflicts reply", "2:conflicts:L@conflict|3:more:O|4:next:?U", ReplyMaker.ONE, 67);
    static final Request<Records.Replies.Conflicts> Q_CONFLICTS = new Request<>(132L, "conflicts", Page.After, "conflicts", "after,limit", Q_CONFLICTS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 93);
    static final Desc<Records.Replies.History> Q_HISTORY_REPLY = new Desc<>("history reply", "2:path:T|3:versions:L@version|4:more:O|5:next:?U", ReplyMaker.ONE, 68);
    static final Request<Records.Replies.History> Q_HISTORY = new Request<>(133L, "history", Page.After, "versions", "after,limit", Q_HISTORY_REPLY, false, "1:path:?T|2:after:?U|3:limit:?U", ArgsMaker.ONE, 94);
    static final Desc<Records.Replies.Restore> Q_RESTORE_REPLY = new Desc<>("restore reply", "2:path:T|3:version:U", ReplyMaker.ONE, 69);
    static final Request<Records.Replies.Restore> Q_RESTORE = new Request<>(134L, "restore", Page.Whole, "", "", Q_RESTORE_REPLY, false, "1:path:?T|2:version:?U", ArgsMaker.ONE, 95);
    static final Desc<Records.Replies.Pin> Q_PIN_REPLY = new Desc<>("pin reply", "2:on_demand:O|3:path:T", ReplyMaker.ONE, 70);
    static final Request<Records.Replies.Pin> Q_PIN = new Request<>(135L, "pin", Page.Whole, "", "", Q_PIN_REPLY, false, "1:path:?T", ArgsMaker.ONE, 96);
    static final Desc<Records.Replies.Unpin> Q_UNPIN_REPLY = new Desc<>("unpin reply", "2:on_demand:O|3:path:T", ReplyMaker.ONE, 71);
    static final Request<Records.Replies.Unpin> Q_UNPIN = new Request<>(136L, "unpin", Page.Whole, "", "", Q_UNPIN_REPLY, false, "1:path:?T", ArgsMaker.ONE, 97);
    static final Desc<Records.Replies.Retention> Q_RETENTION_REPLY = new Desc<>("retention reply", "2:retention:T", ReplyMaker.ONE, 72);
    static final Request<Records.Replies.Retention> Q_RETENTION = new Request<>(137L, "retention", Page.Whole, "", "", Q_RETENTION_REPLY, false, "1:mode:?T", ArgsMaker.ONE, 98);
    static final Desc<Records.Replies.KeepOld> Q_KEEP_OLD_REPLY = new Desc<>("keep-old reply", "2:keep:T", ReplyMaker.ONE, 73);
    static final Request<Records.Replies.KeepOld> Q_KEEP_OLD = new Request<>(138L, "keep-old", Page.Whole, "", "", Q_KEEP_OLD_REPLY, false, "1:keep:?T|2:space:?R", ArgsMaker.ONE, 99);
    static final Desc<Records.Replies.FreeSpace> Q_FREE_SPACE_REPLY = new Desc<>("free-space reply", "2:bytes:U|3:deleted:?O|4:left:?U|5:objects:U|6:only_here:?@only here|7:unchecked:?O|8:unsure:?LT", ReplyMaker.ONE, 74);
    static final Request<Records.Replies.FreeSpace> Q_FREE_SPACE = new Request<>(139L, "free-space", Page.Whole, "", "", Q_FREE_SPACE_REPLY, false, "1:dry_run:?O|2:unnamed:?O|3:delete:?O", ArgsMaker.ONE, 100);
    static final Desc<Records.Replies.SpaceUsage> Q_SPACE_USAGE_REPLY = new Desc<>("space-usage reply", "2:spaces:L@space usage|3:more:O|4:next:?U", ReplyMaker.ONE, 75);
    static final Request<Records.Replies.SpaceUsage> Q_SPACE_USAGE = new Request<>(140L, "space-usage", Page.After, "spaces", "after,limit", Q_SPACE_USAGE_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 101);
    static final Desc<Records.Replies.HistoryEmpty> Q_HISTORY_EMPTY_REPLY = new Desc<>("history-empty reply", "2:bytes:U|3:left:U|4:objects:U", ReplyMaker.ONE, 76);
    static final Request<Records.Replies.HistoryEmpty> Q_HISTORY_EMPTY = new Request<>(141L, "history-empty", Page.Whole, "", "", Q_HISTORY_EMPTY_REPLY, false, "1:space:?R", ArgsMaker.ONE, 102);
    static final Desc<Records.Replies.Light> Q_LIGHT_REPLY = new Desc<>("light reply", "2:space:B32|3:light:O|4:started:O|5:checkpoint:?B32|6:entries:U|7:skeletons:U|8:by_id:U|9:bytes:U|10:stale:?T|11:fetching:O|12:full_holders:LT|13:no_full_holder:O", ReplyMaker.ONE, 77);
    static final Request<Records.Replies.Light> Q_LIGHT = new Request<>(142L, "light", Page.Whole, "", "", Q_LIGHT_REPLY, false, "1:space:?R|2:on:?O", ArgsMaker.ONE, 103);
    static final Desc<Records.Replies.Copies> Q_COPIES_REPLY = new Desc<>("copies reply", "2:away:U|3:away_chosen:O|4:copies:U|5:copies_chosen:O|6:space_copies:?U", ReplyMaker.ONE, 78);
    static final Request<Records.Replies.Copies> Q_COPIES = new Request<>(143L, "copies", Page.Whole, "", "", Q_COPIES_REPLY, false, "1:away:?U|2:copies:?U|3:space:?R|4:unset:?O", ArgsMaker.ONE, 104);
    static final Desc<Records.Replies.Guardians> Q_GUARDIANS_REPLY = new Desc<>("guardians reply", "2:asked:LT|3:changes:L@guardian change|4:copy_full:LT|5:data:O|6:delay:U|7:delay_text:T|8:frozen:O|9:guardians:U|10:names:LT|11:ready:LT|12:recoveries:L@recovery|13:threshold:U|14:asked_ids:?LB8|15:ready_ids:?LB8|16:ids:?LB8", ReplyMaker.ONE, 79);
    static final Request<Records.Replies.Guardians> Q_GUARDIANS = new Request<>(150L, "guardians", Page.Whole, "", "", Q_GUARDIANS_REPLY, false, "", ArgsMaker.ONE, 105);
    static final Desc<Records.Replies.GuardiansSet> Q_GUARDIANS_SET_REPLY = new Desc<>("guardians-set reply", "2:delay:U|3:delay_text:T|4:names:LT|5:pending:O|6:threshold:U", ReplyMaker.ONE, 80);
    static final Request<Records.Replies.GuardiansSet> Q_GUARDIANS_SET = new Request<>(151L, "guardians-set", Page.Whole, "", "", Q_GUARDIANS_SET_REPLY, false, "1:who:?LR|2:threshold:?U|3:delay:?U|4:words:?T", ArgsMaker.ONE, 106);
    static final Request<Done> Q_GUARDIANS_OBJECT = new Request<>(152L, "guardians-object", Page.Whole, "", "", WireKt.DONE, false, "1:fingerprint:?T", ArgsMaker.ONE, 107);
    static final Desc<Records.Replies.GuardiansAsk> Q_GUARDIANS_ASK_REPLY = new Desc<>("guardians-ask reply", "2:name:T", ReplyMaker.ONE, 81);
    static final Request<Records.Replies.GuardiansAsk> Q_GUARDIANS_ASK = new Request<>(153L, "guardians-ask", Page.Whole, "", "", Q_GUARDIANS_ASK_REPLY, false, "1:who:?R", ArgsMaker.ONE, 108);
    static final Desc<Records.Replies.Guarding> Q_GUARDING_REPLY = new Desc<>("guarding reply", "2:accepted:LT|3:asked:LT|4:guarding:L@guarded|5:named_in_change:LT|6:now_ms:U|7:no_longer_needed:L@no longer needed|8:lost_held:?LT|9:lost_held_words:?T|10:asked_ids:?LB8", ReplyMaker.ONE, 82);
    static final Request<Records.Replies.Guarding> Q_GUARDING = new Request<>(154L, "guarding", Page.Whole, "", "", Q_GUARDING_REPLY, false, "", ArgsMaker.ONE, 109);
    static final Desc<Records.Replies.GuardingInvite> Q_GUARDING_INVITE_REPLY = new Desc<>("guarding-invite reply", "2:code:T|3:name:T", ReplyMaker.ONE, 83);
    static final Request<Records.Replies.GuardingInvite> Q_GUARDING_INVITE = new Request<>(155L, "guarding-invite", Page.Whole, "", "", Q_GUARDING_INVITE_REPLY, false, "1:who:?R|2:at:?T", ArgsMaker.ONE, 110);
    static final Desc<Records.Replies.GuardingAccept> Q_GUARDING_ACCEPT_REPLY = new Desc<>("guarding-accept reply", "2:already:O|3:name:T|4:persona:B32", ReplyMaker.ONE, 84);
    static final Request<Records.Replies.GuardingAccept> Q_GUARDING_ACCEPT = new Request<>(156L, "guarding-accept", Page.Whole, "", "", Q_GUARDING_ACCEPT_REPLY, false, "1:who:?R", ArgsMaker.ONE, 111);
    static final Desc<Records.Replies.GuardingConfirmChange> Q_GUARDING_CONFIRM_CHANGE_REPLY = new Desc<>("guarding-confirm-change reply", "2:accepted:LT|3:asked:LT|4:guarding:L@guarded|5:named_in_change:LT|6:now_ms:U|7:no_longer_needed:L@no longer needed|8:lost_held:?LT|9:lost_held_words:?T|10:asked_ids:?LB8", ReplyMaker.ONE, 85);
    static final Request<Records.Replies.GuardingConfirmChange> Q_GUARDING_CONFIRM_CHANGE = new Request<>(157L, "guarding-confirm-change", Page.Whole, "", "", Q_GUARDING_CONFIRM_CHANGE_REPLY, false, "1:who:?R|2:fingerprint:?T|3:understood:?O", ArgsMaker.ONE, 112);
    static final Desc<Records.Replies.GuardingNever> Q_GUARDING_NEVER_REPLY = new Desc<>("guarding-never reply", "2:accepted:LT|3:asked:LT|4:guarding:L@guarded|5:named_in_change:LT|6:now_ms:U|7:no_longer_needed:L@no longer needed|8:lost_held:?LT|9:lost_held_words:?T|10:asked_ids:?LB8", ReplyMaker.ONE, 86);
    static final Request<Records.Replies.GuardingNever> Q_GUARDING_NEVER = new Request<>(158L, "guarding-never", Page.Whole, "", "", Q_GUARDING_NEVER_REPLY, false, "1:who:?R|2:fingerprint:?T", ArgsMaker.ONE, 113);
    static final Desc<Records.Replies.GuardingCaution> Q_GUARDING_CAUTION_REPLY = new Desc<>("guarding-caution reply", "2:caution:T|3:name:T", ReplyMaker.ONE, 87);
    static final Request<Records.Replies.GuardingCaution> Q_GUARDING_CAUTION = new Request<>(159L, "guarding-caution", Page.Whole, "", "", Q_GUARDING_CAUTION_REPLY, false, "1:who:?R", ArgsMaker.ONE, 114);
    static final Desc<Records.Replies.GuardingEndorse> Q_GUARDING_ENDORSE_REPLY = new Desc<>("guarding-endorse reply", "2:accepted:LT|3:asked:LT|4:guarding:L@guarded|5:named_in_change:LT|6:now_ms:U|7:no_longer_needed:L@no longer needed|8:lost_held:?LT|9:lost_held_words:?T|10:asked_ids:?LB8", ReplyMaker.ONE, 88);
    static final Request<Records.Replies.GuardingEndorse> Q_GUARDING_ENDORSE = new Request<>(160L, "guarding-endorse", Page.Whole, "", "", Q_GUARDING_ENDORSE_REPLY, false, "1:who:?R|2:fingerprint:?T|3:understood:?O", ArgsMaker.ONE, 115);
    static final Desc<Records.Replies.GuardingConfirm> Q_GUARDING_CONFIRM_REPLY = new Desc<>("guarding-confirm reply", "2:accepted:LT|3:asked:LT|4:guarding:L@guarded|5:named_in_change:LT|6:now_ms:U|7:no_longer_needed:L@no longer needed|8:lost_held:?LT|9:lost_held_words:?T|10:asked_ids:?LB8", ReplyMaker.ONE, 89);
    static final Request<Records.Replies.GuardingConfirm> Q_GUARDING_CONFIRM = new Request<>(161L, "guarding-confirm", Page.Whole, "", "", Q_GUARDING_CONFIRM_REPLY, false, "1:who:?R|2:fingerprint:?T|3:understood:?O", ArgsMaker.ONE, 116);
    static final Desc<Records.Replies.Recover> Q_RECOVER_REPLY = new Desc<>("recover reply", "2:asked:?O|3:confirmed:?U|4:endorsed:?U|5:fingerprint:?T|6:guardians:?U|7:held:?U|8:helper:?O|9:identity:?B32|10:in_effect:?O|12:lost_devices:?L@lost device|13:pair_again:?L@pair again|14:proposed:?U|16:threshold:?U|17:under_way:O|18:finished:?O|19:words:?T|20:kept_changes:?L@kept change|21:not_heard:?LT|22:confirm_from_ms:?U|23:now_ms:?U|24:set_aside:?LU|25:no_longer_had:?LB8|26:still_had:?LB8|27:restored:?O|28:words_unreadable:?T|29:kept_members:?L@kept member", ReplyMaker.ONE, 90);
    static final Request<Records.Replies.Recover> Q_RECOVER = new Request<>(162L, "recover", Page.Whole, "", "", Q_RECOVER_REPLY, false, "", ArgsMaker.ONE, 117);
    static final Desc<Records.Replies.RecoverStart> Q_RECOVER_START_REPLY = new Desc<>("recover-start reply", "2:fingerprint:T|3:identity:?B32", ReplyMaker.ONE, 91);
    static final Request<Records.Replies.RecoverStart> Q_RECOVER_START = new Request<>(163L, "recover-start", Page.Whole, "", "", Q_RECOVER_START_REPLY, false, "1:code:?T|2:identity:?R", ArgsMaker.ONE, 118);
    static final Desc<Records.Replies.RecoverInvite> Q_RECOVER_INVITE_REPLY = new Desc<>("recover-invite reply", "2:code:T|3:fingerprint:T", ReplyMaker.ONE, 92);
    static final Request<Records.Replies.RecoverInvite> Q_RECOVER_INVITE = new Request<>(164L, "recover-invite", Page.Whole, "", "", Q_RECOVER_INVITE_REPLY, false, "1:at:?T", ArgsMaker.ONE, 119);
    static final Desc<Records.Replies.RecoverCancel> Q_RECOVER_CANCEL_REPLY = new Desc<>("recover-cancel reply", "2:fingerprint:?T", ReplyMaker.ONE, 93);
    static final Request<Records.Replies.RecoverCancel> Q_RECOVER_CANCEL = new Request<>(167L, "recover-cancel", Page.Whole, "", "", Q_RECOVER_CANCEL_REPLY, false, "", ArgsMaker.ONE, 120);
    static final Desc<Records.Replies.RecoverFinish> Q_RECOVER_FINISH_REPLY = new Desc<>("recover-finish reply", "2:account:O|3:lost_devices:L@lost device|4:pair_again:L@pair again|5:words:T|6:not_heard:?LT", ReplyMaker.ONE, 94);
    static final Request<Records.Replies.RecoverFinish> Q_RECOVER_FINISH = new Request<>(168L, "recover-finish", Page.Whole, "", "", Q_RECOVER_FINISH_REPLY, false, "1:without_account:?O", ArgsMaker.ONE, 121);
    static final Request<Done> Q_RECOVERY_CHECK = new Request<>(170L, "recovery-check", Page.Whole, "", "", WireKt.DONE, false, "1:words:?T", ArgsMaker.ONE, 122);
    static final Desc<Records.Replies.RecoverySheet> Q_RECOVERY_SHEET_REPLY = new Desc<>("recovery-sheet reply", "2:hosts:L@host", ReplyMaker.ONE, 95);
    static final Request<Records.Replies.RecoverySheet> Q_RECOVERY_SHEET = new Request<>(171L, "recovery-sheet", Page.Whole, "", "", Q_RECOVERY_SHEET_REPLY, false, "", ArgsMaker.ONE, 123);
    static final Desc<Records.Replies.RestoreFromHost> Q_RESTORE_FROM_HOST_REPLY = new Desc<>("restore-from-host reply", "2:at:T", ReplyMaker.ONE, 96);
    static final Request<Records.Replies.RestoreFromHost> Q_RESTORE_FROM_HOST = new Request<>(172L, "restore-from-host", Page.Whole, "", "", Q_RESTORE_FROM_HOST_REPLY, false, "1:words:?T|2:at:?T|3:key:?T", ArgsMaker.ONE, 124);
    static final Desc<Records.Replies.RecoverUndo> Q_RECOVER_UNDO_REPLY = new Desc<>("recover-undo reply", "2:group:B32|3:kept_changes:L@kept change", ReplyMaker.ONE, 97);
    static final Request<Records.Replies.RecoverUndo> Q_RECOVER_UNDO = new Request<>(173L, "recover-undo", Page.Whole, "", "", Q_RECOVER_UNDO_REPLY, false, "1:to:?B", ArgsMaker.ONE, 125);
    static final Desc<Records.Replies.RecoverKeptSeen> Q_RECOVER_KEPT_SEEN_REPLY = new Desc<>("recover-kept-seen reply", "2:kept_changes:L@kept change|3:kept_members:?L@kept member", ReplyMaker.ONE, 98);
    static final Request<Records.Replies.RecoverKeptSeen> Q_RECOVER_KEPT_SEEN = new Request<>(174L, "recover-kept-seen", Page.Whole, "", "", Q_RECOVER_KEPT_SEEN_REPLY, false, "1:to:?LB|2:members:?L@kept member seen", ArgsMaker.ONE, 126);
    static final Desc<Records.Replies.RecoverStopWaiting> Q_RECOVER_STOP_WAITING_REPLY = new Desc<>("recover-stop-waiting reply", "2:not_heard:LT|3:stopped:LT", ReplyMaker.ONE, 99);
    static final Request<Records.Replies.RecoverStopWaiting> Q_RECOVER_STOP_WAITING = new Request<>(175L, "recover-stop-waiting", Page.Whole, "", "", Q_RECOVER_STOP_WAITING_REPLY, false, "1:all:?O|2:who:?R", ArgsMaker.ONE, 127);
    static final Request<Done> Q_RECOVER_WORDS_WRITTEN = new Request<>(176L, "recover-words-written", Page.Whole, "", "", WireKt.DONE, false, "", ArgsMaker.ONE, 128);
    static final Desc<Records.Replies.Review> Q_REVIEW_REPLY = new Desc<>("review reply", "2:spaces:L@review|3:more:O|4:next:?U", ReplyMaker.ONE, 100);
    static final Request<Records.Replies.Review> Q_REVIEW = new Request<>(177L, "review", Page.After, "spaces", "after,limit", Q_REVIEW_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 129);
    static final Desc<Records.Replies.ReviewKeep> Q_REVIEW_KEEP_REPLY = new Desc<>("review-keep reply", "2:kept:U", ReplyMaker.ONE, 101);
    static final Request<Records.Replies.ReviewKeep> Q_REVIEW_KEEP = new Request<>(178L, "review-keep", Page.Whole, "", "", Q_REVIEW_KEEP_REPLY, false, "1:space:?R|2:not_me:?LB", ArgsMaker.ONE, 130);
    static final Desc<Records.Replies.RecoverSteps> Q_RECOVER_STEPS_REPLY = new Desc<>("recover-steps reply", "2:set_aside:LU|3:no_longer_had:LB8|4:still_had:LB8", ReplyMaker.ONE, 102);
    static final Request<Records.Replies.RecoverSteps> Q_RECOVER_STEPS = new Request<>(179L, "recover-steps", Page.Whole, "", "", Q_RECOVER_STEPS_REPLY, false, "1:step:?U|2:set_aside:?O|3:device:?B|4:had:?O", ArgsMaker.ONE, 131);
    static final Desc<Records.Replies.Router> Q_ROUTER_REPLY = new Desc<>("router reply", "2:error:?T|3:everywhere:O|4:external:?T|5:named:LT|6:network:@network|7:on:O|8:protocol:?T|9:seconds_left:?U|10:this_device:O", ReplyMaker.ONE, 103);
    static final Request<Records.Replies.Router> Q_ROUTER = new Request<>(180L, "router", Page.Whole, "", "", Q_ROUTER_REPLY, false, "1:on:?O|2:this_device:?O", ArgsMaker.ONE, 132);
    static final Desc<Records.Replies.Bluetooth> Q_BLUETOOTH_REPLY = new Desc<>("bluetooth reply", "2:available:?O|3:channels_in:U|4:error:?T|5:mode:T|6:on:O|7:psm:?U|8:radio:?T|9:recognized:U|10:seen:U|11:why_not:?T|12:windows:U|13:too_old:?O", ReplyMaker.ONE, 104);
    static final Request<Records.Replies.Bluetooth> Q_BLUETOOTH = new Request<>(181L, "bluetooth", Page.Whole, "", "", Q_BLUETOOTH_REPLY, false, "1:mode:?T", ArgsMaker.ONE, 133);
    static final Desc<Records.Replies.Network> Q_NETWORK_REPLY = new Desc<>("network reply", "2:answered:?O|3:ask:O|4:known:O|5:mine:O|6:name:?T|7:router:?T|8:routers:O", ReplyMaker.ONE, 105);
    static final Request<Records.Replies.Network> Q_NETWORK = new Request<>(182L, "network", Page.Whole, "", "", Q_NETWORK_REPLY, false, "1:mine:?O|2:name:?T", ArgsMaker.ONE, 134);
    static final Desc<Records.Replies.Host> Q_HOST_REPLY = new Desc<>("host reply", "2:hosts:L@host|3:warnings:LT", ReplyMaker.ONE, 106);
    static final Request<Records.Replies.Host> Q_HOST = new Request<>(183L, "host", Page.Whole, "", "", Q_HOST_REPLY, false, "1:addresses:?LT", ArgsMaker.ONE, 135);
    static final Desc<Records.Replies.HostOff> Q_HOST_OFF_REPLY = new Desc<>("host-off reply", "2:hosts:L@host", ReplyMaker.ONE, 107);
    static final Request<Records.Replies.HostOff> Q_HOST_OFF = new Request<>(184L, "host-off", Page.Whole, "", "", Q_HOST_OFF_REPLY, false, "", ArgsMaker.ONE, 136);
    static final Desc<Records.Replies.PeerAdd> Q_PEER_ADD_REPLY = new Desc<>("peer-add reply", "2:addr:T", ReplyMaker.ONE, 108);
    static final Request<Records.Replies.PeerAdd> Q_PEER_ADD = new Request<>(185L, "peer-add", Page.Whole, "", "", Q_PEER_ADD_REPLY, false, "1:addr:?T", ArgsMaker.ONE, 137);
    static final Request<Done> Q_PEER_REMOVE = new Request<>(186L, "peer-remove", Page.Whole, "", "", WireKt.DONE, false, "1:addr:?T", ArgsMaker.ONE, 138);
    static final Desc<Records.Replies.PeerList> Q_PEER_LIST_REPLY = new Desc<>("peer-list reply", "2:peers:L@peer|3:more:O|4:next:?U", ReplyMaker.ONE, 109);
    static final Request<Records.Replies.PeerList> Q_PEER_LIST = new Request<>(187L, "peer-list", Page.After, "peers", "after,limit", Q_PEER_LIST_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 139);
    static final Desc<Records.Replies.HostOffer> Q_HOST_OFFER_REPLY = new Desc<>("host-offer reply", "2:devices:LT|3:sees:T|4:on:L@hostable", ReplyMaker.ONE, 110);
    static final Request<Records.Replies.HostOffer> Q_HOST_OFFER = new Request<>(188L, "host-offer", Page.Whole, "", "", Q_HOST_OFFER_REPLY, false, "1:who:?R|2:devices:?LT|3:envelopes:?U|4:relay_mb:?U", ArgsMaker.ONE, 140);
    static final Desc<Records.Replies.HostAccept> Q_HOST_ACCEPT_REPLY = new Desc<>("host-accept reply", "2:sees:T", ReplyMaker.ONE, 111);
    static final Request<Records.Replies.HostAccept> Q_HOST_ACCEPT = new Request<>(189L, "host-accept", Page.Whole, "", "", Q_HOST_ACCEPT_REPLY, false, "1:who:?R", ArgsMaker.ONE, 141);
    static final Desc<Records.Replies.HostEnd> Q_HOST_END_REPLY = new Desc<>("host-end reply", "2:ended:O", ReplyMaker.ONE, 112);
    static final Request<Records.Replies.HostEnd> Q_HOST_END = new Request<>(190L, "host-end", Page.Whole, "", "", Q_HOST_END_REPLY, false, "1:who:?R", ArgsMaker.ONE, 142);
    static final Desc<Records.Replies.Hosting> Q_HOSTING_REPLY = new Desc<>("hosting reply", "2:can:LT|3:hosting:L@hosting|4:why_not:?T|5:devices:L@hostable", ReplyMaker.ONE, 113);
    static final Request<Records.Replies.Hosting> Q_HOSTING = new Request<>(191L, "hosting", Page.Whole, "", "", Q_HOSTING_REPLY, false, "", ArgsMaker.ONE, 143);
    static final Desc<Records.Replies.StoreOffer> Q_STORE_OFFER_REPLY = new Desc<>("store-offer reply", "2:on:L@storing device|3:sees:T|4:keeps:T|5:bytes:U|6:days:U", ReplyMaker.ONE, 114);
    static final Request<Records.Replies.StoreOffer> Q_STORE_OFFER = new Request<>(192L, "store-offer", Page.Whole, "", "", Q_STORE_OFFER_REPLY, false, "1:who:?R|2:devices:?LT|3:bytes:?U|4:serve_mb:?U|5:days:?U", ArgsMaker.ONE, 144);
    static final Desc<Records.Replies.StoreAccept> Q_STORE_ACCEPT_REPLY = new Desc<>("store-accept reply", "2:sees:T", ReplyMaker.ONE, 115);
    static final Request<Records.Replies.StoreAccept> Q_STORE_ACCEPT = new Request<>(193L, "store-accept", Page.Whole, "", "", Q_STORE_ACCEPT_REPLY, false, "1:who:?R", ArgsMaker.ONE, 145);
    static final Desc<Records.Replies.StoreEnd> Q_STORE_END_REPLY = new Desc<>("store-end reply", "2:ended:O|3:deleted:?U", ReplyMaker.ONE, 116);
    static final Request<Records.Replies.StoreEnd> Q_STORE_END = new Request<>(194L, "store-end", Page.Whole, "", "", Q_STORE_END_REPLY, false, "1:who:?R|2:mine:?O|3:delete:?O", ArgsMaker.ONE, 146);
    static final Desc<Records.Replies.Storing> Q_STORING_REPLY = new Desc<>("storing reply", "2:storing:L@storing|3:can:LT|4:why_not:?T|5:sees:?T|6:keeps:?T", ReplyMaker.ONE, 117);
    static final Request<Records.Replies.Storing> Q_STORING = new Request<>(195L, "storing", Page.Whole, "", "", Q_STORING_REPLY, false, "", ArgsMaker.ONE, 147);
    static final Desc<Records.Replies.StoreSheet> Q_STORE_SHEET_REPLY = new Desc<>("store-sheet reply", "2:devices:L@host", ReplyMaker.ONE, 118);
    static final Request<Records.Replies.StoreSheet> Q_STORE_SHEET = new Request<>(196L, "store-sheet", Page.Whole, "", "", Q_STORE_SHEET_REPLY, false, "1:who:?R", ArgsMaker.ONE, 148);
    static final Desc<Records.Replies.InspectOn> Q_INSPECT_ON_REPLY = new Desc<>("inspect-on reply", "2:token:B32|3:until:U", ReplyMaker.ONE, 119);
    static final Request<Records.Replies.InspectOn> Q_INSPECT_ON = new Request<>(200L, "inspect-on", Page.Whole, "", "", Q_INSPECT_ON_REPLY, false, "1:minutes:?U", ArgsMaker.ONE, 149);
    static final Desc<Records.Replies.InspectOff> Q_INSPECT_OFF_REPLY = new Desc<>("inspect-off reply", "2:was_on:O", ReplyMaker.ONE, 120);
    static final Request<Records.Replies.InspectOff> Q_INSPECT_OFF = new Request<>(201L, "inspect-off", Page.Whole, "", "", Q_INSPECT_OFF_REPLY, false, "", ArgsMaker.ONE, 150);
    static final Desc<Records.Replies.Inspect> Q_INSPECT_REPLY = new Desc<>("inspect reply", "2:device:@this device|3:identity:?@identity|4:others:L@other log|5:spaces:L@space held|6:store:@store|7:version:T|8:more:O|9:next:?U", ReplyMaker.ONE, 121);
    static final Request<Records.Replies.Inspect> Q_INSPECT = new Request<>(202L, "inspect", Page.After, "others,spaces", "after,limit", Q_INSPECT_REPLY, false, "1:token:?R|2:after:?U|3:limit:?U", ArgsMaker.ONE, 151);
    static final Desc<Records.Replies.InspectIdentity> Q_INSPECT_IDENTITY_REPLY = new Desc<>("inspect-identity reply", "2:attached:?L@attached log|3:entries:?L@identity entry|4:id:?B32|5:stalled:?LB32|6:value:?@value|7:more:O|8:next:?U", ReplyMaker.ONE, 122);
    static final Request<Records.Replies.InspectIdentity> Q_INSPECT_IDENTITY = new Request<>(203L, "inspect-identity", Page.After, "attached,entries,stalled", "after,limit", Q_INSPECT_IDENTITY_REPLY, false, "1:token:?R|2:who:?R|3:entry:?R|4:path:?LS|5:value_bytes:?U|6:items:?U|7:after:?U|8:limit:?U", ArgsMaker.ONE, 152);
    static final Desc<Records.Replies.InspectSpace> Q_INSPECT_SPACE_REPLY = new Desc<>("inspect-space reply", "2:account:O|3:bytes:U|4:conflicts:?U|5:created:?U|6:creator:?B32|7:current_epoch:?B16|8:entries:?U|9:epochs:?L@epoch|10:files:O|11:heads:?LB32|12:id:B32|13:kinds:?L@kind count|14:label:?T|15:members:?L@space member|16:my_role:?U|17:nodes:?U|18:opened:O|19:owner:?B32|20:pending:U|22:profile:?K|23:reach:?L@reach node|24:rejected:?U|25:root:?@root|26:sealed:U|27:stats:?@stats|28:successor:?B32|29:unwitnessed:?U|30:valid:?U|31:more:O|32:next:?U", ReplyMaker.ONE, 123);
    static final Request<Records.Replies.InspectSpace> Q_INSPECT_SPACE = new Request<>(204L, "inspect-space", Page.After, "epochs,heads,kinds,members,reach", "after,limit", Q_INSPECT_SPACE_REPLY, false, "1:token:?R|2:space:?R|3:value_bytes:?U|4:items:?U|5:after:?U|6:limit:?U", ArgsMaker.ONE, 153);
    static final Desc<Records.Replies.InspectEntries> Q_INSPECT_ENTRIES_REPLY = new Desc<>("inspect-entries reply", "2:entries:L@entry|4:pending:?U|5:total:U|6:more:O|7:next:?U", ReplyMaker.ONE, 124);
    static final Request<Records.Replies.InspectEntries> Q_INSPECT_ENTRIES = new Request<>(205L, "inspect-entries", Page.After, "entries", "after,limit", Q_INSPECT_ENTRIES_REPLY, false, "1:token:?R|2:space:?R|3:view:?T|6:after:?U|7:limit:?U", ArgsMaker.ONE, 154);
    static final Desc<Records.Replies.InspectEntry> Q_INSPECT_ENTRY_REPLY = new Desc<>("inspect-entry reply", "2:accepted:?O|3:children:?LB32|4:entry:?B32|5:header:?@value|6:ops:?L@op|7:position:?U|8:sealed:?@value|9:sealed_id:?B32|10:signatures:?L@signature|11:valid:?O|12:weigh:?@weight|13:value:?@value|14:more:O|15:next:?U", ReplyMaker.ONE, 125);
    static final Request<Records.Replies.InspectEntry> Q_INSPECT_ENTRY = new Request<>(206L, "inspect-entry", Page.After, "children,ops,signatures", "after,limit", Q_INSPECT_ENTRY_REPLY, false, "1:token:?R|2:space:?R|3:entry:?R|4:sealed_id:?R|5:path:?LS|6:value_bytes:?U|7:items:?U|8:after:?U|9:limit:?U", ArgsMaker.ONE, 155);
    static final Desc<Records.Replies.InspectNodes> Q_INSPECT_NODES_REPLY = new Desc<>("inspect-nodes reply", "2:nodes:L@node|4:total:U|5:more:O|6:next:?U", ReplyMaker.ONE, 126);
    static final Request<Records.Replies.InspectNodes> Q_INSPECT_NODES = new Request<>(207L, "inspect-nodes", Page.After, "nodes", "after,limit", Q_INSPECT_NODES_REPLY, false, "1:token:?R|2:space:?R|3:kind:?K|4:parent:?R|7:after:?U|8:limit:?U", ArgsMaker.ONE, 156);
    static final Desc<Records.Replies.InspectNode> Q_INSPECT_NODE_REPLY = new Desc<>("inspect-node reply", "2:bytes:?U|3:children:?U|4:created:?U|5:created_in:?B32|6:creator:?B32|7:delete_conflict:?O|8:deleted:?O|9:fields:?LLU|10:history:?L@node history|11:id:?B16|12:kind:?K|13:name:?T|14:parent:?B16|15:position:?U|16:special:?T|17:values:?L@node field|18:value:?@value|19:more:O|20:next:?U", ReplyMaker.ONE, 127);
    static final Request<Records.Replies.InspectNode> Q_INSPECT_NODE = new Request<>(208L, "inspect-node", Page.After, "fields,history,values", "after,limit", Q_INSPECT_NODE_REPLY, false, "1:token:?R|2:space:?R|3:node:?R|4:path:?LS|5:value_bytes:?U|6:items:?U|7:after:?U|8:limit:?U", ArgsMaker.ONE, 157);
    static final Desc<Records.Replies.DebugTree> Q_DEBUG_TREE_REPLY = new Desc<>("debug-tree reply", "2:deleted:?U|3:epoch:?B16|4:heads:B16|5:items:?L@tree item|6:mounted:O|7:pending:?O|8:settle:?U|9:state:?B8|10:stuck:?L@stuck item|11:unshown:?L@unshown node|12:more:O|13:next:?U", ReplyMaker.ONE, 128);
    static final Request<Records.Replies.DebugTree> Q_DEBUG_TREE = new Request<>(209L, "debug-tree", Page.After, "items,stuck,unshown", "after,limit", Q_DEBUG_TREE_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 158);
    static final Desc<Records.Replies.Speedtest> Q_SPEEDTEST_REPLY = new Desc<>("speedtest reply", "2:device:T|3:ms:U|4:receive:U|5:received_bytes:U|6:rtt_median_us:U|7:rtt_min_us:U|8:send:U|9:sent_bytes:U", ReplyMaker.ONE, 129);
    static final Request<Records.Replies.Speedtest> Q_SPEEDTEST = new Request<>(210L, "speedtest", Page.Whole, "", "", Q_SPEEDTEST_REPLY, false, "1:device:?R", ArgsMaker.ONE, 159);
    static final Desc<Records.Replies.AppQuestions> Q_APP_QUESTIONS_REPLY = new Desc<>("app-questions reply", "2:questions:L@app question|3:more:O|4:next:?U", ReplyMaker.ONE, 130);
    static final Request<Records.Replies.AppQuestions> Q_APP_QUESTIONS = new Request<>(220L, "app-questions", Page.After, "questions", "after,limit", Q_APP_QUESTIONS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 160);
    static final Request<Done> Q_APP_ANSWER = new Request<>(221L, "app-answer", Page.Whole, "", "", WireKt.DONE, false, "1:id:?U|2:yes:?O|3:people:?LR|4:role:?T|5:space:?R|6:spaces:?LR|7:admins:?LR|8:anyway:?O|9:copy:?O", ArgsMaker.ONE, 161);
    static final Desc<Records.Replies.Approvals> Q_APPROVALS_REPLY = new Desc<>("approvals reply", "2:approvals:L@approval|3:more:O|4:next:?U|5:refused:?L@refused program", ReplyMaker.ONE, 131);
    static final Request<Records.Replies.Approvals> Q_APPROVALS = new Request<>(222L, "approvals", Page.After, "approvals,refused", "after,limit", Q_APPROVALS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 162);
    static final Request<Done> Q_APPROVAL_REVOKE = new Request<>(223L, "approval-revoke", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R", ArgsMaker.ONE, 163);
    static final Desc<Records.Replies.AppOffers> Q_APP_OFFERS_REPLY = new Desc<>("app-offers reply", "2:offers:L@app offer|3:more:O|4:next:?U", ReplyMaker.ONE, 132);
    static final Request<Records.Replies.AppOffers> Q_APP_OFFERS = new Request<>(224L, "app-offers", Page.After, "offers", "after,limit", Q_APP_OFFERS_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 164);
    static final Desc<Records.Replies.AppJoin> Q_APP_JOIN_REPLY = new Desc<>("app-join reply", "2:space:B32|3:name:T|4:shared:?O|5:waiting:?O", ReplyMaker.ONE, 133);
    static final Request<Records.Replies.AppJoin> Q_APP_JOIN = new Request<>(225L, "app-join", Page.Whole, "", "", Q_APP_JOIN_REPLY, false, "1:space:?R|2:reach:?O", ArgsMaker.ONE, 165);
    static final Desc<Records.Replies.Wake> Q_WAKE_REPLY = new Desc<>("wake reply", "2:checking:U", ReplyMaker.ONE, 134);
    static final Request<Records.Replies.Wake> Q_WAKE = new Request<>(226L, "wake", Page.Whole, "", "", Q_WAKE_REPLY, false, "", ArgsMaker.ONE, 166);
    static final Desc<Records.Replies.Deleted> Q_DELETED_REPLY = new Desc<>("deleted reply", "2:files:L@deleted file|3:path:T|4:more:O|5:next:?U", ReplyMaker.ONE, 135);
    static final Request<Records.Replies.Deleted> Q_DELETED = new Request<>(227L, "deleted", Page.After, "files", "after,limit", Q_DELETED_REPLY, false, "1:path:?T|2:after:?U|3:limit:?U|4:hidden:?O", ArgsMaker.ONE, 167);
    static final Desc<Records.Replies.Undelete> Q_UNDELETE_REPLY = new Desc<>("undelete reply", "2:id:B16|3:path:T", ReplyMaker.ONE, 136);
    static final Request<Records.Replies.Undelete> Q_UNDELETE = new Request<>(228L, "undelete", Page.Whole, "", "", Q_UNDELETE_REPLY, false, "1:path:?T|2:id:?R", ArgsMaker.ONE, 168);
    static final Desc<Records.Replies.JournalReplace> Q_JOURNAL_REPLACE_REPLY = new Desc<>("journal-replace reply", "2:journal:B32", ReplyMaker.ONE, 137);
    static final Request<Records.Replies.JournalReplace> Q_JOURNAL_REPLACE = new Request<>(229L, "journal-replace", Page.Whole, "", "", Q_JOURNAL_REPLACE_REPLY, false, "", ArgsMaker.ONE, 169);
    static final Request<Done> Q_APP_DECLINE = new Request<>(230L, "app-decline", Page.Whole, "", "", WireKt.DONE, false, "1:space:?R", ArgsMaker.ONE, 170);
    static final Request<Done> Q_GROUP_NOT_ADDED_SEEN = new Request<>(231L, "group-not-added-seen", Page.Whole, "", "", WireKt.DONE, false, "1:group:?R", ArgsMaker.ONE, 171);
    static final Desc<Records.Replies.AppTaken> Q_APP_TAKEN_REPLY = new Desc<>("app-taken reply", "2:taken:L@app taken|3:more:O|4:next:?U", ReplyMaker.ONE, 138);
    static final Request<Records.Replies.AppTaken> Q_APP_TAKEN = new Request<>(232L, "app-taken", Page.After, "taken", "after,limit", Q_APP_TAKEN_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 172);
    static final Request<Done> Q_APP_TAKEN_REVOKE = new Request<>(233L, "app-taken-revoke", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R", ArgsMaker.ONE, 173);
    static final Desc<Records.Replies.AppLeave> Q_APP_LEAVE_REPLY = new Desc<>("app-leave reply", "2:admins:LT", ReplyMaker.ONE, 139);
    static final Request<Records.Replies.AppLeave> Q_APP_LEAVE = new Request<>(234L, "app-leave", Page.Whole, "", "", Q_APP_LEAVE_REPLY, false, "1:space:?R|2:admins:?LR|3:anyway:?O", ArgsMaker.ONE, 174);
    static final Request<Done> Q_APP_TAKE_ON = new Request<>(235L, "app-take-on", Page.Whole, "", "", WireKt.DONE, false, "1:space:?R|2:yes:?O", ArgsMaker.ONE, 175);
    static final Desc<Records.Replies.AppMembers> Q_APP_MEMBERS_REPLY = new Desc<>("app-members reply", "2:space:B32|3:members:L@member|4:name:T|5:more:O|6:next:?U|7:leaving:@leaving", ReplyMaker.ONE, 140);
    static final Request<Records.Replies.AppMembers> Q_APP_MEMBERS = new Request<>(236L, "app-members", Page.After, "members", "after,limit", Q_APP_MEMBERS_REPLY, false, "1:space:?R|2:after:?U|3:limit:?U", ArgsMaker.ONE, 176);
    static final Desc<Records.Replies.HelpBack> Q_HELP_BACK_REPLY = new Desc<>("help-back reply", "2:code:T|3:id:B16|4:name:T|5:through:?T", ReplyMaker.ONE, 141);
    static final Request<Records.Replies.HelpBack> Q_HELP_BACK = new Request<>(237L, "help-back", Page.Whole, "", "", Q_HELP_BACK_REPLY, false, "1:who:?R|2:at:?T", ArgsMaker.ONE, 177);
    static final Desc<Records.Replies.RestoreWithHelp> Q_RESTORE_WITH_HELP_REPLY = new Desc<>("restore-with-help reply", "2:account:O|3:from:?T|4:others:U|5:started:O|6:name:?T|7:reached:O|8:why:?T", ReplyMaker.ONE, 142);
    static final Request<Records.Replies.RestoreWithHelp> Q_RESTORE_WITH_HELP = new Request<>(238L, "restore-with-help", Page.Whole, "", "", Q_RESTORE_WITH_HELP_REPLY, false, "1:words:?T|2:code:?T|3:all_gone:?O|4:name:?T", ArgsMaker.ONE, 178);
    static final Request<Done> Q_APPROVAL_SET = new Request<>(239L, "approval-set", Page.Whole, "", "", WireKt.DONE, false, "1:id:?R|2:all:?O|3:spaces:?LR", ArgsMaker.ONE, 179);
    static final Desc<Records.Replies.CopyKeep> Q_COPY_KEEP_REPLY = new Desc<>("copy-keep reply", "2:space:B32|3:name:T|4:already:?O|5:node:?B16", ReplyMaker.ONE, 143);
    static final Request<Records.Replies.CopyKeep> Q_COPY_KEEP = new Request<>(240L, "copy-keep", Page.Whole, "", "", Q_COPY_KEEP_REPLY, false, "1:space:?R|2:message:?R|3:into:?R|4:new:?O", ArgsMaker.ONE, 180);
    static final Desc<Records.Replies.DeletedSpaces> Q_DELETED_SPACES_REPLY = new Desc<>("deleted-spaces reply", "2:spaces:L@deleted space|3:more:O|4:next:?U", ReplyMaker.ONE, 144);
    static final Request<Records.Replies.DeletedSpaces> Q_DELETED_SPACES = new Request<>(241L, "deleted-spaces", Page.After, "spaces", "after,limit", Q_DELETED_SPACES_REPLY, false, "1:after:?U|2:limit:?U", ArgsMaker.ONE, 181);
    static final Desc<Records.Replies.SpaceBringBack> Q_SPACE_BRING_BACK_REPLY = new Desc<>("space-bring-back reply", "2:space:B32|3:name:T", ReplyMaker.ONE, 145);
    static final Request<Records.Replies.SpaceBringBack> Q_SPACE_BRING_BACK = new Request<>(242L, "space-bring-back", Page.Whole, "", "", Q_SPACE_BRING_BACK_REPLY, false, "1:space:?R", ArgsMaker.ONE, 182);
    static final Desc<Records.Replies.SpaceErase> Q_SPACE_ERASE_REPLY = new Desc<>("space-erase reply", "2:host_days:?U", ReplyMaker.ONE, 146);
    static final Request<Records.Replies.SpaceErase> Q_SPACE_ERASE = new Request<>(243L, "space-erase", Page.Whole, "", "", Q_SPACE_ERASE_REPLY, false, "1:space:?R|2:words:?T", ArgsMaker.ONE, 183);
    static final Desc<Records.Replies.AppRename> Q_APP_RENAME_REPLY = new Desc<>("app-rename reply", "2:space:B32|3:name:T", ReplyMaker.ONE, 147);
    static final Request<Records.Replies.AppRename> Q_APP_RENAME = new Request<>(244L, "app-rename", Page.Whole, "", "", Q_APP_RENAME_REPLY, false, "1:space:?R|2:name:?T", ArgsMaker.ONE, 184);
    static final Desc<Records.Replies.MyPicture> Q_MY_PICTURE_REPLY = new Desc<>("my-picture reply", "2:picture:?T", ReplyMaker.ONE, 148);
    static final Request<Records.Replies.MyPicture> Q_MY_PICTURE = new Request<>(245L, "my-picture", Page.Whole, "", "", Q_MY_PICTURE_REPLY, false, "1:picture:?T", ArgsMaker.ONE, 185);
    static final Request<Done> Q_APP_WINDOW = new Request<>(246L, "app-window", Page.Whole, "", "", WireKt.DONE, true, "", ArgsMaker.ONE, 186);
    static final Desc<Records.Replies.AppCheck> Q_APP_CHECK_REPLY = new Desc<>("app-check reply", "2:application:B32|3:title:T|4:sentence:T", ReplyMaker.ONE, 149);
    static final Request<Records.Replies.AppCheck> Q_APP_CHECK = new Request<>(247L, "app-check", Page.Whole, "", "", Q_APP_CHECK_REPLY, false, "1:document:?B|2:look:?B", ArgsMaker.ONE, 187);
    static final MessageDesc<Records.CallMedia.Audio> F_AUDIO = new MessageDesc<>(1L, "audio", "1:audio:B|3:from:?B8", MessageMaker.ONE, 0);
    static final MessageDesc<Records.CallMedia.Frame> F_FRAME = new MessageDesc<>(2L, "frame", "1:frame:B|2:format:B32|3:from:?B8|4:size:?U", MessageMaker.ONE, 1);
    static final MessageDesc<Records.CallMedia.Viewport> F_VIEWPORT = new MessageDesc<>(3L, "viewport", "1:width:U|2:height:U|3:from:?B8", MessageMaker.ONE, 2);
    static final MessageDesc<Records.CallMedia.Level> F_LEVEL = new MessageDesc<>(4L, "level", "1:level:U|3:from:?B8", MessageMaker.ONE, 3);
    static final MessageDesc<Records.CallMedia.Asked> F_ASKED = new MessageDesc<>(5L, "asked", "1:small:O|2:large:O", MessageMaker.ONE, 4);
    static final MessageDesc<Records.CallMedia.Key> F_KEY = new MessageDesc<>(6L, "key", "3:from:?B8|4:size:U", MessageMaker.ONE, 5);
    static final MessageDesc<Records.CallMedia.Camera> F_CAMERA = new MessageDesc<>(7L, "camera", "1:camera:O", MessageMaker.ONE, 6);
    static final MessageDesc<Records.Watch.Changed> E_CHANGED = new MessageDesc<>(1L, "changed", "1:seq:U", MessageMaker.ONE, 7);
    static final MessageDesc<Records.Watch.Reached> E_REACHED = new MessageDesc<>(2L, "reached", "1:identity:B8|2:name:T|3:own:?O|4:suggested:?T|5:same_name:?L@same name", MessageMaker.ONE, 8);
    static final MessageDesc<Records.Watch.NewContact> E_NEW_CONTACT = new MessageDesc<>(3L, "new contact", "1:identity:B8|2:name:T|3:suggested:?T|4:meant_for:?T|5:own:?O|6:same_name:?L@same name", MessageMaker.ONE, 9);
    static final MessageDesc<Records.Watch.Renamed> E_RENAMED = new MessageDesc<>(4L, "renamed", "1:identity:B8|2:name:T|3:same_name:?L@same name", MessageMaker.ONE, 10);
    static final MessageDesc<Records.Watch.InvitationRefused> E_INVITATION_REFUSED = new MessageDesc<>(5L, "invitation refused", "1:identity:B8|2:text:T", MessageMaker.ONE, 11);
    static final MessageDesc<Records.Watch.SpaceKeyRefused> E_SPACE_KEY_REFUSED = new MessageDesc<>(6L, "space key refused", "1:identity:B8|2:name:T|3:device:B32|4:suite:U", MessageMaker.ONE, 12);
    static final MessageDesc<Records.Watch.MovedAtOnce> E_MOVED_AT_ONCE = new MessageDesc<>(7L, "moved at once", "1:identity:B8|2:name:T", MessageMaker.ONE, 13);
    static final MessageDesc<Records.Watch.Invited> E_INVITED = new MessageDesc<>(8L, "invited", "1:identity:B8|2:name:T|3:space:B32|4:space_name:T|5:id:B16", MessageMaker.ONE, 14);
    static final MessageDesc<Records.BridgeSays.Control> BS_CONTROL = new MessageDesc<>(1L, "control", "1:version:U", MessageMaker.ONE, 15);
    static final MessageDesc<Records.BridgeSays.Channel> BS_CHANNEL = new MessageDesc<>(2L, "channel", "1:id:U", MessageMaker.ONE, 16);
    static final MessageDesc<Records.BridgeSays.Incoming> BS_INCOMING = new MessageDesc<>(3L, "incoming", "1:addr:B6|2:random:O", MessageMaker.ONE, 17);
    static final MessageDesc<Records.BridgeSays.State> BS_STATE = new MessageDesc<>(4L, "state", "1:extended:O|2:why_not:?T", MessageMaker.ONE, 18);
    static final MessageDesc<Records.BridgeSays.Listening> BS_LISTENING = new MessageDesc<>(5L, "listening", "1:psm:U", MessageMaker.ONE, 19);
    static final MessageDesc<Records.BridgeSays.ListenFailed> BS_LISTEN_FAILED = new MessageDesc<>(6L, "listen-failed", "1:why:T", MessageMaker.ONE, 20);
    static final MessageDesc<Records.BridgeSays.Seen> BS_SEEN = new MessageDesc<>(7L, "seen", "1:addr:B6|2:data:B|3:random:O", MessageMaker.ONE, 21);
    static final MessageDesc<Records.BridgeSays.ConnectFailed> BS_CONNECT_FAILED = new MessageDesc<>(8L, "connect-failed", "1:id:U|2:why:T", MessageMaker.ONE, 22);
    static final MessageDesc<Records.BridgeSays.AdvertiseFailed> BS_ADVERTISE_FAILED = new MessageDesc<>(9L, "advertise-failed", "1:why:T", MessageMaker.ONE, 23);
    static final MessageDesc<Records.BridgeSays.ScanFailed> BS_SCAN_FAILED = new MessageDesc<>(10L, "scan-failed", "1:why:T", MessageMaker.ONE, 24);
    static final MessageDesc<Records.BridgeAsks.Accepted> BA_ACCEPTED = new MessageDesc<>(33L, "accepted", "1:version:U", MessageMaker.ONE, 25);
    static final MessageDesc<Records.BridgeAsks.Refused> BA_REFUSED = new MessageDesc<>(34L, "refused", "1:version:U|2:why:T", MessageMaker.ONE, 26);
    static final MessageDesc<Records.BridgeAsks.Listen> BA_LISTEN = new MessageDesc<>(35L, "listen", "", MessageMaker.ONE, 27);
    static final MessageDesc<Records.BridgeAsks.Unlisten> BA_UNLISTEN = new MessageDesc<>(36L, "unlisten", "", MessageMaker.ONE, 28);
    static final MessageDesc<Records.BridgeAsks.Advertise> BA_ADVERTISE = new MessageDesc<>(37L, "advertise", "1:data:B", MessageMaker.ONE, 29);
    static final MessageDesc<Records.BridgeAsks.Unadvertise> BA_UNADVERTISE = new MessageDesc<>(38L, "unadvertise", "", MessageMaker.ONE, 30);
    static final MessageDesc<Records.BridgeAsks.Scan> BA_SCAN = new MessageDesc<>(39L, "scan", "", MessageMaker.ONE, 31);
    static final MessageDesc<Records.BridgeAsks.Unscan> BA_UNSCAN = new MessageDesc<>(40L, "unscan", "", MessageMaker.ONE, 32);
    static final MessageDesc<Records.BridgeAsks.Connect> BA_CONNECT = new MessageDesc<>(41L, "connect", "1:addr:B6|2:id:U|3:psm:U|4:random:O", MessageMaker.ONE, 33);
    static final Desc<Records.Program.Store> P_STORE = new Desc<>("--store", "2:holds:@data held|3:refusal:?T|4:store:T|5:written_by:?T", ReplyMaker.ONE, 150);
    static final Desc<Records.Program.Clear> P_CLEAR = new Desc<>("--clear", "", ReplyMaker.ONE, 151);

    private static final HashMap<String, Desc<?>> RECORDS = new HashMap<>();

    static {
        RECORDS.put("app offer", R_APP_OFFER);
        RECORDS.put("app question", R_APP_QUESTION);
        RECORDS.put("app space", R_APP_SPACE);
        RECORDS.put("app taken", R_APP_TAKEN);
        RECORDS.put("approval", R_APPROVAL);
        RECORDS.put("asked application", R_ASKED_APPLICATION);
        RECORDS.put("attached log", R_ATTACHED_LOG);
        RECORDS.put("attachment", R_ATTACHMENT);
        RECORDS.put("basic field", R_BASIC_FIELD);
        RECORDS.put("basic node", R_BASIC_NODE);
        RECORDS.put("bluetooth", R_BLUETOOTH);
        RECORDS.put("call", R_CALL);
        RECORDS.put("call ended", R_CALL_ENDED);
        RECORDS.put("carried work", R_CARRIED_WORK);
        RECORDS.put("claim", R_CLAIM);
        RECORDS.put("conditions", R_CONDITIONS);
        RECORDS.put("conflict", R_CONFLICT);
        RECORDS.put("contact", R_CONTACT);
        RECORDS.put("contact reach", R_CONTACT_REACH);
        RECORDS.put("contact's device", R_CONTACT_S_DEVICE);
        RECORDS.put("conversation", R_CONVERSATION);
        RECORDS.put("conversation part", R_CONVERSATION_PART);
        RECORDS.put("copies", R_COPIES);
        RECORDS.put("copy asked", R_COPY_ASKED);
        RECORDS.put("data held", R_DATA_HELD);
        RECORDS.put("deleted file", R_DELETED_FILE);
        RECORDS.put("deleted space", R_DELETED_SPACE);
        RECORDS.put("device", R_DEVICE);
        RECORDS.put("encryption key", R_ENCRYPTION_KEY);
        RECORDS.put("endpoint", R_ENDPOINT);
        RECORDS.put("entry", R_ENTRY);
        RECORDS.put("epoch", R_EPOCH);
        RECORDS.put("fetch", R_FETCH);
        RECORDS.put("file", R_FILE);
        RECORDS.put("frames", R_FRAMES);
        RECORDS.put("frozen member", R_FROZEN_MEMBER);
        RECORDS.put("group", R_GROUP);
        RECORDS.put("group change", R_GROUP_CHANGE);
        RECORDS.put("group reach", R_GROUP_REACH);
        RECORDS.put("group shown", R_GROUP_SHOWN);
        RECORDS.put("guarded", R_GUARDED);
        RECORDS.put("guardian change", R_GUARDIAN_CHANGE);
        RECORDS.put("holder", R_HOLDER);
        RECORDS.put("host", R_HOST);
        RECORDS.put("hostable", R_HOSTABLE);
        RECORDS.put("hosting", R_HOSTING);
        RECORDS.put("identity", R_IDENTITY);
        RECORDS.put("identity entry", R_IDENTITY_ENTRY);
        RECORDS.put("inspection", R_INSPECTION);
        RECORDS.put("introduction", R_INTRODUCTION);
        RECORDS.put("introduction request", R_INTRODUCTION_REQUEST);
        RECORDS.put("invitation", R_INVITATION);
        RECORDS.put("keeper", R_KEEPER);
        RECORDS.put("kept change", R_KEPT_CHANGE);
        RECORDS.put("kept member", R_KEPT_MEMBER);
        RECORDS.put("kept member seen", R_KEPT_MEMBER_SEEN);
        RECORDS.put("key", R_KEY);
        RECORDS.put("kind count", R_KIND_COUNT);
        RECORDS.put("known path", R_KNOWN_PATH);
        RECORDS.put("last message", R_LAST_MESSAGE);
        RECORDS.put("leaving", R_LEAVING);
        RECORDS.put("link key", R_LINK_KEY);
        RECORDS.put("locked out", R_LOCKED_OUT);
        RECORDS.put("locked out notice", R_LOCKED_OUT_NOTICE);
        RECORDS.put("lost device", R_LOST_DEVICE);
        RECORDS.put("member", R_MEMBER);
        RECORDS.put("members added", R_MEMBERS_ADDED);
        RECORDS.put("message", R_MESSAGE);
        RECORDS.put("message copy", R_MESSAGE_COPY);
        RECORDS.put("met", R_MET);
        RECORDS.put("nearby", R_NEARBY);
        RECORDS.put("network", R_NETWORK);
        RECORDS.put("no longer needed", R_NO_LONGER_NEEDED);
        RECORDS.put("node", R_NODE);
        RECORDS.put("node field", R_NODE_FIELD);
        RECORDS.put("node history", R_NODE_HISTORY);
        RECORDS.put("node value", R_NODE_VALUE);
        RECORDS.put("offer", R_OFFER);
        RECORDS.put("old versions", R_OLD_VERSIONS);
        RECORDS.put("only here", R_ONLY_HERE);
        RECORDS.put("op", R_OP);
        RECORDS.put("other log", R_OTHER_LOG);
        RECORDS.put("pair again", R_PAIR_AGAIN);
        RECORDS.put("pairing", R_PAIRING);
        RECORDS.put("past name", R_PAST_NAME);
        RECORDS.put("peer", R_PEER);
        RECORDS.put("place", R_PLACE);
        RECORDS.put("policy", R_POLICY);
        RECORDS.put("progress", R_PROGRESS);
        RECORDS.put("reach node", R_REACH_NODE);
        RECORDS.put("reach seen", R_REACH_SEEN);
        RECORDS.put("reaction", R_REACTION);
        RECORDS.put("recovery", R_RECOVERY);
        RECORDS.put("redial", R_REDIAL);
        RECORDS.put("refused program", R_REFUSED_PROGRAM);
        RECORDS.put("rejoin", R_REJOIN);
        RECORDS.put("relayed for", R_RELAYED_FOR);
        RECORDS.put("review", R_REVIEW);
        RECORDS.put("role change", R_ROLE_CHANGE);
        RECORDS.put("root", R_ROOT);
        RECORDS.put("router", R_ROUTER);
        RECORDS.put("same name", R_SAME_NAME);
        RECORDS.put("secrets", R_SECRETS);
        RECORDS.put("seen in", R_SEEN_IN);
        RECORDS.put("set aside", R_SET_ASIDE);
        RECORDS.put("shape", R_SHAPE);
        RECORDS.put("signature", R_SIGNATURE);
        RECORDS.put("someone", R_SOMEONE);
        RECORDS.put("space", R_SPACE);
        RECORDS.put("space held", R_SPACE_HELD);
        RECORDS.put("space invitation", R_SPACE_INVITATION);
        RECORDS.put("space member", R_SPACE_MEMBER);
        RECORDS.put("space usage", R_SPACE_USAGE);
        RECORDS.put("sparing", R_SPARING);
        RECORDS.put("started by", R_STARTED_BY);
        RECORDS.put("stats", R_STATS);
        RECORDS.put("step", R_STEP);
        RECORDS.put("store", R_STORE);
        RECORDS.put("storing", R_STORING);
        RECORDS.put("storing device", R_STORING_DEVICE);
        RECORDS.put("stuck item", R_STUCK_ITEM);
        RECORDS.put("succession", R_SUCCESSION);
        RECORDS.put("tally", R_TALLY);
        RECORDS.put("this device", R_THIS_DEVICE);
        RECORDS.put("tree item", R_TREE_ITEM);
        RECORDS.put("unreadable", R_UNREADABLE);
        RECORDS.put("unshown node", R_UNSHOWN_NODE);
        RECORDS.put("value", R_VALUE);
        RECORDS.put("value field", R_VALUE_FIELD);
        RECORDS.put("version", R_VERSION);
        RECORDS.put("voice", R_VOICE);
        RECORDS.put("weighed op", R_WEIGHED_OP);
        RECORDS.put("weight", R_WEIGHT);
    }

    /** The record of this name in the tables, for the fields that hold one. */
    static @NotNull Desc<?> named(@NotNull String name) {
        Desc<?> d = RECORDS.get(name);
        if (d == null) throw new IllegalStateException("no record " + name);
        return d;
    }
}

@SuppressWarnings("unchecked")
final class RecordMaker extends Maker {
    static final RecordMaker ONE = new RecordMaker();

    @Override
    public @NotNull Typed make(int id, @NotNull Object[] v) {
        switch (id) {
            case 0: return new Records.AppOffer((String) v[0], (String) v[1], (String) v[2], (String) v[3], (byte[]) v[4], (String) v[5]);
            case 1: return new Records.AppQuestion((String) v[0], (Long) v[1], (String) v[2], (String) v[3], (String) v[4], (String) v[5], (List<Records.AppSpace>) v[6], (String) v[7], (String) v[8], (String) v[9], (List<String>) v[10], (byte[]) v[11], (List<Records.BasicField>) v[12], (List<Records.AskedApplication>) v[13], (Boolean) v[14], (Records.Leaving) v[15], (List<Records.Someone>) v[16], (List<Records.RelayedFor>) v[17], (Records.CopyAsked) v[18]);
            case 2: return new Records.AppSpace((String) v[0], (byte[]) v[1], (Boolean) v[2], (Boolean) v[3]);
            case 3: return new Records.AppTaken((byte[]) v[0], (byte[]) v[1], (String) v[2], (String) v[3], (Boolean) v[4], (List<String>) v[5], (Boolean) v[6], (String) v[7], (Boolean) v[8]);
            case 4: return new Records.Approval((Boolean) v[0], (String) v[1], (String) v[2], (byte[]) v[3], (String) v[4], (String) v[5], (Boolean) v[6], (Boolean) v[7], (byte[]) v[8], (byte[]) v[9], (String) v[10], (Boolean) v[11], (List<Records.AppSpace>) v[12], (byte[]) v[13]);
            case 5: return new Records.AskedApplication((byte[]) v[0], (String) v[1], (String) v[2], (List<Records.AppSpace>) v[3]);
            case 6: return new Records.AttachedLog((Long) v[0], (Long) v[1], (byte[]) v[2]);
            case 7: return new Records.Attachment((String) v[0], (Long) v[1], (String) v[2]);
            case 8: return new Records.BasicField((Long) v[0], (byte[]) v[1]);
            case 9: return new Records.BasicNode((byte[]) v[0], (byte[]) v[1], (byte[]) v[2], (Boolean) v[3], (List<Records.BasicField>) v[4]);
            case 10: return new Records.Bluetooth((Boolean) v[0], (Long) v[1], (String) v[2], (String) v[3], (Boolean) v[4], (Long) v[5], (String) v[6], (Long) v[7], (Long) v[8], (String) v[9], (Long) v[10], (Boolean) v[11]);
            case 11: return new Records.Call((Records.Frames) v[0], (byte[]) v[1], (byte[]) v[2], (Long) v[3], (String) v[4], (List<byte[]>) v[5], (Long) v[6], (String) v[7], (Long) v[8], (String) v[9], (List<byte[]>) v[10], (byte[]) v[11], (List<Records.Voice>) v[12], (List<byte[]>) v[13], (Boolean) v[14], (Records.Member) v[15], (List<Records.Member>) v[16], (Boolean) v[17], (Records.GroupReach) v[18], (Boolean) v[19]);
            case 12: return new Records.CallEnded((byte[]) v[0], (String) v[1], (byte[]) v[2], (String) v[3], (byte[]) v[4], (Long) v[5]);
            case 13: return new Records.CarriedWork((byte[]) v[0], (String) v[1], (List<byte[]>) v[2], (Long) v[3]);
            case 14: return new Records.Claim((String) v[0], (byte[]) v[1], (String) v[2]);
            case 15: return new Records.Conditions((Boolean) v[0], (Boolean) v[1], (Boolean) v[2]);
            case 16: return new Records.Conflict((List<String>) v[0], (Boolean) v[1], (String) v[2], (List<Records.Version>) v[3]);
            case 17: return new Records.Contact((String) v[0], (Boolean) v[1], (byte[]) v[2], (Boolean) v[3], (Records.Met) v[4], (String) v[5], (Boolean) v[6], (Boolean) v[7], (String) v[8], (String) v[9], (Boolean) v[10], (Boolean) v[11], (String) v[12], (Boolean) v[13], (Long) v[14], (Boolean) v[15], (Long) v[16], (String) v[17], (String) v[18], (List<Records.SameName>) v[19], (String) v[20], (Boolean) v[21], (Boolean) v[22], (Boolean) v[23], (List<Records.SeenIn>) v[24], (List<Records.Met>) v[25], (List<Records.PastName>) v[26], (Boolean) v[27], (Long) v[28], (Boolean) v[29], (String) v[30], (Boolean) v[31], (Long) v[32], (Boolean) v[33], (Boolean) v[34]);
            case 18: return new Records.ContactReach((List<String>) v[0], (Boolean) v[1], (Boolean) v[2], (Boolean) v[3]);
            case 19: return new Records.ContactsDevice((String) v[0], (Long) v[1], (Long) v[2], (String) v[3], (Long) v[4], (Boolean) v[5], (byte[]) v[6], (Boolean) v[7], (Long) v[8], (String) v[9], (Long) v[10], (Long) v[11], (String) v[12], (Long) v[13], (String) v[14], (String) v[15], (Records.Unreadable) v[16], (Long) v[17], (Records.KnownPath) v[18], (Boolean) v[19]);
            case 20: return new Records.Conversation((Boolean) v[0], (byte[]) v[1], (Boolean) v[2], (Records.LastMessage) v[3], (String) v[4], (Boolean) v[5], (Boolean) v[6], (String) v[7], (Records.ContactReach) v[8], (Boolean) v[9], (String) v[10], (Boolean) v[11], (Long) v[12], (String) v[13], (Boolean) v[14], (Boolean) v[15], (Long) v[16]);
            case 21: return new Records.ConversationPart((byte[]) v[0], (Long) v[1], (byte[]) v[2], (Long) v[3]);
            case 22: return new Records.Copies((Long) v[0], (Long) v[1], (Long) v[2], (List<Records.Holder>) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7], (Long) v[8], (Records.Tally) v[9], (List<Records.Keeper>) v[10]);
            case 23: return new Records.CopyAsked((String) v[0], (String) v[1], (Boolean) v[2], (Long) v[3], (Long) v[4]);
            case 24: return new Records.DataHeld((Long) v[0], (Boolean) v[1], (Long) v[2], (Long) v[3], (Long) v[4], (Boolean) v[5], (Long) v[6], (Long) v[7], (Long) v[8], (Long) v[9], (Long) v[10]);
            case 25: return new Records.DeletedFile((String) v[0], (Boolean) v[1], (byte[]) v[2], (Boolean) v[3], (String) v[4], (Long) v[5], (Long) v[6]);
            case 26: return new Records.DeletedSpace((byte[]) v[0], (String) v[1], (String) v[2], (Long) v[3], (Boolean) v[4], (String) v[5], (List<String>) v[6]);
            case 27: return new Records.Device((String) v[0], (String) v[1], (Records.Fetch) v[2], (byte[]) v[3], (String) v[4], (Boolean) v[5], (String) v[6], (Boolean) v[7], (String) v[8], (Records.Unreadable) v[9], (Long) v[10], (Long) v[11], (Boolean) v[12]);
            case 28: return new Records.EncryptionKey((byte[]) v[0], (Long) v[1], (byte[]) v[2]);
            case 29: return new Records.Endpoint((String) v[0], (Boolean) v[1], (Boolean) v[2], (String) v[3]);
            case 30: return new Records.Entry((Boolean) v[0], (byte[]) v[1], (Boolean) v[2], (Long) v[3], (byte[]) v[4], (byte[]) v[5], (Boolean) v[6], (Boolean) v[7], (List<byte[]>) v[8], (Long) v[9], (byte[]) v[10], (byte[]) v[11], (Boolean) v[12], (Long) v[13], (Boolean) v[14], (Boolean) v[15], (Records.Weight) v[16], (Long) v[17]);
            case 31: return new Records.Epoch((Long) v[0], (Boolean) v[1], (byte[]) v[2], (Records.StartedBy) v[3]);
            case 32: return new Records.Fetch((Long) v[0], (Long) v[1], (Long) v[2], (Long) v[3]);
            case 33: return new Records.File((String) v[0], (Boolean) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (Long) v[5], (Long) v[6], (Long) v[7], (byte[]) v[8], (byte[]) v[9], (Boolean) v[10]);
            case 34: return new Records.Frames((Long) v[0], (Long) v[1]);
            case 35: return new Records.FrozenMember((List<String>) v[0], (byte[]) v[1], (String) v[2], (Boolean) v[3]);
            case 36: return new Records.Group((Boolean) v[0], (List<byte[]>) v[1], (List<Records.GroupChange>) v[2], (String) v[3], (byte[]) v[4], (Long) v[5], (Boolean) v[6], (Records.LastMessage) v[7], (Long) v[8], (Records.GroupChange) v[9], (String) v[10], (Long) v[11], (Records.GroupReach) v[12], (String) v[13], (Long) v[14], (byte[]) v[15], (List<byte[]>) v[16], (List<Records.GroupChange>) v[17], (Boolean) v[18], (Records.CallEnded) v[19], (List<Records.FrozenMember>) v[20], (Long) v[21], (Boolean) v[22], (String) v[23], (Long) v[24], (Boolean) v[25], (Long) v[26], (Long) v[27], (List<String>) v[28], (List<byte[]>) v[29], (String) v[30], (List<String>) v[31], (List<byte[]>) v[32], (Long) v[33]);
            case 37: return new Records.GroupChange((Long) v[0], (String) v[1], (byte[]) v[2], (List<Records.RoleChange>) v[3], (Long) v[4], (List<String>) v[5], (String) v[6], (byte[]) v[7], (Boolean) v[8], (Boolean) v[9], (byte[]) v[10], (Boolean) v[11], (String) v[12], (String) v[13]);
            case 38: return new Records.GroupReach((List<String>) v[0], (Boolean) v[1], (Boolean) v[2], (Boolean) v[3], (Boolean) v[4], (Boolean) v[5], (List<String>) v[6], (List<String>) v[7]);
            case 39: return new Records.GroupShown((byte[]) v[0], (String) v[1], (List<String>) v[2]);
            case 40: return new Records.Guarded((Boolean) v[0], (List<Records.GuardianChange>) v[1], (Long) v[2], (String) v[3], (Long) v[4], (Long) v[5], (byte[]) v[6], (String) v[7], (List<String>) v[8], (byte[]) v[9], (String) v[10], (List<Records.Recovery>) v[11], (Long) v[12], (Long) v[13], (String) v[14], (Long) v[15]);
            case 41: return new Records.GuardianChange((String) v[0], (Long) v[1], (String) v[2], (Long) v[3], (Long) v[4], (Boolean) v[5], (Long) v[6], (String) v[7], (String) v[8], (Long) v[9], (byte[]) v[10], (Boolean) v[11], (List<String>) v[12], (Long) v[13], (Boolean) v[14], (Boolean) v[15], (Long) v[16], (Long) v[17], (String) v[18]);
            case 42: return new Records.Holder((Boolean) v[0], (Boolean) v[1], (byte[]) v[2], (Long) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (String) v[7], (Boolean) v[8], (String) v[9], (String) v[10], (Boolean) v[11]);
            case 43: return new Records.Host((List<String>) v[0], (String) v[1], (byte[]) v[2], (byte[]) v[3]);
            case 44: return new Records.Hostable((String) v[0], (Boolean) v[1], (String) v[2], (List<String>) v[3]);
            case 45: return new Records.Hosting((Boolean) v[0], (List<String>) v[1], (Boolean) v[2], (Long) v[3], (Boolean) v[4], (String) v[5], (Long) v[6], (String) v[7], (Long) v[8], (byte[]) v[9], (List<Records.Hostable>) v[10], (Long) v[11], (byte[]) v[12], (Long) v[13], (Long) v[14], (byte[]) v[15], (Boolean) v[16]);
            case 46: return new Records.Identity((Long) v[0], (Boolean) v[1], (Records.EncryptionKey) v[2], (Long) v[3], (Long) v[4], (Boolean) v[5], (List<byte[]>) v[6], (byte[]) v[7], (List<Records.Key>) v[8], (Long) v[9], (List<byte[]>) v[10]);
            case 47: return new Records.IdentityEntry((Long) v[0], (Long) v[1], (Records.Value) v[2], (byte[]) v[3], (Boolean) v[4], (List<Records.Op>) v[5], (List<byte[]>) v[6], (Long) v[7], (byte[]) v[8], (String) v[9], (Boolean) v[10]);
            case 48: return new Records.Inspection((Boolean) v[0], (Long) v[1]);
            case 49: return new Records.Introduction((String) v[0], (String) v[1], (byte[]) v[2], (String) v[3], (String) v[4], (String) v[5], (String) v[6], (List<Records.SameName>) v[7], (Boolean) v[8], (String) v[9], (Boolean) v[10]);
            case 50: return new Records.IntroductionRequest((String) v[0], (String) v[1], (byte[]) v[2], (String) v[3], (byte[]) v[4], (String) v[5], (Boolean) v[6], (Boolean) v[7], (String) v[8], (List<Records.SameName>) v[9], (Boolean) v[10], (Boolean) v[11]);
            case 51: return new Records.Invitation((Boolean) v[0], (Boolean) v[1], (Boolean) v[2], (byte[]) v[3], (Long) v[4], (String) v[5], (Boolean) v[6], (Long) v[7], (Long) v[8], (String) v[9]);
            case 52: return new Records.Keeper((byte[]) v[0], (String) v[1], (Boolean) v[2], (Boolean) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7], (String) v[8], (byte[]) v[9]);
            case 53: return new Records.KeptChange((Long) v[0], (String) v[1], (Boolean) v[2], (String) v[3], (byte[]) v[4], (String) v[5], (String) v[6], (List<Records.RoleChange>) v[7], (List<String>) v[8], (byte[]) v[9], (String) v[10], (byte[]) v[11]);
            case 54: return new Records.KeptMember((byte[]) v[0], (String) v[1], (byte[]) v[2], (String) v[3], (String) v[4], (Boolean) v[5], (String) v[6], (String) v[7]);
            case 55: return new Records.KeptMemberSeen((byte[]) v[0], (byte[]) v[1]);
            case 56: return new Records.Key((byte[]) v[0], (byte[]) v[1], (Records.LinkKey) v[2], (String) v[3], (String) v[4], (Long) v[5], (Boolean) v[6]);
            case 57: return new Records.KindCount((Long) v[0], (Long) v[1], (Long) v[2], (Kind) v[3], (Long) v[4]);
            case 58: return new Records.KnownPath((String) v[0], (Boolean) v[1], (Long) v[2], (Long) v[3], (Long) v[4], (Long) v[5], (Long) v[6]);
            case 59: return new Records.LastMessage((String) v[0], (Boolean) v[1], (String) v[2], (Long) v[3], (byte[]) v[4]);
            case 60: return new Records.Leaving((Boolean) v[0], (Boolean) v[1], (Long) v[2], (List<String>) v[3]);
            case 61: return new Records.LinkKey((Long) v[0], (byte[]) v[1]);
            case 62: return new Records.LockedOut((byte[]) v[0], (String) v[1], (Long) v[2], (byte[]) v[3]);
            case 63: return new Records.LockedOutNotice((Boolean) v[0], (Boolean) v[1], (byte[]) v[2], (Boolean) v[3], (byte[]) v[4], (Boolean) v[5], (String) v[6], (Boolean) v[7], (Long) v[8], (byte[]) v[9], (String) v[10], (Long) v[11], (byte[]) v[12], (String) v[13], (String) v[14]);
            case 64: return new Records.LostDevice((byte[]) v[0], (String) v[1], (Long) v[2]);
            case 65: return new Records.Member((Boolean) v[0], (byte[]) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (Boolean) v[5], (String) v[6], (String) v[7], (String) v[8], (String) v[9], (Boolean) v[10], (Boolean) v[11], (String) v[12], (Boolean) v[13], (String) v[14], (List<Records.SameName>) v[15], (String) v[16], (String) v[17], (Boolean) v[18], (Boolean) v[19]);
            case 66: return new Records.MembersAdded((List<String>) v[0], (String) v[1], (byte[]) v[2]);
            case 67: return new Records.Message((List<Records.Attachment>) v[0], (Boolean) v[1], (String) v[2], (byte[]) v[3], (Boolean) v[4], (String) v[5], (List<Records.Reaction>) v[6], (Long) v[7], (byte[]) v[8], (String) v[9], (String) v[10], (Long) v[11], (Boolean) v[12], (Boolean) v[13], (Boolean) v[14], (byte[]) v[15], (Boolean) v[16], (Records.MessageCopy) v[17]);
            case 68: return new Records.MessageCopy((String) v[0], (String) v[1], (Boolean) v[2], (Long) v[3], (byte[]) v[4], (Records.AppSpace) v[5], (List<Records.AppSpace>) v[6]);
            case 69: return new Records.Met((String) v[0], (String) v[1], (String) v[2], (String) v[3]);
            case 70: return new Records.Nearby((Boolean) v[0], (Boolean) v[1]);
            case 71: return new Records.Network((Boolean) v[0], (Boolean) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (String) v[5], (Boolean) v[6]);
            case 72: return new Records.NoLongerNeeded((Long) v[0], (byte[]) v[1], (String) v[2], (String) v[3]);
            case 73: return new Records.Node((Long) v[0], (Long) v[1], (Long) v[2], (byte[]) v[3], (byte[]) v[4], (Boolean) v[5], (Boolean) v[6], (List<List<Long>>) v[7], (byte[]) v[8], (Kind) v[9], (String) v[10], (byte[]) v[11], (Long) v[12]);
            case 74: return new Records.NodeField((Boolean) v[0], (Long) v[1], (List<Records.NodeValue>) v[2]);
            case 75: return new Records.NodeHistory((Boolean) v[0], (byte[]) v[1], (Long) v[2], (byte[]) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Boolean) v[7]);
            case 76: return new Records.NodeValue((byte[]) v[0], (Long) v[1], (Records.Value) v[2]);
            case 77: return new Records.Offer((String) v[0], (byte[]) v[1], (Long) v[2], (String) v[3], (Records.GroupReach) v[4], (Boolean) v[5], (Records.CallEnded) v[6], (String) v[7], (byte[]) v[8]);
            case 78: return new Records.OldVersions((Long) v[0], (Long) v[1], (String) v[2], (Records.OnlyHere) v[3], (Boolean) v[4]);
            case 79: return new Records.OnlyHere((Long) v[0], (Long) v[1]);
            case 80: return new Records.Op((Long) v[0], (byte[]) v[1], (Long) v[2], (Kind) v[3], (Records.Value) v[4], (Boolean) v[5]);
            case 81: return new Records.OtherLog((Long) v[0], (Long) v[1], (byte[]) v[2], (String) v[3]);
            case 82: return new Records.PairAgain((byte[]) v[0], (String) v[1], (Boolean) v[2]);
            case 83: return new Records.Pairing((String) v[0], (String) v[1], (String) v[2], (String) v[3], (String) v[4], (List<String>) v[5]);
            case 84: return new Records.PastName((Long) v[0], (String) v[1], (String) v[2], (Boolean) v[3]);
            case 85: return new Records.Peer((String) v[0], (String) v[1]);
            case 86: return new Records.Place((String) v[0], (String) v[1], (byte[]) v[2], (byte[]) v[3]);
            case 87: return new Records.Policy();
            case 88: return new Records.Progress((Long) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (String) v[4], (Long) v[5]);
            case 89: return new Records.ReachNode((Long) v[0], (List<Records.NodeField>) v[1], (byte[]) v[2], (byte[]) v[3]);
            case 90: return new Records.ReachSeen((byte[]) v[0], (List<Records.Endpoint>) v[1], (byte[]) v[2], (Boolean) v[3], (Boolean) v[4]);
            case 91: return new Records.Reaction((Long) v[0], (Boolean) v[1], (String) v[2]);
            case 92: return new Records.Recovery((String) v[0], (Long) v[1], (Long) v[2], (Boolean) v[3], (Long) v[4], (Boolean) v[5], (String) v[6], (byte[]) v[7], (Boolean) v[8], (Boolean) v[9], (Boolean) v[10], (Boolean) v[11]);
            case 93: return new Records.Redial((Boolean) v[0], (Boolean) v[1], (Records.Sparing) v[2]);
            case 94: return new Records.RefusedProgram((byte[]) v[0], (String) v[1], (String) v[2], (byte[]) v[3], (String) v[4], (Boolean) v[5], (List<Records.AppSpace>) v[6]);
            case 95: return new Records.Rejoin((byte[]) v[0], (Long) v[1], (String) v[2]);
            case 96: return new Records.RelayedFor((String) v[0], (byte[]) v[1], (String) v[2], (byte[]) v[3]);
            case 97: return new Records.Review((byte[]) v[0], (String) v[1], (Boolean) v[2], (List<Records.Message>) v[3], (Boolean) v[4], (byte[]) v[5], (List<Records.GroupChange>) v[6]);
            case 98: return new Records.RoleChange((String) v[0], (String) v[1], (String) v[2]);
            case 99: return new Records.Root((Long) v[0], (byte[]) v[1]);
            case 100: return new Records.Router((String) v[0], (Boolean) v[1], (String) v[2], (List<String>) v[3], (Records.Network) v[4], (Boolean) v[5], (String) v[6], (Long) v[7], (Boolean) v[8]);
            case 101: return new Records.SameName((byte[]) v[0], (byte[]) v[1], (byte[]) v[2], (String) v[3], (String) v[4], (byte[]) v[5]);
            case 102: return new Records.Secrets((String) v[0], (String) v[1], (String) v[2], (String) v[3]);
            case 103: return new Records.SeenIn((byte[]) v[0], (String) v[1], (String) v[2]);
            case 104: return new Records.SetAside((byte[]) v[0], (byte[]) v[1], (Long) v[2]);
            case 105: return new Records.Shape((Boolean) v[0], (byte[]) v[1], (String) v[2], (Long) v[3], (Long) v[4]);
            case 106: return new Records.Signature((byte[]) v[0], (byte[]) v[1]);
            case 107: return new Records.Someone((byte[]) v[0], (String) v[1]);
            case 108: return new Records.Space((Long) v[0], (byte[]) v[1], (String) v[2], (Long) v[3], (Long) v[4], (byte[]) v[5], (Long) v[6], (String) v[7], (Long) v[8], (List<String>) v[9]);
            case 109: return new Records.SpaceHeld((Boolean) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (Boolean) v[4], (byte[]) v[5], (String) v[6], (Long) v[7], (Long) v[8], (Long) v[9], (Boolean) v[10], (Long) v[11], (Kind) v[12], (Long) v[13], (byte[]) v[14], (Long) v[15]);
            case 110: return new Records.SpaceInvitation((byte[]) v[0], (byte[]) v[1], (String) v[2], (byte[]) v[3], (String) v[4], (Boolean) v[5], (Boolean) v[6], (Long) v[7], (List<String>) v[8]);
            case 111: return new Records.SpaceMember((byte[]) v[0], (byte[]) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (byte[]) v[5], (Long) v[6]);
            case 112: return new Records.SpaceUsage((Boolean) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (Long) v[4], (String) v[5], (String) v[6], (byte[]) v[7], (String) v[8]);
            case 113: return new Records.Sparing((Long) v[0], (Long) v[1]);
            case 114: return new Records.StartedBy((byte[]) v[0], (byte[]) v[1], (Long) v[2]);
            case 115: return new Records.Stats((Long) v[0], (Long) v[1]);
            case 116: return new Records.Step((Long) v[0], (Boolean) v[1], (String) v[2]);
            case 117: return new Records.Store((Long) v[0], (Long) v[1]);
            case 118: return new Records.Storing((byte[]) v[0], (String) v[1], (Boolean) v[2], (Boolean) v[3], (Boolean) v[4], (Boolean) v[5], (Long) v[6], (Long) v[7], (Long) v[8], (List<Records.StoringDevice>) v[9], (String) v[10], (String) v[11], (Long) v[12], (Long) v[13], (Long) v[14], (byte[]) v[15], (byte[]) v[16]);
            case 119: return new Records.StoringDevice((String) v[0], (Boolean) v[1], (Long) v[2]);
            case 120: return new Records.StuckItem((String) v[0], (String) v[1], (Long) v[2], (String) v[3], (Boolean) v[4]);
            case 121: return new Records.Succession((String) v[0], (String) v[1]);
            case 122: return new Records.Tally((Long) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7], (Long) v[8], (Long) v[9]);
            case 123: return new Records.ThisDevice((byte[]) v[0], (byte[]) v[1], (String) v[2]);
            case 124: return new Records.TreeItem((Boolean) v[0], (Long) v[1], (String) v[2], (Boolean) v[3], (byte[]) v[4], (String) v[5], (Long) v[6]);
            case 125: return new Records.Unreadable((String) v[0], (Long) v[1], (String) v[2], (Long) v[3], (Boolean) v[4], (String) v[5]);
            case 126: return new Records.UnshownNode((String) v[0], (byte[]) v[1]);
            case 127: return new Records.Value((Boolean) v[0], (List<Records.ValueField>) v[1], (byte[]) v[2], (Records.Value) v[3], (List<Records.Value>) v[4], (Long) v[5], (Long) v[6], (Records.Shape) v[7], (String) v[8], (Scalar) v[9], (String) v[10], (String) v[11]);
            case 128: return new Records.ValueField((Long) v[0], (Records.Value) v[1]);
            case 129: return new Records.Version((Boolean) v[0], (String) v[1], (Boolean) v[2], (Long) v[3], (Long) v[4], (Long) v[5], (String) v[6]);
            case 130: return new Records.Voice((Boolean) v[0], (byte[]) v[1], (String) v[2], (String) v[3], (byte[]) v[4], (Boolean) v[5], (Boolean) v[6]);
            case 131: return new Records.WeighedOp((Long) v[0], (Kind) v[1], (Kind) v[2], (Boolean) v[3]);
            case 132: return new Records.Weight((Long) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (List<Records.WeighedOp>) v[4], (Long) v[5], (Long) v[6], (Long) v[7]);
            default: throw new IllegalStateException("no record " + id);
        }
    }
}

@SuppressWarnings("unchecked")
final class ArgsMaker extends Maker {
    static final ArgsMaker ONE = new ArgsMaker();

    @Override
    public @NotNull Typed make(int id, @NotNull Object[] v) {
        switch (id) {
            case 0: return new Asks.Hello();
            case 1: return new Asks.Status((Long) v[0], (Long) v[1]);
            case 2: return new Asks.Watch((Boolean) v[0]);
            case 3: return new Asks.Stop();
            case 4: return new Asks.Reload();
            case 5: return new Asks.Conditions((Boolean) v[0], (Boolean) v[1]);
            case 6: return new Asks.NetworkChanged((String) v[0]);
            case 7: return new Asks.SetupBegin();
            case 8: return new Asks.SetupFinish((String) v[0], (List<String>) v[1], (String) v[2]);
            case 9: return new Asks.Me((String) v[0]);
            case 10: return new Asks.Devices((Long) v[0], (Long) v[1]);
            case 11: return new Asks.DeviceRename((Ref) v[0], (String) v[1]);
            case 12: return new Asks.RemoveDevice((Ref) v[0], (Boolean) v[1], (String) v[2], (Boolean) v[3]);
            case 13: return new Asks.PairShow((String) v[0]);
            case 14: return new Asks.PairStatus();
            case 15: return new Asks.PairType((String) v[0], (String) v[1], (Boolean) v[2], (String) v[3], (String) v[4]);
            case 16: return new Asks.StartsAtBoot((Boolean) v[0]);
            case 17: return new Asks.PairAgain();
            case 18: return new Asks.PairStop();
            case 19: return new Asks.Contacts((Boolean) v[0], (Long) v[1], (Long) v[2], (Boolean) v[3]);
            case 20: return new Asks.Contact((Ref) v[0], (String) v[1], (String) v[2], (String) v[3], (String) v[4], (String) v[5], (String) v[6]);
            case 21: return new Asks.ContactStatus((Ref) v[0], (Boolean) v[1], (String) v[2], (Long) v[3], (Long) v[4]);
            case 22: return new Asks.Conversations((Long) v[0], (Long) v[1]);
            case 23: return new Asks.Messages((Ref) v[0], (Ref) v[1], (Ref) v[2], (Long) v[3]);
            case 24: return new Asks.Say((Ref) v[0], (String) v[1], (Ref) v[2], (List<String>) v[3], (Ref) v[4]);
            case 25: return new Asks.SaveAttachment((Ref) v[0], (Ref) v[1], (Long) v[2], (String) v[3], (Ref) v[4]);
            case 26: return new Asks.EditMessage((Ref) v[0], (Ref) v[1], (String) v[2], (Ref) v[3]);
            case 27: return new Asks.DeleteMessage((Ref) v[0], (Ref) v[1], (Ref) v[2], (Boolean) v[3]);
            case 28: return new Asks.React((Ref) v[0], (Ref) v[1], (String) v[2], (Ref) v[3]);
            case 29: return new Asks.MarkRead((Ref) v[0], (Ref) v[1]);
            case 30: return new Asks.ReadMarkers((Boolean) v[0]);
            case 31: return new Asks.Invite((String) v[0], (String) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (Long) v[5], (Boolean) v[6]);
            case 32: return new Asks.Accept((String) v[0], (String) v[1], (String) v[2], (Boolean) v[3], (Boolean) v[4], (Ref) v[5]);
            case 33: return new Asks.Invitations((Long) v[0], (Long) v[1]);
            case 34: return new Asks.CancelInvitation((Ref) v[0]);
            case 35: return new Asks.Introductions((Long) v[0], (Long) v[1]);
            case 36: return new Asks.Introduce((Ref) v[0], (Ref) v[1], (String) v[2], (String) v[3]);
            case 37: return new Asks.IntroductionAccept((Ref) v[0]);
            case 38: return new Asks.IntroductionDecline((Ref) v[0]);
            case 39: return new Asks.Names((Ref) v[0], (Ref) v[1], (Long) v[2], (Long) v[3]);
            case 40: return new Asks.ContactMove((Ref) v[0], (Long) v[1]);
            case 41: return new Asks.BasicNodes((Ref) v[0], (byte[]) v[1], (Long) v[2], (Long) v[3]);
            case 42: return new Asks.BasicSet((Ref) v[0], (byte[]) v[1], (byte[]) v[2], (byte[]) v[3], (List<Records.BasicField>) v[4], (String) v[5], (byte[]) v[6]);
            case 43: return new Asks.BasicDelete((Ref) v[0], (byte[]) v[1]);
            case 44: return new Asks.SpaceInvite((Ref) v[0], (Ref) v[1]);
            case 45: return new Asks.SpaceInvitations((Long) v[0], (Long) v[1]);
            case 46: return new Asks.SpaceInvitationAccept((Ref) v[0], (String) v[1]);
            case 47: return new Asks.SpaceInvitationDecline((Ref) v[0]);
            case 48: return new Asks.SpaceInvitationWithdraw((Ref) v[0]);
            case 49: return new Asks.Groups((Long) v[0], (Long) v[1]);
            case 50: return new Asks.GroupCreate((String) v[0], (List<Ref>) v[1], (Boolean) v[2], (Boolean) v[3], (Long) v[4]);
            case 51: return new Asks.GroupJoin((Ref) v[0], (Boolean) v[1]);
            case 52: return new Asks.GroupDecline((Ref) v[0]);
            case 53: return new Asks.GroupLeave((Ref) v[0], (List<Ref>) v[1], (Boolean) v[2]);
            case 54: return new Asks.GroupReach((Ref) v[0], (Boolean) v[1], (String) v[2]);
            case 55: return new Asks.GroupAdd((Ref) v[0], (List<Ref>) v[1], (String) v[2]);
            case 56: return new Asks.GroupRemove((Ref) v[0], (Ref) v[1]);
            case 57: return new Asks.GroupMembers((Ref) v[0], (Long) v[1], (Long) v[2]);
            case 58: return new Asks.GroupSet((Ref) v[0], (String) v[1], (Boolean) v[2], (Boolean) v[3], (Boolean) v[4]);
            case 59: return new Asks.GroupMember((Ref) v[0], (Ref) v[1], (String) v[2], (Boolean) v[3]);
            case 60: return new Asks.GroupConnect((Ref) v[0], (Ref) v[1], (String) v[2], (Ref) v[3]);
            case 61: return new Asks.GroupRole((Ref) v[0], (Ref) v[1], (String) v[2]);
            case 62: return new Asks.GroupPostAgain((Ref) v[0]);
            case 63: return new Asks.GroupMovedSeen((Ref) v[0]);
            case 64: return new Asks.GroupConfirmMove((Ref) v[0], (List<byte[]>) v[1], (List<byte[]>) v[2]);
            case 65: return new Asks.GroupLeaving((Ref) v[0]);
            case 66: return new Asks.GroupRejoin((Ref) v[0]);
            case 67: return new Asks.LockedOut((Ref) v[0]);
            case 68: return new Asks.Refresh((Ref) v[0]);
            case 69: return new Asks.GroupRefusedSeen((Ref) v[0]);
            case 70: return new Asks.GroupMove((Ref) v[0], (Long) v[1]);
            case 71: return new Asks.GroupHandOn((Ref) v[0], (Ref) v[1], (Boolean) v[2]);
            case 72: return new Asks.GroupTakeOn((Ref) v[0], (Boolean) v[1]);
            case 73: return new Asks.GroupStartFresh((Ref) v[0]);
            case 74: return new Asks.Call();
            case 75: return new Asks.CallStart((Ref) v[0], (Ref) v[1], (List<byte[]>) v[2], (List<String>) v[3], (List<Ref>) v[4]);
            case 76: return new Asks.CallAnswer((List<byte[]>) v[0], (List<String>) v[1], (Boolean) v[2], (Boolean) v[3]);
            case 77: return new Asks.CallEnd();
            case 78: return new Asks.CallMedia();
            case 79: return new Asks.ClipCopy((String) v[0]);
            case 80: return new Asks.Clip();
            case 81: return new Asks.Files((String) v[0], (Long) v[1], (Long) v[2]);
            case 82: return new Asks.Mkdir((String) v[0]);
            case 83: return new Asks.Move((String) v[0], (String) v[1]);
            case 84: return new Asks.Remove((String) v[0]);
            case 85: return new Asks.Copy((String) v[0], (String) v[1]);
            case 86: return new Asks.Put((String) v[0], (String) v[1]);
            case 87: return new Asks.Save((String) v[0], (String) v[1], (Long) v[2]);
            case 88: return new Asks.Write((String) v[0], (String) v[1]);
            case 89: return new Asks.Share((Ref) v[0], (List<String>) v[1], (String) v[2], (Ref) v[3]);
            case 90: return new Asks.Mount((String) v[0]);
            case 91: return new Asks.Unmount();
            case 92: return new Asks.Flush();
            case 93: return new Asks.Conflicts((Long) v[0], (Long) v[1]);
            case 94: return new Asks.History((String) v[0], (Long) v[1], (Long) v[2]);
            case 95: return new Asks.Restore((String) v[0], (Long) v[1]);
            case 96: return new Asks.Pin((String) v[0]);
            case 97: return new Asks.Unpin((String) v[0]);
            case 98: return new Asks.Retention((String) v[0]);
            case 99: return new Asks.KeepOld((String) v[0], (Ref) v[1]);
            case 100: return new Asks.FreeSpace((Boolean) v[0], (Boolean) v[1], (Boolean) v[2]);
            case 101: return new Asks.SpaceUsage((Long) v[0], (Long) v[1]);
            case 102: return new Asks.HistoryEmpty((Ref) v[0]);
            case 103: return new Asks.Light((Ref) v[0], (Boolean) v[1]);
            case 104: return new Asks.Copies((Long) v[0], (Long) v[1], (Ref) v[2], (Boolean) v[3]);
            case 105: return new Asks.Guardians();
            case 106: return new Asks.GuardiansSet((List<Ref>) v[0], (Long) v[1], (Long) v[2], (String) v[3]);
            case 107: return new Asks.GuardiansObject((String) v[0]);
            case 108: return new Asks.GuardiansAsk((Ref) v[0]);
            case 109: return new Asks.Guarding();
            case 110: return new Asks.GuardingInvite((Ref) v[0], (String) v[1]);
            case 111: return new Asks.GuardingAccept((Ref) v[0]);
            case 112: return new Asks.GuardingConfirmChange((Ref) v[0], (String) v[1], (Boolean) v[2]);
            case 113: return new Asks.GuardingNever((Ref) v[0], (String) v[1]);
            case 114: return new Asks.GuardingCaution((Ref) v[0]);
            case 115: return new Asks.GuardingEndorse((Ref) v[0], (String) v[1], (Boolean) v[2]);
            case 116: return new Asks.GuardingConfirm((Ref) v[0], (String) v[1], (Boolean) v[2]);
            case 117: return new Asks.Recover();
            case 118: return new Asks.RecoverStart((String) v[0], (Ref) v[1]);
            case 119: return new Asks.RecoverInvite((String) v[0]);
            case 120: return new Asks.RecoverCancel();
            case 121: return new Asks.RecoverFinish((Boolean) v[0]);
            case 122: return new Asks.RecoveryCheck((String) v[0]);
            case 123: return new Asks.RecoverySheet();
            case 124: return new Asks.RestoreFromHost((String) v[0], (String) v[1], (String) v[2]);
            case 125: return new Asks.RecoverUndo((byte[]) v[0]);
            case 126: return new Asks.RecoverKeptSeen((List<byte[]>) v[0], (List<Records.KeptMemberSeen>) v[1]);
            case 127: return new Asks.RecoverStopWaiting((Boolean) v[0], (Ref) v[1]);
            case 128: return new Asks.RecoverWordsWritten();
            case 129: return new Asks.Review((Long) v[0], (Long) v[1]);
            case 130: return new Asks.ReviewKeep((Ref) v[0], (List<byte[]>) v[1]);
            case 131: return new Asks.RecoverSteps((Long) v[0], (Boolean) v[1], (byte[]) v[2], (Boolean) v[3]);
            case 132: return new Asks.Router((Boolean) v[0], (Boolean) v[1]);
            case 133: return new Asks.Bluetooth((String) v[0]);
            case 134: return new Asks.Network((Boolean) v[0], (String) v[1]);
            case 135: return new Asks.Host((List<String>) v[0]);
            case 136: return new Asks.HostOff();
            case 137: return new Asks.PeerAdd((String) v[0]);
            case 138: return new Asks.PeerRemove((String) v[0]);
            case 139: return new Asks.PeerList((Long) v[0], (Long) v[1]);
            case 140: return new Asks.HostOffer((Ref) v[0], (List<String>) v[1], (Long) v[2], (Long) v[3]);
            case 141: return new Asks.HostAccept((Ref) v[0]);
            case 142: return new Asks.HostEnd((Ref) v[0]);
            case 143: return new Asks.Hosting();
            case 144: return new Asks.StoreOffer((Ref) v[0], (List<String>) v[1], (Long) v[2], (Long) v[3], (Long) v[4]);
            case 145: return new Asks.StoreAccept((Ref) v[0]);
            case 146: return new Asks.StoreEnd((Ref) v[0], (Boolean) v[1], (Boolean) v[2]);
            case 147: return new Asks.Storing();
            case 148: return new Asks.StoreSheet((Ref) v[0]);
            case 149: return new Asks.InspectOn((Long) v[0]);
            case 150: return new Asks.InspectOff();
            case 151: return new Asks.Inspect((Ref) v[0], (Long) v[1], (Long) v[2]);
            case 152: return new Asks.InspectIdentity((Ref) v[0], (Ref) v[1], (Ref) v[2], (List<Scalar>) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7]);
            case 153: return new Asks.InspectSpace((Ref) v[0], (Ref) v[1], (Long) v[2], (Long) v[3], (Long) v[4], (Long) v[5]);
            case 154: return new Asks.InspectEntries((Ref) v[0], (Ref) v[1], (String) v[2], (Long) v[3], (Long) v[4]);
            case 155: return new Asks.InspectEntry((Ref) v[0], (Ref) v[1], (Ref) v[2], (Ref) v[3], (List<Scalar>) v[4], (Long) v[5], (Long) v[6], (Long) v[7], (Long) v[8]);
            case 156: return new Asks.InspectNodes((Ref) v[0], (Ref) v[1], (Kind) v[2], (Ref) v[3], (Long) v[4], (Long) v[5]);
            case 157: return new Asks.InspectNode((Ref) v[0], (Ref) v[1], (Ref) v[2], (List<Scalar>) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7]);
            case 158: return new Asks.DebugTree((Long) v[0], (Long) v[1]);
            case 159: return new Asks.Speedtest((Ref) v[0]);
            case 160: return new Asks.AppQuestions((Long) v[0], (Long) v[1]);
            case 161: return new Asks.AppAnswer((Long) v[0], (Boolean) v[1], (List<Ref>) v[2], (String) v[3], (Ref) v[4], (List<Ref>) v[5], (List<Ref>) v[6], (Boolean) v[7], (Boolean) v[8]);
            case 162: return new Asks.Approvals((Long) v[0], (Long) v[1]);
            case 163: return new Asks.ApprovalRevoke((Ref) v[0]);
            case 164: return new Asks.AppOffers((Long) v[0], (Long) v[1]);
            case 165: return new Asks.AppJoin((Ref) v[0], (Boolean) v[1]);
            case 166: return new Asks.Wake();
            case 167: return new Asks.Deleted((String) v[0], (Long) v[1], (Long) v[2], (Boolean) v[3]);
            case 168: return new Asks.Undelete((String) v[0], (Ref) v[1]);
            case 169: return new Asks.JournalReplace();
            case 170: return new Asks.AppDecline((Ref) v[0]);
            case 171: return new Asks.GroupNotAddedSeen((Ref) v[0]);
            case 172: return new Asks.AppTaken((Long) v[0], (Long) v[1]);
            case 173: return new Asks.AppTakenRevoke((Ref) v[0]);
            case 174: return new Asks.AppLeave((Ref) v[0], (List<Ref>) v[1], (Boolean) v[2]);
            case 175: return new Asks.AppTakeOn((Ref) v[0], (Boolean) v[1]);
            case 176: return new Asks.AppMembers((Ref) v[0], (Long) v[1], (Long) v[2]);
            case 177: return new Asks.HelpBack((Ref) v[0], (String) v[1]);
            case 178: return new Asks.RestoreWithHelp((String) v[0], (String) v[1], (Boolean) v[2], (String) v[3]);
            case 179: return new Asks.ApprovalSet((Ref) v[0], (Boolean) v[1], (List<Ref>) v[2]);
            case 180: return new Asks.CopyKeep((Ref) v[0], (Ref) v[1], (Ref) v[2], (Boolean) v[3]);
            case 181: return new Asks.DeletedSpaces((Long) v[0], (Long) v[1]);
            case 182: return new Asks.SpaceBringBack((Ref) v[0]);
            case 183: return new Asks.SpaceErase((Ref) v[0], (String) v[1]);
            case 184: return new Asks.AppRename((Ref) v[0], (String) v[1]);
            case 185: return new Asks.MyPicture((String) v[0]);
            case 186: return new Asks.AppWindow();
            case 187: return new Asks.AppCheck((byte[]) v[0], (byte[]) v[1]);
            default: throw new IllegalStateException("no record " + id);
        }
    }
}

@SuppressWarnings("unchecked")
final class ReplyMaker extends Maker {
    static final ReplyMaker ONE = new ReplyMaker();

    @Override
    public @NotNull Typed make(int id, @NotNull Object[] v) {
        switch (id) {
            case 0: return new Records.Replies.Hello((Long) v[0], (String) v[1]);
            case 1: return new Records.Replies.Status((Records.Bluetooth) v[0], (Long) v[1], (Records.Conditions) v[2], (Long) v[3], (Records.Copies) v[4], (List<Records.Device>) v[5], (Boolean) v[6], (String) v[7], (Long) v[8], (byte[]) v[9], (byte[]) v[10], (Records.Inspection) v[11], (List<String>) v[12], (String) v[13], (String) v[14], (String) v[15], (String) v[16], (Long) v[17], (String) v[18], (Records.Network) v[19], (Long) v[20], (Long) v[21], (Records.OldVersions) v[22], (Records.Pairing) v[23], (List<String>) v[24], (Boolean) v[25], (Records.Progress) v[26], (Boolean) v[27], (Boolean) v[28], (String) v[29], (Records.Router) v[30], (List<Records.Space>) v[31], (Long) v[32], (Boolean) v[33], (Long) v[34], (Records.Redial) v[35], (List<String>) v[36], (String) v[37], (Records.Secrets) v[38], (Long) v[39], (Long) v[40], (Long) v[41]);
            case 2: return new Records.Replies.Conditions((Boolean) v[0], (Boolean) v[1], (Boolean) v[2]);
            case 3: return new Records.Replies.NetworkChanged((Long) v[0]);
            case 4: return new Records.Replies.SetupBegin((List<Long>) v[0], (List<String>) v[1]);
            case 5: return new Records.Replies.SetupFinish((String) v[0], (String) v[1]);
            case 6: return new Records.Replies.Me((String) v[0], (Boolean) v[1]);
            case 7: return new Records.Replies.Devices((List<Records.Device>) v[0], (Boolean) v[1], (Long) v[2]);
            case 8: return new Records.Replies.DeviceRename((byte[]) v[0], (String) v[1]);
            case 9: return new Records.Replies.RemoveDevice((Long) v[0], (String) v[1], (List<String>) v[2], (List<Records.MembersAdded>) v[3], (List<Records.CarriedWork>) v[4], (List<Records.KeptChange>) v[5], (List<Records.GroupChange>) v[6], (List<Records.KeptMember>) v[7]);
            case 10: return new Records.Replies.PairShow((List<String>) v[0], (String) v[1]);
            case 11: return new Records.Replies.PairStatus((String) v[0], (String) v[1], (String) v[2], (Boolean) v[3], (String) v[4], (String) v[5], (List<String>) v[6]);
            case 12: return new Records.Replies.PairType((String) v[0]);
            case 13: return new Records.Replies.StartsAtBoot((Boolean) v[0], (Records.Secrets) v[1]);
            case 14: return new Records.Replies.Contacts((List<Records.Contact>) v[0], (Boolean) v[1], (Long) v[2]);
            case 15: return new Records.Replies.Contact((String) v[0], (String) v[1], (Boolean) v[2], (String) v[3], (List<Records.GroupShown>) v[4], (String) v[5], (String) v[6], (String) v[7], (List<Records.SameName>) v[8], (Boolean) v[9], (Boolean) v[10]);
            case 16: return new Records.Replies.ContactStatus((List<Records.ContactsDevice>) v[0], (Boolean) v[1], (byte[]) v[2], (Long) v[3], (Boolean) v[4], (List<Records.Step>) v[5], (Long) v[6], (String) v[7], (Long) v[8], (Boolean) v[9], (Long) v[10], (Long) v[11], (String) v[12], (Records.Nearby) v[13], (List<Records.Step>) v[14], (Boolean) v[15], (Boolean) v[16], (Records.Router) v[17], (List<Records.Step>) v[18], (String) v[19], (List<Records.ReachSeen>) v[20], (Boolean) v[21], (List<Records.ReachSeen>) v[22], (Boolean) v[23], (Long) v[24]);
            case 17: return new Records.Replies.Conversations((List<Records.Conversation>) v[0], (Boolean) v[1], (Long) v[2]);
            case 18: return new Records.Replies.Messages((byte[]) v[0], (List<Records.Message>) v[1], (String) v[2], (Boolean) v[3], (byte[]) v[4], (List<Records.ConversationPart>) v[5]);
            case 19: return new Records.Replies.Say((Boolean) v[0]);
            case 20: return new Records.Replies.SaveAttachment((String) v[0], (Long) v[1]);
            case 21: return new Records.Replies.MarkRead((Boolean) v[0], (Boolean) v[1], (String) v[2]);
            case 22: return new Records.Replies.ReadMarkers((Boolean) v[0]);
            case 23: return new Records.Replies.Invite((String) v[0], (Long) v[1], (String) v[2], (String) v[3], (Boolean) v[4]);
            case 24: return new Records.Replies.Accept((String) v[0], (byte[]) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (List<Records.SameName>) v[5]);
            case 25: return new Records.Replies.Invitations((List<Records.Invitation>) v[0], (Boolean) v[1], (Long) v[2]);
            case 26: return new Records.Replies.Introductions((List<Records.Introduction>) v[0], (Boolean) v[1], (Long) v[2], (List<Records.IntroductionRequest>) v[3]);
            case 27: return new Records.Replies.IntroductionAccept((String) v[0], (byte[]) v[1], (Boolean) v[2], (String) v[3], (List<Records.SameName>) v[4]);
            case 28: return new Records.Replies.Names((List<Records.Claim>) v[0], (Boolean) v[1], (List<Records.SeenIn>) v[2], (byte[]) v[3], (List<Records.Claim>) v[4], (Records.Met) v[5], (String) v[6], (List<Records.Claim>) v[7], (List<Records.PastName>) v[8], (String) v[9], (String) v[10], (String) v[11], (Boolean) v[12], (Long) v[13]);
            case 29: return new Records.Replies.ContactMove((byte[]) v[0], (Boolean) v[1]);
            case 30: return new Records.Replies.BasicNodes((List<Records.BasicNode>) v[0], (Boolean) v[1], (Long) v[2]);
            case 31: return new Records.Replies.BasicSet((byte[]) v[0], (byte[]) v[1]);
            case 32: return new Records.Replies.SpaceInvite((byte[]) v[0]);
            case 33: return new Records.Replies.SpaceInvitations((List<Records.SpaceInvitation>) v[0], (Boolean) v[1], (Long) v[2]);
            case 34: return new Records.Replies.SpaceInvitationAccept((String) v[0], (Boolean) v[1], (String) v[2], (List<Records.SameName>) v[3]);
            case 35: return new Records.Replies.Groups((List<Records.Group>) v[0], (List<Records.Offer>) v[1], (Boolean) v[2], (Long) v[3], (List<Records.Rejoin>) v[4]);
            case 36: return new Records.Replies.GroupCreate((byte[]) v[0], (String) v[1], (List<Records.SameName>) v[2], (Boolean) v[3], (Boolean) v[4], (Long) v[5]);
            case 37: return new Records.Replies.GroupJoin((byte[]) v[0], (String) v[1], (Boolean) v[2], (Boolean) v[3]);
            case 38: return new Records.Replies.GroupLeave((List<String>) v[0]);
            case 39: return new Records.Replies.GroupReach((Boolean) v[0], (Boolean) v[1], (Boolean) v[2]);
            case 40: return new Records.Replies.GroupAdd((List<Records.SameName>) v[0]);
            case 41: return new Records.Replies.GroupRemove((byte[]) v[0], (List<byte[]>) v[1], (byte[]) v[2]);
            case 42: return new Records.Replies.GroupMembers((byte[]) v[0], (List<Records.Member>) v[1], (String) v[2], (Boolean) v[3], (Long) v[4]);
            case 43: return new Records.Replies.GroupConnect((Boolean) v[0]);
            case 44: return new Records.Replies.GroupRole((byte[]) v[0], (byte[]) v[1]);
            case 45: return new Records.Replies.GroupPostAgain((Long) v[0]);
            case 46: return new Records.Replies.GroupConfirmMove((Long) v[0]);
            case 47: return new Records.Replies.GroupLeaving((List<String>) v[0], (Boolean) v[1], (byte[]) v[2], (String) v[3], (List<Records.RelayedFor>) v[4]);
            case 48: return new Records.Replies.GroupRejoin((byte[]) v[0], (String) v[1], (List<Records.SameName>) v[2], (Boolean) v[3], (Boolean) v[4], (Long) v[5]);
            case 49: return new Records.Replies.LockedOut((List<Records.LockedOutNotice>) v[0], (List<Records.LockedOut>) v[1]);
            case 50: return new Records.Replies.Refresh((byte[]) v[0], (List<String>) v[1], (byte[]) v[2]);
            case 51: return new Records.Replies.GroupMove((byte[]) v[0], (byte[]) v[1]);
            case 52: return new Records.Replies.GroupStartFresh((byte[]) v[0]);
            case 53: return new Records.Replies.Call((Records.Call) v[0], (Records.CallEnded) v[1]);
            case 54: return new Records.Replies.ClipCopy((Long) v[0]);
            case 55: return new Records.Replies.Clip((String) v[0], (Boolean) v[1], (Long) v[2], (String) v[3]);
            case 56: return new Records.Replies.Files((List<Records.File>) v[0], (String) v[1], (Records.Place) v[2], (Boolean) v[3], (Long) v[4]);
            case 57: return new Records.Replies.Mkdir((String) v[0]);
            case 58: return new Records.Replies.Move((String) v[0]);
            case 59: return new Records.Replies.Remove((String) v[0]);
            case 60: return new Records.Replies.Copy((String) v[0]);
            case 61: return new Records.Replies.Put((String) v[0]);
            case 62: return new Records.Replies.Save((String) v[0], (Long) v[1]);
            case 63: return new Records.Replies.Write((String) v[0]);
            case 64: return new Records.Replies.Share((Boolean) v[0], (String) v[1]);
            case 65: return new Records.Replies.Mount((String) v[0]);
            case 66: return new Records.Replies.Flush((Long) v[0]);
            case 67: return new Records.Replies.Conflicts((List<Records.Conflict>) v[0], (Boolean) v[1], (Long) v[2]);
            case 68: return new Records.Replies.History((String) v[0], (List<Records.Version>) v[1], (Boolean) v[2], (Long) v[3]);
            case 69: return new Records.Replies.Restore((String) v[0], (Long) v[1]);
            case 70: return new Records.Replies.Pin((Boolean) v[0], (String) v[1]);
            case 71: return new Records.Replies.Unpin((Boolean) v[0], (String) v[1]);
            case 72: return new Records.Replies.Retention((String) v[0]);
            case 73: return new Records.Replies.KeepOld((String) v[0]);
            case 74: return new Records.Replies.FreeSpace((Long) v[0], (Boolean) v[1], (Long) v[2], (Long) v[3], (Records.OnlyHere) v[4], (Boolean) v[5], (List<String>) v[6]);
            case 75: return new Records.Replies.SpaceUsage((List<Records.SpaceUsage>) v[0], (Boolean) v[1], (Long) v[2]);
            case 76: return new Records.Replies.HistoryEmpty((Long) v[0], (Long) v[1], (Long) v[2]);
            case 77: return new Records.Replies.Light((byte[]) v[0], (Boolean) v[1], (Boolean) v[2], (byte[]) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7], (String) v[8], (Boolean) v[9], (List<String>) v[10], (Boolean) v[11]);
            case 78: return new Records.Replies.Copies((Long) v[0], (Boolean) v[1], (Long) v[2], (Boolean) v[3], (Long) v[4]);
            case 79: return new Records.Replies.Guardians((List<String>) v[0], (List<Records.GuardianChange>) v[1], (List<String>) v[2], (Boolean) v[3], (Long) v[4], (String) v[5], (Boolean) v[6], (Long) v[7], (List<String>) v[8], (List<String>) v[9], (List<Records.Recovery>) v[10], (Long) v[11], (List<byte[]>) v[12], (List<byte[]>) v[13], (List<byte[]>) v[14]);
            case 80: return new Records.Replies.GuardiansSet((Long) v[0], (String) v[1], (List<String>) v[2], (Boolean) v[3], (Long) v[4]);
            case 81: return new Records.Replies.GuardiansAsk((String) v[0]);
            case 82: return new Records.Replies.Guarding((List<String>) v[0], (List<String>) v[1], (List<Records.Guarded>) v[2], (List<String>) v[3], (Long) v[4], (List<Records.NoLongerNeeded>) v[5], (List<String>) v[6], (String) v[7], (List<byte[]>) v[8]);
            case 83: return new Records.Replies.GuardingInvite((String) v[0], (String) v[1]);
            case 84: return new Records.Replies.GuardingAccept((Boolean) v[0], (String) v[1], (byte[]) v[2]);
            case 85: return new Records.Replies.GuardingConfirmChange((List<String>) v[0], (List<String>) v[1], (List<Records.Guarded>) v[2], (List<String>) v[3], (Long) v[4], (List<Records.NoLongerNeeded>) v[5], (List<String>) v[6], (String) v[7], (List<byte[]>) v[8]);
            case 86: return new Records.Replies.GuardingNever((List<String>) v[0], (List<String>) v[1], (List<Records.Guarded>) v[2], (List<String>) v[3], (Long) v[4], (List<Records.NoLongerNeeded>) v[5], (List<String>) v[6], (String) v[7], (List<byte[]>) v[8]);
            case 87: return new Records.Replies.GuardingCaution((String) v[0], (String) v[1]);
            case 88: return new Records.Replies.GuardingEndorse((List<String>) v[0], (List<String>) v[1], (List<Records.Guarded>) v[2], (List<String>) v[3], (Long) v[4], (List<Records.NoLongerNeeded>) v[5], (List<String>) v[6], (String) v[7], (List<byte[]>) v[8]);
            case 89: return new Records.Replies.GuardingConfirm((List<String>) v[0], (List<String>) v[1], (List<Records.Guarded>) v[2], (List<String>) v[3], (Long) v[4], (List<Records.NoLongerNeeded>) v[5], (List<String>) v[6], (String) v[7], (List<byte[]>) v[8]);
            case 90: return new Records.Replies.Recover((Boolean) v[0], (Long) v[1], (Long) v[2], (String) v[3], (Long) v[4], (Long) v[5], (Boolean) v[6], (byte[]) v[7], (Boolean) v[8], (List<Records.LostDevice>) v[9], (List<Records.PairAgain>) v[10], (Long) v[11], (Long) v[12], (Boolean) v[13], (Boolean) v[14], (String) v[15], (List<Records.KeptChange>) v[16], (List<String>) v[17], (Long) v[18], (Long) v[19], (List<Long>) v[20], (List<byte[]>) v[21], (List<byte[]>) v[22], (Boolean) v[23], (String) v[24], (List<Records.KeptMember>) v[25]);
            case 91: return new Records.Replies.RecoverStart((String) v[0], (byte[]) v[1]);
            case 92: return new Records.Replies.RecoverInvite((String) v[0], (String) v[1]);
            case 93: return new Records.Replies.RecoverCancel((String) v[0]);
            case 94: return new Records.Replies.RecoverFinish((Boolean) v[0], (List<Records.LostDevice>) v[1], (List<Records.PairAgain>) v[2], (String) v[3], (List<String>) v[4]);
            case 95: return new Records.Replies.RecoverySheet((List<Records.Host>) v[0]);
            case 96: return new Records.Replies.RestoreFromHost((String) v[0]);
            case 97: return new Records.Replies.RecoverUndo((byte[]) v[0], (List<Records.KeptChange>) v[1]);
            case 98: return new Records.Replies.RecoverKeptSeen((List<Records.KeptChange>) v[0], (List<Records.KeptMember>) v[1]);
            case 99: return new Records.Replies.RecoverStopWaiting((List<String>) v[0], (List<String>) v[1]);
            case 100: return new Records.Replies.Review((List<Records.Review>) v[0], (Boolean) v[1], (Long) v[2]);
            case 101: return new Records.Replies.ReviewKeep((Long) v[0]);
            case 102: return new Records.Replies.RecoverSteps((List<Long>) v[0], (List<byte[]>) v[1], (List<byte[]>) v[2]);
            case 103: return new Records.Replies.Router((String) v[0], (Boolean) v[1], (String) v[2], (List<String>) v[3], (Records.Network) v[4], (Boolean) v[5], (String) v[6], (Long) v[7], (Boolean) v[8]);
            case 104: return new Records.Replies.Bluetooth((Boolean) v[0], (Long) v[1], (String) v[2], (String) v[3], (Boolean) v[4], (Long) v[5], (String) v[6], (Long) v[7], (Long) v[8], (String) v[9], (Long) v[10], (Boolean) v[11]);
            case 105: return new Records.Replies.Network((Boolean) v[0], (Boolean) v[1], (Boolean) v[2], (Boolean) v[3], (String) v[4], (String) v[5], (Boolean) v[6]);
            case 106: return new Records.Replies.Host((List<Records.Host>) v[0], (List<String>) v[1]);
            case 107: return new Records.Replies.HostOff((List<Records.Host>) v[0]);
            case 108: return new Records.Replies.PeerAdd((String) v[0]);
            case 109: return new Records.Replies.PeerList((List<Records.Peer>) v[0], (Boolean) v[1], (Long) v[2]);
            case 110: return new Records.Replies.HostOffer((List<String>) v[0], (String) v[1], (List<Records.Hostable>) v[2]);
            case 111: return new Records.Replies.HostAccept((String) v[0]);
            case 112: return new Records.Replies.HostEnd((Boolean) v[0]);
            case 113: return new Records.Replies.Hosting((List<String>) v[0], (List<Records.Hosting>) v[1], (String) v[2], (List<Records.Hostable>) v[3]);
            case 114: return new Records.Replies.StoreOffer((List<Records.StoringDevice>) v[0], (String) v[1], (String) v[2], (Long) v[3], (Long) v[4]);
            case 115: return new Records.Replies.StoreAccept((String) v[0]);
            case 116: return new Records.Replies.StoreEnd((Boolean) v[0], (Long) v[1]);
            case 117: return new Records.Replies.Storing((List<Records.Storing>) v[0], (List<String>) v[1], (String) v[2], (String) v[3], (String) v[4]);
            case 118: return new Records.Replies.StoreSheet((List<Records.Host>) v[0]);
            case 119: return new Records.Replies.InspectOn((byte[]) v[0], (Long) v[1]);
            case 120: return new Records.Replies.InspectOff((Boolean) v[0]);
            case 121: return new Records.Replies.Inspect((Records.ThisDevice) v[0], (Records.Identity) v[1], (List<Records.OtherLog>) v[2], (List<Records.SpaceHeld>) v[3], (Records.Store) v[4], (String) v[5], (Boolean) v[6], (Long) v[7]);
            case 122: return new Records.Replies.InspectIdentity((List<Records.AttachedLog>) v[0], (List<Records.IdentityEntry>) v[1], (byte[]) v[2], (List<byte[]>) v[3], (Records.Value) v[4], (Boolean) v[5], (Long) v[6]);
            case 123: return new Records.Replies.InspectSpace((Boolean) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (byte[]) v[4], (byte[]) v[5], (Long) v[6], (List<Records.Epoch>) v[7], (Boolean) v[8], (List<byte[]>) v[9], (byte[]) v[10], (List<Records.KindCount>) v[11], (String) v[12], (List<Records.SpaceMember>) v[13], (Long) v[14], (Long) v[15], (Boolean) v[16], (byte[]) v[17], (Long) v[18], (Kind) v[19], (List<Records.ReachNode>) v[20], (Long) v[21], (Records.Root) v[22], (Long) v[23], (Records.Stats) v[24], (byte[]) v[25], (Long) v[26], (Long) v[27], (Boolean) v[28], (Long) v[29]);
            case 124: return new Records.Replies.InspectEntries((List<Records.Entry>) v[0], (Long) v[1], (Long) v[2], (Boolean) v[3], (Long) v[4]);
            case 125: return new Records.Replies.InspectEntry((Boolean) v[0], (List<byte[]>) v[1], (byte[]) v[2], (Records.Value) v[3], (List<Records.Op>) v[4], (Long) v[5], (Records.Value) v[6], (byte[]) v[7], (List<Records.Signature>) v[8], (Boolean) v[9], (Records.Weight) v[10], (Records.Value) v[11], (Boolean) v[12], (Long) v[13]);
            case 126: return new Records.Replies.InspectNodes((List<Records.Node>) v[0], (Long) v[1], (Boolean) v[2], (Long) v[3]);
            case 127: return new Records.Replies.InspectNode((Long) v[0], (Long) v[1], (Long) v[2], (byte[]) v[3], (byte[]) v[4], (Boolean) v[5], (Boolean) v[6], (List<List<Long>>) v[7], (List<Records.NodeHistory>) v[8], (byte[]) v[9], (Kind) v[10], (String) v[11], (byte[]) v[12], (Long) v[13], (String) v[14], (List<Records.NodeField>) v[15], (Records.Value) v[16], (Boolean) v[17], (Long) v[18]);
            case 128: return new Records.Replies.DebugTree((Long) v[0], (byte[]) v[1], (byte[]) v[2], (List<Records.TreeItem>) v[3], (Boolean) v[4], (Boolean) v[5], (Long) v[6], (byte[]) v[7], (List<Records.StuckItem>) v[8], (List<Records.UnshownNode>) v[9], (Boolean) v[10], (Long) v[11]);
            case 129: return new Records.Replies.Speedtest((String) v[0], (Long) v[1], (Long) v[2], (Long) v[3], (Long) v[4], (Long) v[5], (Long) v[6], (Long) v[7]);
            case 130: return new Records.Replies.AppQuestions((List<Records.AppQuestion>) v[0], (Boolean) v[1], (Long) v[2]);
            case 131: return new Records.Replies.Approvals((List<Records.Approval>) v[0], (Boolean) v[1], (Long) v[2], (List<Records.RefusedProgram>) v[3]);
            case 132: return new Records.Replies.AppOffers((List<Records.AppOffer>) v[0], (Boolean) v[1], (Long) v[2]);
            case 133: return new Records.Replies.AppJoin((byte[]) v[0], (String) v[1], (Boolean) v[2], (Boolean) v[3]);
            case 134: return new Records.Replies.Wake((Long) v[0]);
            case 135: return new Records.Replies.Deleted((List<Records.DeletedFile>) v[0], (String) v[1], (Boolean) v[2], (Long) v[3]);
            case 136: return new Records.Replies.Undelete((byte[]) v[0], (String) v[1]);
            case 137: return new Records.Replies.JournalReplace((byte[]) v[0]);
            case 138: return new Records.Replies.AppTaken((List<Records.AppTaken>) v[0], (Boolean) v[1], (Long) v[2]);
            case 139: return new Records.Replies.AppLeave((List<String>) v[0]);
            case 140: return new Records.Replies.AppMembers((byte[]) v[0], (List<Records.Member>) v[1], (String) v[2], (Boolean) v[3], (Long) v[4], (Records.Leaving) v[5]);
            case 141: return new Records.Replies.HelpBack((String) v[0], (byte[]) v[1], (String) v[2], (String) v[3]);
            case 142: return new Records.Replies.RestoreWithHelp((Boolean) v[0], (String) v[1], (Long) v[2], (Boolean) v[3], (String) v[4], (Boolean) v[5], (String) v[6]);
            case 143: return new Records.Replies.CopyKeep((byte[]) v[0], (String) v[1], (Boolean) v[2], (byte[]) v[3]);
            case 144: return new Records.Replies.DeletedSpaces((List<Records.DeletedSpace>) v[0], (Boolean) v[1], (Long) v[2]);
            case 145: return new Records.Replies.SpaceBringBack((byte[]) v[0], (String) v[1]);
            case 146: return new Records.Replies.SpaceErase((Long) v[0]);
            case 147: return new Records.Replies.AppRename((byte[]) v[0], (String) v[1]);
            case 148: return new Records.Replies.MyPicture((String) v[0]);
            case 149: return new Records.Replies.AppCheck((byte[]) v[0], (String) v[1], (String) v[2]);
            case 150: return new Records.Program.Store((Records.DataHeld) v[0], (String) v[1], (String) v[2], (String) v[3]);
            case 151: return new Records.Program.Clear();
            default: throw new IllegalStateException("no record " + id);
        }
    }
}

@SuppressWarnings("unchecked")
final class MessageMaker extends Maker {
    static final MessageMaker ONE = new MessageMaker();

    @Override
    public @NotNull Typed make(int id, @NotNull Object[] v) {
        switch (id) {
            case 0: return new Records.CallMedia.Audio((byte[]) v[0], (byte[]) v[1]);
            case 1: return new Records.CallMedia.Frame((byte[]) v[0], (byte[]) v[1], (byte[]) v[2], (Long) v[3]);
            case 2: return new Records.CallMedia.Viewport((Long) v[0], (Long) v[1], (byte[]) v[2]);
            case 3: return new Records.CallMedia.Level((Long) v[0], (byte[]) v[1]);
            case 4: return new Records.CallMedia.Asked((Boolean) v[0], (Boolean) v[1]);
            case 5: return new Records.CallMedia.Key((byte[]) v[0], (Long) v[1]);
            case 6: return new Records.CallMedia.Camera((Boolean) v[0]);
            case 7: return new Records.Watch.Changed((Long) v[0]);
            case 8: return new Records.Watch.Reached((byte[]) v[0], (String) v[1], (Boolean) v[2], (String) v[3], (List<Records.SameName>) v[4]);
            case 9: return new Records.Watch.NewContact((byte[]) v[0], (String) v[1], (String) v[2], (String) v[3], (Boolean) v[4], (List<Records.SameName>) v[5]);
            case 10: return new Records.Watch.Renamed((byte[]) v[0], (String) v[1], (List<Records.SameName>) v[2]);
            case 11: return new Records.Watch.InvitationRefused((byte[]) v[0], (String) v[1]);
            case 12: return new Records.Watch.SpaceKeyRefused((byte[]) v[0], (String) v[1], (byte[]) v[2], (Long) v[3]);
            case 13: return new Records.Watch.MovedAtOnce((byte[]) v[0], (String) v[1]);
            case 14: return new Records.Watch.Invited((byte[]) v[0], (String) v[1], (byte[]) v[2], (String) v[3], (byte[]) v[4]);
            case 15: return new Records.BridgeSays.Control((Long) v[0]);
            case 16: return new Records.BridgeSays.Channel((Long) v[0]);
            case 17: return new Records.BridgeSays.Incoming((byte[]) v[0], (Boolean) v[1]);
            case 18: return new Records.BridgeSays.State((Boolean) v[0], (String) v[1]);
            case 19: return new Records.BridgeSays.Listening((Long) v[0]);
            case 20: return new Records.BridgeSays.ListenFailed((String) v[0]);
            case 21: return new Records.BridgeSays.Seen((byte[]) v[0], (byte[]) v[1], (Boolean) v[2]);
            case 22: return new Records.BridgeSays.ConnectFailed((Long) v[0], (String) v[1]);
            case 23: return new Records.BridgeSays.AdvertiseFailed((String) v[0]);
            case 24: return new Records.BridgeSays.ScanFailed((String) v[0]);
            case 25: return new Records.BridgeAsks.Accepted((Long) v[0]);
            case 26: return new Records.BridgeAsks.Refused((Long) v[0], (String) v[1]);
            case 27: return new Records.BridgeAsks.Listen();
            case 28: return new Records.BridgeAsks.Unlisten();
            case 29: return new Records.BridgeAsks.Advertise((byte[]) v[0]);
            case 30: return new Records.BridgeAsks.Unadvertise();
            case 31: return new Records.BridgeAsks.Scan();
            case 32: return new Records.BridgeAsks.Unscan();
            case 33: return new Records.BridgeAsks.Connect((byte[]) v[0], (Long) v[1], (Long) v[2], (Boolean) v[3]);
            default: throw new IllegalStateException("no record " + id);
        }
    }
}
