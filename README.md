# Cardinal for Android

The Cardinal service, in the app as a foreground service, and a Compose window
on it. The window speaks the same JSON interface as every other client
(`apps.md#the-local-interface`), over a local socket. The service is the same
program every platform runs, packaged as `libcardinald.so` because that is the
one place Android lets an app run a program from.

    scripts/build-daemon.sh     # needs the NDK, and ../node
    ./gradlew assembleDebug
    scripts/drive.py            # the app in an emulator, against a real daemon here

`drive.py` starts the emulator read-only, so it changes no saved phone. It reads the
phone's QR code off a screenshot with `read_qr` from `../client-gtk`
(`cargo build --example read_qr` there). The emulator's camera shows a scene
of its own, so the scanner is opened but never reads a code there.
