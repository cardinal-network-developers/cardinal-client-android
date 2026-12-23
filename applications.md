# Using Cardinal from your app

An app on an Android phone can use the person's Cardinal things, such as
their calendars, through Cardinal's application interface (the spec's
`apps.md`, "The application interface"). Your app asks Cardinal for a
connection; Cardinal works out which app you are from Android itself, and
asks the person before your app sees anything.

## What you need

1. Copy `app/src/main/aidl/network/cardinal/apps/IApplicationInterface.aidl`
   from this repository, unchanged, into your app's
   `src/main/aidl/network/cardinal/apps/`, and turn AIDL on:

       android { buildFeatures { aidl = true } }

2. Let your app see Cardinal (Android 11 and later), in your manifest:

       <queries>
           <package android:name="network.cardinal.client2" />
       </queries>

## Getting a connection

Bind to Cardinal, and call `connect()` off the main thread: it waits on
Cardinal, and if Cardinal is not running it tries to start it and waits up
to about ten seconds.

    val intent = Intent("network.cardinal.apps.APPLICATION_INTERFACE")
        .setPackage("network.cardinal.client2")
    context.bindService(intent, object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            thread {
                val socket: ParcelFileDescriptor =
                    IApplicationInterface.Stub.asInterface(binder).connect()
                context.unbindService(this)
                // talk on socket, below
            }
        }
        override fun onServiceDisconnected(name: ComponentName) {}
    }, Context.BIND_AUTO_CREATE)

The socket is yours once you have it: you may unbind straight away, and it
stays open until you close it or Cardinal stops. Ask for another whenever
you need one.

`connect()` says no with an exception whose message you can show:

- `SecurityException`: Cardinal cannot tell which app you are (see Your
  app's name, below).
- `IllegalStateException`: Cardinal is not running and did not start, or
  would not take the connection.

## Talking

The socket keeps each message whole (`SOCK_SEQPACKET`). Each message is one
record of Cardinal's base encoding (the spec's `encoding.md`), at most
256 KiB. One write sends one message, and one read takes one:

    val fd = socket.fileDescriptor
    Os.write(fd, message, 0, message.size)
    val buffer = ByteArray(256 * 1024 + 1)
    val n = Os.read(fd, buffer, 0, buffer.size)

Start with `hello` (request 1): your name, as the person will see it, and
the application documents you implement. Then ask what you need, one
request at a time; the requests and their numbers are in `apps.md`. A
request such as `approve` waits until the person has answered in Cardinal,
so wait on its reply as long as a person may take.

## Asking the person

`approve`, `new-space`, `share` and the other requests the person answers
are answered in Cardinal's own window. While your app is in front, bring
that up once you have asked:

    packageManager.getLaunchIntentForPackage("network.cardinal.client2")
        ?.let(::startActivity)

Once they have answered, Cardinal brings your app back to the front, as its
icon would, where your app is what brought Cardinal up. Where the person
opened Cardinal themselves, or your app was asking in the background, they
stay in Cardinal.

A space somebody shares with the person is offered in Cardinal, not in your
app. Once they join it, it is given to your app with the others, where they
let your app see one of the same application before: `watch` tells you.
Where they have not, `approve` asks.

## Files

`file-put`, `file-get` and `propose` give and take files. Your app hands
Cardinal the open file, never its path: Cardinal could not open your app's
files, and answers a path with error 2. The file goes beside the message, as
a descriptor of the socket (the spec's `apps.md`, "Files where programs are
isolated"), and the field for the path is left out:

- `file-put`: one file, open for reading.
- `file-get`: one file, open for writing. Cardinal empties it first, and
  writes from its start.
- `propose`: one for each of `files`, in the same order, at most 16; each of
  `files` is then only the name to send it by.

Each must be an ordinary file. What the system's file picker gives you is
one when it comes from the phone's own storage; one from elsewhere may be a
pipe, and is copied to a file of your own first.

From Android 13 (API 33), `Os.sendmsg` sends both together:

    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use {
        val rights = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder()).putInt(it.fd)
        val beside = StructCmsghdr(OsConstants.SOL_SOCKET, 1, rights.array())  // SCM_RIGHTS
        Os.sendmsg(fd, StructMsghdr(null, arrayOf(ByteBuffer.wrap(message)), arrayOf(beside), 0), 0)
    }

Yours can be closed once it is sent: Cardinal has its own. For several
files, put each one's number in the same `rights`, in order. On Android 10
to 12 an app has no such call in Kotlin or Java, and
`LocalSocket.setFileDescriptorsForSend` works only on a socket your app
connected itself, not on the one Cardinal gives you: there, call `sendmsg`
from a few lines of C.

## Your app's name

Cardinal names your app by its package and the SHA-256 of the certificate
it is signed with, for example

    org.example.calendar 491c817aacb2940f63130a8cc7ee66336ca59934b9f3c0cb7abca79e434655fa

`hello` answers it as `program`, and says `isolated`: Android keeps other
apps away from Cardinal's files, so what the person approves for your app
is all it can reach. The person's approvals are kept under this name, on
every one of their devices. So:

- Another package, or another signing key (a rotated one too), is another
  program, which the person is asked about again.
- Apps that share a user (`android:sharedUserId`) are refused: one name
  could not tell them apart.
- An app signed by more than one certificate at once is refused.

## An example

`program/` in this repository is a small test app that does all of this
(`Ask.kt`; `Records.kt` writes and reads the base encoding). The drive runs
it (`DRIVE_ONLY=bridge scripts/drive.py`).
