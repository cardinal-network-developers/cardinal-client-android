# Cardinal for Android

The Cardinal service, in the app as a foreground service, and a Compose window
on it. The window speaks the same JSON interface as every other client
(`apps.md#the-local-interface`), over a local socket. The service is the same
program every platform runs, packaged as `libcardinald.so` because that is the
one place Android lets an app run a program from.

    scripts/build-daemon.sh     # needs the NDK, and ../node (or CARDINAL_NODE)
    ./gradlew assembleDebug
    scripts/drive.py            # the app in an emulator, against a real daemon here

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
fetches nothing. Moving is by a long press and Move to…, with a folder
picker; Files has no dragging.

A conversation with someone and the folder shared with them are one space,
so each leads to the other: the folder button in the conversation, and
Shared files on the page of a call with them, open the folder, found by who
it is shared with as the service lists it; a shared folder has Open
conversation. A call stepped aside for this stays in a bar at the top, with
Back to call. A group's files are not in the one folder yet, so a group has
neither.

The service says nothing when an always-on device is new, and shares it with
no group by itself. So the window notes the always-on devices it has seen, in
its preferences, and asks once about one that is new which groups to share it
with. Opened for the first time, it notes what is there and asks about none.

`drive.py` starts the emulator read-only, so it changes no saved phone. It reads the
phone's QR code off a screenshot with `read_qr` from `../client-gtk`
(`cargo build --example read_qr` there). The emulator's camera shows a scene
of its own, so the scanner is opened but never reads a code there.
The photo is taken by the emulator's camera app, on its virtual scene.
`CARDINAL_TMP` says where the daemons' homes are made (`/tmp` if not given),
and `DRIVE_QUICK=1` leaves out everything between the first message and what a
group is told of an always-on device.
