# Typed records

What the app says to the service and reads from it, as records declared
once, in the node (`crates/interface`), and generated here. No tree by name
and no hex between the socket and the record: bytes stay bytes.

- `interface/interface.bin` (repo root) is the node's export of its tables;
  `interface/FROM` names the node commit it is from (now b20dc302, `chats-since`: `since` of a conversation and a group, `who` of a host; interface 5).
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

## Ids

A record's id is its bytes; the app's model holds it as an `Id`
(`Id.kt`), the bytes with equality, so that it keys maps and lists, and a
conversation as a `ConversationId`, a person's or a group's. Back to the
service they go as `id.ref` (`Ref.Id`: bytes name that id alone), or
`id.bytes` where an argument is bytes; a conversation as `whoRef` and
`groupRef`. What a person types goes as `Ref.Typed`. Hex (`Id.hex`,
`ConversationId.key`) only where text must name one; what is read back
from such text goes through `Id.ofHex` and `ConversationId.ofKey`, which
take nothing that does not spell one. Both are Serializable, since a
Compose list's keys and what `rememberSaveable` keeps are saved by Android.

## A new request

1. Ask it: `service.ask(Asks.X(name = value, …))`, and read the reply's
   fields into the model in one place, a plain function of the record.
2. Prove it: a test of its bytes (`AsksTest`), and of what the app shows of
   a reply; replies captured from a real service with
   `DRIVE_CAPTURE=<file> scripts/drive.py` are kept in
   `app/src/test/resources/replies`.

Every request the app makes was once asked, and its reply read, by the
tables' names (`Api.kt`, `ByName.kt`, `ApiTable.kt`, in the tests now and
nowhere in the app). `AsksTest` and `TypedTest` hold the typed way to that
one: the same bytes asked, and 1,383 replies captured from real services
shown alike. It stays in the tests until the typed app has been through one
release's full drive.

## The Bluetooth bridge

The app drives the phone's radio for the service over a local socket
(`Bluetooth.kt`; the node's `crates/contact/src/ble/bridge.rs`). Its
messages are two streams of the export: what the app says
(`Records.BridgeSays`) and what the service says (`Records.BridgeAsks`),
numbered apart, so that one sent the wrong way is none of either's. The
socket is a stream, so each record goes with its length before it, four
bytes, most significant first, at most `Records.MAX_BRIDGE_MESSAGE`
(`BridgeWire`). A channel's connection begins with one record, `channel` or
`incoming`, and the bytes after it are the channel's.

The app and the service are of one build, and the bridge is between them
alone: the app says `Records.BRIDGE_VERSION` in its first message, and the
service answers `accepted` or `refused`. Where they differ, or where either
says what is not one of these messages (the JSON lines the bridge once
spoke among them), the connection ends, each says why (the service in
`bluetooth`'s `why_not`, the app in Settings, `BLUETOOTH_DIFFERENT`), and
the app tries again every ten seconds. The node's tests fail when a message
changes without the version rising; `BluetoothTest` holds the app's bytes
to the node's.
