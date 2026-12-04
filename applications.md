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
           <package android:name="network.cardinal.client" />
       </queries>

## Getting a connection

Bind to Cardinal, and call `connect()` off the main thread: it waits on
Cardinal, and if Cardinal is not running it tries to start it and waits up
to about ten seconds.

    val intent = Intent("network.cardinal.apps.APPLICATION_INTERFACE")
        .setPackage("network.cardinal.client")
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
