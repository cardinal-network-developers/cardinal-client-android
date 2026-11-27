# Typed records

What the app says to the service and reads from it, as records declared
once, in the node (`crates/interface`), and generated here. No tree by name
and no hex between the socket and the record: bytes stay bytes.

- `interface/interface.bin` (repo root) is the node's export of its tables;
  `interface/FROM` names the node commit it is from (now main 4320b4e).
  `interface.txt` beside it is its text rendering, for reading and diffs.
- `./gradlew :generator:generate` writes `Records.java` (every record,
  reply, `call-media` frame, `watch` event and what the program writes)
  and `Asks.kt` (every request's arguments) from it, with the app's own
  `Base.kt`. Every build of the app runs `:generator:checkGenerated` first,
  which fails while they are not what the export gives. To move to a newer
  node: copy its `crates/interface/interface.bin` and `interface.txt`, say
  its commit in `FROM`, generate, build. The generator refuses an export
  of another `schema` than the one it was written for (1), whose layout of
  a message is not what `Wire.kt` reads (key 0 a request's number or a
  reply's status, why key 1, a reply's fields from 2, a stream's from 1),
  or whose `why` is not always-sent text.
- `Wire.kt` is everything else, written once: measuring, writing, reading
  straight from the bytes, checking, comparing, showing (`toString` is the
  text rendering with names) and paging (`Wire.paged`, driven by each
  request's `page`, `lists` and `one_page`). A generated class is only its fields, a
  constructor, its values in order and its layout string. They are Java
  because a Kotlin class carries its metadata and a check of each
  argument: the same records in Kotlin were 760 KB of dex, 467 KB with the
  shared routines; in Java 282 KB, `Wire.kt` included. The requests'
  arguments are Kotlin, for their constructors' named arguments (Asking,
  below): 58 KB of dex more than they were in Java.

## How they read in Kotlin

text `String`; bytes `ByteArray`, of exactly its length where the table
gives one (checked when written and read); uint and int `Long`; bool
`Boolean`; ref `Ref` (`Ref.Typed` text, `Ref.Id` an id's bytes); kind
`Kind`; int or text `Scalar`; a list `List`; a record its class in
`Records` (inspection's `value` holds a list of `Value`: layouts name
records, found by name when first read). A field a message may leave out
is nullable; one always sent is not. A number no longer used has no field:
it is never sent and is passed over when read, as any number not declared
is; the class says it in a comment. A name Java or Kotlin keeps ends in `_`
(`public_`, `new_`, `for_`).

## Asking

A request's arguments are all optional, and each is given by name where
the request is made, in Kotlin: `service.ask(Asks.Files(path = p))` gives a
`Records.Replies.Files`. A request is made whole and never changed after:
its fields are `val`s, so nothing can set one later. Not `Asks.Files()
.apply { path = path }`: inside `apply` the request's own field stands for
`path` on both sides, shadowing a property of the same name around the
call, and the request went with no path, compiling without a word (the
review of the first piece found it). Named, the left side can only be the
argument and the right side only what is around the call. An argument
given by its place alone, where two of one type could swap places, fails
`TypedTest.every_request_is_made_with_its_arguments_named`, which reads
every `Asks.X(…)` in the app and its tests. A request built in steps (some
arguments only sometimes) chooses each argument where it is named:
`Asks.CallAnswer(formatNames = if (group) null else taking(video), join =
join)`. Answers that ask again with something added (the recovery words)
keep how to make the request, and make it again.

From the export, besides the records: `Records.MAX_MESSAGE`, the statuses
(`Records.STATUS_TOO_LARGE`, `statusName`), `MIN_SERVICE`, `UNNAMED_STATUS`
and the error's layout; and of text whose values are a closed set, those
values as constants of its record (`Records.Call.STATE_LIVE`,
`Records.CallEnded.HOW_BUSY`). The field stays text, and a value not among
them is shown as it came.

## Reading

Reading is strict, as the reference (the node's crate) reads:

- Not the base encoding is `Malformed`; the base encoding but not as
  declared (a field always sent missing, another type, bytes of another
  length, a reply whose key 0 is not its status) is `NotAsDeclared`. A
  reply either way is said in words naming the request, as the Windows
  window says it, through `ServiceLink.replyTo`: "The answer to say was
  not one record (trailing bytes)." or "The answer to say could not be
  read: …", an `UnreadableReply`, which the window shows as any refusal,
  and never takes for the service being away. In `call-media` such a
  frame is dropped, as a broken one always was.
- A refusal's why is always there and text, and its `at` and `id` of
  their types, or the reply is not as declared; the reply by name is read
  by the same reader of refusals. A why that is empty is said as its
  status's name, or "failed" for a status this build has no name for
  (`Wire.errorName`, as the crate's `Failed::words`).
- A list's header makes room for 256 items at most before they are read.
- A stream's message of a kind this build does not know is read to its
  end before it is passed over.
- `hello`'s `version` older than `MIN_SERVICE`, read as the crate's
  `new_enough` reads it (`Wire.newEnough`), is a service these records
  cannot read: the window says "Cardinal's service on this phone is older
  than this app. Update the service." in place of everything, and asks for
  nothing more (`awayFrom`). The app brings its own service, so only one
  left running from before an update could be older.

## Paging

`Wire.paged`, as the crate's client pages (`client::Pages`, going past
what is too large, as `ask_past`):

- Arguments giving any of their request's `one_page` (its cursor and
  `limit`: `after limit`, or `before limit` back from the newest) ask for
  that page alone, as it comes, `more` and `next` as it says them.
- Otherwise page after page, after the last one's `next`, or back from the
  newest before the oldest given, until one says no more comes; a page
  that adds nothing ends the asking. The pages' lists are joined (oldest
  first back from the newest), with no `more` or `next`.
- An item too large for a message on its own (error 4) is left out, and
  the page from past it asked: from one more than its place, if that is
  no earlier than where the page began, or before its id, if not the one
  it was asked before; otherwise that error is the answer. A listing whose
  every item is too large is answered empty.
- No more than 1,000 asks for one answer.

A request that wants the newest page alone with no `limit` of its own (a
notification's look at a conversation) asks once: `askFirstPage`.

## Converting a request

1. Ask it typed: `service.ask(Asks.X(name = value, …))`; ids from the
   app's model go as `refOf(hex)` (bytes, or text where not hex, as `Id`
   sent), a conversation as `whoOf(id)` and `groupOf(id)`.
2. Read the reply's fields, and give each converter a typed overload
   beside the one by name (`personFrom(c: Records.Conversation)`).
3. Move the reading by name, whole and unchanged, to the tests
   (`app/src/test/.../ByName.kt`), so that the tests written against it
   run unchanged.
4. Prove it: in `TypedTest`, the request's bytes both ways for each intent,
   and its replies, captured from a real service (`DRIVE_CAPTURE=<file>
   scripts/drive.py`, kept in `app/src/test/resources/replies`), read both
   ways and compared as the app shows them. Then the unit tests and the
   drive parts of the screens it touches.

The app's own model (Person, Message, FileEntry, Moves, Answer) still keys
by hex ids; the records are turned into it in one place each. That is the
last step, with the tree by name.

## What is typed, and what is left

Typed: `hello`, `conversations`, `groups`, `contacts`, `messages`, `say`,
`mark-read`, `call`, `call-start`, `call-answer`, `call-end`, `call-media`
and its frames, `files` (the window, Files, and the system's file picker).
The first family (2026-11-26): `me`, `read-markers`, `network`, `router`,
`retention`, `edit-message`, `react`, `delete-message`, `save-attachment`,
the group writes (`group-create`, `-add`, `-set`, `-remove`, `-role`,
`-post-again`, `-moved-seen`, `-confirm-move`, `-connect`, `-reach`,
`-leave`, `-rejoin`), `introduce`, `device-rename`, Files' writes (`save`,
`copy`, `share`, `move`, `remove`, `restore`, `mkdir`, `put`,
`undelete`) and its lists (`history`, `deleted`); and `Answer` holds a
typed request (`group-join`, `group-decline`, `group-reach`,
`introduction-accept`, `-decline`). AsksTest holds each to the bytes the
way by name sent. The second: `status` (devices, copies, network, routers,
Bluetooth, pairing, what was not saved), `bluetooth`, `recovery-sheet`,
and setting up and pairing (`setup-begin`, `setup-finish`, `pair-show`,
`pair-type`, `pair-status`). The third: `group-members` (About the group,
a call group's members, a notification's writers' pictures, the ring's
words), `group-leaving`, `contact` (every setting, name and picture),
`contact-status`, `hosting`, `host-offer`, `host-accept`, `host-end`,
`invite`, `accept`, `introductions`, `space-usage`. The fourth: guardians
and recovery (`guardians`, `guarding`, `guardians-ask`, `-set`, `-object`,
`guarding-accept`, `-invite`, `-caution`, `-endorse`, `-confirm`,
`-confirm-change`, `-never`, `recover`, `recover-start`, `-invite`,
`-finish`, `-undo`, `-kept-seen`), `keep-old`, `history-empty`. A request
asked again with something added (the recovery words to `guardians-set`,
the words read out to `guarding-endorse`) is made again whole from what
the person gave; `Heed.ask` makes a guardian's three. The fifth: `watch`
(the news, and the window's own in Bluetooth.kt), `clip`, `clip-copy`,
`conditions`, `wake`, `network-changed`, and what the program writes
(`--store`, `--clear`: `ServiceLink.programSaid`). Every request the app
makes is typed now.

Left by name (2026-11-26): 74 requests, about 101 asks in AppModel.kt, 4 in
Notices.kt, 3 in CardinalService.kt, 6 in CardinalDocuments.kt, 1 each in
Service.kt, Bluetooth.kt (`watch`), ShareToDevices.kt, and 9 answers kept
as requests by name (`Answer`: group-join, -decline, -reach,
introduction-accept, -decline); about 330 reads by name: Model.kt 119,
Guardianship.kt 69, AppModel.kt 50, Hosting.kt 25, Succession.kt 14,
Guardians.kt 9, Leaving.kt 9, Notices.kt 8, Wake.kt 8, Bluetooth.kt 8,
Notify.kt 5, Service.kt 3. In order:

1. The requests whose answer is only done or ignored (edit-message,
   react, delete-message, the group writes, put, move, share, me,
   device-rename and the rest), and `Answer` holding `Args`: little to
   read, bytes to compare.
2. `status`, the largest reply (most of Model.kt's reads: sync, copies,
   holders, network, routers, Bluetooth, pairing), with `devices` and
   `me`.
3. `group-members` (memberFrom), `contact-status`, `contact`, `hosting`
   and its kin (Hosting.kt), invitations and introductions.
4. Guardians and recovery (Guardianship.kt, Guardians.kt): the riskiest,
   with the answer that needs words (error 5) and requests kept to ask
   again with them.
5. `watch`, `clip`, `conditions`, `wake`, what the program writes
   (`--store`, `--clear`: `Records.Program`).
6. The model's ids as bytes; then `Api.kt`, `ApiTable.kt`, `Rec`, `Items`,
   `Ask`, `Id` and `scripts/api-table.py` go, the tests move to the typed
   readings, and `scripts/cardinal_api.py` (the drives) reads the export
   instead of `ApiTable.kt`. `ByName.kt` stays until the typed app has
   been through one release's full drive.

## The Bluetooth bridge (not converted yet)

The app drives the phone's radio for the service over a local socket
(`Bluetooth.kt`; the node's `crates/contact/src/ble/bridge.rs`): JSON lines
on the control connection, and on each channel connection a first JSON
line, then the channel's bytes. Onto declared records: declare the bridge's
messages in the node's interface crate as a stream of its own (as the
`call-media` frames are), exported with the rest: control messages by
number (to the app: listen, unlisten, advertise with `data` as bytes,
unadvertise, scan, unscan, connect with `id`, `addr` as its six bytes,
`random`, `psm`; from it: state, listening, listen-failed, seen,
connect-failed, advertise-failed, scan-failed), each one record in the base
encoding. The socket keeps its kind on both ends today (a stream), so each
record goes with its length before it, as a varint; a `SOCK_SEQPACKET`
socket, as the local interface's, would keep them whole with no length.
The channel's first line becomes one record (`channel` n, or `incoming`
with `addr` and `random`), and the bytes after it stay as they are. The
node and the app would change together (an app and service of one APK);
the node's tests drive a fake app over the socket, which would speak the
records too.
