# Cardinal for Android

**The 2 line (branch `cardinal2`).** This app speaks to the 2 line's service
(`cardinal2`, node `fresh-start`, interface 5) and nothing else: a service of
interface 5, version 0.2.0 or later, else it says "Cardinal's service on this
phone speaks something this app doesn't." (D132). It is its own app beside
the 0.1.x one on one phone: app id `network.cardinal.client2`, named
"Cardinal Contact" wherever a person sees its name ("Cardinal" alone is the
network; the shared folder is "Cardinal Dev", as `~/Cardinal Dev` on a
computer, and so is its root in the phone's Files app), its providers'
authorities the app id's, its service program
`libcardinald2.so` (the node's `cardinald2`) run with `CARDINAL2_*`. What it
says of the phone's power and network (`conditions`) is held on one
connection while the foreground service runs, since it lapses when the
connection closes (D291). Recovery asks nothing of when the devices were lost
(D212). The drive runs `cardinal2` (`CARDINAL2_BIN`) and the app's package;
`DRIVE_PHONE_PORT` moves the phone's service off 17272. The survey of what the
2 line asks of the app is night-builds/2026-12-18.1/survey-android.md, and
what was built of it night-builds/2026-12-18.1/android2.md.

What the app shows of the 2 line, in the GTK window's words where clients.md
gives none: what a window MUST tell (watch events 4-7, `writes_wait`,
`secrets`, contested and frozen people and members, a group's frozen members
with Take them out, refused people added, carried work, a group handed on,
locked-out spaces with Let everyone in again; `Told.kt`); the device's key
for its secrets from the Android Keystore, given on standard input
(`DeviceKey.kt`, D147); after a loss, the count of reviews waiting, Review
your spaces, the marks on what a removed device wrote, “Not me, from this one on”,
Keep everything above them; Remove… on Your devices, with what the removal
leaves previewed before it is confirmed (D305; `Review.kt`), and of a lost one
"Could somebody else have used it?", each answer with what follows under it,
where only "Yes, or I'm not sure" is sent as `lost` (D374); recovery's new words proved before
the device forgets them, the ways back on a new phone (I lost my devices:
the 24 words with a contact's code, D341, the recovery sheet with its key
sent as typed, D312, or guardians; `WithHelp.kt`), Reach your people,
a removed device that pairs again; the always-on question at New group and
the note on every add (D166, D241, D280); handing a group on, a fresh start,
who was not added, with OK to put the note aside (D293-D295, D305), a
fresh start said as one (D305); requests to introduce; a recovery of the
person under way, and a change of guardians another device made, with
Object on an admin device (D292, D305); names: which leads, the same-name
warning, Calls themselves, ✓, Introduce as, the names sheet, People you have
seen (`Names.kt`); suites and moved conversations (`Suites.kt`). Model tests
for each; `tests/resources/replies` holds replies of `cardinal2` services,
read both ways against `ApiTable.kt`, copied from the 2 line's interface.md.

The Cardinal service, in the app as a foreground service, and a Compose window
on it. The window speaks the same interface as every other client
(`apps.md#the-local-interface`): one record of the base encoding
(`encoding.md`) to a message, over a local socket that keeps messages whole
(`SOCK_SEQPACKET`). The service is the same
program every platform runs, packaged as `libcardinald.so` because that is the
one place Android lets an app run a program from.

    scripts/build-daemon.sh     # needs the NDK, and ../node (or CARDINAL_NODE)
    ./gradlew assembleDebug
    scripts/drive.py            # the app in an emulator, against a real daemon here

As it is given to people, `./gradlew -PperPhone assembleRelease` gives an APK
for each kind of phone (arm64-v8a) and one for the emulator (x86_64), not
debuggable, unsigned, with what is never reached left out by R8
(`app/proguard-rules.pro` says what it may not touch, and why). Keep
`app/build/outputs/mapping/release/mapping.txt` beside each one given out: a
crash cannot be read without it. The drives reach into the app's files, which
only a debuggable one allows: with `-Pdriven` as well it is the same code,
debuggable, for them alone; put it where `scripts/drive.py` looks
(`app/build/outputs/apk/debug/app-debug.apk`).

`Base.kt` reads and writes the base encoding, tested against the node's
vectors (`app/src/test/resources/vectors/encoding.json`, from the node's
`vectors/`). Everything the app asks and reads is a typed record, generated
from the node's export of its tables (`interface/`, `generator/`;
`app/src/main/java/network/cardinal/client/wire/README.md` says how they
are asked and read): bytes stay bytes from the socket to the model, where a
key, an id or a voice is an `Id` and a conversation a `ConversationId`
(`Id.kt`), compared and kept in maps by their bytes. Hex is only what a
person reads, and what names one where the phone keeps text: a file or a
preference of the app's, an intent, a notification's tag. An answer that
comes in pages by position is asked for page by page and put together,
past an item too large for a message on its own (error 4 says which); a
conversation shows its newest 200 messages, with Earlier messages above
them where there are more (`before`). The drives (`scripts/cardinal_api.py`)
read the tables from the same export, as its text rendering
(`interface/interface.txt`). The way the app once asked and read, by the
tables' names, is only in the unit tests (`Api.kt`, `ByName.kt`), which
hold the typed way to it; its tables, `ApiTable.kt`, are copied row for
row from the spec by `scripts/api-table.py SPEC/apps.md`.
The phone's own `nc` speaks only streams, so a drive asks the phone's
service through `scripts/seqpacket.c`, built with the NDK (`ANDROID_NDK`).
What `libcardinald.so --store` and `--clear` write is one record in the
base encoding, numbered as a reply is (`ServiceLink.programSaid`).

A phone has no `cardinal` command. Where the service will not start, the
window asks its program what data it would start on (`libcardinald.so
--store`), and where another version wrote it says so in words and changes
nothing. Of an earlier version's data, Start again on this device says what
will be removed, asks first, and clears it (`--clear`); of a later version's,
or one it cannot tell, or data whose marker cannot be read at all, it offers
nothing to clear. Where the program stopped because a service already holds
its data, the last line of its log says so, and the window says Cardinal is
already running; where it could not lock the data at all, the window shows
the service's own words, which say what to do. Your devices is asked again
every few seconds while shown, since the service sends no news when a check
of a copy comes back.

The "+" beside a message offers Take a photo, Photo or video, and File. A
photo is taken by the phone's own camera app, into a file of this app's
cache handed over through the FileProvider, and goes with the message; Take
a photo is offered only where the phone has a camera and an app to take one.
Small pictures of pictures and PDFs in Files, and of pictures in a
conversation, are drawn off the window's thread (`ImageDecoder` and the
built-in `PdfRenderer`) and kept in the app's cache; a PDF is drawn only
where the phone keeps all of the person's files, so that showing a folder
fetches nothing. The copies in that cache go as the window starts, but for
those made within the hour; pictures once unused for thirty days, or with
their message; and a document another app changed that could not be saved
back is never removed, which the phone's log says (`Copies.kt`). Moving is by a long press and Move to…, with a folder
picker; Files has no dragging.

Versions… is on every file in Files, in People and Groups too (`history`,
`restore`): newest first, each saying who wrote it by name ("By Bo", the
version's `by`), or else on which of the person's devices, never an id. The
one there now has Open; an earlier one has Open too, which copies it out
with `save` and its `version` under the file's own name into the app's
cache (the conversation's folder where the file is shared), changing
nothing in the folder, and Restore. Recently deleted, in Files' More menu
(not in People or Groups), lists what `deleted` gives, with when, by whom
and its size, each with Restore (`undelete`, naming its id only where two
of a name were deleted there); what comes back beside another of its name
is said where it shows: "Restored as a (2).txt". The words are the GTK
client's; `DRIVE_ONLY=file_history` drives them alone.

Share with someone, in any app's share sheet, asks who: files with a message
(or words shared with them) are sent in a message, which also puts the files
in the folder shared with that person; files with neither are copied into
that folder, and the conversation shows nothing.

A conversation with someone and the folder shared with them are one space,
so each leads to the other: the folder button in the conversation, and
Shared files on the page of a call with them, open the folder, found by who
it is shared with as the service lists it; a shared folder has Open
conversation. A call stepped aside for this stays in a bar at the top, with
Back to call. A group's files are not in the one folder yet, so a group has
neither.

New messages are told of as any messaging app tells of them, with the
window closed: the foreground service, not the window, watches the Cardinal
service (`watch`), and on each change asks `conversations` and `groups`, and
`messages` only of a conversation that changed and has something unread.
Each conversation has one notification on the Messages channel
(`messages-alert`: high importance, the phone's own notification sound and
vibration, a banner), in Android's messaging style, with a long-lived
shortcut so that it is an Android conversation and the phone's own settings
for it apply. A message told of with the screen off turns it on for a few
seconds. The first channel, `messages`, is deleted: a channel made quiet on
a phone cannot be raised again by the app. "Quiet message notifications" in
Settings posts on `messages-quiet` (low importance) instead, with no sound,
banner or wake; copies from other devices are always told of there. Reply
on it sends with `say` and shows the reply in it; Mark as read sends
`mark-read`. It goes when the conversation has nothing unread, whichever of
the person's devices read it. Nothing is told of the person's own messages,
of the conversation open on the screen, or of a message told of before:
those told of are kept in the app's preferences (`notices`), so a restart
tells nothing again. The conversation open in the window is marked read
(`mark-read`), and not told of, only while the window is in the foreground
and the screen is on, which is asked again as it is marked
(`isInteractive`): the screen going off ends it at once, though Android may
pause the window later or not at all, or say so only after a message has
come. It starts again as the window is resumed, or at the person's touch,
and not as the screen comes on for a notification: lit just after it went
off, before the lock screen came, Android resumes the window behind it. A
message that comes with the screen off is told of and left unread. On
first start, and after setup, what is there is
noted and not told of, nor anything written before then that comes in
later, as a new device catches up. The lock screen shows "New message" or
what was said, as the phone's own setting for sensitive notifications says.
A call that rang here and was neither answered nor declined here is told of
as missed, with Call back; one answered on another of the person's devices
looks the same, and is told of too. Where the person said no to
notifications, nothing is posted and all else goes on.

The service says nothing when an always-on device is new, and shares it by
itself only with groups where everyone else is the person's contact (D75). So the window notes the always-on devices it has seen, in
its preferences, and asks once about one that is new which groups to share it
with. Opened for the first time, it notes what is there and asks about none. A group it already names itself in comes ticked; unticked, Share stops it there.

Where the service says to ask (`network`, `ask`), a quiet row at the top
of Chats asks "Is this your network?", with "Yes, it's mine", No and ✕,
which puts it aside here for that network; left unanswered it is a no, as
the service takes it (D76). The answer is the service's to keep, for all
the person's devices. Settings › Network says which network this is and whether it is
the person's, with the same question as a switch; asking routers on the
person's networks, for all their devices (`router`, `on`) and for this one
(`this_device`); and "Let others see when I've read their messages"
(`read-markers`), on unless turned off, shown only where the service can
say. A phone usually cannot read its router's hardware address, and then
the service says it cannot tell which network it is on: Settings says so,
plainly, and offers nothing to mark. A `test-router` file in the app's
folder names the router the service is to see, for tests, and then a router
asked is on loopback, where nothing answers.

A `test-environment` file there gives the service its own settings for
tests, a `CARDINAL2_TEST_…=value` on each line.

Storage in Settings ends (D85) with, for each space this phone holds,
"Files X, history Y, log Z" as `space-usage` counts them for what the phone holds;
"Keep history for N days" (`keep-old`; 30 offered, this app's suggestion,
and the service keeps one period for every space on the phone, so
conversations follow it too) and "Keep all history"; and "Empty now on this
phone" (`history-empty`, every space), asked first. The app reaches only
this phone's service, so it says "on this phone" and never offers the
person's other devices.

A phone asleep runs no timers, so the foreground service tells its Cardinal
service what Android sees (D86): `wake` when the screen comes on, when
Android leaves its idle for a while, and when the window opens;
`network-changed` when the default network comes, goes or changes; and
`conditions` (plugged in, metered) when either changes, so that the phone
helps others only while charging on a network that is not metered. A burst
of these is said once it settles, nothing more often than every 10 s, and a
wake not again within 30 s (`Nudges`). The service sees the phone's
interfaces by name alone, and the emulator's carrier network is `eth0`; so
the app names its mobile carrier's and VPNs' interfaces from
ConnectivityManager (a VPN tested first), in `files/interface-kinds`, named
by `CARDINAL2_INTERFACE_KINDS` (node 747c45f, D316): written whole before
the service starts and whenever any network changes, mobile data under
Wi-Fi included (`InterfaceKinds`), of which Android tells only an app with
CHANGE_NETWORK_STATE, a permission it gives without asking. The service then offers neither a
carrier's address nor a VPN's before a local network's. The drive's
`interface_kinds` checks it on the emulator, with the test app `vpn/`
(`./gradlew :vpn:assembleDebug`), a VPN that carries nothing. Once there is someone who can call,
and at the end of Settings under Calls, the window asks "Let Cardinal ring you
while the phone sleeps" (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), and Calls says
whether Android allows it, and, where Android 14 or later does not let a
call fill the screen over the lock screen, says so with a button to its
setting. A call rings on its own Calls channel with a full-screen intent. Where
the phone's settings would keep that from showing or sounding (notifications
off, Calls off or silent), Chats and Calls say that the phone won't ring, with
a button to the setting (`RingOff`); Not now puts the line above the chats
aside. Whoever calls hears the ringing tone of the phone's country until
someone answers (`Ringback`). An `asked-sleep` file in the app's folder says the
question was asked. About a person says plainly whether they can be reached
now, as `contact-status` says: Reachable now, Looking for them now, or when
they were last seen (a known path last confirmed), and under it whether they
are a neighbour (`neighbour` on their devices).

Hosting a trusted contact (D87) is at the end of About them, as `hosting`
says it: Host <name>, with each device that can host (`devices`) checked,
saying whether it is reachable from outside or only through its own
sessions, what it gives (a mailbox, introductions, relay) and what it sees,
and "<name>'s trusted contacts will learn where these devices are." before
Offer (`host-offer`); greyed, with the service's `why_not`, only where no
device can. After Offer, what `host-offer` said the devices together see.
An offer to this person shows what the host's devices see (`sees`), with
Accept (`host-accept`) or Decline (`host-end`). A hosting shows its devices,
its quota and the envelopes waiting, each device serving it (`serving`) as
the offer lists them, with End on either side, and Change limits on the
host's (`host-offer` again with the new numbers). Settings lists whom the
person hosts and who hosts them, the same way.

Each offer is also in the conversation with the host (`HostCards.kt`),
wholly as `hosting` says it: every offer, ended and declined ones too,
stands just after the message its `after` names (before every message
where there is none, and by its time where that message is not shown),
so every device of both shows the same in the same place. Only the
newest offer to this person, still open, is a card: "<Host> offers to
keep your messages while you're offline." with Accept, Decline and More
info, a sheet with no actions of its own (what it gives in a sentence,
the devices by name, What <Host> can see, and ids only under Technical
details). Every other offer is a centred line with its time
(`offered_at`, `accepted_at`, `ended_at`): "✓ <Host> keeps your
messages", "You declined <Host>'s offer", "<Host> stopped keeping your
messages" (or "You stopped…", as `ended_by` says); to the host, "You
offered to keep <name>'s messages · Waiting", "<name> accepted", and so
on. The open offer is also the conversation's line in Chats, counted as
unread, and nowhere else: Connection and Settings show hostings, not the
question. A new offer is told of once on the Messages channel, "<Host>
offers to keep your messages", opening the conversation; the foreground
service asks `hosting` on each change for it, and keeps which offers it
has told of.

Keeping a copy of each other's things (D331 to D333; `Storing.kt` has the
words and what they are drawn from, `StoringPages.kt` the pages) goes the
same way: a line in Details for what each keeps of the other's, which leads
to a page of its own (Keeping copies), and the offer beside it, greyed with
the service's `why_not` where no device can. The offer says what is kept
(`keeps`), takes how many GB, up to how much each device keeps, on which
devices (`can`), and what the other is told (`sees`). To the one offered it
is a card in the conversation, with `sees`, "Yes, thank you" and "No
thanks". A change is a new `store-offer`, with no new yes; Stop says first
what it leaves, counted only where the service's figures tell; what was kept
stays the days agreed, and may be deleted at once. Help *name* come back…
is there too: the code that anyone they know can show (`help-back`), which
brings back everything kept for them (D341).

Settings › Storage begins with whether there are enough copies: one sentence
from `status`'s `copies.tally` (`enoughOf`), who keeps them beneath, and,
where there are too few, Add a device, or Ask someone to keep a copy, which
opens the conversation with the words in its field and sends nothing. Where
the service has not counted, it says "Not counted yet." and never that all is
well; where nothing is large enough to count, whether anything but this
device keeps the rest. Two numbers say how many copies are wanted
(`copies`), sent when the pressing stops, and Let Cardinal choose gives
both back (`unset`). A phone that is full and holds the only copy of
something (`old`'s `only_here` or `unchecked`, D353) says so on Chats,
once, and there until it is so no more, with Look again (`free-space`);
nothing offers to remove it anyway.

The design language (`../ui-review`, and `glossary.md` here) decides the
words and places: Chats and Files, as a bar or, from 600 dp, a rail;
New chat (Invite someone, Use an invitation, New group); a
conversation's Details, with Connection a level down; Settings in parts,
with Devices and Recovery (guardians) among them. `GlossaryTest` fails
on a word from the glossary's Never list in an everyday string.
Conversation text size is one value per device (DataStore): a pinch with
two fingers on the messages, Settings › Conversations, or Text size… in
the conversation's ⋮ menu. Back on a call steps aside to its
conversation; leaving the app on a video call keeps it in
picture-in-picture.

How a person is reached, under their name, says "Connected nearby, on this
network" where the service says `nearby`. Where it says what they are told
of the person's always-on devices (a person's `reach`), About them ends with
whether to tell them, each one named to them with Take out, and the no the
person gave (D75); the service answers what became of it (`named`), which
the window says in words.

Add a device, on Your devices, types the code a new device shows, and
chooses the power it joins at: "It can add and remove my devices too"
sends `pair-type` with `admin`. The new device, while its code is on show,
asks `pair-status` each second and says that power before it joins ("This
device will join as an admin"), or why the pairing stopped.

Where one device cannot find the other (another network, no looking on the
local one), each side has a collapsed Advanced, closed at first: beside a
code on show, this device's addresses (`pair-show` `addrs`), each on a line
of its own with Copy; under Add, an optional address for the new device,
sent as `pair-type` `at` (nothing sent where it is empty). The service's
refusal is shown under the field as it says it.

Every page of adding this device has a way back (D315). The name step's
Back (the button, or the system Back) returns to the start and asks
nothing. The page with the code has Cancel, and the system Back: each stops
following the pairing, asks `pair-stop`, and returns to the start. Where
the device is already being added the service refuses; the refusal is said
on the page, which stays. A service without `pair-stop` (unknown request)
is left all the same, and its code is not brought back. A pairing that
failed says why ("Adding this device did not finish.", then the service's
reason as a sentence of its own), shows the code no more, and offers Show a new code
(`pair-show` again, with the name given before) beside Back. A window
opened while a code is on show shows it again and follows it, with its
addresses under Advanced from `status`'s `pairing` `addrs`.

Guardians are on Your devices, as the service has them (D77-D80). A person
asks contacts they trust to be guardians (`guardians-ask`); each accepts on
their own device, under People you guard (`guarding-accept`), and the page
says who accepted and who has not answered. Someone who changed their guardians and
no longer names this person is said there too, in the service's words:
"Ana no longer needs you as a guardian" (`no_longer_needed`). The first guardians are chosen
with the 24 words; a later change asks none, and waits for the guardians in
office to confirm it (`pending`), which the page says, from the service's
`changes`, with "It is not me". A recovery of the person's under way is a
warning with "It is not me" too.

For the people they guard, a guardian gives a recovery invitation, as text
and a QR code (`guarding-invite`). A recovery of someone shows the five
words its new device shows; Agree and, after the wait, Confirm first show
the service's warning (`caution`), word for word, and go on only with "I
understand" ticked and the five words typed as the person reads them.
"Never confirm this one" is for a recovery the person says is not theirs,
or a new device they lost; a change of their guardians is confirmed the same
way, without words. In Add someone, a new device's invitation made before
it knew whom it recovers asks whom it is for, of those guarded (`for`).
Someone whose guardians recovered them says so, quietly, under their name
in the conversation (`recovered`), in words the app makes from the fields:
the guardians' wait (`recovered_delay`) and the phone's own day they had
chosen them by (`recovered_seen`; the service's text gives UTC's).

On a new phone, "I lost my devices", then "My guardians can help", takes a
guardian's invitation, pasted or scanned, or makes one for a guardian who is
there; then it shows the five words to read out and how far it has come, as
`recover` says. Another guardian's invitation can be added, or one made
here. Once it is in effect, it asks when the devices were lost where the
recovery removes any (`lost_devices`, `lost_at`) and finishes; with no
account given back yet, it asks plainly before going on without it. The new
24 words come next, then "Pair your other devices again". A recovery under
way is taken up again when the app opens.

The other way, "I have my 24 words", takes the words and a code from someone
the person knows (`restore-with-help`, D341; `WithHelp.kt`), or leads to the
recovery sheet. The words are held in memory while the page is shown and go
with it: the field asks the keyboard neither to learn nor to guess, the list
of recent apps keeps no picture of the page (Android 13 and later), and
nothing writes them. Where nobody who answered has the person's files and
people, the service has changed nothing and the page says so: a device that
still works is to add this one, and only "It is gone", confirmed with a name,
sends `all_gone`. The service makes the new device's name up, so the app
renames it as this phone afterwards. Their list of people did not come back
then, so Chats says "Getting back: Reach your people", which lists those in
the groups that come back who are not contacts, each with Invite… and Ask to
meet, until Done. Back with everything, by a code or by the sheet, "Your other devices" comes
first (`OtherDevices.kt`): each by its name, still theirs and receiving
everything, with Remove… and "I still have it" (`recover-steps`, D296), and
a line above the chats leads there until each is answered.

The one who helps shows the code from
Details, "Help Ana come back…" (`help-back`, D338, D343; `FarAway.kt`): a
page and no dialog, since the code ends when it is closed
(`cancel-invitation`), by Back or by the window going.

An invitation says under it where it works (`invite`'s `nearby`,
`could_pass_on` and `through`, D348). "Make it work from anywhere" makes it
again with `from_afar`, for that one alone. Using one while none of its
maker's devices is on (error 7) goes on trying every 20 seconds, as
`cardinal2 accept` does, with Stop. The waiting is the page's, not the
service's: it ends with the page. A helper's code is not waited for: it is
good only while the one device that made it shows it.

After a loss, what the lost device did in groups is at the top of Chats
(D334, D338). What stands is under "What a device you lost changed in your
groups. Undo any of it that wasn't you." (`recover`'s `kept_changes`): each
with what it did, an Undo (`recover-undo`) where `can_undo` and else the
service's `undo` sentence. Whom it added is beside it (`kept_members`), with
Take them out where the person may, and else whom to ask. OK puts away those
shown and no other (`recover-kept-seen`). A change that waits is said in its
group, with Review, where its card has Keep and Not me; a hand-on that fell
with the device is said there too, and its Yes makes it stand
(`group-confirm-move` with `to`). Removing a device says all of it before
(`preview` with `lost`) and after.

In a group, its owner may take down what someone else wrote: Remove for
everyone…, asked first (`delete-message`, D335). For everyone the message
gives way to one quiet line, with Put back (`back`) for the owner; no
notification tells of it, and a reply to it says that it was removed. The
service does not say who took it down, so the line names the owner of now.

A call with more than two people is a call in a group made for it (D92 to
D94), and all of this is shown only by a service whose `hello` says `api` 3.
New chat › New group call picks two or more contacts and calls the call
group whose members who have not left are exactly them and the person
(`for_call`, by `group-members`), or makes one (`group-create` `for_call`)
named by the names they suggest for themselves, the person's own first,
never a petname. Call groups are not among the chats: they are under Calls
at the end of Chats, most recent `last_call` first and those with none on
this phone last, each shown by its members as the person names them ("Bo,
Cy", "Bo, Cy and 2 others"), with how and when its last call ended, a call
button, and Remove from calls (the usual Leave group…, which says that its
messages and files go with it). One offered is there too, with Join and No
thanks ("Missed group call from Ana" where it was missed). The app never
leaves a call group by itself. A group call that rings is headed by the
caller, their picture and name, where the service says who rang (`caller`),
and otherwise by the group as shown; under it "Group call with Bo and Cy"
(the others, the person and the caller left out), "Looked after by Ana"
(`admins`), and where answering joins the group (`joins`), "Answering adds
you to this group.", which is what lets Answer send `join`; where the
service asks about the always-on device (`reach.ask`), Answer and share it
and Answer without sharing it send `call-answer` `reach`. Its notification
says "Ana is calling" over "Group call · Bo, Cy".
On a call between two, Add people picks contacts, says in one sheet that
a group call with everyone is started, this call ends and everyone is rung,
and then finds or makes the call group, ends the call and rings it. On a
group call, Who is in it lists the members, each On the call (a voice heard
from them) or with Ring for a contact (`call-start` `ring`), and Add people,
greyed for a member with who can add people, adds contacts who are not in
it after saying they can read what the group holds, and rings only them. A
call group's Details has Keep this group for its owner and admins
(`group-set` `name` and `for_call` false, in one request). Make admin is
beside a member for the owner and admins; Owner and Admin are said beside
names. `DRIVE_AREA=calls` drives these among the calls (`group_call`,
`group_ring`, `call_add_two`, `call_add_group`, `keep_group`, `calls_list`,
`make_admin`).

Nobody is taken out of a group in place: its owner moves it on, to one that
carries on without them, and everyone else's devices follow by themselves.
In About a group, the menu beside a member has Take out of the group… (for
its owner) and Change role… (reader, member or admin; an admin may only give
a higher one, and a lower one is the owner's and moves the group on too).
Each asks first, says what it does, and sends `group-remove` or
`group-role`; whatever the service says against it is shown as it says it.
A group on show is followed to its new id (`was`), on the same page. Those
taken out are named beneath its members (`taken_out`).

Under a group's name, quietly: who moved it on and what that changed, from
the service's `moved`, with OK, which clears it (`group-moved-seen`); not to
whoever moved it. Where another of the person's own devices moved it and
nothing of theirs keeps that yet (`confirm`), it asks, naming that device
(`device`): "Your phone handed Garden club to Bo. Was this you?", each move
that waits shown, oldest first (`to_confirm`). Yes keeps exactly those shown,
named by the groups they left and went to (`group-confirm-move`'s `moves` and
`to`), whatever becomes of that device; one that came after the line was
drawn is not kept. No leads to Your devices, to remove it. That it has ended here, with the service's reason
(`ended`), when the person was taken out: it is then kept to read, with no
field to write in and no call, and the list says Ended. Where it moved on to
a group of a kind this version cannot read (D112), the service's reason is
"Update to follow Garden club", said as it is, and the list says Update to
follow. What the person wrote on this device that the group it moved on to
did not carry (`held_back`, D106): "2 things you wrote were not carried into
Garden club when it moved on.", with Send again (`group-post-again`), which
sends it into the group as new messages written now; nothing is sent again
on its own. What was not carried and their role there no longer lets them
send again (`not_posted`); and the person's own changes that did not take
(`did_not_stand`), each with what it was for (`did_not_stand_changes`). A
reader sees, in place of the field, that they can read the group and not
write in it. The words are the Linux window's, and plain functions
(Succession.kt), tested in SuccessionTest.

Leave group… asks the service first what leaving would leave behind
(`group-leaving`, D89). Where an owner would leave others with no admin
(`choose_admin`), it asks "Who looks after Garden club?" with the members to
tick, and goes on only with one chosen; where the phone has been passing
messages between two members who share no always-on device there
(`relayed_for`), it says so by name, that they may not reach each other,
with Leave anyway; otherwise it asks plainly. It then sends `group-leave`
with those chosen (`admins`) and `anyway`. In About a group, each member says
how what the person writes gets to them (`reach`: directly, through their
always-on device, through another member, or not at all), and the
conversation says quietly, above the entry, "You can't reach Kids right now:
nobody in Garden club connects you." of each member nothing connects the
phone with (`none`, or `reaches_you` false the other way). The groups the
person left and may come back to (`groups`' `rejoin`) are at the end of
Chats under Groups you left, each with Rejoin (`group-rejoin`). The words
are plain functions (Leaving.kt), tested in LeavingTest; the spec's word
"host" is "always-on device" here, as the glossary says.

Bluetooth (`carriers/ble.md`, D74) is optional, in Settings: two switches,
"Bluetooth: find people nearby with no network" and "Also while Cardinal is
closed", for the service's three modes, `off`, `open` (on while Cardinal is
open) and `always`. Turning either on asks for the phone's Bluetooth
permissions first (on Android 11 and earlier, location); refused, it stays
off and says so. Why it cannot be used (`why_not`) is said under them, as
the service says it, even while off (Model.kt, tested in BluetoothTest);
after a switch the page asks again for a few seconds, until the radio is
on or says why not, and while it shows Bluetooth switched on it asks every
two seconds, since the service says nothing when the radio comes on or
stops. Permissions given meanwhile are told to the radio's
driver when the window opens, since Android tells nobody. The
service cannot reach Android's Bluetooth, so the app drives the radio for
it (`Bluetooth.kt`): the service listens on `files/b`
(`CARDINAL_BLE_BRIDGE`), and the foreground service keeps one connection
to it, on which the service asks to listen, advertise and scan and to open
channels, and the app says what it sees; each L2CAP channel, opened with
the insecure calls since the link session proves and encrypts, is one
more connection whose bytes are copied both ways. Its messages
are records declared in the node with the interface's and generated with
them (`Records.BridgeSays`, `Records.BridgeAsks`), each with its length
before it, read strictly on both sides. The app and the service are of one
build: each says the bridge's version first, and one that hears another,
or anything that is not one of these messages, refuses it; Settings then
says the two are of different versions, and nothing half works. The service
makes the advertisement's bytes, and the app sends them as they are: one
extended advertisement that carries every tag, and no legacy one. The
app's `state` says whether the phone sends extended advertisements
(`extended`, Android's `isLeExtendedAdvertisingSupported`); one that does
not is too old for Cardinal, and Settings says so, with the switch off
(`too_old`). A failed
scan is told to the service, which shows why and starts again. On
Android 10 and 11 a scan goes on in the background only with location
allowed: the service then runs with the location foreground type too
(Android 12 and later need no location). While the
window is shown it watches the service with `window`, which is what
"while Cardinal is open" means to the service.

    APK=app/build/outputs/apk/debug/app-debug.apk scripts/two-phones-bluetooth.py

runs two read-only emulators, which share Bluetooth through the emulator's
netsim and nothing else: Ana invites with an address that leads nowhere,
Bo takes the invitation up over Bluetooth, they write, the app stops and
opens again on both, and they find each other by their tags. Then Bo's
phone starts again on nothing and is paired to Ana's over Bluetooth alone:
its window shows the code, Ana types it as an admin's, and the new phone
says it will join as an admin before it does. A first meeting that breaks is
tried again, up to three times, and the last line says how many it took.

`drive.py` starts the emulator read-only, so it changes no saved phone. It reads the
phone's QR code off a screenshot with `read_qr` from `../client-gtk`
(`CLIENT_GTK` names it elsewhere), which it builds there with cargo first
and finds where cargo puts it; `READ_QR` names one already built. The emulator's camera shows a scene
of its own, so the scanner is opened but never reads a code there.
The photo is taken by the emulator's camera app, on its virtual scene.
`scripts/drive.py --list` prints the drive's parts with their area words
(the node's: basics, files, groups, recovery, contacts, reach, calls,
settings, apps). `DRIVE_ONLY=files,polish` drives those parts, and
`DRIVE_AREA=groups` the parts of an area, each after the setup (the smoke:
setup, an invitation, a message each way; `DRIVE_ONLY=setup` runs it alone).
Each part sets up what it needs, so it runs alone as well as in the full
drive. Each prints `TIME <part> <seconds>`, and the run ends with a table.
A part that times out or stops is a failure and the drive goes on to the
next. With neither set the run is the release run, where a part that
cannot run here fails, saying why; otherwise it is said as a skip. An
emulator that does not boot, tried twice, is said as such and the drive
exits 3, no test of the app having run.
The call with the Linux window gives the window a session bus of its own, so it
shows at once where the desktop portal cannot start, and clicks Answer where the
window says it is (`CARDINAL_UI_BUTTONS`).
`CARDINAL_TMP` says where the daemons' homes are made (`/tmp` if not given),
and `DRIVE_ONLY=groups,d89` drives groups and leaving one and coming back (D89).
`DRIVE_ONLY=could_somebody` drives a lost laptop nobody else could have used,
and a tablet somebody might have, with Keep everything (D374).
`DRIVE_ONLY=far_away,words_help,lost_groups,taken_down` drives people far
apart, back with the 24 words, what a lost device did to groups, and a
message the owner takes down; `storage`, `kept_back` and `full` copies of each
other's things, how many there are, everything back from someone who keeps
them, and a phone with no room; all but taken_down
each in a session of its own.
There a host is at this computer's loopback, which a test takes for an
address of the whole internet, and the phone reaches it through `adb reverse`.
`DRIVE_ONLY=succession` drives groups that move on, with the phone
as one member and Sam and Bo here: Sam takes Bo out, and the phone follows
and keeps talking; Sam lowers the phone to a reader, then takes it out, and
its Choir has ended; then the phone's own group, worked by taps. `DRIVE_ONLY=notify` drives
notifications: with the app in the background, Sam's messages, a group's,
Reply and Mark as read worked in the notification shade, a message waking
the screen, Quiet message notifications in Settings, and a missed call.
`DRIVE_ONLY=hosting` sets the phone up as Grandma: unplugged, it cannot host,
and says why; plugged in behind the emulator's NAT, it offers Sam
introductions and relay and no mailbox, and ends it; then Sam's device,
plugged in and no host, hosts the phone the same way; then, reachable from
outside, with a mailbox: each offer accepted with what Sam's devices see in
full, an envelope from Ben left there while the phone is off and collected
when it is back, then End. Each offer is a card in the conversation, told
of in a notification: one declined from the card, one accepted from it;
a second device of Grandma's, on this computer (paired through the
emulator's 10.0.2.2 and an `adb reverse` of its port), sees each answer
without doing anything.

## The simplified specification

The app is built against node `simplify` (interface 4, `interface/FROM`),
whose devices reconcile only with each other: a device on 0.1.29 or before
and one of these sync nothing (D113). Your devices says so under such a
device of the person's, as `devices` gives `old_software`: "Runs an older
version, which cannot sync with this one: update it".

Nothing is public (D102): what a service still sends as `public` is not
shown. A new group sends its name and its people, and no `history` (D111).

Programs on the phone use the person's things through the application
interface, and the service asks the person through the window
(`app-questions`, Apps.kt): the question comes over whatever is shown, the
oldest first, in the service's words. A program is asked about once (D366,
OneQuestion.kt): `asks` `applications`, each with its own sentence and how
much of the person's is there already, and Don't allow, Choose which… and
Allow. Choose which… has a tick for each space, and what is ticked is sent
as `spaces`, an empty list where none is: left out, it would be all of them.
A service from before asks for one space at a time (`space`, `new-space`,
D105), and is drawn as it was. What an app
asks to share, copy, delete or leave has a dialog of its own (Asking.kt),
which stays until the service is done, and says why where it could not, the
question still waiting. `share` offers Share it and Send a copy (D368), then
with whom, and for a share what they may do; a copy goes to one conversation
or group, and `send-copy` is that choice alone. With nobody to pick it says
so, with Invite someone in place of a Share that could not be pressed.
`leave` (D367) is "Delete *name*?" where it is the person's alone, and
"Leave *name*?" where others keep it, with who looks after it where that
must be said, and whom leaving may put out of touch. For how many days it can
be brought back, whether it ended for the person, and who would have to add
them again come from the service (*leaving*, D369), and are said by
`deleteSays` and `leaveSays` and nowhere else. Settings › Applications asks
the same question, by a row that says Delete… where nobody else is in it
and Leave… otherwise. A copy in a conversation is a card (`CopyCard`): Keep it,
Add to *name* or Keep it in…, then In *name*, which opens an app here that
was allowed such things. Once
answered, the app that asked comes to the front again, where it is what
brought this window up, as Android names it (`Activity.getReferrer`), and
nothing else ever does.

Settings › Applications (Allowed.kt, AllowedPages.kt) is a page for each
question, a step at a time, as Android shows what apps may have. The first
page only opens others:

- **Programs you allowed**: each program, on which device only where it is
  on another too, and what it has (`approvals`). Its page has a row for each
  application, with All, Some or None; that row's page is the one place to
  choose (`approval-set`, `approval-revoke`), also for what was refused.
  *Take everything back* is at the foot, and the package under Details. An
  approval of one space, from before D366, has Take back on the program's
  page.
- **Your things**: the spaces, by application, with how many. A thing's page
  has who is in it (`app-members`), a switch for each program that may see
  it, Rename… and Leave… or Delete…. What was joined and no program was given
  (`app-taken`) is among them: a thing whose programs are None.
- **Recently deleted**, with how many; it is not in Settings' own list.

A change shows at once and is sent after those before it (`allow`); what the
service then says is drawn, and a page whose subject is gone closes. A switch
turned off on a thing's page, for a program that has All, leaves it the
others as chosen, which the window says: new ones only if chosen. The drive's
part `allowed` walks it all with much in it.

A space of an application that someone shares (`app-offers`) is told of
once in a notification, and is a card on Chats: who shares what, in which
application, and Join or No thanks (`app-join`, `app-decline`; SharedSpaces.kt),
asking of the always-on device as a group does. Join opens it, under Apps.
Leave… (`app-leave`), on a
thing's page, says what happens for the others in it. Rename… there gives it
the person's own name, on all their devices
(`app-rename`, D370); where others are in it, that they keep theirs, and
that whoever it is shared with later gets this one, is said before it is
given (`RenameDialog`). Spaces are told apart by their ids, as two may have
one name, and a question that waits is drawn afresh as the name changes.

**Apps** (D372; AppsPage.kt, `look/` and the library in `native/`) opens the
space of any application itself: lists, chores and recipes by the looks that
come with this, any other by the look in the space, or by an arrangement made
of its document. The library is the node's `crates/opens` and `crates/look`,
which the Linux window uses too: `opens` speaks the application interface over
`app-window`, as a window that needs no approval, and `look` says where each
box of a page goes. Kotlin measures the words, draws the boxes and hands over
what is tapped (`Look.ask`, one JSON question at a time). The look picked for a
space on this phone is a file in `files/looks`, named by the start of its id;
`from-lists` beside them holds what the app for lists had, as it steps aside.
Sharing, copying, renaming, leaving and deleting are asked by the dialogs
below, with no program named. What is typed into the sheet and looks like the
24 recovery words is not saved until the person says so again; it is kept in
no log and no state of the activity. A change that waits to reach somebody is
said at the foot of the page (`members`' `waiting`).

    CARDINAL2_BIN=…/cardinal2 LOOK_EMULATOR=5596 scripts/apps.py           # Join to a recipe, timed, and the rest by finger
    CARDINAL2_BIN=…/cardinal2 LOOK_EMULATOR=5596 scripts/apps_pictures.py  # a phone and a tablet, light, dark, small and large words

    … scripts/apps_kinds.py # each application once with its spaces below it, and Back to where one was opened from
    … scripts/apps_days.py  # every kind of field on the sheet: days, times, choices, switches, files; and what is opened
    … scripts/patterns.py   # a pattern ticked by finger: one large target, one back, the screen on
    … scripts/apart.py      # the same pattern on two devices that cannot reach each other for a while
    … scripts/bring.py      # a PDF and photos brought in with an AI's answer; needs :sharer:assembleDebug
    … scripts/apps_photo.py # a photo chosen for a recipe says nothing to the others of where and when it was taken; needs Pillow
    LOOK_MEMORY=2048 LOOK_CORES=2 … scripts/many.py     # 600 rows on a slow phone, timed
    CARDINAL_TRIAL=…/app-trial.apk … scripts/beside.py  # the trial beside the app itself

drive it on an emulator of their own (`apps_phone.py`), with people of
`node/crates/look/scripts/people.py`.

**What somebody was writing stays** when Android takes the app away behind
another (`Kept.kt`). What is typed into a conversation is in a file of the
app's (`no_backup/drafts`), which no backup and no move to another phone takes
along: it goes as the message is sent or the field cleared, and with its
conversation. The page that was open, a message being answered or changed,
the list that was open with what its sheet has and the space has not yet, and
the forms for a list, a group, a name or an invitation are in the state
Android keeps of the screen (`rememberTyped`, `AppModel.whereNow`,
`Stage.left`), until the person closes the app. Not kept: what looks like
recovery words, or half of them, and what holds an invitation (`mayKeep`);
and nothing of the fields that ask for those, for a code or for a key, which
are never `rememberSaveable`. A new field that may hold a secret is not to be
either.

    … scripts/kept.py       # the app taken away behind, from the recent apps and from its icon; turned; the phone started again

**Pages are brought in** (D373; `look/ImportPage.kt`, `look/Pages.kt`, `native/src/bringing.rs`)
by the node's `crates/import`. What was picked is kept in files at every step, so
that Android may stop this while the person is in an AI's app. There is one import
at a time, and Apps shows it until it is put in or given up. Pages of a PDF are
drawn here at 2400 dots, and photos are turned upright and made no larger than that.

**A trial that stands beside the app** is a build type of its own:

    ./gradlew assembleTrial

It has its own id (`network.cardinal.patterns.trial`), name and icon, and none of
the app's links, share targets, permissions or port (`src/trial`). It has only Apps,
an identity made for trying, and examples in it. It reaches nobody: its service
listens on this phone alone. Never hand out the debug build for trying: it has the
app's own id, and goes in over it.

Recently deleted, there (D369, Deleted.kt), lists what the person deleted or
left that this phone has not erased yet (`deleted-spaces`): the days left
on this phone, what Bring back does (`space-bring-back`) or who can add them
again, and Erase now… (`space-erase`), whose dialog says what it does and
does not reach and asks for the 24 words. They are typed hidden, by a
keyboard that does not learn them (`RecoveryWords`, which removing a device
uses too), go to the service, and are kept nowhere, nor in the picture of
recent apps. One left before there were deletions has Clear away alone.

The person's own picture (D371, OwnPicture.kt) is beside their name in
Settings: Choose a picture, Take a photo (the phone's own camera app, as in
a chat), Change and Remove (`my-picture`), and beneath, who sees both. A
dialog cuts a square of it, dragged, sized and turned; a photo comes upright,
and is kept nowhere once it is read. It is made as large as looks well in the
16 KB the service takes, by the rule the Linux client has. Their own picture
stands for them wherever they are listed themselves. A contact's Details say
whose the picture is (`own_picture`): Their picture, with Use this picture,
which keeps it when they change theirs, or Your picture for them, with Use
theirs again. A picture that cannot be opened, or says it is larger than any
is, shows the initial.

A program of another app reaches the service through this app, since the
service's sockets are in the app's own folder (ApplicationBridge.kt;
`applications.md` says how an app's developer uses it). It binds to
ApplicationBridge (`network.cardinal.apps.APPLICATION_INTERFACE`, the one
AIDL file `IApplicationInterface.aidl`) and calls `connect()`; the app
learns its user from Binder, names it by its package and the SHA-256 of its
signing certificate ("org.example.calendar 3b0c…"), and hands the service
one end of a new `SOCK_SEQPACKET` pair with that name over the service's
bridge (`CARDINAL_APP_BRIDGE`, `files/a`): one record `{1: name}`, the
descriptor beside it (`SCM_RIGHTS`), answered `{0: 0}` or `{0: error, 1:
why}`. The program gets the other end, and `hello` says it is `isolated`.
Apps sharing a user, and an app signed by more than one certificate, are
refused, since one name could not stay theirs alone. Its question names it
by what the phone calls the app and its package, and leaves out the
service's sentence that any program could read everything.

Using an invitation of someone already a contact reaches them again (D109):
nothing new is made, and the window says "Reached Ana again", from
`accept`'s `again` or `watch`'s `reached`, once. Invite someone takes whom
it is for, "Who is it for? (optional)" (`invite` `meant_for`, D110), which
remakes the invitation and says so; when it is used by someone who calls
themselves otherwise, `watch`'s `new contact` brings "You meant this for
Bob. They call themselves Thunder.", with Keep (the name it was meant for,
as the service records them) and Call them Thunder. Both name the person
by the start of their identity, the 8 bytes `contacts` gives, and the
window calls them what its list does. The window hears both on its own
`watch` with `window` (WindowOpen), held while it is shown: one that came
while no window watched so is kept by the service and sent to the next,
and is shown then as it would have been.

A contact of a kind this version cannot check (D112) says the service's
`unreadable` under their name in the conversation and in Details: "Update to
check Ben's identity".

    CARDINAL_TEST_PROGRAMS=1 scripts/build-daemon.sh && ./gradlew assembleDebug
    CARDINAL_BIN_OLD=…/0.1.29/cardinal \
    DRIVE_ONLY=apps,reached_again,meant_for,not_carried,old_software,bridge scripts/drive.py

drives them. `apps` needs the node's command-line calendar among the app's
own libraries, twice (`libcalendar_a.so`, `libcalendar_b.so`: two
programs), which `CARDINAL_TEST_PROGRAMS=1` puts there for a drive's build
only. The service names a program by the file its process runs, which on
Android it can read only of the app's own processes: a program started
through `run-as`, as any other app's, is refused ("it cannot be told"). So
a debuggable build runs it when a drive writes `test-program` in the app's
folder (TestPrograms.kt), against the service's application socket
(`files/s-apps`), and writes what it said to `test-program.out`.
`reached_again` opens Sam's new invitation; `meant_for` makes an invitation
for Bob that Thunder, on this computer, uses through an `adb forward` to
the phone's port; `not_carried` writes in Garden club in airplane mode
while Sam takes Kit out; `old_software` pairs a 0.1.29 device to the phone, which says so from the
pairing on, and after its service starts again; `bridge` installs the test
app `program/` (`./gradlew :program:assembleDebug`), whose program binds to
Cardinal, is named by its package and certificate and isolated, asks for a
calendar, and lists the one the person picked; then it puts a file of its
own there and gets it back, handing each over open, and is refused where it
names a path (D352; `applications.md`, "Files"), and asks for two
applications more, which are refused until it is asked no more. `shared_spaces` has a
program of Sam's share calendars with the phone, and the test app's window
(Screen.kt) ask as an app a person uses does: joining, going back to the app
that asked, leaving, and a share with no contacts. `leaving` and `giving`
drive deleting and leaving, sharing or a copy, and the card of a copy.
A contact or a group of an unknown base cannot be brought about from
outside the node, and is held by SimplifyTest instead.
