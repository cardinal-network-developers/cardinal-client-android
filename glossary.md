# Glossary

The words this client uses, from the shared design language (§1). Everyday
screens say what is in the "Say" column. The words under "Never" are for
Details › Connection, Settings › Network and anything under "Technical
details" only, and `GlossaryTest` fails where an everyday string uses one.

| Concept | Say |
|---|---|
| The list of conversations | Chats |
| Start something | New chat: Invite someone · Use an invitation · New group · New group call |
| A group made for a call | listed under Calls by its members' names · Remove from calls · Keep this group |
| Make an invitation | Invite someone (it makes one as it opens) · Share invitation · Copy · Show QR code · Show code |
| An invitation for someone far away | Make it work from anywhere · This works from anywhere, through Sam's always-on device. |
| Nobody at the other end | Nobody at the other end is on right now. Keep this open, and it goes on trying. · Stop |
| Coming back on a new phone | I lost my devices · I have my 24 words · My guardians can help |
| Helping someone back | Help Ana come back · Show the code |
| A bad invitation | This isn't a Cardinal invitation. Ask them to send it again. |
| How a device is in touch (Connection only) | Connected nearby, on this network · Connected directly · Connected through an always-on device · Not connected right now |
| A device that manages the others | Let it manage your other devices (never "admin") |
| The panel about a contact or group | Details |
| Presence | Online · Not connected |
| An unsent message | Waiting for Sam |
| Stopping someone | Refuse |
| Hosting, for the person hosted | Sam keeps your messages while you're offline |
| Hosting, for the host | You keep Maria's messages · Offer to keep Maria's messages… (one place: Details) |
| Keeping a copy of someone's things | Keep a copy of Maria's things… · You keep a copy of Maria's things · Change… · Stop… · Help Maria come back… · Delete it now |
| Someone keeping a copy of yours | Sam offers to keep a copy of your things · Yes, thank you · No thanks · Sam keeps a copy of your things |
| How many copies there are | Everything you wrote has 2 copies or more. · 3 files have only one copy, on this device. · Your things are on this device only. · You have no large files to count yet. · Not counted yet. |
| Getting another copy | Add a device · Ask someone to keep a copy… |
| How many copies are wanted | Copies of what you write · Of those, with other people · Let Cardinal choose |
| A device that is full | This device, Pixel, is full. · Look again (never "remove anyway") |
| After starting again with someone's help | Getting back: Reach your people · Invite… · Ask to meet |
| An always-on device | always-on device (in Connection and Settings only) |
| A device | its name, never an id outside Technical details |
| Calls | Answer · Decline · End call |
| Delete a message | Delete for everyone |
| The owner takes down someone else's | Remove for everyone · Put back |
| What a lost device did in a group | Your lost laptop removed Bo from Family. · Undo · Take them out · OK |
| A move only the person can vouch for | Was this you? Yes · No |
| In the review, of a group change | Keep · Not me |
| Times | 10:42 · Yesterday · Tue · 12 Nov |

## Never

Each line is a regular expression the test looks for in user-visible strings,
then why.

- `^People$` the list is Chats
- `Add someone` a page to start a chat is New chat
- `Make an invitation` say Invite someone
- `Get an invitation` reads as receiving one: Invite someone makes it
- `(?i)admin device|(join|joined|added|as) an admin` of a device, say "manage your other devices" (a group's Admin role stays)
- `^About \$` the panel is Details
- `\bTrusted\b` presence says Online or Not connected
- `Connected (directly|nearby|through)` presence says Online
- `(?i)\bhost(s|ed|ing)?\b` say "keeps your messages"
- `(?i)\bmailbox` say "keeps your messages"
- `(?i)\benvelopes?\b` say "messages"
- `(?i)\brelay` say "helps others reach you"
- `(?i)\brendezvous` say "helps others reach you"
- `(?i)\bintroductions\b` as a service, say "helps others reach you"
- `(?i)\brouters?\b` only in Settings › Network
- `\bnode\b` say "always-on device"
- `\bmail\b` say "messages"
- `Delete for both` say Delete for everyone
- `^End$` name the object: End call, End hosting
- `^Clear name$` say Use their own name
- `· Sent$` the status is an icon in the bubble
