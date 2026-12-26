#!/usr/bin/env python3
"""The app on an emulator, tapped through as a person would, against a real
daemon on this machine. Elements are found by what they say, through the same
tree a screen reader uses, and results are judged by the daemon's state.

Touches nothing of a person's own: the emulator runs read-only, and the daemon
has its own home under a temporary directory (in CARDINAL_TMP, or /tmp).

    scripts/drive.py --list           the parts, with their areas, running nothing
    scripts/drive.py                  every part: the release run
    DRIVE_ONLY=files,polish scripts/drive.py     just those parts
    DRIVE_AREA=groups,calls scripts/drive.py     the parts of those areas

The areas are the node's words (scripts/test-tier in the node): basics,
files, groups, recovery, contacts, reach, calls, settings, apps. Every
session starts with the setup, which is the smoke: the app put on afresh,
set up with its 24 words, connected to Sam by an invitation, and a message
each way. Most parts then run one after another in one session, in the
order of PARTS; a part marked `own` gets a session of its own. Each part
sets up what it needs (Sam called Samuel, Lea connected, Files open), so
that it runs alone as well as after the others. Each part ends with a line
`TIME <part> <seconds>`, and the run with a table. A part that times out or
stops is a failure, and the drive goes on to the next.

With no DRIVE_ONLY and no DRIVE_AREA the run is a release run, which does
not pass by skipping: a part that cannot run here (no GStreamer, no desktop
window built, no QR reader) fails, saying why. Otherwise it is said as a
skip. An emulator that does not boot (tried twice) is said as such, and the
drive exits 3: no test of the app ran.

Some of the parts:
- groups and d89: a group made on the phone and joined, and leaving one and
coming back (D89): who looks after it, the warning of whom the phone passed
messages between, Groups you left with Rejoin, each member's reach in
words, and the line above the entry where nothing connects the phone with
someone.
- keyboard: the place kept in a conversation as the keyboard opens and the
box written in grows. names: names (D71): the person's name and the
phone's, a contact's name cleared to their own, and a picture from the
conversation used as theirs. notify: notifications: new messages told of
with the app in the background, Reply and Mark as read on them, a message
waking the screen and told of quietly by the Settings switch, and a missed
call.
- hosting (D87): the phone, unplugged, cannot host and says why;
plugged in, behind the emulator's NAT, it offers to host Sam with introductions and relay and no
mailbox; then Sam's device, plugged in and not a host, offers the phone the same; then, a host
reachable from outside, a mailbox too: each offer shown with the sentence of what Sam's devices
see, an envelope from Ben left there while the phone is off and collected when it is back, then
End. Each offer is also a card in the conversation, told of in a notification: Decline from the
card once, Accept from it once, and a second device of the phone's, on this computer, sees the
answer without doing anything.
- invitations and guardians build the GTK client's read_qr example where
they find none (CLIENT_GTK, or READ_QR for one built already).
- video: a video call. group_video: a group video call with three people on
this computer (see phone_group_video). rotate: a call in which the phone
turns, its pictures received upright (see phone_rotate).
- guardians (D77-D80): the phone asks Sam and Cy, chooses them with its words, asks to change them (the
change waits) and says It is not me; it accepts guarding Sam on the page, confirms his change
after the warning, shows a recovery invitation as a QR code, takes up a new device's invitation
saying whom it is for, says Never to one recovery and agrees and confirms another with the five
words; then, installed afresh, it brings Ana back from the welcome page through Bo and Eve, who
are strangers, with no host: new words, and her device to pair again. DRIVE_GUARD_FROM=guarding
or recovering starts at the second or third part.
- succession: groups that move on: Sam takes Bo out of Choir and the phone
follows, says who moved it and keeps talking; the phone lowered to a reader; the phone taken out
sees Choir ended; then Take out of the group… and Change role… by taps in the phone's own group.
- could_somebody: a lost laptop nobody else could have used, and a tablet somebody might have,
with Keep everything.
- far_away, words_help, lost_groups and taken_down: people far apart (an
invitation from anywhere through Sam's device, waiting for someone not on,
help for Ana to come back), the phone back with the 24 words and a contact's
code, what a lost laptop did to groups, and a message the group's owner
takes down. A host here is reached at the phone's own loopback, through
`adb reverse`, which counts as an address of the whole internet in a test.
- settings: "Is this your network?" and Settings: the
phone's service is told its router is one hardware address (a `test-router`
file), and a router asked is on loopback, so no real router is asked; the
notice answered No, the network marked and unmarked, routers off and on for
all devices and this one, Bluetooth's two switches (the permission asked
for by its dialog, on while the window is shown, also while it is closed,
and off, judged by the service's `bluetooth`), Storage (each space's
files, history and log, history kept for days typed and for ever, and
Empty now on this phone), and read markers off (Sam
does not see the phone read) and on.
- the simplified specification (node simplify): apps (a program's questions
on the phone, once for each, Choose which…, Settings › Applications,
a share; needs the app built with the node's cardinal-calendar among its
libraries, CARDINAL_TEST_PROGRAMS=1 scripts/build-daemon.sh), reached_again (D109), meant_for (D110, through an adb forward to
the phone's port), not_carried (D106, airplane mode while Sam moves the
group on), old_software (D113; needs CARDINAL2_BIN_OLD, a 0.1.29 cardinal: none
meets the 2 line, D194), from_0_1 (D313; needs CARDINAL_0_1_BIN, a cardinal of
0.1.31 or earlier: its code and its invitation refused in the node's words)
pair_by_address (pairing both ways by an address under Advanced, with no
discovery on the typing side: the phone's shown address reached through a
relay on the phone, scripts/udprelay.c) and bridge (a program of another app, the test app program/, which binds
to Cardinal: needs ./gradlew :program:assembleDebug, and the calendar).
- desktop_call needs ../client-gtk built and Xvfb.
- can_ring: the question to ring while asleep, and the line that a phone with
  its notifications off will not ring.
- groups made for a call (D92-D94), with Bo, Cy (who names an always-on
device of her own) and Dee on this computer: group_call (New group call,
each answering, Cy asked about her always-on device first, the same group
called again), group_ring (the ringing screen and notification of a call
group only offered, Decline leaving the offer, Answer joining, Add people
greyed for a member), call_add_two (Add people on a call between two),
call_add_group (Who is in it, Ring, Add people on a group call),
keep_group, chats_place (Chats scrolled down, and still so after a chat),
details_place (Details likewise, after a page opened from it),
calls_list (the order, the call button, Remove from calls) and make_admin.

- storage and full (D329 to D333, D353): copies of each other's things and
how many there are, and a phone with no room that holds the only copy, with
a computer of its person's. Their services count and copy sooner than they
would (SOONER; the phone's through a `test-environment` file).

A part that fails keeps the logs of the phone's service and of the
session's people in DRIVE_SHOTS/logs-<part>; DRIVE_KEEP_LOGS=1 keeps them
after every part.

DRIVE_NO_BLUETOOTH=1 keeps the phone off the emulators' shared Bluetooth,
for a run beside another; EMULATOR_PORT chooses the emulator's port (5554),
and DRIVE_DISPLAY_OFFSET moves desktop_call's X display (:94) as it moves
the GTK drives': two runs on one machine need a port and an offset each.
The older switches (DRIVE_GUARDIANS=1 and the rest) are gone: each is a
part's name for DRIVE_ONLY, and setting one says which.
"""
import hashlib
import json
import os
import re
import select
import shlex
import shutil
import signal
import socket
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import cardinal_api

HERE = Path(__file__).resolve().parent.parent
SDK = Path(os.environ.get("ANDROID_SDK_ROOT", Path.home() / "Android/Sdk"))
# The 2 line's command (`cardinal2`, node fresh-start), as the phone's service is.
BIN = os.environ.get("CARDINAL2_BIN", str(HERE.parent / "node/target/debug/cardinal2"))
# A release before rateless reconciliation (0.1.29), for a device that cannot sync with the phone (D113).
# On the 2 line there is none to run (D194): no 1 line software meets it.
BIN_OLD = os.environ.get("CARDINAL2_BIN_OLD")
# Cardinal 0.1 (0.1.31 or earlier), the line before the fresh start, for a
# code and an invitation it makes, which the phone's service refuses in
# these words (D313; the node's `pair::BEFORE_FRESH_START`).
V0_1_BIN = os.environ.get("CARDINAL_0_1_BIN")
FROM_0_1 = "That is from Cardinal 0.1. Both devices need Cardinal Contact."
SHARER = str(Path(__file__).resolve().parent.parent / "sharer/build/outputs/apk/debug/sharer-debug.apk")
APK = HERE / "app/build/outputs/apk/debug/app-debug.apk"
# What it calls itself, as built here; DRIVE_APP_VERSION for a file built elsewhere.
APP_VERSION = os.environ.get("DRIVE_APP_VERSION") or re.search(
    r'versionName = "(.*)"', (HERE / "app/build.gradle.kts").read_text())[1]
# Reads QR codes off a screenshot as a camera would: the GTK client's
# `read_qr` example, built there by the drive where it is not built yet
# (READ_QR names one built elsewhere; CLIENT_GTK, the GTK client's folder).
READ_QR = os.environ.get("READ_QR")
CLIENT_GTK = Path(os.environ.get("CLIENT_GTK", HERE.parent / "client-gtk"))
AVD = os.environ.get("AVD", "Medium_Phone_API_36")
# The emulator's console port: 5554 unless another run on this computer has it.
PORT = os.environ.get("EMULATOR_PORT", "5554")
SERIAL = f"emulator-{PORT}"
# The 2 line's app (its id), beside the 0.1.x app; its classes keep the code's package.
PACKAGE = "network.cardinal.client2"
CLASSES = "network.cardinal.client"
GROUP_ID = "g:"
OUT = Path(os.environ.get("DRIVE_SHOTS", HERE / "shots"))
TMP = os.environ.get("CARDINAL2_TMP") or os.environ.get("CARDINAL_TMP", "/tmp")
# What the node says the host's devices see (hosting.rs's SEES and the
# rest), with a mailbox and without, and what one device without one sees.
SEES = ("The host's devices see who leaves you envelopes, when, and how big, "
        "and whom you reach through them; when your devices are online, the public addresses "
        "they come from, and the local addresses they give; never what anything says.")
SEES_NO_MAILBOX = ("The host's devices keep no mail for you. They see whom you reach through them, "
                   "and when; when your devices are online, the public addresses they come from, "
                   "and the local addresses they give; never what anything says.")
DEVICE_SEES_NO_MAILBOX = ("It keeps no mail for you, and introduces and relays you only among those "
                          "in touch with it. It sees whom you reach through it, and when; when your "
                          "devices are online, the public addresses they come from, and the local "
                          "addresses they give; never what anything says.")
NEIGHBOUR = "A neighbour: your devices keep in touch with theirs."
NOT_NEIGHBOUR = "Not a neighbour: your devices do not keep in touch with theirs."
QUIET_MESSAGES = "Quiet message notifications"
FULL_SCREEN_NOT_ALLOWED = "Not allowed: a call shows as a banner, not over the lock screen."
SLEEP_RING = "Let Cardinal Contact ring you while the phone sleeps"
SLEEP_ALLOWED = "Allowed: Cardinal Contact can ring you while the phone sleeps."
SLEEP_NOT_ALLOWED = "Not allowed: a call may not ring you while the phone sleeps."
OLD_DATA = ("Cardinal Contact's data on this device was written by an earlier version, and this version "
            "cannot read it. Nothing was changed. Keep using the earlier version, or copy out the "
            "files you want with it and then start again here.")
LATER_DATA = ("Cardinal Contact's data on this device was written by a later version, and this version "
              "cannot read it. Nothing was changed. Update Cardinal Contact on this device to use it.")
results = []


def check(what, ok):
    results.append((what, bool(ok)))
    print(("PASS  " if ok else "FAIL  ") + what, flush=True)


def until(f, what, secs=30):
    end = time.time() + secs
    while time.time() < end:
        v = f()
        if v:
            return v
        time.sleep(0.25)
    raise TimeoutError(what)


# Whether a page may have been scrolled since Chats was last brought to its top.
SCROLLED = [False]


def adb(*args, timeout=30, check_rc=False):
    # A swipe that goes nowhere is a press and hold.
    if "swipe" in args:
        x, y, to_x, to_y = map(str, args[args.index("swipe") + 1:][:4])
        SCROLLED[0] = SCROLLED[0] or (x, y) != (to_x, to_y)
    # On a busy computer the emulator now and then takes longer than this to
    # answer: that is no answer, and what waits for one asks again.
    try:
        r = subprocess.run(["adb", "-s", SERIAL, *map(str, args)], capture_output=True,
                           text=True, timeout=timeout)
    except subprocess.TimeoutExpired:
        print("adb took too long:", " ".join(map(str, args))[:80], flush=True)
        return ""
    return r.stdout


def screen():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", timeout=20)
    xml = adb("shell", "cat", "/sdcard/ui.xml", timeout=20)
    i = xml.find("<?xml")
    if i < 0:
        return []
    try:
        root = ET.fromstring(xml[i:])
    except ET.ParseError:
        return []
    nodes = []
    for n in root.iter("node"):
        m = re.findall(r"\d+", n.get("bounds", ""))
        if len(m) == 4:
            a, b, c, d = map(int, m)
            # A name someone gives themselves leads in quotation marks where the
            # person has none of their own (clients.md "Names"): found by the
            # name, and "shown" as it is drawn.
            text = n.get("text", "")
            # A name leading quoted, alone or before its role ("“Bo” · Owner"): found unquoted.
            plain = re.sub(r"^\u201c([^\u201d]+)\u201d", r"\1", text)
            nodes.append({"text": plain, "shown": text, "desc": n.get("content-desc", ""),
                          "at": ((a + c) // 2, (b + d) // 2), "box": (a, b, c, d),
                          "class": n.get("class", ""), "on": n.get("checked") == "true"})
    # An emulator without a graphics card is slow to start its own screens,
    # and says so over everything else. That is not what is being tested.
    if any("isn't responding" in n["text"] for n in nodes):
        for n in nodes:
            if n["text"] == "Wait":
                adb("shell", "input", "tap", *n["at"])
                time.sleep(1)
        return []
    return nodes


def on(words):
    """Whether the call's button of this name is there and lit: what it names is on."""
    return any(n["desc"] == words and n["on"] for n in screen())


def says(words):
    """What on screen says this, the closest match first."""
    found = [n for n in screen() if words in n["text"] or words in n["desc"]]
    return sorted(found, key=lambda n: words not in (n["text"], n["desc"]))


def tap(words, secs=20):
    n = until(lambda: says(words), f"to see {words!r}", secs)[0]
    adb("shell", "input", "tap", *n["at"])
    time.sleep(0.5)


def type_in(words, text):
    tap(words)
    # `input text` loses the end of a long string, so feed it a little at a time.
    for at in range(0, len(text), 24):
        piece = text[at:at + 24].replace(" ", "%s")
        adb("shell", "input", "text", "'" + piece + "'")
        time.sleep(0.25)
    time.sleep(0.4)


def keyboard_away():
    """Back, to put the keyboard away, only where it is shown: a back with
    none would leave the page."""
    shown = "mInputShown=true" in adb("shell", "dumpsys", "input_method")
    print("keyboard shown:", shown, flush=True)
    if shown:
        adb("shell", "input", "keyevent", "4")
        time.sleep(0.5)


def no_bluetooth():
    """With DRIVE_NO_BLUETOOTH, beside another run's phones on this computer's
    one Bluetooth simulation, this phone keeps out of it: its radio off, and
    the app without the permissions to start it again."""
    if os.environ.get("DRIVE_NO_BLUETOOTH"):
        adb("shell", "cmd", "bluetooth_manager", "disable")
        for perm in BLUETOOTH_PERMISSIONS:
            adb("shell", "pm", "revoke", PACKAGE, perm)


def phone_conditions(plugged, metered=False):
    """The phone's power and network, made so: the app says them to its
    service on the connection it holds (D291). What a drive said on its own
    connection would lapse as that closes."""
    if plugged:
        adb("shell", "dumpsys", "battery", "set", "ac", "1")
    else:
        adb("shell", "dumpsys", "battery", "unplug")
    adb("shell", "cmd", "netpolicy", "set", "metered-network", "AndroidWifi", "true" if metered else "false")
    until(lambda: (lambda c: c.get("plugged_in") is plugged and c.get("metered") is metered)(
        phone_ask({"cmd": "conditions"})), "the phone's conditions, as the app says them", 30)


def phone_asker():
    """Puts on the phone what asks its service ([cardinal_api.phone_asker])."""
    cardinal_api.phone_asker(adb, TMP)


def phone_ask(req, wait=2):
    """Asks the phone's own service, as its window does."""
    return cardinal_api.ask_phone(adb, PACKAGE, req, wait,
                                  lambda out: print("the phone's service said:", out[:300], flush=True))


def qr_reader():
    """The `read_qr` example, built by cargo where it is not built, or not
    built from what is there now: cargo says where it put it."""
    global READ_QR
    if READ_QR:
        return READ_QR
    if not (CLIENT_GTK / "examples/read_qr.rs").exists():
        raise SystemExit(f"no QR reader: {CLIENT_GTK} has no examples/read_qr.rs (set CLIENT_GTK or READ_QR)")
    print("building the QR reader in", CLIENT_GTK, flush=True)
    r = subprocess.run(["cargo", "build", "-q", "--example", "read_qr", "--message-format=json"],
                       cwd=CLIENT_GTK, capture_output=True, text=True, timeout=1800)
    for line in r.stdout.splitlines():
        try:
            m = json.loads(line)
        except ValueError:
            continue
        if m.get("reason") == "compiler-artifact" and m.get("target", {}).get("name") == "read_qr" \
                and m.get("executable"):
            READ_QR = m["executable"]
    if r.returncode != 0 or not READ_QR:
        raise SystemExit(f"the QR reader did not build:\n{r.stderr[-2000:]}")
    return READ_QR


def read_qr(picture):
    """What the QR codes in a screenshot hold."""
    grey = subprocess.run(["convert", str(picture), "-colorspace", "gray", "pgm:-"],
                          capture_output=True, timeout=30, check=True).stdout
    r = subprocess.run([qr_reader()], input=grey, capture_output=True, timeout=30, check=True)
    return r.stdout.decode().split()


def secret(n):
    """Whether something on the screen shows recovery words as they are: one in its place, or a field with several."""
    words = n["text"].split()
    return bool(re.fullmatch(r"\d+\. [a-z]+", n["text"])) or (
        n["class"].endswith("EditText") and len(words) > 2 and all(re.fullmatch(r"[a-z]{3,8}", w) for w in words))


def shot_hiding(name):
    """A picture of a page that shows recovery words, with those black: pictures are kept, and the words are not."""
    OUT.mkdir(parents=True, exist_ok=True)
    before = [n["box"] for n in screen() if secret(n)]
    seen = subprocess.run(["adb", "-s", SERIAL, "exec-out", "screencap", "-p"], capture_output=True, timeout=20).stdout
    black = [a for b in before + [n["box"] for n in screen() if secret(n)] for a in ("-draw", "rectangle {},{} {},{}".format(*b))]
    subprocess.run(["convert", "png:-", "-fill", "black", *black, str(OUT / f"{name}.png")], input=seen, timeout=20)


def shot(name):
    OUT.mkdir(parents=True, exist_ok=True)
    with open(OUT / f"{name}.png", "wb") as f:
        try:
            subprocess.run(["adb", "-s", SERIAL, "exec-out", "screencap", "-p"], stdout=f, timeout=20)
        except subprocess.TimeoutExpired:
            print("no screenshot: the emulator took too long", flush=True)


# Where the phone's service listens. Not 7171: what the emulator sends to its
# network may come out on this machine's loopback, where this machine's own
# service has that port.
PHONE_PORT = int(os.environ.get("DRIVE_PHONE_PORT") or 17272)


# What the services of a session, the phone's among them, do sooner than
# they would: how soon copies are made, looked at and counted.
SOONER = {
    "own_picture": {"CARDINAL2_TEST_CARD_MS": "300"},
    "names": {"CARDINAL2_TEST_CARD_MS": "300"},
    "storage": {"CARDINAL2_TEST_FILL_GAP_MS": "200", "CARDINAL2_TEST_FILL_WHOLE_MS": "1500",
                "CARDINAL2_TEST_PULL_SECS": "2", "CARDINAL2_TEST_CHECK_INTERVAL_MS": "1000",
                # A file is new, and not judged, for ten seconds.
                "CARDINAL2_TEST_CHECK_MIN_AGE_MS": "10000",
                "CARDINAL2_TEST_SPREAD_INTERVAL_MS": "400", "CARDINAL2_TEST_SPREAD_AGAIN_MS": "1500"},
    "full": {"CARDINAL2_TEST_SPREAD_INTERVAL_MS": "400", "CARDINAL2_TEST_SPREAD_AGAIN_MS": "1500",
             "CARDINAL2_TEST_CHECK_INTERVAL_MS": "1000", "CARDINAL2_TEST_CHECK_MIN_AGE_MS": "1",
             "CARDINAL2_TEST_FREE_MIN_AGE_MS": "0"},
}
# The session's of these, given to every service started in it.
sooner = {}


def quiet_phone(adb, more=()):
    """The settings of the service in the app just put on, before it first
    starts: no local discovery, whose multicast the emulator's network may
    send out on this machine's own, and no looking for releases."""
    settings = ["[daemon]", f'listen = "0.0.0.0:{PHONE_PORT}"', "discovery = false", *more,
                "[update]", "auto_check = false"]
    adb("exec-out", "run-as", PACKAGE, "mkdir", "-p", "files/cardinal")
    adb("exec-out", "printf '%s\\n' " + " ".join(f"'{s}'" for s in settings) +
        f" | run-as {PACKAGE} sh -c 'cat > files/cardinal/config.toml'")
    told = adb("exec-out", "run-as", PACKAGE, "cat", "files/cardinal/config.toml")
    if told.split("\n")[:len(settings)] != settings:
        raise RuntimeError(f"the phone's service has no settings: {told!r}")


# Every service started for a person, so that a session's end stops what a
# part that stopped half-way left running.
LIVE = []
# Every person of the session, stopped or not: whose logs a failed part keeps.
PEOPLE = []
# DRIVE_KEEP_LOGS=1 keeps them after every part, passed or not.
KEEP_LOGS = os.environ.get("DRIVE_KEEP_LOGS") == "1"


def stop_people():
    while LIVE:
        p = LIVE.pop()
        if p.proc.poll() is None:
            p.stop()


def both_free():
    """A port nothing has on either carrier: a service takes it on both, and
    another run's services have sockets of their own there."""
    while True:
        with socket.socket() as tcp, socket.socket(type=socket.SOCK_DGRAM) as udp:
            tcp.bind(("127.0.0.1", 0))
            try:
                udp.bind(tcp.getsockname())
            except OSError:
                continue
            return tcp.getsockname()[1]


class Person:
    def __init__(self, root, name, bin=None):
        # Another build's program (CARDINAL2_BIN_OLD) for a device that runs an older version.
        self.bin = bin or BIN
        self.port = both_free()
        self.name = name
        self.home = Path(root) / name
        (self.home / "files").mkdir(parents=True)
        self.sock = self.home / "s"
        self.env = {**os.environ, "CARDINAL2_HOME": str(self.home), "CARDINAL2_SOCKET": str(self.sock),
                    "HOME": str(self.home), "CARDINAL2_LOG": "info,cardinald=debug",
                    # No real router is looked at or asked: none is seen, and
                    # a router asked is on loopback, where nothing answers.
                    "CARDINAL2_TEST_ROUTER_MAC": "none", "CARDINAL2_TEST_GATEWAY": "127.0.0.1:9",
                    # Nothing is said on this machine's networks: a service up
                    # to 0.1.28 advertises a pairing code by multicast DNS
                    # even with --no-discovery. Nor are releases looked for on
                    # the internet: asked through loopback, where nothing answers.
                    "CARDINAL2_TEST_MDNS_INTERFACE": "127.0.0.1", "ALL_PROXY": "http://127.0.0.1:9", **sooner}
        self.start()
        LIVE.append(self)
        PEOPLE.append(self)

    def start(self):
        self.proc = subprocess.Popen(
            [self.bin, "daemon", "--no-discovery", "--listen", f"127.0.0.1:{self.port}",
             "--mount", str(self.home / "files")],
            env=self.env, stdout=open(self.home / "log", "ab"), stderr=subprocess.STDOUT)

        def up():
            if self.proc.poll() is not None:
                said = (self.home / "log").read_text(errors="replace")
                raise RuntimeError(f"{self.name}'s service stopped at once: {said[-600:]}")
            return self.sock.exists()
        until(up, f"{self.name} starts")

    def again(self, bin):
        """Stopped, and started again on the same data with another build's program."""
        self.stop()
        if self.sock.exists():
            self.sock.unlink()
        self.bin = bin
        self.start()

    def cli(self, *args):
        r = subprocess.run([self.bin, *args], env=self.env, capture_output=True, text=True, timeout=30)
        if r.returncode:
            raise SystemExit(f"{self.name} {args}: {r.stdout}{r.stderr}")
        return r.stdout

    def ask(self, req):
        # What is said of the device's conditions stands only while the
        # connection it was said on is open (D291): held, as a window holds it.
        if req.get("cmd") == "conditions" and ("plugged_in" in req or "metered" in req):
            return self.hold(req)
        return cardinal_api.ask(self.sock, req)

    def hold(self, req):
        """Asks on a connection kept open until the service stops."""
        held = getattr(self, "held", None)
        if held is None:
            held = self.held = cardinal_api.connect(self.sock, 30)
        held.send(cardinal_api.encode_request(req))
        return cardinal_api.decode_reply(req["cmd"], cardinal_api.receive(held))

    def stop(self):
        held = getattr(self, "held", None)
        if held is not None:
            held.close()
            self.held = None
        self.proc.terminate()
        try:
            self.proc.wait(10)
        except subprocess.TimeoutExpired:
            self.proc.kill()


def desktop_call(sam, root):
    """The phone and the Linux window on one call, each sending its own tone
    through its own Opus: Android's on the phone, libopus on the desktop."""
    gtk = HERE.parent / "client-gtk/target/debug/cardinal2-gtk"
    # DRIVE_DISPLAY_OFFSET moves it, as it moves the GTK drives' displays,
    # so that runs beside each other on one machine keep apart.
    display = f":{94 + int(os.environ.get('DRIVE_DISPLAY_OFFSET') or 0)}"
    report = Path(root) / "desktop.json"
    buttons = Path(root) / "desktop-buttons.json"
    # The window on a session bus of its own, with nothing on it to start.
    # On a session with no desktop (a test account, over ssh) GTK's start
    # asks the session bus for the desktop portal, which cannot start there:
    # the window waits 25 s for that to fail before it shows.
    bus = Path(root) / "bus"
    (Path(root) / "bus.conf").write_text(
        f"<busconfig><type>session</type><listen>unix:path={bus}</listen>"
        '<policy context="default"><allow send_destination="*" eavesdrop="true"/>'
        '<allow eavesdrop="true"/><allow own="*"/></policy></busconfig>')
    dbus = subprocess.Popen(["dbus-daemon", "--nofork", "--config-file", str(Path(root) / "bus.conf")],
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    xvfb = subprocess.Popen(["Xvfb", display, "-screen", "0", "1120x720x24", "-nolisten", "tcp"],
                            stderr=subprocess.DEVNULL)
    client = None
    try:
        until(bus.exists, "the window's own session bus", 10)
        time.sleep(0.6)
        env = {**os.environ, "DISPLAY": display, "GDK_BACKEND": "x11", "GSK_RENDERER": "cairo",
               "CARDINAL2_SOCKET": str(sam.sock), "NO_AT_BRIDGE": "1", "GTK_THEME": "Yaru",
               "DBUS_SESSION_BUS_ADDRESS": f"unix:path={bus}",
               # The window keeps its own notes and pictures: not in a person's own.
               "XDG_DATA_HOME": str(Path(root) / "data"), "XDG_CACHE_HOME": str(Path(root) / "cache"),
               # It says where its call's buttons are, as for its own drives.
               "CARDINAL_UI_BUTTONS": str(buttons),
               "CARDINAL_UI_AUDIO": f"tone:660:{report}"}
        env.pop("WAYLAND_DISPLAY", None)
        client = subprocess.Popen([str(gtk)], env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        # The phone's tone in, its microphone out, as the first call sets it
        # (and DRIVE_ONLY=desktop_call has had no first call).
        adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
        time.sleep(1.8)
        tap("Call Sam")
        until(lambda: sam.ask({"cmd": "call"})["call"], "the desktop rings", 15)
        tools = HERE.parent / ".tools/root"

        def xdo(*args):
            subprocess.run([str(tools / "usr/bin/xdotool"), *map(str, args)],
                           env={**env, "LD_LIBRARY_PATH": str(tools / "usr/lib/x86_64-linux-gnu")},
                           capture_output=True, timeout=10)

        def answer():
            try:
                b = json.loads(buttons.read_text()).get("answer")
            except (OSError, ValueError):
                return None
            return b and (round(b[0] + b[2] / 2), round(b[1] + b[3] / 2))

        live = lambda: (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "live"
        # Answer where the window says it draws it, moved to first as a
        # person would; beside a busy emulator the click is tried again.
        for _ in range(4):
            try:
                at = until(answer, "the desktop's Answer button", 20)
            except TimeoutError:
                break
            xdo("mousemove", at[0] + 3, at[1] + 2)
            time.sleep(0.15)
            xdo("mousemove", *at)
            time.sleep(0.5)
            xdo("click", 1)
            try:
                until(live, "the desktop answers", 4)
                break
            except TimeoutError:
                pass
        if not live():
            subprocess.run(["import", "-display", display, "-window", "root",
                            str(OUT / "android-desktop-not-answered.png")], timeout=20)
        check("the desktop answers a call from the phone", live())
        time.sleep(6)
        sam.ask({"cmd": "call-end"})
        until(lambda: says("Message Sam"), "the call ends on the phone", 15)
        until(report.exists, "the desktop's report", 10)
        desk = json.loads(report.read_text())
        tones = {int(t["hz"]): t["strength"] for t in desk["tones"]}
        print("desktop heard", desk["frames"], "frames, lost", desk["lost"], tones, flush=True)
        check("the desktop hears the phone's tone, and not its own", tones[440] > 10 * tones[660])
        phone = until(lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/heard.json").strip(),
                      "the phone's report", 10)
        heard = json.loads(phone)
        print("phone heard", heard, flush=True)
        check("the phone hears the desktop's tone, and not its own",
              heard["hz660"] > 10 * heard["hz440"])
        check("sound crossed both ways with little loss",
              desk["frames"] > 200 and heard["frames"] > 200 and desk["lost"] + heard["lost"] < 12)
    finally:
        if client:
            client.terminate()
            try:
                client.wait(5)
            except subprocess.TimeoutExpired:
                client.kill()
        xvfb.terminate()
        dbus.terminate()


def awake():
    return "mWakefulness=Awake" in adb("shell", "dumpsys", "power")


def lock_screen():
    """Whether the lock screen is up, and whether something shows over it."""
    out = adb("shell", "dumpsys", "window")
    return "isKeyguardShowing=true" in out, "mKeyguardOccluded=true" in out


def wake_locks():
    """The wake locks held now, not the log of those held before."""
    out = adb("shell", "dumpsys", "power")
    m = re.search(r"Wake Locks: size=\d+\n(.*?)\n\s*\n", out, re.S)
    return m.group(1) if m else ""


def tap_anywhere(words, secs=15):
    """Taps what says this in any window, a notification's included, which
    the ordinary dump of the focused window leaves out."""
    def find():
        adb("shell", "uiautomator", "dump", "--windows", "/sdcard/ui.xml", timeout=20)
        xml = adb("shell", "cat", "/sdcard/ui.xml", timeout=20)
        for node in re.findall(r"<node [^>]*>", xml):
            if f'content-desc="{words}"' in node or f'text="{words}"' in node:
                a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
                return (a + c) // 2, (b + d) // 2
        return None
    at = until(find, f"to see {words!r} anywhere", secs)
    adb("shell", "input", "tap", *at)
    time.sleep(0.5)


def asleep_timing(sam, them):
    """How long a ring takes to reach a phone that has been asleep a while:
    screen off, unplugged, Android idle."""
    adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
    until(lambda: not awake(), "the screen goes off", 10)
    adb("shell", "dumpsys", "battery", "unplug")
    print("idle:", adb("shell", "dumpsys", "deviceidle", "force-idle").strip(), flush=True)
    try:
        for wait in [int(w) for w in os.environ.get("DRIVE_ASLEEP_WAITS", "0,30,90,300").split(",")]:
            time.sleep(wait)
            began = time.monotonic()
            reply = sam.ask({"cmd": "call-start", "who": them})
            asked = time.monotonic() - began
            until(lambda: (phone_ask({"cmd": "call"}).get("call") or {}).get("state") == "ringing",
                  "the idle phone hears the ring", 60)
            rang = time.monotonic() - began
            print(f"MEASURE asleep {wait} s: call-start {asked:.2f} s, ringing {rang:.2f} s", flush=True)
            check(f"a phone asleep {wait} s rings within 2 s", rang < 2)
            sam.ask({"cmd": "call-end"})
            until(lambda: not (phone_ask({"cmd": "call"}).get("call")), "the call ends", 20)
            adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
            print("idle:", adb("shell", "dumpsys", "deviceidle", "force-idle").strip(), flush=True)
    finally:
        adb("shell", "dumpsys", "deviceidle", "unforce")
        adb("shell", "dumpsys", "battery", "reset")
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")


def ring_asleep(sam, them):
    """A call to a locked phone with its screen off and Android idle, then one
    to a phone busy with another app."""
    adb("shell", "locksettings", "set-disabled", "false")
    adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
    until(lambda: not awake(), "the screen goes off", 10)
    adb("shell", "dumpsys", "battery", "unplug")
    print("idle:", adb("shell", "dumpsys", "deviceidle", "force-idle").strip(), flush=True)
    try:
        sam.ask({"cmd": "call-start", "who": them})
        until(lambda: (phone_ask({"cmd": "call"}).get("call") or {}).get("state") == "ringing",
              "the idle phone hears the ring", 20)
        check("a call reaches a locked phone that is off and idle", True)
        until(awake, "the screen comes on", 15)
        check("the ring turns the screen on", True)
        until(lambda: lock_screen() == (True, True), "the call over the lock screen", 15)
        check("the call shows over the lock screen", True)
        notes = adb("shell", "dumpsys", "notification", "--noredact")
        check("it rings as a phone call does", "Is calling you" in notes and "category=call" in notes)
        ring = next((n for n in notices() if "Is calling you" in n["body"]), None)
        if ring:
            print("the ring:", ring["head"], flush=True)
        check("on its own Calls channel, high importance, with a full-screen intent",
              ring is not None and ("channel=calls" in ring["body"] or "mId='calls'" in ring["body"])
              and ring["importance"] == 4 and re.search(r"(?i)fullscreenintent=PendingIntent", ring["body"]))
        shot("android-ring-locked")
        tap("Answer")
        until(lambda: (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "live",
              "answered over the lock screen", 15)
        check("it is answered over the lock screen", True)
        def hears():
            services = adb("shell", "dumpsys", "activity", "services", f"{PACKAGE}/{CLASSES}.CardinalService")
            types = re.findall(r"types=0x([0-9a-f]+)", services)
            return bool(types) and int(types[-1], 16) & 0x80
        # The phone's service hears of the call a moment after the laptop.
        until(hears, "the service may hear", 10)
        check("the service may hear during the call", True)
        held = lambda: "cardinal:near" in wake_locks()
        until(held, "the face sensor", 10)
        adb("emu", "sensor", "set", "proximity", "0")
        dark = lambda: "mScreenState=OFF" in adb("shell", "dumpsys", "display")
        until(dark, "a face near", 10)
        adb("emu", "sensor", "set", "proximity", "1")
        until(lambda: not dark(), "the face gone", 10)
        check("held to the ear, the screen goes dark, and comes back after", True)
        tap("Speaker")
        until(lambda: on("Speaker"), "the speaker", 10)
        tap("Mute")
        until(lambda: on("Mute"), "muted", 10)
        shot("android-call-muted-speaker")
        tap("Mute")
        until(lambda: says("Mute") and not on("Mute"), "heard again", 10)
        check("Mute is lit while muted, under the same word", True)
        audio = adb("shell", "dumpsys", "audio")
        routed = [l for l in audio.splitlines() if "Active communication device" in l]
        print("audio:", [l.strip() for l in routed], flush=True)
        check("Speaker puts the sound on the loudspeaker", any("type:speaker" in l for l in routed))
        until(lambda: not held(), "the face sensor let go", 10)
        check("and the face sensor is let go", True)
        sam.ask({"cmd": "call-end"})
        until(lambda: lock_screen() == (True, False), "the app hidden again", 15)
        check("after the call the app hides behind the lock screen again", True)
        check("the ringing is gone", "Is calling you" not in adb("shell", "dumpsys", "notification", "--noredact"))
    finally:
        adb("emu", "sensor", "set", "proximity", "1")
        adb("shell", "dumpsys", "deviceidle", "unforce")
        adb("shell", "dumpsys", "battery", "reset")
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "wm", "dismiss-keyguard")
        adb("shell", "locksettings", "set-disabled", "true")
        time.sleep(1)

    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    # A ring over another app is a banner, with its buttons.
    adb("shell", "settings", "put", "global", "heads_up_notifications_enabled", "1")
    until(lambda: adb("shell", "settings", "get", "global", "heads_up_notifications_enabled").strip() == "1",
          "banners on", 10)
    # The phone's own window for notifications takes the setting a moment after.
    time.sleep(3)
    sam.ask({"cmd": "call-start", "who": them})
    until(lambda: "Is calling you" in adb("shell", "dumpsys", "notification", "--noredact"),
          "the ring over another app", 15)
    shot("android-ring-other-app")
    try:
        tap_anywhere("Decline")
    finally:
        adb("shell", "settings", "put", "global", "heads_up_notifications_enabled", "0")
    until(lambda: sam.ask({"cmd": "call"})["call"] is None, "declined from the notification", 15)
    check("Decline on the notification declines", True)
    until(lambda: "Is calling you" not in adb("shell", "dumpsys", "notification", "--noredact"),
          "the ringing stops", 10)
    check("and stops the ringing", True)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("Message Sam"), "back in the conversation", 15)


def phone_files(sam, them, root):
    """The folder shared with Sam on the phone: opening, keeping, adding,
    sharing with a message, deleting, and a picture in the conversation."""
    home = f"/data/user/0/{PACKAGE}/files"
    names = lambda req: [f["name"] for f in req["files"]]
    status = phone_ask({"cmd": "status"})
    check("a phone fetches files when they are opened", status.get("retention") == "on-demand")
    plan = Path(root) / "plan.txt"
    plan.write_text("the plan\n")
    sam.ask({"cmd": "put", "from": str(plan), "to": f"People/{them}"})
    adb("exec-out", "run-as", PACKAGE, "touch", "files/opened")

    def tap_top(words):
        """The highest of what says this exactly: a row, not the tab below."""
        found = until(lambda: sorted((n for n in screen() if n["text"] == words), key=lambda n: n["at"][1]),
                      f"to see {words!r}", 20)
        adb("shell", "input", "tap", *found[0]["at"])
        time.sleep(0.5)

    tap_top("People")
    tap_top("Samuel")
    until(lambda: says("plan.txt"), "the shared file on the phone", 20)
    check("the folder shared with Sam is under People", says("Shared with Samuel"))
    shot("android-14-shared")
    tap("plan.txt")
    opened = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/opened").strip()
    until(lambda: opened().endswith("plan.txt"), "the file opened", 20)
    seen = adb("exec-out", "run-as", PACKAGE, "cat", opened())
    check("a file opens, fetched from Sam", seen == "the plan\n")

    tap("What to do with plan.txt")
    tap("Save to my files")
    until(lambda: "plan.txt" in names(phone_ask({"cmd": "files"})), "kept on the phone", 15)
    check("Save to my files keeps a copy", True)

    made = f"echo hello > files/note.txt; echo {home}/note.txt > files/pick"
    adb("shell", f"run-as {PACKAGE} sh -c '{made}'")
    tap("Add files")
    until(lambda: "note.txt" in names(sam.ask({"cmd": "files", "path": f"People/{them}"})),
          "added for Sam", 20)
    check("Add files puts a file where Sam sees it", True)

    adb("shell", "input", "keyevent", "4")
    adb("shell", "input", "keyevent", "4")
    until(lambda: says("plan.txt"), "back at the top", 10)
    tap("What to do with plan.txt")
    tap("Share with…")
    type_in("Search people", "Sam")
    tap("Samuel")
    type_in("A message, if you like", "here it is")
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        adb("shell", "input", "keyevent", "4")
    shot("android-15-share")
    tap("Share")
    said = lambda: sam.ask({"cmd": "messages", "who": them})["messages"]
    until(lambda: any(m["text"] == "here it is" for m in said()), "the message at Sam's", 20)
    m = next(m for m in said() if m["text"] == "here it is")
    check("Share with sends it with a message", [a["name"] for a in m["attachments"]] == ["plan.txt"])

    tap("What to do with plan.txt")
    tap("Delete")
    until(lambda: says("Delete plan.txt?"), "asked first", 10)
    check("Delete asks first", "plan.txt" in names(phone_ask({"cmd": "files"})))
    tap("Delete")
    until(lambda: "plan.txt" not in names(phone_ask({"cmd": "files"})), "deleted", 15)
    check("and then deletes", True)

    picture = Path(root) / "photo.jpg"
    subprocess.run(["convert", "-size", "320x200", "gradient:#2a6fdb-#f2a541", str(picture)],
                   check=True, timeout=20)
    sam.ask({"cmd": "say", "who": them, "text": "a picture", "attach": [str(picture)]})
    adb("shell", "input", "keyevent", "4")  # from the files to the people
    tap_top("Samuel")
    until(lambda: [n for n in screen() if n["desc"] == "photo.jpg"], "the picture shown", 30)
    shot("android-16-picture")
    check("a picture in a conversation is shown", True)


def phone_file_history(sam, them, root):
    """Versions… and Recently deleted, as the GTK client has them: Versions
    of a file of the phone's own and of one in the folder shared with Sam,
    each saying who wrote it, never an id, opening an earlier one as a copy
    without bringing it back, and restoring it (for Sam too); a file deleted,
    then brought back from Recently deleted; two of one name deleted beside a
    third, each brought back, the first "Restored as a (2).txt"."""
    home = f"/data/user/0/{PACKAGE}/files"
    run = lambda cmd: adb("shell", f"run-as {PACKAGE} sh -c '{cmd}'")
    cat = lambda path: adb("exec-out", "run-as", PACKAGE, "cat", path)
    names = lambda path="": [f["name"] for f in phone_ask({"cmd": "files", "path": path}).get("files", [])]

    def content(path):
        """A file of the phone's folder, as it is there now."""
        run("rm -f files/check.txt")
        phone_ask({"cmd": "save", "path": path, "to": f"{home}/check.txt"})
        return cat("files/check.txt")

    def put(name, words, to=""):
        run(f"printf \"{words}\" > files/{name}")
        phone_ask({"cmd": "put", "from": f"{home}/{name}", "to": to})

    def write(name, words, path):
        run(f"printf \"{words}\" > files/{name}")
        phone_ask({"cmd": "write", "from": f"{home}/{name}", "path": path})

    def lines():
        return [n["text"] for n in screen() if n["text"]]

    def tap_nth(desc, i):
        found = until(lambda: sorted((n for n in screen() if n["desc"] == desc), key=lambda n: n["at"][1]),
                      f"to see {desc!r}", 20)
        adb("shell", "input", "tap", *found[i]["at"])
        time.sleep(0.8)

    run("touch files/opened files/said; : > files/said")
    opened = lambda: cat("files/opened").strip()
    said = lambda: cat("files/said").splitlines()
    hexy = lambda l: any(len(w) >= 8 and all(c in "0123456789abcdef" for c in w)
                         for w in l.replace("·", " ").split())

    def versions_of(file, by, earlier):
        """Versions of `file` says who wrote each, never an id, and opens the
        earlier as a copy under its own name, as it was."""
        tap(f"What to do with {file}")
        tap("Versions…")
        until(lambda: says(f"Versions of {file}") and says("Restore the version of"), "the versions listed", 20)
        time.sleep(0.8)
        shown = lines()
        check(f"Versions of {file} says who wrote each, never an id ({shown})",
              any(l.startswith(by) for l in shown) and not any(hexy(l) for l in shown))
        check("and says restoring keeps the one there now",
              "Restoring an earlier version keeps the one there now among these." in shown)
        before = opened()
        tap("Open the version of")
        until(lambda: opened() != before, "the earlier version opened", 20)
        got = opened()
        check(f"an earlier version opens under its own name, as it was ({got})",
              got.endswith("/" + file) and cat(got) == earlier)
        # Once more: the copy is there still, and opens.
        run(": > files/opened")
        tap("Open the version of")
        check("and opens a second time", until_true(lambda: opened() == got, 15))
        return got

    # Versions of the phone's own file.
    put("v.txt", "the plan\\n")
    write("v2.txt", "a changed plan\\n", "v.txt")
    until(lambda: content("v.txt") == "a changed plan\n", "the second version", 15)
    to_people()
    tap("Files")
    until(lambda: says("v.txt"), "the file in Files", 20)
    got = versions_of("v.txt", "From ", "the plan\n")
    shot("android-fh-1-versions")
    check("an earlier version of one's own is opened from the app's cache", "/cache/open/version-" in got)
    check("and opening it brings nothing back", content("v.txt") == "a changed plan\n")
    tap("Restore the version of")
    until(lambda: content("v.txt") == "the plan\n", "the earlier version restored", 20)
    check("Restore brings the earlier version back", True)
    until(lambda: "Restored" in said(), "said", 10)
    versions = phone_ask({"cmd": "history", "path": "v.txt"}).get("versions", [])
    check(f"and keeps what was there among the versions ({len(versions)})", len(versions) == 3)
    tap("Close")

    # Versions in the folder shared with Sam: Sam writes a second.
    # Sam's folder, by what the phone calls him: People holds a folder for
    # each person the phone knows (Lea's too, in the full drive), and the
    # first listed was not always his.
    sams = sam_called()
    until(lambda: sams in [f["name"] for f in phone_ask({"cmd": "files", "path": "People"})["files"]],
          f"People/{sams} on the phone", 20)
    mine_at_sam = them
    shared = f"People/{sams}"
    put("s.txt", "our list\\n", shared)
    until(lambda: "s.txt" in [f["name"] for f in sam.ask({"cmd": "files", "path": f"People/{mine_at_sam}"})["files"]],
          "Sam has the list", 30)
    (Path(root) / "s.txt").write_text("our list, and milk\n")
    sam.ask({"cmd": "write", "from": str(Path(root) / "s.txt"), "path": f"People/{mine_at_sam}/s.txt"})
    until(lambda: content(f"{shared}/s.txt") == "our list, and milk\n", "Sam's version on the phone", 30)
    tap_exact("People")
    tap_exact(sams)
    until(lambda: says("s.txt"), "the shared file", 20)
    got = versions_of("s.txt", f"By {sams}", "our list\n")
    shot("android-fh-2-shared-versions")
    check("an earlier version in a shared folder is opened from its conversation's folder",
          "/cache/conversations/" in got)
    # Handed to another app for real, as it is where no test looks on.
    run("rm files/opened")
    adb("logcat", "-b", "crash", "-c")
    tap("Open the version of")
    ours = lambda: PACKAGE in adb("shell", "dumpsys activity activities | grep -m1 ResumedActivity")
    check("and goes to an app that shows it, or is said to have none",
          until_true(lambda: not ours() or says("No app on this phone opens"), 15)
          and PACKAGE not in adb("logcat", "-d", "-b", "crash"))
    shot("android-fh-2b-handed-over")
    if not ours():
        adb("shell", "input", "keyevent", "4")
    run("touch files/opened")
    until(lambda: says("Versions of s.txt"), "the versions again", 15)
    check("and opening it brings nothing back", content(f"{shared}/s.txt") == "our list, and milk\n")
    tap("Restore the version of")
    saved = Path(root) / "saved.txt"

    def at_sam():
        saved.unlink(missing_ok=True)
        try:
            sam.ask({"cmd": "save", "path": f"People/{mine_at_sam}/s.txt", "to": str(saved)})
            return saved.read_text()
        except (OSError, RuntimeError):
            return None
    until(lambda: at_sam() == "our list\n", "restored for Sam too", 30)
    check("Restore in a shared folder brings it back for both", True)
    tap("Close")
    to_people()
    tap("Files")
    until(lambda: says("v.txt"), "back in Files", 20)

    # Deleted, then brought back from Recently deleted.
    tap("What to do with v.txt")
    tap("Delete")
    until(lambda: says("Delete v.txt?"), "asked first", 10)
    tap("Delete")
    until(lambda: "v.txt" not in names(), "deleted", 15)
    tap("More")
    tap("Recently deleted")
    until(lambda: says("Restore v.txt"), "Recently deleted lists it", 20)
    time.sleep(0.8)
    shot("android-fh-3-deleted")
    shown = lines()
    check(f"Recently deleted names it, when and by whom ({shown})",
          "v.txt" in shown and any(l.startswith("Deleted ") and "by you" in l for l in shown)
          and "What was deleted from your files" in shown and not any(hexy(l) for l in shown))
    tap("Restore v.txt")
    until(lambda: "v.txt" in names(), "undeleted", 15)
    check("its Restore brings it back, as it was", content("v.txt") == "the plan\n")
    until(lambda: "Restored v.txt" in said(), "the note", 10)
    check("and says so", bool(says("Restored v.txt")))
    tap("Close")

    # Two deleted of one name, beside a third: each Restore says which, and where it now shows.
    put("a.txt", "first\\n")
    phone_ask({"cmd": "move", "from": "a.txt", "to": "keep.txt"})
    for words in ("second", "third"):
        put("a.txt", words + "\\n")
        phone_ask({"cmd": "remove", "path": "a.txt"})
    phone_ask({"cmd": "move", "from": "keep.txt", "to": "a.txt"})
    rows = [g["name"] for g in phone_ask({"cmd": "deleted", "path": ""}).get("files", [])]
    check(f"two of one name are deleted ({rows})", rows.count("a.txt") == 2)
    tap("More")
    tap("Recently deleted")
    until(lambda: len([n for n in screen() if n["desc"] == "Restore a.txt"]) == 2, "both listed", 20)
    time.sleep(0.8)
    shot("android-fh-4-two-deleted")
    check("Recently deleted lists both", True)
    tap_nth("Restore a.txt", 0)
    ours = lambda: [n for n in names() if n.startswith("a")]
    until(lambda: len(ours()) == 2, "one of the two back", 15)
    back = [n for n in ours() if n != "a.txt"]
    check(f"the most recent comes back beside the other ({ours()})",
          len(back) == 1 and content(back[0]) == "third\n")
    until(lambda: any(l.startswith("Restored as ") for l in said()), "the note", 10)
    check(f"and a note says where it shows ({said()[-1:]})", f"Restored as {back[0]}" in said())
    shot("android-fh-5-restored-as")
    until(lambda: len([n for n in screen() if n["desc"] == "Restore a.txt"]) == 1, "one left", 20)
    tap_nth("Restore a.txt", 0)
    until(lambda: len(ours()) == 3, "the other back", 15)
    check("the other comes back too, with no id asked for",
          sorted(content(n) for n in ours()) == ["first\n", "second\n", "third\n"])
    tap("Close")
    run("rm -f files/said")


def pdf(path):
    """A one-page PDF with two coloured blocks and a line of text, written by hand."""
    stream = (b"0.16 0.44 0.86 rg 40 500 515 220 re f 0.95 0.65 0.25 rg 40 80 300 300 re f "
              b"BT /F1 36 Tf 60 760 Td (Trip plan) Tj ET")
    objs = [
        b"<</Type/Catalog/Pages 2 0 R>>",
        b"<</Type/Pages/Kids[3 0 R]/Count 1>>",
        b"<</Type/Page/Parent 2 0 R/MediaBox[0 0 595 842]/Contents 4 0 R/Resources<</Font<</F1 5 0 R>>>>>>",
        b"<</Length %d>>stream\n" % len(stream) + stream + b"\nendstream",
        b"<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>",
    ]
    out = bytearray(b"%PDF-1.4\n")
    offs = []
    for i, o in enumerate(objs, 1):
        offs.append(len(out))
        out += b"%d 0 obj\n" % i + o + b"\nendobj\n"
    x = len(out)
    out += b"xref\n0 %d\n0000000000 65535 f \n" % (len(objs) + 1)
    for o in offs:
        out += b"%010d 00000 n \n" % o
    out += b"trailer\n<</Size %d/Root 1 0 R>>\nstartxref\n%d\n%%%%EOF\n" % (len(objs) + 1, x)
    Path(path).write_bytes(bytes(out))


def phone_polish(sam, them, root):
    """What came with the polish: a picture in a conversation shown in place of
    its name, with Open and Save on a long press; Files sorted, searched,
    moved, with small pictures and who added what; the phone's devices
    renamed; and the "+" by the field: a photo from the camera app, and a
    photo from the pictures."""
    home = f"/data/user/0/{PACKAGE}/files"
    files = lambda path="": [f["name"] for f in phone_ask({"cmd": "files", "path": path}).get("files", [])]
    keyboard_away = lambda: ("mInputShown=true" in adb("shell", "dumpsys", "input_method")
                             and adb("shell", "input", "keyevent", "4"))

    def hold(words):
        n = until(lambda: [n for n in screen() if words in (n["text"], n["desc"])], f"to see {words!r}", 15)[0]
        adb("shell", "input", "swipe", *n["at"], *n["at"], "900")
        time.sleep(1)

    def ys(names):
        """Where each name is on screen, top to bottom."""
        at = {}
        for n in screen():
            if n["text"] in names:
                # The highest of each: a row, not the tab below.
                at[n["text"]] = min(at.get(n["text"], 1 << 30), n["at"][1])
        return sorted(at, key=at.get)

    # The picture in the conversation, from phone_files: shown, and its name not.
    check("a picture the phone holds is shown in place of its name",
          not [n for n in screen() if n["text"].startswith("photo.jpg ·")])
    hold("photo.jpg")
    shot("android-17-picture-menu")
    check("a long press on a picture offers Open and Save", says("Open") and says("Save…"))
    tap_exact("Open")
    opened = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/opened").strip()
    until(lambda: opened().endswith("photo.jpg"), "the picture opened", 15)
    check("Open opens the picture", True)

    # The "+" by the field.
    tap("Add a photo or file")
    time.sleep(0.8)
    shot("android-18-add-menu")
    check("the + offers a photo taken now, one from the pictures, or a file",
          says("Take a photo") and says("Photo or video") and says("File"))
    tap_exact("Take a photo")
    # The emulator's own camera app, on its virtual scene.
    taken = False
    for _ in range(40):
        nodes = screen()
        words = {n["text"] for n in nodes} | {n["desc"] for n in nodes}
        if any("Sending with your message" in w for w in words):
            taken = True
            break
        hit = next((n for n in nodes if n["desc"] in ("Shutter", "Take photo", "Capture")
                    or n["text"] in ("Done", "OK") or n["desc"] in ("Done", "OK", "Confirm")
                    or n["text"] in ("While using the app", "Only this time", "Allow", "Next", "Got it")), None)
        if hit:
            adb("shell", "input", "tap", *hit["at"])
        time.sleep(1.5)
    shot("android-19-photo-attached")
    check("a photo taken with the phone's camera app is ready to send", taken)
    if taken:
        type_in("Message Samuel", "from the camera")
        tap("Send")
        keyboard_away()
        said = lambda: sam.ask({"cmd": "messages", "who": them})["messages"]
        until(lambda: any(m["text"] == "from the camera" and m["attachments"] for m in said()), "the photo at Sam's", 30)
        m = next(m for m in said() if m["text"] == "from the camera")
        a = m["attachments"][0]
        check("the photo arrives as a JPEG", a["name"].startswith("Photo ") and a["type"] == "image/jpeg")
        got = Path(root) / "camera.jpg"
        sam.ask({"cmd": "save-attachment", "who": them, "id": m["id"], "index": 0, "to": str(got)})
        check("and is a picture", got.read_bytes()[:3] == b"\xff\xd8\xff")

    picked = Path(root) / "picked.jpg"
    subprocess.run(["convert", "-size", "300x300", "plasma:fractal", str(picked)], check=True, timeout=20)
    adb("push", picked, "/data/local/tmp/picked.jpg")
    adb("shell", f"run-as {PACKAGE} sh -c 'cp /data/local/tmp/picked.jpg files/picked.jpg; "
                 f"echo {home}/picked.jpg > files/pick'")
    tap("Add a photo or file")
    tap_exact("Photo or video")
    until(lambda: says("Sending with your message: picked.jpg"), "the picked photo", 10)
    tap("Send")
    keyboard_away()
    said = lambda: sam.ask({"cmd": "messages", "who": them})["messages"]
    until(lambda: any([a["name"] for a in m["attachments"]] == ["picked.jpg"] for m in said()),
          "the picked photo at Sam's", 20)
    check("Photo or video sends a photo from the pictures", True)
    adb("exec-out", "run-as", PACKAGE, "rm", "files/pick")

    # The conversation and the folder shared with Sam, both ways, and from a call.
    tap_exact("More options")
    tap("Files shared with Samuel")
    until(lambda: says("Shared with Samuel"), "the shared folder", 15)
    shot("android-19b-shared-from-chat")
    check("Files in a conversation opens the folder shared with them", True)
    tap("Open conversation with Samuel")
    until(lambda: says("Message Samuel"), "the conversation again", 15)
    check("Open conversation in the folder goes back to the conversation", True)
    tap("Call Samuel")
    until(lambda: sam.ask({"cmd": "call"})["call"], "Sam rung", 15)
    sam.ask({"cmd": "call-answer"})
    live = lambda: (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "live"
    until(lambda: says("Shared files"), "the call live on the phone", 15)
    shot("android-19c-call")
    tap_exact("Shared files")
    until(lambda: says("Shared with Samuel") and says("On a call with Samuel"), "the folder in the call", 15)
    shot("android-19d-shared-from-call")
    check("from a call, Shared files opens the folder, and the call goes on", live())
    tap("Open conversation with Samuel")
    until(lambda: says("Message Samuel"), "the conversation in the call", 15)
    shot("android-19e-conversation-in-call")
    check("and Open conversation goes to the conversation, the call still on",
          live() and says("On a call with Samuel"))
    tap("Back to call")
    until(lambda: says("End call"), "back to the call", 15)
    check("Back to call returns to the call", live())
    sam.ask({"cmd": "call-end"})
    until(lambda: says("Message Samuel"), "the call over", 15)
    adb("shell", "input", "keyevent", "4")

    # Files: several of the phone's own, one from Sam, a picture and a PDF.
    phone_ask({"cmd": "mkdir", "path": "Trip"})
    made = ("head -c 300000 /dev/urandom > files/big.bin; echo small > files/small.txt; "
            "cp /data/local/tmp/picked.jpg files/view.jpg")
    adb("shell", f"run-as {PACKAGE} sh -c '{made}'")
    doc = Path(root) / "plan.pdf"
    pdf(doc)
    adb("push", doc, "/data/local/tmp/plan.pdf")
    adb("shell", f"run-as {PACKAGE} cp /data/local/tmp/plan.pdf files/plan.pdf")
    for name in ("small.txt", "big.bin", "view.jpg", "plan.pdf"):
        phone_ask({"cmd": "put", "from": f"{home}/{name}", "to": ""})
        time.sleep(1.1)  # each a little newer than the last
    tap("Files")
    until(lambda: says("big.bin"), "the files", 15)
    time.sleep(2)
    shot("android-20-files")
    thumbs = lambda: adb("exec-out", "run-as", PACKAGE, "ls", "cache/thumbs").split()
    until(lambda: any(t.startswith("file-") for t in thumbs()), "a small picture made", 20)
    check("a picture in Files is shown small", True)
    order = ["big.bin", "plan.pdf", "small.txt", "view.jpg"]
    check("folders first, then by name", ys(order + ["Trip", "People"])[:2] == ["People", "Trip"]
          and ys(order) == order)
    tap("Sort by")
    tap_exact("Size")
    time.sleep(1)
    shot("android-21-by-size")
    sizes = sorted(order, key=lambda n: -next(f["size"] for f in phone_ask({"cmd": "files"})["files"]
                                              if f["name"] == n))
    check("sorted by size, largest first", ys(order) == sizes)
    tap("Sort by")
    tap_exact("Modified")
    time.sleep(1)
    check("sorted by when changed, newest first", ys(order) == ["plan.pdf", "view.jpg", "big.bin", "small.txt"])
    tap("Sort by")
    tap_exact("Name")
    type_in("Search this folder", "PLA")
    keyboard_away()
    time.sleep(1)
    shot("android-22-search")
    check("the search shows what has that in its name", ys(order) == ["plan.pdf"])
    tap_exact("PLA")
    adb("shell", "input", "keyevent", "123")
    for _ in range(5):
        adb("shell", "input", "keyevent", "67")
    keyboard_away()
    until(lambda: says("big.bin"), "everything again", 10)

    hold("big.bin")
    shot("android-23-held")
    check("a long press offers what can be done", says("Move to…") and says("Rename") and says("Delete"))
    tap_exact("Move to…")
    until(lambda: says("Move big.bin"), "the folder picker", 10)
    tap_exact("Trip")
    time.sleep(1)
    shot("android-24-move-to")
    tap_exact("Move here")
    until(lambda: "big.bin" in files("Trip"), "moved", 15)
    check("Move to… moves a file into a folder", "big.bin" not in files())

    phone_ask({"cmd": "retention", "mode": "full"})
    adb("shell", "input", "keyevent", "4")
    tap("Files")
    until(lambda: len([t for t in thumbs() if t.startswith("file-")]) >= 2, "a PDF drawn small", 30)
    time.sleep(1)
    shot("android-25-pdf")
    check("where the phone keeps everything, a PDF is shown small", True)
    phone_ask({"cmd": "retention", "mode": "on-demand"})

    from_sam = Path(root) / "from-sam.txt"
    from_sam.write_text("hello\n")
    sam.ask({"cmd": "put", "from": str(from_sam), "to": f"People/{them}"})
    tap_exact("People")
    tap_exact("Samuel")
    until(lambda: says("from-sam.txt"), "Sam's file", 20)
    shot("android-26-added-by")
    check("a file someone else added says who", says("Added by Samuel"))
    adb("shell", "input", "keyevent", "4")
    adb("shell", "input", "keyevent", "4")

    # A group's folder, in Groups (D88): its heading, and its conversation.
    phone_ask({"cmd": "group-create", "name": "Picnic", "people": ["Samuel"]})
    until(lambda: "Groups" in files(), "Groups in the one folder", 20)
    adb("shell", "input", "keyevent", "4")
    tap("Files")
    tap_exact("Groups")
    until(lambda: says("A folder for each group you're in"), "the heading of Groups", 15)
    check("Groups says it holds a folder for each group", True)
    tap_exact("Picnic")
    until(lambda: says("Shared with everyone in Picnic"), "the heading of Picnic's folder", 15)
    shot("android-26b-group-folder")
    check("a group's folder is shared with everyone in it", True)
    tap("Open conversation with Picnic")
    until(lambda: says("Message Picnic"), "Picnic's conversation", 15)
    check("Open conversation in a group's folder opens the group's", True)
    adb("shell", "input", "keyevent", "4")

    # Devices: this one, renamed. (A second device cannot be paired to the
    # emulator from this machine, behind the emulator's NAT; the desktop
    # window's test renames another device.)
    to_devices()
    names = lambda: [d["name"] for d in phone_ask({"cmd": "devices"})["devices"]]
    was = names()[0]
    shot("android-27-devices")
    tap(f"Rename {was}")
    until(lambda: says("Rename device"), "the name asked", 10)
    # The name comes chosen, so that typing replaces it.
    time.sleep(0.8)
    adb("shell", "input", "text", "Pixel")
    tap_exact("Rename")
    until(lambda: names() == ["Pixel"], "Pixel named", 15)
    until(lambda: says("Pixel"), "the new name shown", 10)
    shot("android-28-renamed")
    check("this device is renamed from Your devices", True)


def tap_exact(words, hold=False, secs=20):
    """Taps, or presses and holds, what says exactly this."""
    found = until(lambda: [n for n in screen() if words in (n["text"], n["desc"])], f"to see {words!r}", secs)
    x, y = found[0]["at"]
    if hold:
        adb("shell", "input", "swipe", x, y, x, y, 900)
    else:
        adb("shell", "input", "tap", x, y)
    time.sleep(1.5)


def system_files(sam, them):
    """The Cardinal folder in the phone's own Files app: copied out of, copied
    into, and renamed in, as any app would use it."""
    files_app = "com.google.android.documentsui/com.android.documentsui.LauncherActivity"
    to_sams = lambda: (tap_exact("Show roots"), tap_exact("Cardinal Dev"), tap_exact("People"), tap_exact("Samuel"))
    names = lambda: [f["name"] for f in sam.ask({"cmd": "files", "path": f"People/{them}"})["files"]]

    adb("shell", "am", "start", "-n", files_app)
    tap_exact("Show roots")
    # Named as the folder is on a computer, `~/Cardinal Dev`, not by the app.
    check("the Files app names the root Cardinal Dev", until_true(lambda: says("Cardinal Dev"), 20))
    for step in ("Cardinal Dev", "People", "Samuel"):
        tap_exact(step)
    tap_exact("note.txt", hold=True)
    tap_exact("More options")
    tap_exact("Copy to…")
    tap_exact("COPY")
    until(lambda: adb("shell", "cat", "/sdcard/Download/note.txt").strip() == "hello", "copied out", 20)
    check("the Files app reads a file out of Cardinal", True)

    adb("shell", "echo 'from the phone' > /sdcard/Download/phone-note.txt")
    adb("shell", "am", "start", "-n", files_app)
    tap_exact("Show roots")
    tap_exact("Downloads")
    tap_exact("phone-note.txt", hold=True)
    tap_exact("More options")
    tap_exact("Copy to…")
    to_sams()
    tap_exact("COPY")
    until(lambda: "phone-note.txt" in names(), "copied in", 20)
    got = sam.ask({"cmd": "files", "path": f"People/{them}"})["files"]
    check("the Files app writes a file into Cardinal", any(f["name"] == "phone-note.txt" and f["size"] == 15 for f in got))

    adb("shell", "am", "start", "-n", files_app)
    to_sams()
    tap_exact("phone-note.txt", hold=True)
    tap_exact("More options")
    tap_exact("Rename")
    adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
    for _ in range(len("phone-note.txt")):
        adb("shell", "input", "keyevent", "KEYCODE_DEL")
    adb("shell", "input", "text", "phone-notes.txt")
    tap_exact("OK")
    # The keyboard may make a capital of the first letter typed.
    until(lambda: "phone-notes.txt" in [n.lower() for n in names()], "renamed", 20)
    check("the Files app renames a file in Cardinal", "phone-note.txt" not in names())
    left = adb("shell", f"run-as {PACKAGE} find cache/documents -type f").strip()
    check(f"and no copy of what it read or wrote is left ({left})", not left)
    shot("android-17-files-app")
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")


def moves_asleep(sam):
    """The phone leaves its Wi-Fi with the screen off and Android idle: it
    notices, stays awake long enough to look again, and is still in touch.
    (Here both networks reach the laptop, so no session really dies.)"""
    log = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log")
    seen = log().count("checking")
    adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
    until(lambda: not awake(), "the screen goes off", 10)
    adb("shell", "dumpsys", "battery", "unplug")
    adb("shell", "dumpsys", "deviceidle", "force-idle")
    try:
        adb("shell", "svc", "wifi", "disable")
        until(lambda: log().count("checking") > seen, "the phone notices", 20)
        check("a phone asleep notices it left its Wi-Fi", "a network went" in log())
        check("and stays awake to look again", "cardinal:looking" in wake_locks())
        time.sleep(15)
        connected = sam.ask({"cmd": "conversations"})["conversations"][0]["connected"]
        check("and is in touch again", connected)
        alarms = adb("shell", "dumpsys", "alarm")
        check("and looks now and then anyway", "network.cardinal.client.LOOK" in alarms)
    finally:
        adb("shell", "svc", "wifi", "enable")
        adb("shell", "dumpsys", "deviceidle", "unforce")
        adb("shell", "dumpsys", "battery", "reset")
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "wm", "dismiss-keyguard")
        until(lambda: "connected to" in adb("shell", "cmd", "wifi", "status"), "back on Wi-Fi", 60)
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: says("Message Sam"), "back in the conversation", 20)


RINGS = []


def ring_dark(sam, them, what, meanwhile=None, lights=None):
    """A call to a locked phone whose screen is off: the screen comes on by
    itself, and stays on. `what` says how the phone stood before it, and
    `lights` who is to have turned it on, as Android's log names them."""
    # A device takes five rings from one person in two minutes.
    if len(RINGS) >= 3 and (rest := 125 - (time.time() - RINGS[-3])) > 0:
        print(f"waiting {rest:.0f} s to ring again", flush=True)
        time.sleep(rest)
    RINGS.append(time.time())
    adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
    until(lambda: not awake(), "the screen goes off", 10)
    time.sleep(2)
    if meanwhile:
        meanwhile()
    adb("logcat", "-c")
    sam.ask({"cmd": "call-start", "who": them})
    began = time.time()
    try:
        until(awake, f"the screen comes on, {what}", 20)
        print(f"MEASURE the screen came on in {time.time() - began:.1f} s, {what}", flush=True)
        time.sleep(4)
        check(f"a ring turns the screen on, and it stays on, {what}", awake())
        woke = [l.split(": ", 1)[-1] for l in adb("logcat", "-d", "-s", "PowerManagerService").splitlines()
                if "Waking up" in l or "Powering on" in l]
        print("what turned it on:", woke, flush=True)
        if lights:
            check(f"by {lights}, {what}", any(lights in l for l in woke))
        shot("android-ring-dark-" + what.replace(" ", "-"))
    finally:
        sam.ask({"cmd": "call-end"})
        until(lambda: "Is calling you" not in adb("shell", "dumpsys", "notification", "--noredact"),
              "the ringing stops", 15)


def window_gone():
    """Cardinal swiped away from the recent apps: its service goes on, and a
    ring has to open the window from nothing."""
    tasks = re.findall(r"taskId=(\d+): " + re.escape(PACKAGE), adb("shell", "am", "stack", "list"))
    for t in tasks:
        adb("shell", "am", "stack", "remove", t)
    until(lambda: PACKAGE not in adb("shell", "am", "stack", "list"), "the window gone", 10)


def phone_ring_dark(ctx):
    """The screen comes on for a ring however the phone stood (a phone of the
    home trial, 2026-12-25, vibrated and stayed dark)."""
    sam, them = ctx["sam"], ctx["them"]
    adb("shell", "locksettings", "set-disabled", "false")
    try:
        ring_dark(sam, them, "with the window open behind the lock")
        window_gone()
        ring_dark(sam, them, "with the window swiped away")
        # A phone whose window is shown and does not light it: the service
        # does, a moment later.
        window_gone()
        adb("exec-out", "run-as", PACKAGE, "touch", "files/window-stays-dark")
        ring_dark(sam, them, "where the window leaves it dark")
        adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/window-stays-dark")
        # A phone that does not let a call fill the screen.
        adb("shell", "appops", "set", "--uid", PACKAGE, "USE_FULL_SCREEN_INTENT", "deny")
        print("appops:", adb("shell", "appops", "get", PACKAGE, "USE_FULL_SCREEN_INTENT").strip(), flush=True)
        ring_dark(sam, them, "where calls may not fill the screen", lights="cardinal:ring")
    finally:
        adb("shell", "appops", "set", "--uid", PACKAGE, "USE_FULL_SCREEN_INTENT", "default")
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "wm", "dismiss-keyguard")
        adb("shell", "locksettings", "set-disabled", "true")
        time.sleep(1)
        to_people()


RING_OFF = "This phone won't ring when someone calls you"
RING_SETTINGS = "Open the phone's settings"


def phone_can_ring():
    """Before anyone has called: the phone asks once to ring while it sleeps,
    and where its notifications are turned off, says that it will not ring."""
    to_people()
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/asked-sleep")
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    # Not to_people(): its Back would put the question away.
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    asks_to_ring()
    check("a phone that will ring says nothing of it", not says(RING_OFF))
    # Taking it back stops the app, as Android does. It asks again as it
    # opens, and is refused, as a person may.
    notes = "android.permission.POST_NOTIFICATIONS"
    adb("shell", "pm", "revoke", PACKAGE, notes)
    adb("shell", "pm", "set-permission-flags", PACKAGE, notes, "user-set", "user-fixed")
    time.sleep(2)
    try:
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: says(RING_OFF), "the line that it will not ring", 40)
        check("a phone with notifications turned off says it will not ring", bool(says(RING_SETTINGS)))
        shot("android-ring-off")
        tap(RING_SETTINGS)
        front = lambda: adb("shell", "dumpsys", "activity", "activities")
        until(lambda: re.search(r"ResumedActivity.*com\.android\.settings", front()), "the phone's settings", 15)
        check("and opens the phone's settings", True)
        shot("android-ring-off-settings")
        to_people()
    finally:
        adb("shell", "pm", "clear-permission-flags", PACKAGE, notes, "user-set", "user-fixed")
        adb("shell", "pm", "grant", PACKAGE, notes)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    to_people()
    until(lambda: not says(RING_OFF), "the line goes", 20)
    check("and says it no more once they are on", True)


def asks_to_ring():
    """Once: Let Cardinal ring you while the phone sleeps, where Android
    would hold it back. Not now here; Settings asks again."""
    until(lambda: says(SLEEP_RING), "the question whether it may ring asleep", 20)
    check("with someone who can call, the phone asks to ring while it sleeps",
          bool(says("Allow")) and bool(says("Not now")))
    shot("android-call-sleep-question")
    tap("Not now")
    until(lambda: not says(SLEEP_RING), "the question goes", 10)
    check("and asks only once", True)


def phone_wakes():
    """The phone tells its service when it wakes (D86): when the screen comes
    on, and when Cardinal opens. A wake is said at most every 30 s."""
    woke = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log").count("woke: checking")
    seen = woke()
    adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
    until(lambda: not awake(), "the screen goes off", 10)
    time.sleep(32)
    adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    until(lambda: woke() > seen, "the service hears the phone woke", 20)
    check("the screen coming on tells the service the phone woke (wake)", True)
    adb("shell", "wm", "dismiss-keyguard")
    time.sleep(1)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(32)
    seen = woke()
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: woke() > seen, "the service hears Cardinal opened", 20)
    check("opening Cardinal tells it too", True)
    until(lambda: says("Message Sam"), "back in the conversation", 20)


def reach_now_said():
    """About Sam says whether he can be reached now, as `contact-status` says (D86)."""
    sam_id = next(c for c in phone_ask({"cmd": "conversations"})["conversations"] if c["name"] == "Sam")["id"]
    s = phone_ask({"cmd": "contact-status", "who": sam_id})
    online = any(d.get("online") for d in s.get("devices", []))
    print("the service says of Sam's devices:", [(d.get("online"), d.get("route"), d.get("path"))
                                                 for d in s.get("devices", [])], flush=True)
    if online:
        check("About Sam says he is reachable now", bool(until_true(lambda: says("Reachable now"), 10)))
    else:
        check("About Sam says when he was last seen, or that he is looked for",
              bool(until_true(lambda: [n for n in screen() if n["text"].startswith(("Last seen", "Looking for",
                                                                                     "Not reach"))], 10)))
    said = [d["neighbour"] for d in s.get("devices", []) if "neighbour" in d]
    if said:
        check("About Sam says plainly whether he is a neighbour",
              bool(until_true(lambda: says(NEIGHBOUR if any(said) else NOT_NEIGHBOUR), 10)))
    shot("android-9-about-reach")


def phone_helps():
    """The phone tells its service whether it is on its charger, and whether
    its network is metered: plugged in on Wi-Fi it helps others, carrying
    calls and relaying; on battery it does not."""
    told = lambda: phone_ask({"cmd": "conditions"})
    adb("shell", "dumpsys", "battery", "unplug")
    until(lambda: told().get("plugged_in") is False, "the phone says it is on battery", 20)
    check("on battery the phone does not help others", told().get("helps") is False)
    adb("shell", "dumpsys", "battery", "set", "ac", "1")
    until(lambda: told().get("plugged_in") is True, "the phone says it is plugged in", 20)
    now = told()
    check("plugged in on Wi-Fi, the phone helps others", now.get("helps") is True and now.get("metered") is False)
    adb("shell", "dumpsys", "battery", "reset")


def phone_groups(sam, lea, root):
    """A group made on the phone, offered to two people who join, its
    messages saying who wrote them, and an introduction waiting above the list
    that the phone says yes to."""
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    to_people()
    # What the phone calls them by now: a step before renames Sam.
    called = {c["identity"]: c["name"] for c in phone_ask({"cmd": "contacts"})["contacts"]}
    names = sorted(called.values())
    new_chat("New group")
    until(lambda: says("Who is in it"), "the new group dialog", 10)
    type_in("Name", "Family")
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.4)
    for n in names:
        tap_exact(n)
    shot("android-20-new-group")
    tap("Make group")
    offered = lambda p: p.ask({"cmd": "groups"})["offers"]
    # The group just made is the one offered to both: Sam may hold an offer
    # of another group of the same name, and offers come in id order.
    both = lambda: [o for o in offered(sam) if o["name"] == "Family"
                    and any(x["group"] == o["group"] for x in offered(lea))]
    until(both, "both are offered it", 30)
    o = both()[0]
    check("New group on the phone offers it to each person", len(both()) == 1)
    for p in (sam, lea):
        join_group(p.ask, o["group"])
    g = o["group"]
    sam.ask({"cmd": "say", "group": g, "text": "hi from sam"})
    until(lambda: says("hi from sam"), "sam's message on the phone", 30)
    check("a group's message shows on the phone", True)
    # Each message says who wrote it, as one item: "Sam, 10:42: hi from sam".
    check("and says who wrote it", any((n["text"] in names or any(n["desc"].startswith(f"{w}, ") for w in names))
                                       and "Lea" not in (n["text"], n["desc"][:3]) for n in screen()))
    shot("android-21-group")
    type_in("Message Family", "hello from the phone")
    tap("Send")
    adb("shell", "input", "keyevent", "4")
    said = lambda: [m["text"] for m in lea.ask({"cmd": "messages", "group": g}).get("messages", [])]
    until(lambda: "hello from the phone" in said(), "the phone's message reaches lea", 30)
    check("a message typed in a group on the phone reaches everyone", True)

    kim = Person(root, "Kim")
    try:
        kim.cli("init", "--yes", "--name", "Kim")
        code = lea.ask({"cmd": "invite", "address": f"127.0.0.1:{lea.port}", "name": "Lea"})["code"]
        kim.cli("accept", code, "--name", "Lea")
        until(lambda: any(c["name"] == "Kim" for c in lea.ask({"cmd": "contacts"})["contacts"]), "lea knows kim", 30)
        phone = next(c["name"] for c in lea.ask({"cmd": "contacts"})["contacts"] if c["name"] != "Kim")
        print("lea introduces Kim:", lea.ask({"cmd": "introduce", "who": "Kim", "to": phone}), flush=True)
        adb("shell", "input", "keyevent", "4")
        if not until_true(lambda: says("Lea would like you to meet \u201cKim\u201d."), 30):
            print("the phone's introductions:", phone_ask({"cmd": "introductions"}), flush=True)
        until(lambda: says("Lea would like you to meet \u201cKim\u201d."), "the introduction on the phone", 5)
        check("an introduction waits above the list", True)
        shot("android-22-introduction")
        tap_exact("Meet")
        told = lambda: kim.ask({"cmd": "introductions"})["introductions"]
        until(lambda: any(i["kind"] == "introduced" for i in told()), "kim hears the phone said yes", 30)
        check("Meet on the phone says yes to an introduction", True)
    finally:
        kim.stop()
    return g


def phone_d89(sam, lea, root):
    """D89, with the phone as the owner of a Test Group with Sam and Lea,
    its person's contacts and not each other's, who name no host there, so
    what either writes reaches the other through the phone. Leave group…
    asks who looks after it, and needs one chosen; then says the phone has
    been passing messages between them, with Leave anyway; Lea is its admin
    after. Groups you left, at the end of Chats, has Rejoin, which brings the
    phone back. Each member is said, in About the group, to be reached in
    words. Then Lea leaves a Grove she owns, with the phone and Ivy, whom the
    phone does not know: the conversation says quietly, above the entry,
    that the phone can't reach Ivy, and About the group says so of Ivy."""
    called = {c["name"] for c in phone_ask({"cmd": "contacts"})["contacts"]}
    sam_here = next(n for n in called if n.startswith("Sam"))
    g = phone_ask({"cmd": "group-create", "name": "Test Group", "people": [sam_here, "Lea"]})["group"]
    for p in (sam, lea):
        until(lambda: any(o["group"] == g for o in p.ask({"cmd": "groups"})["offers"]), f"{p.name} is offered Test Group", 40)
        join_group(p.ask, g)
    sam.ask({"cmd": "say", "group": g, "text": "hi lea"})
    until(lambda: any(t == "hi lea" for _, t in texts_in(lea.ask, g)), "sam's message reaches lea through the phone", 60)
    lea.ask({"cmd": "say", "group": g, "text": "hi sam"})
    until(lambda: any(t == "hi sam" for _, t in texts_in(sam.ask, g)), "and lea's reaches sam", 60)
    check("Sam and Lea, not each other's contacts, talk in Test Group through the phone", True)

    to_people()
    tap_exact("Test Group")
    details("Test Group")
    until(lambda: says("Reached directly"), "how each member is reached", 20)
    check("About the group says in words how each member is reached",
          len([n for n in screen() if n["text"] == "Reached directly"]) == 2)
    shot("android-d89-1-reached")

    seek_tap("Leave group…", exact=True)
    until(lambda: says("Who looks after Test Group?"), "who looks after it", 20)
    check("an owner leaving is asked who looks after the group first", True)
    on = lambda w: next((n for n in screen() if n["text"] == w), None)
    warned = lambda: [n["text"] for n in screen() if n["text"].startswith("Your devices have been passing messages between")]
    shot("android-d89-2-who-looks-after")
    tap_exact("Continue")
    check("and cannot go on before choosing someone", bool(says("Who looks after Test Group?")) and not warned())
    tap_exact("Lea")
    tap_exact("Continue")
    said = until(warned, "the warning of whom the phone passed messages between", 20)[0]
    check("then is warned, naming the two, that they may not reach each other",
          said in [f"Your devices have been passing messages between {a} and {b}, and neither has shared an always-on device with "
                   "Test Group. They may not reach each other once you leave." for a, b in ((sam_here, "Lea"), ("Lea", sam_here))])
    check("with Leave anyway", bool(on("Leave anyway")))
    shot("android-d89-3-warning")
    tap_exact("Leave anyway")
    rejoin = lambda: phone_ask({"cmd": "groups"}).get("rejoin", [])
    until(lambda: any(r["group"] == g for r in rejoin()), "the phone has left", 30)
    until(lambda: role_in(lea.ask, g, "You") == "admin", "lea is its admin", 40)
    check("Leave anyway leaves, and the one chosen looks after it", True)

    to_people()
    until(lambda: says("Groups you left"), "Groups you left on Chats", 20)
    seek("Rejoin", 20)
    check("Groups you left lists Test Group, with Rejoin",
          bool(says("Groups you left")) and any(n["text"] == "Test Group" for n in screen()))
    shot("android-d89-4-groups-you-left")
    tap_exact("Rejoin")
    until(lambda: not any(r["group"] == g for r in rejoin()) and group_of(phone_ask, "Test Group"), "the phone back in it", 40)
    until(lambda: not next((m for m in sam.ask({"cmd": "group-members", "group": g})["members"]
                            if m["role"] == "owner"), {"left": True}).get("left"), "sam sees the phone back", 40)
    check("Rejoin brings the phone back, its owner still", not says("Groups you left"))

    ivy = Person(root, "Ivy")
    try:
        ivy.cli("init", "--yes", "--name", "Ivy")
        code = lea.ask({"cmd": "invite", "address": f"127.0.0.1:{lea.port}", "name": "Lea"})["code"]
        ivy.cli("accept", code, "--name", "Lea")
        until(lambda: any(c["name"] == "Ivy" for c in lea.ask({"cmd": "contacts"})["contacts"]), "lea knows ivy", 30)
        phone = next(c["name"] for c in lea.ask({"cmd": "contacts"})["contacts"] if c["name"] not in ("Ivy", "Kim"))
        grove = lea.ask({"cmd": "group-create", "name": "Grove", "people": [phone, "Ivy"]})["group"]
        until(lambda: any(o["group"] == grove for o in phone_ask({"cmd": "groups"}).get("offers", [])), "the phone is offered Grove", 40)
        join_group(phone_ask, grove)
        until(lambda: any(o["group"] == grove for o in ivy.ask({"cmd": "groups"})["offers"]), "ivy is offered Grove", 40)
        join_group(ivy.ask, grove)
        left = lea.ask({"cmd": "group-leave", "group": grove, "admins": [phone], "anyway": True})
        if left.get("ok") is False:
            raise TimeoutError(f"lea to leave Grove: {left}")
        reach = lambda: next((m.get("reach") for m in phone_ask({"cmd": "group-members", "group": grove}).get("members", [])
                              if m["name"] == "Ivy"), None)
        until(lambda: reach() == "none", "the phone sees nothing connects it with ivy", 60)
        to_people()
        tap_exact("Grove")
        line = "You can't reach Ivy right now: nobody in Grove connects you."
        until(lambda: says(line), "the line above the entry", 30)
        entry = next((n for n in screen() if n["text"] == "Message Grove" or n["desc"] == "Message Grove"), None)
        quiet = says(line)[0]
        check("the conversation says quietly, above the entry, whom nothing connects the phone with",
              entry is None or quiet["at"][1] < entry["at"][1])
        shot("android-d89-5-cannot-reach")
        details("Grove")
        until(lambda: says("Not reachable: nobody in the group connects you"), "ivy's reach in words", 20)
        check("and About the group says so of them", True)
        shot("android-d89-6-not-reachable")
    finally:
        ivy.stop()


def to_people():
    """Back to Chats, from wherever the phone is, and to its top: it keeps
    the place where it was left."""
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    for _ in range(6):
        if says("New chat"):
            if SCROLLED[0]:
                to_top()
                SCROLLED[0] = False
            return
        adb("shell", "input", "keyevent", "4")
        time.sleep(0.8)


def new_chat(what):
    """New chat, on Chats, and one of what it offers: Invite someone, Use an invitation, New group."""
    tap("New chat")
    tap_exact(what)


def join_group(ask, group, reach=False):
    """Joins a group offered through `ask` (a person's, or the phone's),
    saying whether to share an always-on device with it: where the joiner
    has one, the service refuses a join without that answer, and the group's
    messages would then fail with nothing said. The answer is checked."""
    said = ask({"cmd": "group-join", "group": group, "reach": reach})
    if said.get("ok") is False:
        raise TimeoutError(f"to join the group: {said}")
    return said


def details_button(name):
    """Details, beside the name; in the menu where the name needs its room."""
    if not until_true(lambda: says(f"Details for {name}"), 5):
        tap_exact("More options")
    tap(f"Details for {name}")


def details(name):
    """Details of a conversation, from the conversation."""
    details_button(name)
    until(lambda: says("Name you see") or says("Members"), "details", 10)


def connection(name):
    """Details › Connection, from the conversation."""
    details(name)
    seek_tap("Connection", exact=True)
    until(lambda: says("How your devices reach them"), "the connection", 10)


def phone_reach(sam, them, root, family, lea):
    """What a group is told of the phone's always-on device. Sam adds the
    phone to groups with Noa, whom its person has not connected with: the
    phone asks before the group is shown the device's address, and joins with
    either answer. Ola and Pia are added later: the phone tells of each, and
    sharing is kept for one and stopped for the other. The same choice is
    made later in About the group. Taking someone out of a group, which the
    service cannot do yet, says so in the service's words. And someone who
    leaves a group is named beneath its members, and no longer counted. The
    phone is no always-on device after it, and has nobody refused."""
    people = []
    try:
        for name in ("Noa", "Ola", "Pia"):
            p = Person(root, name)
            people.append(p)
            p.cli("init", "--yes", "--name", name)
            code = sam.ask({"cmd": "invite", "address": f"127.0.0.1:{sam.port}", "name": "Sam"})["code"]
            p.cli("accept", code, "--name", "Sam")
            until(lambda: any(c["name"] == name for c in sam.ask({"cmd": "contacts"})["contacts"]),
                  f"sam knows {name}", 30)
        # No window sets up an always-on device yet: the phone's service is
        # told as `cardinal host` tells it.
        # Not the emulator's own 10.0.2.15: the services here are told it and
        # dial it, and from this machine that is an address of its network.
        at = f"127.0.0.1:{PHONE_PORT}"
        check("the phone has an always-on device", phone_ask({"cmd": "host", "addresses": [at]}).get("ok"))
        to_people()

        def told(name):
            all = phone_ask({"cmd": "groups"})
            return next((g for g in all.get("groups", []) + all.get("offers", []) if g["name"] == name), None)

        if family:
            # The always-on device is new, and the phone is in Family, where
            # everyone else is its person's contact. Since D166 it names
            # itself in no group unasked, not even there: the question, asked
            # once, lists Family to tick, and ticked, Share shares it.
            until(lambda: says("with your groups?"), "the new always-on device, asked about", 30)
            time.sleep(2)
            check("a new always-on device names itself in no group unasked, Family too (D166)",
                  told("Family")["reach"]["shared"] is False)
            check("the phone says what sharing it does, and what it shows (D280)",
                  bool(says("It helps the people in them reach you when your other devices are off."))
                  and bool(says("People in a group can see its address.")))
            shot("android-22b-new-device")
            tap_exact("Family")
            tap_exact("Share")
            until(lambda: not says("with your groups?"), "the question gone", 20)
            until(lambda: told("Family")["reach"]["shared"] is True, "Family shown the address", 30)
            check("Family ticked, Share shares the always-on device with it", True)

        def offered(name):
            made = sam.ask({"cmd": "group-create", "name": name, "people": [them, "Noa"]})
            until(lambda: ((told(name) or {}).get("reach") or {}).get("ask"), f"the phone is offered {name}", 40)
            until(lambda: says("You have not connected with Noa."), "the question on the phone", 30)
            return made["group"]

        club = offered("Club")
        r = told("Club")["reach"]
        check("the service says to ask, of whom, and of what", r["who"] == ["Noa"] and r["what"] == [at])
        asked = (f"You have not connected with Noa. Sharing your always-on device helps the people in Club "
                 f"reach you when your other devices are off. They, and anyone added later, can see its address, {at}.")
        on_screen = [n["text"] for n in screen()]
        check("the phone asks in the words every window uses", asked in on_screen)
        check("and says who added it", f"{told('Club')['from']} added you to Club." in on_screen)
        shot("android-23-asks")
        joined = lambda name: any(g["name"] == name for g in phone_ask({"cmd": "groups"}).get("groups", []))
        tap("Join without sharing it")
        until(lambda: joined("Club"), "the phone joins Club", 30)
        r = told("Club")["reach"]
        check("Join without sharing it joins, and the group is not shown the address",
              r["shared"] is False and r["ask"] is False)

        # D166: a join with no answer is a no, and joins.
        quiet = offered("Quiet")
        plain = phone_ask({"cmd": "group-join", "group": quiet})
        check("without an answer it joins, and the group is not shown the address (D166)",
              plain.get("ok") is not False and until_true(lambda: joined("Quiet"), 30)
              and told("Quiet")["reach"]["shared"] is False)
        phone_ask({"cmd": "group-leave", "group": quiet})

        choir = offered("Choir")
        tap("Join and share it")
        until(lambda: joined("Choir") and told("Choir")["reach"]["shared"], "the phone joins Choir, sharing", 30)
        check("Join and share it joins, and the group is shown the address",
              told("Choir")["reach"]["shared"] is True and told("Club")["reach"]["shared"] is False)
        shot("android-24-joined")

        for who, keep in (("Ola", True), ("Pia", False)):
            sam.ask({"cmd": "group-add", "group": choir, "people": [who]})
            until(lambda: told("Choir")["reach"]["added"] == [who], f"the phone is to tell of {who}", 40)
            until(lambda: says(f"{who} was added to Choir"), f"{who} on the phone", 30)
            says_so = (f"{who} was added to Choir, and you are not connected with them. They can see your "
                       "always-on device's address.")
            check(f"the phone tells of {who} in the words every window uses", says_so in [n["text"] for n in screen()])
            shot(f"android-25-told-of-{who.lower()}")
            check(f"nothing is answered about {who} for its person", told("Choir")["reach"]["shared"] is True)
            tap("Keep sharing it" if keep else "Stop sharing it")
            until(lambda: told("Choir")["reach"]["added"] == [], f"answered about {who}", 30)
            shared = told("Choir")["reach"]["shared"]
            if keep:
                check("Keep sharing it keeps the address shown, and tells no more", shared is True)
            else:
                check("Stop sharing it empties what the group is shown", shared is False)

        # The same choice later, in About the group: once the cards answered
        # are gone, so that the list stands still under the tap.
        until(lambda: not says("was added to Choir"), "the cards answered gone", 20)
        time.sleep(1)
        tap_exact("Choir")
        if not until_true(lambda: says("Details for Choir"), 10):
            print("on screen after tapping Choir:", [n["text"] or n["desc"] for n in screen()][:30], flush=True)
            print("the phone's Choir:", [g for g in phone_ask({"cmd": "groups"}).get("groups", []) if g["name"] == "Choir"], flush=True)
        details_button("Choir")
        until(lambda: says("Share my always-on device with this group"), "about the group", 20)
        shot("android-26-about-group")
        tap("Share my always-on device with this group")
        until(lambda: told("Choir")["reach"]["shared"] is True, "shared from About the group", 20)
        check("About the group shares the always-on device with it", True)
        tap("Share my always-on device with this group")
        until(lambda: told("Choir")["reach"]["shared"] is False, "stopped from About the group", 20)
        check("and stops sharing it", True)

        if family:
            # The phone made Family, so it may try to take someone out.
            to_people()
            tap_exact("Family")
            details_button("Family")
            # Taking someone out moves a group on, by its menu beside them:
            # DRIVE_SUCCESSION has it, and Family stays as it is here.
            until(lambda: says("What to do about"), "the members, with what may be done", 20)
            shot("android-27-members")
            members = phone_ask({"cmd": "group-members", "group": family})["members"]
            check("Family's members are listed, nobody left", len(members) == 3 and not any(m.get("left") for m in members))
            # Lea leaves it. The service goes on listing her, as having left.
            lea.ask({"cmd": "group-leave", "group": family})
            until(lambda: says("Left the group: Lea"), "who left, beneath the members", 40)
            check("someone who left a group is named beneath its members", True)
            shot("android-28-left")
            in_it = next(g for g in phone_ask({"cmd": "groups"})["groups"] if g["group"] == family)
            members = phone_ask({"cmd": "group-members", "group": family})["members"]
            check("and is no longer counted in it",
                  in_it["members"] == 2 and [m["name"] for m in members if m.get("left")] == ["Lea"])
        to_people()
        # Refusing someone who is in a group that sees the address asks
        # about that then. Sam is in Choir: it is shared again, he is
        # refused on the phone, and Stop sharing it there empties it.
        phone_ask({"cmd": "group-reach", "group": choir, "share": True})
        until(lambda: told("Choir")["reach"]["shared"] is True, "Choir is shown the address again", 20)
        # What the phone calls Sam: Samuel, where the details part ran.
        called = sam_called()
        tap_exact(called)
        details_button(called)
        seek_tap(f"Refuse {called}")
        tap_exact("Refuse")
        until(lambda: says("can still see your always-on device's address there."), "asked about Sam", 30)
        on_screen = [n["text"] for n in screen()]
        asked = [t for t in on_screen if t.startswith(f"{called} is in ") and
                 t.endswith(" and can still see your always-on device's address there.")]
        check("refusing someone says where they still see the always-on device", len(asked) == 1 and "Choir" in asked[0])
        check("and leaves it shared until the person says", told("Choir")["reach"]["shared"] is True)
        shot("android-29-refused-still-sees")
        tap("Stop sharing it there")
        until(lambda: told("Choir")["reach"]["shared"] is False, "sharing with Choir stopped", 30)
        check("Stop sharing it there empties what the group is shown", True)
        until(lambda: not says("can still see your always-on device's address there."), "the question gone", 20)
        check("and it is not asked again", True)
    finally:
        for p in people:
            p.stop()
        # What this made of the phone is undone, however far it got: a later
        # ring would ask about sharing the always-on device, and Sam would
        # stay refused.
        off = phone_ask({"cmd": "host-off"})
        # A refused contact is listed only when all are asked for.
        sam_id = next((c["identity"] for c in phone_ask({"cmd": "contacts", "all": True}).get("contacts") or []
                       if c["name"] in ("Sam", "Samuel") and c.get("refused")), None)
        if sam_id:
            phone_ask({"cmd": "contact", "who": bytes.fromhex(sam_id), "setting": "unrefuse"})
        to_people()
    until(lambda: not (phone_ask({"cmd": "recovery-sheet"}).get("hosts") or []), "the phone's always-on device gone", 30)
    check("the phone is no always-on device again, and Sam not refused", off.get("ok") and off.get("hosts") == [] and
          all(not c.get("refused") for c in phone_ask({"cmd": "contacts", "all": True}).get("contacts") or []))


def phone_refused():
    """Data another version of Cardinal wrote. The service will not start on
    it, the phone says why in words, and nothing is changed. Of a later
    version's it offers no way to start again. Of an earlier version's,
    Start again says what will be removed and asks first; on the person's
    word it is removed, and the phone opens on setup."""
    data = "files/cardinal"
    everything = lambda: adb(
        "shell", f"run-as {PACKAGE} sh -c 'cd {data} && find . -type f | sort | xargs stat -c \"%n %s %Y\"'",
        timeout=60)
    adb("shell", "am", "force-stop", PACKAGE)
    time.sleep(1.5)
    # What a version yet to come would leave: a format this one does not know.
    adb("shell", f"run-as {PACKAGE} sh -c 'echo 7 > {data}/format'")
    later = everything()
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("Cardinal Contact's data on this device was written by a later version"), "the later refusal", 60)
    on_screen = [n["text"] for n in screen()]
    check("of a later version's data the phone says so in the words every window uses", LATER_DATA in on_screen)
    check("and offers no way to start again", not says("Start again"))
    shot("android-29-refused-later")
    time.sleep(3)
    check("and nothing was changed", everything() == later and phone_ask({"cmd": "status"}) == {})

    adb("shell", "am", "force-stop", PACKAGE)
    time.sleep(1.5)
    # What an earlier version left: everything, and no word of its format.
    adb("shell", f"run-as {PACKAGE} rm {data}/format")
    before = everything()
    check("the phone holds a person's data, with no word of its format",
          "./identity.log" in before and "./format" not in before)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("Cardinal Contact's data on this device was written by an earlier version"), "the refusal", 60)
    check("the phone says so in the words every window uses", OLD_DATA in [n["text"] for n in screen()])
    shot("android-30-refused")
    time.sleep(4)
    check("nothing was changed", everything() == before)
    check("and no service runs on it", phone_ask({"cmd": "status"}) == {})

    tap("Start again on this device")
    until(lambda: says("Start again on this device?"), "asked first", 15)
    said = [n["text"] for n in screen()]
    check("Start again says what will be removed",
          any(s.startswith("This removes Cardinal Contact's data from this device: who you are on it, ")
              and "the people you know and your conversations" in s and s.endswith("It cannot be undone.")
              for s in said))
    shot("android-31-start-again")
    check("and asks first: nothing is removed yet", everything() == before)
    tap_exact("Cancel")
    time.sleep(1)
    check("Cancel removes nothing", everything() == before and OLD_DATA in [n["text"] for n in screen()])

    # Everything but folders, sockets too (control.sock, bluetooth.sock),
    # with when each was last written, by the phone's clock.
    written = lambda: [l.rsplit(" ", 1) for l in adb(
        "shell", f"run-as {PACKAGE} sh -c 'cd {data} && find . ! -type d | sort | xargs stat -c \"%n %Y\"'",
        timeout=60).splitlines() if l.strip()]
    tap("Start again on this device")
    until(lambda: says("Start again on this device?"), "asked again", 15)
    asked = int(adb("shell", "date", "+%s").strip())
    tap_exact("Start again")
    until(lambda: says("Welcome to Cardinal Contact"), "setup, again", 60)
    # A service that answers, and holds nobody: no identity in what it says.
    fresh = phone_ask({"cmd": "status"})
    check("started again, the phone opens on setup", fresh.get("ok") is True and fresh["identity"] is None)
    # What `cardinal clear` leaves: the settings, and the files kept on this
    # device only. Anything else there now the new service wrote since.
    now = written()
    print("  after starting again:", [n for n, _ in now], flush=True)
    kept = lambda n: n == "./config.toml" or n.startswith(("./local/", "./local-shared/"))
    left = sorted(n for n, t in now if not kept(n) and int(t) < asked)
    check("and what was there is gone: of what the service wrote, only config.toml and the local folders",
          not left or print("  left:", left, flush=True))
    shot("android-32-started-again")


def phone_setup(root, session):
    """The smoke: the app put on afresh, set up with the 24 words, connected
    to Sam by an invitation pasted in, and a message each way. Every
    session starts with it; what it leaves is the conversation with Sam."""
    adb("shell", "settings", "put", "global", "window_animation_scale", "0")
    adb("shell", "settings", "put", "global", "transition_animation_scale", "0")
    adb("shell", "settings", "put", "global", "animator_duration_scale", "0")
    # A message's banner would lie over what is tapped: banners are shown
    # only where they are under test.
    adb("shell", "settings", "put", "global", "heads_up_notifications_enabled", "0")
    # The phone's power and network as the emulator has them: a part that
    # unplugged it (hosting, group_video) or made its network metered does
    # not carry that into the sessions after it. Unplugged, a phone helps
    # nobody and dials no device it lost (D86), which no later part means.
    adb("shell", "dumpsys", "battery", "reset")
    adb("shell", "cmd", "netpolicy", "set", "metered-network", "AndroidWifi", "false")
    # The emulators Play Store updates Googles apps in the first minutes
    # after a boot, which fills its data partition (6 GB) until the app no
    # longer installs (INSTALL_FAILED_INSUFFICIENT_STORAGE). The emulator is
    # read-only, so this is undone when it stops.
    adb("shell", "pm", "disable-user", "--user", "0", "com.android.vending", timeout=30)
    adb("shell", "pm", "uninstall-system-updates", timeout=120)
    adb("uninstall", PACKAGE, timeout=30)
    print(adb("install", "-g", "-r", APK, timeout=120).strip()[-200:], flush=True)
    no_bluetooth()
    # A full phone has room for next to nothing.
    quiet_phone(adb, ['retention = "on-demand"', "on_demand_budget = 1000"] if "full" in session else ())
    sooner.clear()
    for part in session:
        sooner.update(SOONER.get(part, {}))
    if sooner:
        adb("exec-out", "run-as", PACKAGE, "mkdir", "-p", "files")
        adb("exec-out", "printf '%s\\n' " + " ".join(f"'{k}={v}'" for k, v in sooner.items()) +
            f" | run-as {PACKAGE} sh -c 'cat > files/test-environment'")
    phone_asker()
    # With someone who can call, the phone asks once to ring while it sleeps
    # (D86): said to be asked already, and asked in the part `can_ring`.
    adb("exec-out", "run-as", PACKAGE, "mkdir", "-p", "files")
    adb("exec-out", "run-as", PACKAGE, "touch", "files/asked-sleep")
    if "settings" in session:
        # Before the service first starts: the router it is to see.
        adb("exec-out", "run-as", PACKAGE, "mkdir", "-p", "files")
        adb("exec-out", f"echo {TEST_ROUTER} | run-as {PACKAGE} sh -c 'cat > files/test-router'")
        told = adb("exec-out", "run-as", PACKAGE, "cat", "files/test-router").strip()
        print("the router the phone's service is to see:", repr(told), flush=True)
        # Bluetooth's permissions are to be asked for by Settings, as on
        # a phone the app was just put on: the emulator's radio is netsim's.
        for perm in BLUETOOTH_PERMISSIONS:
            adb("shell", "pm", "revoke", PACKAGE, perm)
        adb("shell", "cmd", "bluetooth_manager", "enable")
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("Welcome to Cardinal Contact"), "the welcome page", 40)
    check("the service starts inside the app, and asks for setup", True)
    shot("android-1-welcome")

    type_in("What should people call you?", "Grandma" if "hosting" in session else "Maria")
    # What the field holds, as typed: the emulator's keyboard now and
    # then doubles a first letter, which is not under test.
    typed = next((n["text"] for n in screen() if n["text"].endswith(("aria", "randma"))), "Maria")
    tap("This is my first device")
    until(lambda: says("Write these 24 words down"), "the words", 15)
    nodes = screen()
    words = {}
    for n in nodes:
        m = re.match(r"(\d+)\. (\w+)$", n["text"])
        if m:
            words[int(m[1])] = m[2]
    # No picture here or once they are typed: pictures are kept, words are not.
    check("the 24 words are shown", len(words) == 24)
    tap("I have written them down")
    until(lambda: says("Check your words"), "the check", 10)
    shot("android-3-check")
    asks = [int(m) for n in screen() for m in re.findall(r"Word number (\d+)", n["text"])]
    type_in(f"Word number {asks[0]}", words[asks[0]])
    type_in(f"Word number {asks[1]}", words[asks[1]])
    tap("Finish")
    until(lambda: says("Chats") and says("New chat"), "Chats", 20)
    check("setup finishes, with no command line", True)
    kept = phone_ask({"cmd": "me"}).get("name")
    if kept != typed:
        print(f"typed {typed!r}, the service keeps {kept!r}", flush=True)
    check("the name typed is the person's", kept == typed)
    phone_name = adb("shell", "settings", "get", "global", "device_name").strip()
    called = [d["name"] for d in phone_ask({"cmd": "devices"}).get("devices", [])]
    check(f"and the phone is named as its settings name it ({phone_name})", called == [phone_name])
    # D147: the device's key comes from the Android Keystore, given by the app.
    secrets = phone_ask({"cmd": "status"}).get("secrets") or {}
    print("the phone's secrets:", secrets, flush=True)
    check("the service keeps its secrets under the key the app gives from the Keystore",
          secrets.get("key_in") == "the app")
    shot("android-4-people")

    sam = Person(root, "Sam")
    sam_said = sam.cli("init", "--yes", "--name", "Sam")
    sam_words = {int(n): w for n, w in re.findall(r"\b(\d+)\.\s+([a-z]+)", sam_said)}
    code = sam.ask({"cmd": "invite", "address": f"10.0.2.2:{sam.port}", "name": "Sam"})["code"]
    if "settings" in session:
        # The router the settings session names brings "Is this your
        # network?", which takes the empty list's place (Places.kt).
        check("with no chats and the network asked about, Chats asks it",
              until_true(lambda: says("Is this your network?"), 20) and not says("No chats yet"))
    else:
        check("with no chats, Chats says so and offers Invite someone",
              says("No chats yet") and says("Invite someone"))
    new_chat("Use an invitation")
    type_in("Paste what they sent you", code)
    shown = [n["text"] for n in screen() if n["text"].startswith("cardinal:")]
    check("the invitation reached the field intact", shown == [code])
    keyboard_away()
    shot("android-5-accept")
    tap("Connect")
    time.sleep(1.5)
    shot("android-5b-connecting")
    print("on screen:", [n["text"] for n in screen() if n["text"]][:12], flush=True)
    until(lambda: sam.ask({"cmd": "conversations"})["conversations"], "the phone connects", 40)
    check("the phone connects to a daemon by invitation", True)
    until(lambda: says("Sam"), "Sam on the list", 15)
    shot("android-6-listed")

    them = sam.ask({"cmd": "conversations"})["conversations"][0]["name"]
    sam.cli("say", them, "Hello from the laptop")
    until(lambda: says("Hello from the laptop"), "the message on the phone", 30)
    check("a message arrives on the phone with nobody asking", True)
    tap("Sam")
    until(lambda: says("Message Sam"), "the conversation", 10)
    until(lambda: sam.ask({"cmd": "messages", "who": them})["messages"][0]["state"] == "read",
          "read travels back", 20)
    check("opening it tells the other side it was read", True)
    shot("android-7-chat")

    type_in("Message Sam", "Hello from the phone")
    # The keyboard away first: Send is found where it is, not where it was
    # while the keyboard was closing and the bar moved down (a tap that
    # went to nothing, under load).
    keyboard_away()
    time.sleep(0.5)
    tap("Send")
    until(lambda: any(m["text"] == "Hello from the phone"
                      for m in sam.ask({"cmd": "messages", "who": them})["messages"]),
          "the reply reaches the laptop", 20)
    check("a message typed on the phone reaches the laptop", True)
    until(lambda: says("Sent"), "the phone says sent", 10)
    check("the phone says it was sent", True)
    shot("android-8-sent")

    return {"root": root, "sam": sam, "them": them, "words": words, "sam_words": sam_words,
            "phone_name": phone_name, "lea": None, "family": None}


def phone_messages(ctx):
    """What can be done with a message, by long presses; and files each way
    in the conversation."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    # What can be done with a message, by long presses on the phone.
    theirs_now = lambda: sam.ask({"cmd": "messages", "who": them})["messages"]
    by_id = lambda i: next((m for m in theirs_now() if m["id"] == i), None)
    sam.cli("say", them, "lunch?")
    until(lambda: says("lunch?"), "lunch on the phone", 20)
    lunch = theirs_now()[-1]["id"]

    def hold(words):
        n = until(lambda: says(words), f"to see {words!r}", 10)[0]
        adb("shell", "input", "swipe", *n["at"], *n["at"], "900")
        time.sleep(0.8)

    hold("lunch?")
    shot("android-8b-menu")
    tap("👍")
    until(lambda: any(r["text"] == "👍" for r in by_id(lunch)["reactions"]), "the reaction", 15)
    check("a reaction from the phone reaches the laptop", True)
    hold("lunch?")
    tap("Reply")
    adb("shell", "input", "text", "yes")
    tap("Send")
    until(lambda: theirs_now()[-1]["text"] == "yes", "the reply", 15)
    check("a reply from the phone names what it answers", theirs_now()[-1]["reply_to"] == lunch)
    yes = theirs_now()[-1]["id"]
    hold("yes")
    tap("Edit")
    adb("shell", "input", "keyevent", "123")
    adb("shell", "input", "text", "',%sat%snoon'")
    tap("Send")
    until(lambda: (by_id(yes) or {}).get("text") == "yes, at noon", "the edit", 15)
    check("an edit from the phone reaches the laptop", by_id(yes)["edited"] is True)
    shot("android-8c-edited")
    hold("yes, at noon")
    tap("Delete for everyone")
    check("Delete for everyone asks first, saying what Sam sees",
          until_true(lambda: says("They see that a message was deleted."), 10))
    tap_exact("Delete")
    until(lambda: by_id(yes) is None, "the delete", 15)
    check("taking a message back on the phone takes it from the laptop", True)
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        adb("shell", "input", "keyevent", "4")

    # Files, each way. The phone's pickers are the system's, so flag files
    # in the app's folder stand in for them.
    notes = Path(root) / "notes.txt"
    notes.write_bytes(b"what we said\n" * 5000)
    sam.ask({"cmd": "say", "who": them, "text": "the notes", "attach": [str(notes)]})
    until(lambda: says("notes.txt"), "the file on the phone", 20)
    adb("exec-out", "run-as", PACKAGE, "touch", "files/save-here")
    hold("notes.txt")
    tap_exact("Save")
    saved = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/saved/notes.txt", timeout=20)
    until(lambda: len(saved()) == len(notes.read_bytes()), "the file saved on the phone", 20)
    check("a file sent to the phone is saved whole", saved().encode() == notes.read_bytes())
    home = f"/data/user/0/{PACKAGE}/files"
    made = f"head -c 200000 /dev/urandom > files/plans.bin; echo {home}/plans.bin > files/pick"
    adb("shell", f"run-as {PACKAGE} sh -c '{made}'")
    tap("Add a photo or file")
    tap_exact("File")
    until(lambda: says("Sending with your message"), "the file to send", 10)
    type_in("Message Sam", "the plans")
    tap("Send")
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        adb("shell", "input", "keyevent", "4")
    sent = lambda: [m for m in theirs_now() if m["text"] == "the plans" and m["attachments"]]
    until(sent, "the plans on the laptop", 20)
    got = Path(root) / "got.bin"
    sam.ask({"cmd": "save-attachment", "who": them, "id": sent()[0]["id"], "index": 0, "to": str(got)})
    phone_copy = subprocess.run(["adb", "-s", SERIAL, "exec-out", "run-as", PACKAGE, "cat", "files/plans.bin"],
                                capture_output=True, timeout=20).stdout
    check("a file attached on the phone reaches the laptop whole", got.read_bytes() == phone_copy)
    shot("android-8d-files")



def phone_call(ctx):
    """A call, with a tone each way and no sound hardware."""
    sam = ctx["sam"]
    # A call, with a tone each way and no sound hardware. Sam has no window
    # here: this script speaks for Sam, in the way a client does.
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    tap("Call Sam")
    until(lambda: sam.ask({"cmd": "call"})["call"], "the phone rings Sam", 15)
    check("the phone can ring someone", True)
    # What the caller hears until then: written down here, not played.
    heard = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/ringback", timeout=20).split()
    until(lambda: heard()[-1:] == ["on"], "the caller hears it ring", 10)
    check("whoever calls hears it ring", True)
    shot("android-call-calling")
    sam.ask({"cmd": "call-answer"})
    until(lambda: says("End call"), "the call goes live", 15)
    until(lambda: heard()[-1:] == ["off"], "the ringing tone stops", 10)
    check("until it is answered", True)
    time.sleep(1)
    check("an answered call goes live on the phone", True)
    media = call_media(sam)
    media.settimeout(8)
    got = 0
    end = time.time() + 5
    while time.time() < end:
        if (cardinal_api.read_stream("call-media", cardinal_api.receive(media)) or ("",))[0] == "audio":
            got += 1
    media.close()
    print("frames from the phone:", got, flush=True)
    check("sound from the phone reaches the laptop", got > 150)
    shot("android-call-live")
    sam.ask({"cmd": "call-end"})
    until(lambda: says("Message Sam"), "the call ends on the phone", 15)
    check("hanging up on one side ends it on the other", True)



def phone_details(ctx):
    """The end of About Sam, as the service says of him, and Settings; then
    About Sam: renaming him Samuel, as the parts after it call him."""
    sam = ctx["sam"]
    # The end of About Sam, as the service says of him, and Settings;
    # then back to the conversation.
    connection("Sam")
    nearby_said()
    reach_now_said()
    about_hosts()
    phone_settings_seen()
    tap("Sam")
    until(lambda: says("Message Sam"), "the conversation", 10)

    details("Sam")
    shot("android-9-about")
    before = sam.ask({"cmd": "conversations"})["conversations"][0]["name"]
    tap("Name you see")
    adb("shell", "input", "keyevent", "123")  # to the end
    for _ in range(6):
        adb("shell", "input", "keyevent", "67")
    adb("shell", "input", "text", "Samuel")
    tap("Rename")
    named = lambda: [c["name"] for c in phone_ask({"cmd": "contacts"}).get("contacts", [])]
    until(lambda: named() == ["Samuel"], "the rename", 15)
    check("renaming someone is kept by the service", True)
    told = sam.ask({"cmd": "conversations"})["conversations"][0]["name"]
    check("the one renamed is told nothing", told == before)
    shot("android-9b-renamed")
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        adb("shell", "input", "keyevent", "4")
    adb("shell", "input", "keyevent", "4")
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.5)



def open_with_this_app():
    """Where the phone asks which app opens a cardinal: link (the 0.1.x app
    holds the scheme too): this one, just once."""
    if until_true(lambda: says("Open with"), 5):
        # Once chosen, Android offers it first ("Open with Cardinal Contact"),
        # with the other beneath; else it lists both.
        if not says("Open with Cardinal Contact"):
            tap_exact("Cardinal Contact")
        if until_true(lambda: says("Just once"), 5):
            tap_exact("Just once")


def phone_invitations(ctx):
    """A `cardinal:` link fills in the field and connects Lea; the scanner;
    Invite someone, with its QR code read off the screen; Your devices."""
    root = ctx["root"]
    # A `cardinal:` link from anywhere fills in the field, and no more.
    lea = ctx["lea"] = Person(root, "Lea")
    lea.cli("init", "--yes", "--name", "Lea")
    code = lea.ask({"cmd": "invite", "address": f"10.0.2.2:{lea.port}", "name": "Lea"})["code"]
    adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", code)
    # Beside the 0.1.x app, which holds the `cardinal:` scheme too, the phone
    # asks which app opens it: this one, just once.
    if until_true(lambda: says("Open with"), 5):
        check("beside the 0.1.x app, the phone asks which app opens a cardinal: link", bool(says("Cardinal Contact")))
        shot("android-invitations-0-open-with")
        open_with_this_app()
    until(lambda: [n for n in screen() if n["text"] == code], "the link in the field", 20)
    check("a link fills in the invitation", True)
    check("a link connects nobody by itself", not lea.ask({"cmd": "conversations"})["conversations"])
    shot("android-12-link")
    tap("Connect")
    until(lambda: lea.ask({"cmd": "conversations"})["conversations"], "the link's invitation used", 40)
    check("an invitation opened as a link connects two people", True)

    to_people()
    new_chat("Use an invitation")
    tap("Scan a QR code")
    until(lambda: says("Point the camera at the QR code they are showing you"), "the scanner", 30)
    # No screenshot here: the camera's scene is drawn in software, too slowly for one.
    check("the scanner opens, with the camera", True)
    adb("shell", "input", "keyevent", "4")
    to_people()
    new_chat("Invite someone")
    # Invite someone makes the invitation as it opens.
    until(lambda: says("Share invitation"), "the invitation made", 20)
    check("Invite someone makes an invitation as it opens, to share, with the code itself kept back",
          says("Share invitation") and not says("Get an invitation") and not [n for n in screen() if n["text"].startswith("cardinal:")])
    tap_exact("Show code")
    made = until(lambda: [n["text"] for n in screen() if n["text"].startswith("cardinal:")], "an invitation", 15)
    # With no host and no address given, the invitation names this phone on its local network or VPN (D316).
    at = invitation_endpoint(made[0])
    interfaces = phone_interfaces()
    print("the phone's invitation names", at, "; the emulator's interfaces:", interfaces, flush=True)
    check("the invitation names the phone at an address of its own network, at its service's port, not loopback",
          no_loopback([at]) and at.endswith(f":{PHONE_PORT}")
          and any(i.split()[1].split("/")[0] == at.rsplit(":", 1)[0] for i in interfaces))
    tap("Show QR code")
    until(lambda: says("Hide QR code"), "the QR code", 10)
    shot("android-13-qr")
    check("the QR code on the phone holds the invitation shown", read_qr(OUT / "android-13-qr.png") == made)
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.5)
    to_devices()
    shot("android-10-devices")
    to_people()



def sam_called():
    """What the phone calls Sam now: Sam, or Samuel once the details part renamed him."""
    return next((c["name"] for c in phone_ask({"cmd": "contacts"}).get("contacts", [])
                 if c["name"].startswith("Sam")), "Sam")


def to_sam():
    """The conversation with Sam, from wherever the phone is: where every
    part that starts in it starts."""
    to_people()
    name = sam_called()
    tap_exact(name)
    until(lambda: says(f"Message {name}"), "the conversation with Sam", 15)


def as_samuel():
    """Sam renamed Samuel on the phone, as the details part leaves him, for
    the parts that name him so."""
    if sam_called() == "Samuel":
        return
    sam_id = next(c["id"] for c in phone_ask({"cmd": "conversations"})["conversations"]
                  if c["name"].startswith("Sam"))
    phone_ask({"cmd": "contact", "who": sam_id, "name": "Samuel"})
    until(lambda: sam_called() == "Samuel", "Sam renamed Samuel", 15)


def with_lea(ctx):
    """Lea, connected to the phone: by the link of the invitations part, or
    here by an invitation the phone takes up."""
    if ctx["lea"] is None:
        lea = ctx["lea"] = Person(ctx["root"], "Lea")
        lea.cli("init", "--yes", "--name", "Lea")
        code = lea.ask({"cmd": "invite", "address": f"10.0.2.2:{lea.port}", "name": "Lea"})["code"]
        phone_ask({"cmd": "accept", "code": code, "name": "Lea"})
        until(lambda: lea.ask({"cmd": "conversations"})["conversations"], "lea connects", 40)
    return ctx["lea"]


def files_ready(ctx):
    """Files, open, with Sam called Samuel: where phone_files starts."""
    as_samuel()
    to_people()
    tap("Files")
    time.sleep(0.8)
    shot("android-11-files")
    phone_files(ctx["sam"], ctx["them"], ctx["root"])


def phone_cache_goes(ctx):
    """The copies in the app's cache: a picture's go with its message, those
    opened go as the window starts, and a document another app changed and
    that was not saved back never does."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    run = lambda cmd: adb("shell", f"run-as {PACKAGE} sh -c '{cmd}'")
    held = lambda what: run(f"cd cache; find {what} -type f 2>/dev/null").split("\n")
    picture = Path(root) / "beach.jpg"
    subprocess.run(["convert", "-size", "320x200", "gradient:#2a6fdb-#f2a541", str(picture)], check=True, timeout=20)
    sam.ask({"cmd": "say", "who": them, "text": "the beach", "attach": [str(picture)]})
    of_it = lambda: [f for f in held("pictures thumbs") if "beach.jpg" in f]
    check("a picture and its small one are kept", until_true(lambda: len(of_it()) == 2, 30))
    m = next(m for m in sam.ask({"cmd": "messages", "who": them})["messages"] if m["text"] == "the beach")
    sam.ask({"cmd": "delete-message", "who": them, "id": m["id"]})
    check("and go when it is deleted", until_true(lambda: not of_it(), 30) or print("  ", of_it()))

    # As handed out or opened two hours ago: the first two untouched, the
    # third changed since. And one opened just now. One handed out as it is
    # has the time Copies.kt gives it.
    ago = "touch -d @$(($(date +%s) - 7200))"
    run("mkdir -p cache/open/1 cache/open/2 cache/documents/1 cache/documents/2; "
        "echo a > cache/open/1/old.txt; echo a > cache/open/2/new.txt; "
        "echo a > cache/documents/1/untouched.txt; echo mine > cache/documents/2/changed.txt; "
        "touch -d @1000000000 cache/documents/1/untouched.txt; "
        f"{ago} cache/open/1/old.txt cache/documents/2/changed.txt cache/documents/1")
    adb("logcat", "-c")
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    names = lambda: sorted(f.rsplit("/", 1)[-1] for f in held("open/1 open/2 documents") if f)
    check("as the window starts, what was opened before goes, but not what is new or was changed",
          until_true(lambda: names() == ["changed.txt", "new.txt"], 30) or print("  ", names()))
    check("the changed one is as it was", run("cat cache/documents/2/changed.txt").strip() == "mine")
    check("and the log says that it is left",
          until_true(lambda: "1 files under documents were changed" in adb("logcat", "-d", "-s", "Cardinal"), 10))
    run("rm -r cache/open/2 cache/documents/2")
    until(lambda: phone_ask({"cmd": "status"}), "the service back", 40)


def polish_ready(ctx):
    """The conversation with Samuel, a picture from him the last thing in
    it: where phone_polish starts, whatever came before."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    as_samuel()
    # Polish judges the order of its own files on one screen: files an
    # earlier part left at the top of the folder (file_history's) would push
    # some off it.
    for f in phone_ask({"cmd": "files"}).get("files", []):
        if not f.get("folder"):
            phone_ask({"cmd": "remove", "path": f["name"]})
    adb("exec-out", "run-as", PACKAGE, "touch", "files/opened")
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    picture = Path(root) / "photo.jpg"
    subprocess.run(["convert", "-size", "320x200", "gradient:#2a6fdb-#f2a541", str(picture)],
                   check=True, timeout=20)
    sam.ask({"cmd": "say", "who": them, "text": "a picture", "attach": [str(picture)]})
    to_people()
    tap_exact("Samuel")
    until(lambda: [n for n in screen() if n["desc"] == "photo.jpg"], "the picture shown", 30)
    phone_polish(sam, them, root)


def system_files_ready(ctx):
    """note.txt in the folder shared with Samuel, as phone_files leaves it."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    as_samuel()
    if "note.txt" not in [f["name"] for f in sam.ask({"cmd": "files", "path": f"People/{them}"})["files"]]:
        note = Path(root) / "note.txt"
        note.write_text("hello\n")
        sam.ask({"cmd": "put", "from": str(note), "to": f"People/{them}"})
        until(lambda: "note.txt" in [f["name"] for f in phone_ask({"cmd": "files", "path": "People/Samuel"})
                                     .get("files", [])], "note.txt on the phone", 30)
    system_files(sam, them)


def groups_ready(ctx):
    ctx["family"] = phone_groups(ctx["sam"], with_lea(ctx), ctx["root"])


# Groups made for a call (D92-D94). Bo, Cy and Dee are the phone's contacts
# and not each other's; Cy names an always-on device of her own, so that
# joining a group with people she has not connected with asks her first.

def call_people(ctx):
    """Bo, Cy and Dee, connected to the phone by its taking up their
    invitations; Cy a host of her own. The phone's calls use a tone."""
    if ctx.get("bo"):
        return ctx["bo"], ctx["cy"], ctx["dee"]
    made = []
    for name in ("Bo", "Cy", "Dee"):
        # A home of its own: other parts in the session have a Bo too.
        p = Person(ctx["root"], f"cg-{name}")
        p.name = name
        p.cli("init", "--yes", "--name", name)
        code = p.ask({"cmd": "invite", "address": f"10.0.2.2:{p.port}", "name": name})["code"]
        phone_ask({"cmd": "accept", "code": code, "name": name})
        until(lambda: p.ask({"cmd": "conversations"})["conversations"], f"{name} connects", 40)
        made.append(p)
    bo, cy, dee = made
    cy.cli("host", "--address", f"127.0.0.1:{cy.port}")
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    ctx["bo"], ctx["cy"], ctx["dee"] = bo, cy, dee
    return bo, cy, dee


def seek_exact(words, secs=40):
    """Scrolls until something says exactly this, and taps it."""
    if not seek(words, secs, exact=True):
        raise TimeoutError(f"to see exactly {words!r}")
    tap_exact(words)


def call_of(ask):
    return (ask({"cmd": "call"}).get("call") or {})


def offer_in(ask, g):
    return next((o for o in ask({"cmd": "groups"}).get("offers", []) if o["group"] == g), None)


def joined_in(ask, g):
    return next((x for x in ask({"cmd": "groups"}).get("groups", []) if x["group"] == g), None)


def phone_is_called(p):
    """What `p` calls the phone's person."""
    return next(c["name"] for c in p.ask({"cmd": "contacts"})["contacts"] if c["name"] not in ("Bo", "Cy", "Dee", "Ann"))


def made_for_a_call(people):
    """A call group the phone owns, with `people` joined; its id."""
    g = phone_ask({"cmd": "group-create", "name": "Made for a test", "people": [p.name for p in people],
                   "for_call": True})["group"]
    for p in people:
        until(lambda: offer_in(p.ask, g), f"{p.name} is offered it", 40)
        join_group(p.ask, g)
    until(lambda: all(not m.get("left") and m.get("role") for m in
                      phone_ask({"cmd": "group-members", "group": g}).get("members", [])) and
          len(phone_ask({"cmd": "group-members", "group": g}).get("members", [])) == len(people) + 1,
          "everyone in it", 40)
    return g


class Speaking:
    """Someone on this computer speaking on their call, with no window: Opus
    silence, a valid packet of 20 ms, sent every 20 ms on their call-media
    connection, so that the phone hears a voice from their device and names
    it; what comes back is read and dropped."""

    def __init__(self, p):
        import threading
        self.media = call_media(p)
        self.stop = False
        threading.Thread(target=self.run, daemon=True).start()
        threading.Thread(target=self.drain, daemon=True).start()

    def run(self):
        n = 0
        while not self.stop:
            n += 1
            try:
                self.media.send(cardinal_api.stream_message("call-media", "audio", audio=n.to_bytes(4, "big") + b"\xf8\xff\xfe"))
            except OSError:
                return
            time.sleep(0.02)

    def drain(self):
        while not self.stop:
            try:
                if not self.media.recv(65536):
                    return
            except OSError:
                return

    def end(self):
        self.stop = True
        time.sleep(0.1)
        self.media.close()


def shown_of(ask, g):
    """How the window shows a call group: its members but the person, by the
    person's names for them; up to three, else two and how many others."""
    others = [m["name"] for m in ask({"cmd": "group-members", "group": g}).get("members", [])
              if not m.get("you") and not m.get("left") and not m.get("taken_out")]
    if not others:
        # Nobody else in it: shown by the name it holds, as on the Linux client.
        return (joined_in(ask, g) or offer_in(ask, g) or {}).get("name", "")
    return ", ".join(others) if len(others) <= 3 else ", ".join(others[:2]) + f" and {len(others) - 2} others"


def answer(p, **more):
    """`p` answers the call ringing there: saying it joins the group where
    answering joins one (`join`), and only there."""
    req = {"cmd": "call-answer", **more}
    if call_of(p.ask).get("joins"):
        req["join"] = True
    return p.ask(req)


def hang_up(*people):
    for p in people:
        if call_of(p.ask):
            p.ask({"cmd": "call-end"})
    if call_of(phone_ask):
        phone_ask({"cmd": "call-end"})
    until(lambda: not call_of(phone_ask), "the phone's call over", 20)


def phone_group_call(ctx):
    """New group call with Bo and Cy: a group made for the call, named by
    the names they and the phone's person suggest, rings them both; each
    answers, which joins it: Bo with nothing to ask, Cy only once she says
    whether to share her always-on device. New group call with the same
    two again calls the same group."""
    bo, cy, _ = call_people(ctx)
    to_people()
    before = {g["group"] for g in phone_ask({"cmd": "groups"}).get("groups", [])}
    new_chat("New group call")
    until(lambda: any(n["text"] == "Call" for n in screen()), "the picker", 10)
    tap_exact("Bo")
    tap_exact("Cy")
    shot("android-cg-1-new-group-call")
    tap_exact("Call")
    fresh = lambda: [g for g in phone_ask({"cmd": "groups"}).get("groups", []) if g["group"] not in before]
    made = until(fresh, "the call group made", 30)[0]
    g = made["group"]
    me = phone_ask({"cmd": "me"})["name"]
    check("New group call makes a group made for a call", made.get("for_call") is True)
    check("named by the names they suggest, the person's first", made["name"] == f"{me}, Bo, Cy")
    until(lambda: call_of(bo.ask).get("state") == "ringing" and call_of(cy.ask).get("state") == "ringing",
          "Bo and Cy ring", 40)
    rung = call_of(bo.ask)
    check("and rings them both, each only offered it, so answering joins it",
          rung.get("group") == g and rung.get("joins") is True and call_of(cy.ask).get("joins") is True)
    check("saying who is calling", (rung.get("caller") or {}).get("name") == phone_is_called(bo))
    check("Bo, with no always-on device, is not asked", not (rung.get("reach") or {}).get("ask"))
    said = answer(bo)
    check("Bo answers", said.get("ok") is True)
    until(lambda: call_of(bo.ask).get("state") == "live" and joined_in(bo.ask, g), "Bo joined and on the call", 30)
    check("and answering joined him to the group", True)
    asked = call_of(cy.ask).get("reach") or {}
    check("Cy, with an always-on device and Bo a stranger, is asked first", asked.get("ask") is True)
    # D166: no answer is a no, here as in group-join: she joins, not sharing.
    # (interface.md's call-answer still says it fails with the question.)
    said = answer(cy)
    print("Cy answers with no answer about her always-on device:", said, flush=True)
    until(lambda: joined_in(cy.ask, g) and call_of(cy.ask).get("state") == "live", "Cy joined and on the call", 30)
    shared = next((x.get("reach", {}).get("shared") for x in cy.ask({"cmd": "groups"}).get("groups", []) if x["group"] == g), None)
    check("an answer without her answer about it is a no (D166): she joins, is on the call, and shares nothing",
          shared is False)
    until(lambda: call_of(phone_ask).get("state") == "live", "the phone live", 20)
    until(lambda: says("Leave call") and not says("Ringing"), "the call live on the screen", 20)
    shot("android-cg-2-group-call-live")
    tap("Leave call")
    until(lambda: not call_of(phone_ask), "the phone leaves the call", 20)
    check("Leave call leaves it", True)
    hang_up(bo, cy)

    to_people()
    new_chat("New group call")
    tap_exact("Bo")
    tap_exact("Cy")
    tap_exact("Call")
    until(lambda: call_of(phone_ask).get("group"), "the phone calls", 20)
    check("New group call with the same two calls the same group",
          call_of(phone_ask)["group"] == g and len(fresh()) == 1)
    hang_up(bo, cy)


def phone_group_ring(ctx):
    """A group call rings the phone in a call group Bo made with it and Ann,
    which it was only offered: the screen says it is a group call, Bo is
    calling, Ann is in it, Bo looks after it, and that answering adds the
    phone to it; the notification says so. Decline leaves the offer, and
    under Calls says it; Answer to the next ring joins. On it, the phone,
    a member, cannot add people, and is told who can."""
    bo, cy, _ = call_people(ctx)
    # Ann knows Bo and not the phone: a member it knows by the group's name for her.
    if not ctx.get("ann"):
        ann = ctx["ann"] = Person(ctx["root"], "cg-Ann")
        ann.name = "Ann"
        ann.cli("init", "--yes", "--name", "Ann")
        code = ann.ask({"cmd": "invite", "address": f"127.0.0.1:{ann.port}", "name": "Ann"})["code"]
        bo.cli("accept", code, "--name", "Ann")
        until(lambda: ann.ask({"cmd": "conversations"})["conversations"], "Ann meets Bo", 40)
    # The phone, behind the emulator's NAT, is reached by Bo only on a
    # session it opened: a message to him opens one, for the offer to come by.
    phone_ask({"cmd": "say", "who": "Bo", "text": "call me"})
    until(lambda: any(m["text"] == "call me" for m in bo.ask({"cmd": "messages", "who": phone_is_called(bo)})
                      .get("messages", [])), "the phone's message reaches Bo", 40)
    to_people()
    phone = phone_is_called(bo)
    made = bo.ask({"cmd": "group-create", "name": f"Bo, {phone}, Ann", "people": [phone, "Ann"], "for_call": True})
    if not made.get("ok"):
        raise TimeoutError(f"Bo to make the group: {made}")
    g = made["group"]
    until(lambda: offer_in(phone_ask, g), "the phone is offered it", 120)
    # Under Calls its row says who added the phone; nothing above the list does.
    nodes = screen()
    calls_at = next((n["at"][1] for n in nodes if n["text"] == "Calls"), None)
    added = [n["at"][1] for n in nodes if n["text"].startswith("Bo added you")]
    check("an offered call group is not shown above the list, only as its row under Calls",
          all(calls_at is not None and y > calls_at for y in added))
    bo.ask({"cmd": "call-start", "group": g})
    until(lambda: call_of(phone_ask).get("state") == "ringing", "the phone rings", 40)
    name = shown_of(phone_ask, g)
    until(lambda: says("Group call with Ann"), "the ringing screen", 20)
    lines = ["Bo", "Group call with Ann", "Looked after by Bo", "Answering adds you to this group."]
    nodes = screen()
    shown = [n["text"] for n in nodes if n["text"]]
    # A call's button is one thing to a screen reader, by its name.
    buttons = [n["desc"] for n in nodes if n["desc"]]
    print("ringing:", shown, buttons, flush=True)
    check("the ringing screen says, top to bottom, the caller, Group call with the others, who looks after it, "
          "and that answering joins", shown[:4] == lines)
    check("and says nothing twice, nor Is calling you", "Is calling you" not in shown and shown.count("Bo") == 1)
    check("with Decline and Answer, asking nothing more", "Answer" in buttons and "Decline" in buttons
          and "Answer and share it" not in shown + buttons)
    shot("android-cg-3-ringing")
    notes = adb("shell", "dumpsys", "notification", "--noredact", timeout=40)
    check("the ring's notification says who is calling, and that it is a group call, with whom",
          "Bo is calling" in notes and f"Group call · {name}" in notes)
    adb("shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(2)
    shot("android-cg-4-ringing-notification")
    adb("shell", "cmd", "statusbar", "collapse")
    time.sleep(1)
    tap_exact("Decline")
    until(lambda: not call_of(phone_ask), "the ring stops", 20)
    check("Decline says no to the call and leaves the offer",
          offer_in(phone_ask, g) is not None and not joined_in(phone_ask, g))
    check("which says how it ended", (offer_in(phone_ask, g).get("last_call") or {}).get("how") == "declined")
    hang_up(bo)
    to_people()
    check("the offer is under Calls", seek(name, 20) and bool(says("Calls")))
    shot("android-cg-5-offered-under-calls")

    bo.ask({"cmd": "call-start", "group": g})
    until(lambda: call_of(phone_ask).get("state") == "ringing", "the phone rings again", 40)
    tap_exact("Answer")
    until(lambda: joined_in(phone_ask, g) and call_of(phone_ask).get("state") == "live", "the phone joins", 30)
    check("Answer joins the group, and the call", True)
    until(lambda: call_of(bo.ask).get("state") == "live", "Bo live", 20)
    tap("Who is in it")
    until(lambda: says("Only Bo can add people."), "who can add people", 20)
    rows = screen()
    add = next((n for n in rows if n["text"] == "Add people"), None)
    check("a member cannot add people, and is told who can", add is not None)
    check("the list is headed by the group as it is shown, each member with their role mark and On the call",
          any(n["text"] == name for n in rows) and any(n["text"] == "Bo · Owner" for n in rows)
          and any(n["text"] == "On the call" for n in rows))
    shot("android-cg-6-not-an-admin")
    tap_exact("Close")
    hang_up(bo, ctx["ann"])


def phone_call_add_two(ctx):
    """Add people on a call between two: the phone calls Bo, adds Cy; it is
    told first what will happen; then the call with Bo ends and the call
    group of the three rings Bo and Cy."""
    bo, cy, _ = call_people(ctx)
    to_people()
    tap_exact("Bo")
    tap("Call Bo")
    until(lambda: call_of(bo.ask).get("state") == "ringing", "Bo rings", 20)
    answer(bo)
    until(lambda: call_of(phone_ask).get("state") == "live", "the call live", 20)
    first = call_of(phone_ask)["id"]
    tap("Add people")
    until(lambda: says("Add people to this call"), "the picker", 15)
    tap_exact("Cy")
    tap_exact("Add people")
    said = "A group call with Bo and Cy is started, and this call ends. Everyone, Bo included, is rung and joins by answering."
    until(lambda: says("Start a group call?"), "what will happen", 15)
    check("before anything is done, it says what will happen", bool(says(said)))
    check("and nothing has: the call with Bo goes on", call_of(phone_ask).get("id") == first)
    shot("android-cg-7-add-people-two")
    tap_exact("Start group call")
    until(lambda: call_of(phone_ask).get("group"), "the phone calls the group", 30)
    g = call_of(phone_ask)["group"]
    group = joined_in(phone_ask, g)
    names = sorted(m["name"] for m in phone_ask({"cmd": "group-members", "group": g})["members"] if not m.get("you"))
    check("it calls the call group of the three", group.get("for_call") is True and names == ["Bo", "Cy"])
    until(lambda: call_of(bo.ask).get("group") == g and call_of(bo.ask).get("state") == "ringing", "Bo rung in it", 40)
    check("the call between two ended, and Bo is rung in the group", call_of(bo.ask).get("id") != first)
    until(lambda: call_of(cy.ask).get("state") == "ringing", "Cy rung", 40)
    check("and so is Cy", True)
    answer(bo)
    answer(cy, reach=False)
    until(lambda: call_of(bo.ask).get("state") == "live" and call_of(cy.ask).get("state") == "live", "both answer", 30)
    check("each joins by answering", True)
    hang_up(bo, cy)


def phone_call_add_group(ctx):
    """On a group call the phone owns, Who is in it: Bo on the call, Cy not,
    with Ring, which rings her alone; then Add people adds Dee, saying
    first that she can read what the group holds, and rings only her."""
    bo, cy, dee = call_people(ctx)
    g = made_for_a_call([bo, cy])
    phone_ask({"cmd": "call-start", "group": g})
    until(lambda: call_of(bo.ask).get("state") == "ringing" and call_of(cy.ask).get("state") == "ringing", "both rung", 40)
    answer(bo)
    cy.ask({"cmd": "call-end"})
    until(lambda: call_of(phone_ask).get("state") == "live" and not call_of(cy.ask), "Bo on it, Cy not", 30)
    talk = Speaking(bo)
    bo_id = next(c["identity"] for c in phone_ask({"cmd": "contacts"})["contacts"] if c["name"] == "Bo")
    until(lambda: any(v.get("identity") == bo_id for v in call_of(phone_ask).get("voices", [])), "the phone hears Bo", 30)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    tap("Who is in it")
    until(lambda: says("On the call"), "who is on the call", 30)
    rows = screen()
    check("the list says who is on the call, and has Ring beside a contact who is not",
          ring_button(rows) is not None and any(n["text"] == "On the call" for n in rows))
    shot("android-cg-8-who-is-in-it")
    tap_ring()
    until(lambda: call_of(cy.ask).get("state") == "ringing", "Cy rung", 30)
    check("Ring rings her into the call, and nobody else", call_of(bo.ask).get("state") == "live")
    cy.ask({"cmd": "call-end"})
    until(lambda: not call_of(cy.ask), "Cy says no", 10)
    tap_exact("Add people")
    until(lambda: says(f"Add people to {shown_of(phone_ask, g)}"), "the picker", 15)
    tap_exact("Dee")
    tap_exact("Add people")
    until(lambda: says(f"Add people to {shown_of(phone_ask, g)}?"), "what adding says", 15)
    check("before adding, it says she can read what the group already holds",
          bool(says(f"Dee can read what {shown_of(phone_ask, g)} already holds, its messages and files.")))
    shot("android-cg-9-add-people-group")
    tap_exact("Add and ring")
    until(lambda: offer_in(dee.ask, g) or joined_in(dee.ask, g), "Dee offered the group", 40)
    until(lambda: call_of(dee.ask).get("state") == "ringing", "Dee rung", 40)
    check("Add people adds her and rings her into the call, as one offered", call_of(dee.ask).get("joins") is True)
    check("ringing nobody else", call_of(bo.ask).get("state") == "live" and not call_of(cy.ask))
    answer(dee)
    until(lambda: call_of(dee.ask).get("state") == "live" and joined_in(dee.ask, g), "Dee on the call", 30)
    check("and she joins by answering", True)
    talk.end()
    hang_up(bo, cy, dee)


def ring_button(nodes):
    """Ring, beside a member of the call's group who is not on the call: named for whom it rings."""
    return next((n for n in nodes if n["text"] == "Ring" or n["desc"].startswith("Ring ")), None)


def tap_ring():
    n = until(lambda: ring_button(screen()), "to see Ring", 20)
    adb("shell", "input", "tap", *n["at"])
    time.sleep(1.5)


def phone_keep_group(ctx):
    """Keep this group, in a call group's Details: a name, and it is an
    ordinary group for everyone, listed with groups, for good."""
    bo, _, dee = call_people(ctx)
    g = made_for_a_call([bo, dee])
    shown = shown_of(phone_ask, g)
    to_people()
    seek_exact(shown)
    details(shown)
    seek_tap("Keep this group", exact=True)
    until(lambda: says("This cannot be undone."), "the keep dialog", 15)
    check("it says that it cannot be undone", True)
    check("asking Keep this group?, and that it is listed with groups from now on",
          says("Keep this group?") and says("It is listed with groups from now on, for everyone in it"))
    check("and asks for a name, the one it holds", any(n["text"] == "Made for a test" for n in screen()))
    tap_exact("Made for a test")
    adb("shell", "input", "keyevent", "123")
    for _ in range(20):
        adb("shell", "input", "keyevent", "67")
    adb("shell", "input", "text", "Walkers")
    shot("android-cg-10-keep")
    tap_exact("Keep")
    until(lambda: joined_in(phone_ask, g).get("for_call") is False, "kept", 20)
    check("Keep this group makes it ordinary, with the name given", joined_in(phone_ask, g)["name"] == "Walkers")
    until(lambda: joined_in(bo.ask, g) and joined_in(bo.ask, g).get("for_call") is False, "kept for Bo", 30)
    check("for everyone in it", True)
    to_people()
    # After the other parts the list is longer than the screen: scrolled down
    # to it, a Calls heading above it would be in sight. The row says the name
    # and no more; the note at the foot says "Walkers is kept as a group."
    seek("Walkers", exact=True)
    nodes = screen()
    calls = [n for n in nodes if n["text"] == "Calls"]
    walkers = [n for n in nodes if n["text"] == "Walkers"]
    check("it is listed with groups, not under Calls",
          walkers and (not calls or walkers[0]["at"][1] < calls[0]["at"][1]))
    shot("android-cg-11-kept")


def phone_chats_place(ctx):
    """A group just joined is at the top of Chats, though nothing is said in it.
    And Chats keeps its place: scrolled down a list longer than the screen, a
    chat opened and left again, by the arrow and by the system's Back, the
    list is where it was; and after a call that rang over it."""
    bo, _, _ = call_people(ctx)
    groups = lambda: [g for g in phone_ask({"cmd": "groups"})["groups"] if not g.get("for_call")]
    # As many as fill the screen twice; after the other parts, most are there.
    for i in range(len(groups()), 14):
        g = bo.ask({"cmd": "group-create", "name": f"Table {i + 1}", "people": [phone_is_called(bo)]})["group"]
        until(lambda: offer_in(phone_ask, g), f"the phone is offered Table {i + 1}", 40)
        join_group(phone_ask, g)
    # One said something in just now, and one joined after it, with nothing
    # said there: that one is the newer.
    spoke = groups()[0]
    phone_ask({"cmd": "say", "group": spoke["group"], "text": "see you there"})
    time.sleep(1.5)
    g = bo.ask({"cmd": "group-create", "name": "Newcomers", "people": [phone_is_called(bo)]})["group"]
    until(lambda: offer_in(phone_ask, g), "the phone is offered Newcomers", 40)
    join_group(phone_ask, g)
    names = [g["name"] for g in groups()]
    to_people()
    rows = lambda: {n["text"]: n["at"][1] for n in screen() if n["text"] in names and names.count(n["text"]) == 1}
    to_top()
    until(lambda: "Newcomers" in rows(), "the group just joined at the top of Chats", 20)
    top = rows()
    print("the group just joined:", top, "the one written in before it:", spoke["name"], flush=True)
    check("a group just joined, nothing said in it, stands above the chats with older messages",
          spoke["name"] in top and min(top, key=top.get) == "Newcomers")
    shot("android-chats-just-joined")
    for _ in range(2):
        adb("shell", "input", "swipe", "540", "1500", "540", "800", "300")
    time.sleep(1)
    down = {name: y for name, y in rows().items() if name not in top and 500 < y < 1900}
    print("at the top:", top, "lower down:", down, flush=True)
    check("the list is longer than the screen", bool(down))
    name = sorted(down, key=down.get)[len(down) // 2]
    for how, back in (("the arrow", lambda: tap_exact("Back")),
                      ("the system's Back", lambda: adb("shell", "input", "keyevent", "4"))):
        tap_exact(name)
        until(lambda: says(f"Message {name}"), name, 15)
        back()
        until(lambda: says("New chat"), "Chats", 15)
        time.sleep(1)
        now = rows()
        print(f"{name} was at {down[name]}, by {how} at {now.get(name)}", flush=True)
        shot(f"android-chats-place-{'arrow' if how == 'the arrow' else 'back'}")
        check(f"back from a chat by {how}, Chats is where it was", abs(now.get(name, 9999) - down[name]) < 20)
        if name not in now and not seek(name, exact=True):
            raise TimeoutError(f"to see {name} again")
    before = rows().get(name)
    bo.ask({"cmd": "call-start", "who": phone_is_called(bo)})
    until(lambda: call_of(phone_ask) and not says("New chat"), "Bo's call over the list", 30)
    hang_up(bo)
    until(lambda: says("New chat"), "Chats again", 15)
    time.sleep(1)
    now = rows().get(name)
    print(f"{name} was at {before}, after the call at {now}", flush=True)
    check("and after a call that rang over it", before and now and abs(now - before) < 20)


def phone_details_place(ctx):
    """Details keeps its place: scrolled down, a page opened from it and left
    again, by the arrow and by the system's Back, it is where it was; opened
    anew from the chat, it is at its top."""
    bo, _, _ = call_people(ctx)
    to_people()
    seek_exact("Bo")
    details("Bo")
    row = lambda: next((n["at"][1] for n in screen() if n["text"] == "Connection"), None)
    first = row()
    if not seek("Connection", exact=True):
        raise TimeoutError("to see 'Connection'")
    # Past where it only just came into sight.
    adb("shell", "input", "swipe", "30", "1500", "30", "1200", "300")
    time.sleep(1)
    check("Details is longer than the screen", first is None or row() < first - 60)
    for how, back in (("the arrow", lambda: tap_exact("Back")),
                      ("the system's Back", lambda: adb("shell", "input", "keyevent", "4"))):
        before = row()
        tap_exact("Connection")
        until(lambda: says("How your devices reach them"), "the connection", 15)
        back()
        until(lambda: not says("How your devices reach them") and says("Details"), "Details again", 15)
        time.sleep(1)
        now = row()
        print(f"Connection was at {before}, by {how} at {now}", flush=True)
        check(f"back by {how}, Details is where it was", before and now and abs(now - before) < 20)
        if not now and not seek("Connection", exact=True):
            raise TimeoutError("to see 'Connection' again")
    shot("android-details-place")
    tap_exact("Back")
    until(lambda: says("Message Bo"), "the chat", 15)
    details("Bo")
    check("opened anew, Details is at its top", row() == first)


def phone_calls_list(ctx):
    """Calls: the call groups, most recent call first, one with no call
    here last, below the people and groups; the call button calls the
    group again; Remove from calls leaves it, as any group is left."""
    bo, cy, dee = call_people(ctx)
    first = made_for_a_call([bo, cy])
    second = made_for_a_call([cy, dee])
    third = made_for_a_call([bo, dee])
    for g in (first, second):
        phone_ask({"cmd": "call-start", "group": g})
        time.sleep(2)
        phone_ask({"cmd": "call-end"})
        hang_up(bo, cy, dee)
        until(lambda: (joined_in(phone_ask, g).get("last_call") or {}).get("at"), "the call kept", 20)
        time.sleep(1.2)
    calls = [x for x in phone_ask({"cmd": "groups"})["groups"] if x.get("for_call")]
    calls.sort(key=lambda x: (not (x.get("last_call") or {}).get("at"), -((x.get("last_call") or {}).get("at") or 0)))
    ids = [x["group"] for x in calls]
    check("the service's last calls put the second first, the first next, the one with none after",
          ids.index(second) < ids.index(first) < ids.index(third))
    expected = [shown_of(phone_ask, x) for x in ids]
    to_people()
    for _ in range(8):
        adb("shell", "input", "swipe", "540", "1700", "540", "500", "300")
    time.sleep(1)
    nodes = screen()
    rows = [n["desc"][len("More for "):] for n in sorted(nodes, key=lambda n: n["at"][1]) if n["desc"].startswith("More for ")]
    heading = next((n["at"][1] for n in nodes if n["text"] == "Calls"), None)
    print("calls on screen:", rows, "expected:", expected, "heading at:", heading, flush=True)
    within = any(expected[i:i + len(rows)] == rows for i in range(len(expected) - len(rows) + 1))
    check("Calls lists call groups, most recent call first, those with none here last", len(rows) >= 3 and within)
    first_row = min((n["at"][1] for n in nodes if n["desc"].startswith("More for ")), default=None)
    check("under its heading, below the chats", heading is None or (first_row is not None and heading < first_row))
    check("each row says how its call ended", any(n["text"].startswith("Cancelled") for n in nodes))
    shot("android-cg-12-calls")
    seek(f"Call {shown_of(phone_ask, first)}", 20)
    tap(f"Call {shown_of(phone_ask, first)}")
    until(lambda: call_of(phone_ask).get("group") == first, "the row calls the group again", 20)
    check("the call button calls the group again", True)
    hang_up(bo, cy)
    to_people()
    shown = shown_of(phone_ask, third)
    # The last of the rows: at the end of Chats.
    for _ in range(8):
        adb("shell", "input", "swipe", "540", "1700", "540", "500", "300")
    seek_exact(f"More for {shown}", 60)
    tap_exact("Remove from calls…")
    until(lambda: says(f"Leave {shown}?") or says(f"Who looks after {shown}?"), "the leave asked", 15)
    check("Remove from calls asks as leaving any group does", True)
    shot("android-cg-13-remove-from-calls")
    if says(f"Who looks after {shown}?"):
        tap_exact("Bo")
        tap_exact("Leave") if says("Leave") else tap_exact("Continue")
    if says("Leave anyway"):
        tap_exact("Leave anyway")
    elif says(f"Leave {shown}?"):
        tap_exact("Leave")
    until(lambda: not joined_in(phone_ask, third), "the phone left it", 30)
    check("and leaves it", True)


def phone_make_admin(ctx):
    """Make admin, beside a member in About the group: said first what an
    admin may do and that it cannot be taken back without replacing the
    group; then the member is an admin, for everyone; the owner shown as
    Owner, the admin as Admin."""
    bo, _, dee = call_people(ctx)
    g = made_for_a_call([bo, dee])
    shown = shown_of(phone_ask, g)
    to_people()
    seek_exact(shown)
    details(shown)
    until(lambda: says("What to do about Bo"), "the members", 20)
    tap("What to do about Bo")
    tap_exact("Make admin…")
    until(lambda: says("Make Bo an admin?"), "what it does", 15)
    check("Make admin says what an admin can do, and that it cannot be taken back without replacing the group",
          bool(says(f"An admin can add people to {shown}, and so to its calls.")) and
          bool(says("this cannot be taken back otherwise.")))
    shot("android-cg-14-make-admin")
    tap_exact("Make admin")
    mine = lambda p: next((m["role"] for m in p.ask({"cmd": "group-members", "group": g}).get("members", [])
                           if m.get("you")), None)
    if not until_true(lambda: mine(bo) == "admin", 60):
        print("Bo's members:", bo.ask({"cmd": "group-members", "group": g}), flush=True)
        print("the phone's:", phone_ask({"cmd": "group-members", "group": g}), flush=True)
        raise TimeoutError("Bo an admin")
    check("Make admin makes them an admin", True)
    until(lambda: next((m["role"] for m in dee.ask({"cmd": "group-members", "group": g})["members"]
                        if m["name"] == "Bo"), None) == "admin", "Dee sees it", 30)
    check("and the others see it", True)
    until(lambda: says("Bo · Admin"), "the role beside the name", 20)
    check("beside the names: Owner, Admin", bool(says("Bo · Admin")) and bool(says("· Owner")))
    shot("android-cg-15-member-roles")
    # Its owner's switch, further down, is not against the edge of the screen.
    seek("Leave group…", exact=True)
    left = lambda words: min((n["box"][0] for n in screen() if n["text"].startswith(words)), default=None)
    shot("android-cg-16-introduce")
    check("Introduce people who ask to meet has the margin of the page",
          (left("Introduce people who ask to meet") or 0) >= 36)


def group_video_call(ctx, members, decline, pattern="smpte"):
    """The phone calls a call group it owns with `members`; the first answers
    with their camera on (OnTheCall, `pattern`, so no camera is opened
    anywhere), those in `decline` say no; the phone says Show video and
    shows the first's picture. The group, and the one on the call."""
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    adb("exec-out", "run-as", PACKAGE, "touch", "files/camera")
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/video.json")
    g = made_for_a_call(members + decline)
    phone_ask({"cmd": "call-start", "group": g})
    for p in members + decline:
        until(lambda: call_of(p.ask).get("state") == "ringing", f"{p.name} rung", 40)
    answer(members[0])
    for p in decline:
        p.ask({"cmd": "call-end"})
    until(lambda: call_of(phone_ask).get("state") == "live" and all(not call_of(p.ask) for p in decline),
          f"{members[0].name} on it, the others not", 30)
    cam = OnTheCall(members[0], pattern, 440, (16, 9), 2)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("sharing video. Show?"), "the phone asks to show video", 30)
    tap("Show video")
    until(lambda: (faces_by_name().get(members[0].name) or {}).get("picture"), f"{members[0].name}'s picture", 40)
    return g, cam


def phone_who_over_video(ctx):
    """On a group call with video, Who is in it is a button of the compact
    row, upright and on its side, inside the picture there; its list opens
    over the picture with the group as shown, Bo On the call, Cy with Ring
    and Add people for the phone, which owns the group; Ring there rings
    Cy into the same call, the video going on."""
    bo, cy, _ = call_people(ctx)
    g, cam = group_video_call(ctx, [bo], [cy])
    try:
        shown = shown_of(phone_ask, g)
        nodes = until(lambda: [n for n in screen() if n["desc"] in ("Who is in it", "Leave call")], "the row", 15)
        descs = {n["desc"] for n in nodes}
        check("on a group video call, Who is in it is a button of the compact row, beside Leave call",
              {"Who is in it", "Leave call"} <= descs and not says("Add people"))
        width = int(adb("shell", "wm", "size").split()[-1].split("x")[0])
        leave = next(n for n in nodes if n["desc"] == "Leave call")
        print("upright, Leave call at", leave["box"], "of", width, flush=True)
        who = next(n for n in nodes if n["desc"] == "Who is in it")
        check("upright, the row's seven buttons fit the phone's width, Leave call whole",
              leave["box"][2] <= width - 40
              and leave["box"][2] - leave["box"][0] >= who["box"][2] - who["box"][0] - 4)
        tap("Who is in it")
        until(lambda: says("On the call"), "the list", 20)
        rows = screen()
        check("its list: the group as it is shown, Bo On the call, Cy with Ring, and Add people",
              any(n["text"] == shown for n in rows) and any(n["text"] == "On the call" for n in rows)
              and ring_button(rows) is not None and any(n["text"] == "Add people" for n in rows))
        check("and nothing of the phone's own", not any(n["text"].startswith(phone_is_called(bo)) for n in rows))
        shot("android-cg-16-who-is-in-it-over-video-upright")
        tap_exact("Close")
        turn(True)
        try:
            def row_now():
                touch_only()
                n = screen()
                return [x for x in n if x["desc"] in ("Who is in it", "Leave call")] and n
            nodes = until(row_now, "the row on its side", 15)
            who = next((n for n in nodes if n["desc"] == "Who is in it"), None)
            leave = next((n for n in nodes if n["desc"] == "Leave call"), None)
            face = faces_by_name().get(bo.name) or {}
            at = drawn().get("at") or [0, 0]
            r = face.get("rect") or [0, 0, 0, 0]
            box = (at[0] + r[0], at[1] + r[1], at[0] + r[0] + r[2], at[1] + r[1] + r[3])
            print("on its side: who", who and who["box"], "leave", leave and leave["box"], "Bo's face", box, flush=True)
            check("on its side, Who is in it is in the compact row over the picture, the row within it",
                  who and leave and abs(who["at"][1] - leave["at"][1]) < 30
                  and box[0] - 2 <= who["box"][0] and who["box"][3] <= box[3] + 2
                  and leave["box"][2] <= box[2] + 2)
            touch_only()
            adb("shell", "input", "tap", *who["at"])
            until(lambda: says("On the call"), "the list over the picture", 15)
            time.sleep(1)
            shot("android-cg-17-who-is-in-it-over-video-side")
            check("the list opens over the picture, which goes on",
                  (faces_by_name().get(bo.name) or {}).get("picture") is not None)
            first = call_of(phone_ask).get("id")
            tap_ring()
            until(lambda: call_of(cy.ask).get("state") == "ringing", "Cy rung", 30)
            check("Ring there, during video, rings Cy into the same call",
                  call_of(cy.ask).get("group") == g and call_of(phone_ask).get("id") == first
                  and call_of(bo.ask).get("state") == "live")
            answer(cy)
            until(lambda: call_of(cy.ask).get("state") == "live", "Cy answers", 30)
            check("and she is on it by answering, the video going on",
                  (faces_by_name().get(bo.name) or {}).get("picture") is not None)
            adb("shell", "input", "keyevent", "4")
        finally:
            turn(False)
    finally:
        cam.close()
        hang_up(bo, cy)


def luma_of(png, box):
    """The luminance (0 to 255) of each pixel of `box` (x0, y0, x1, y1) of a screenshot, sorted."""
    x0, y0, x1, y1 = box
    out = subprocess.run(["convert", str(png), "-crop", f"{x1 - x0}x{y1 - y0}+{x0}+{y0}", "+repage",
                          "-colorspace", "gray", "-depth", "8", "gray:-"], capture_output=True, timeout=30).stdout
    return sorted(out)


def phone_row_over_picture(ctx):
    """The compact row over a picture reads over any picture: on its side,
    over Bo's black, white and busy (SMPTE bars) test pictures, in the light
    and the dark theme, the row is dark (its middle pixel under 128 of 255)
    with light words and icons (its brightest over 200). Screenshots over
    the dark and the light picture in each theme."""
    bo, _, dee = call_people(ctx)
    g, cam = group_video_call(ctx, [bo], [dee], "black")
    turn(True)
    try:
        for theme in ("light", "dark"):
            adb("shell", "cmd", "uimode", "night", "yes" if theme == "dark" else "no")
            time.sleep(3)
            for pattern, picture in (("black", "dark"), ("white", "light"), ("smpte", "busy")):
                # Bo's camera shows another picture, on the same call.
                cam.picture(pattern)
                face = until(lambda: (faces_by_name().get(bo.name) or {}).get("picture") and faces_by_name()[bo.name],
                             f"Bo's {pattern} picture", 40)
                time.sleep(4)

                def row_now():
                    touch_only()
                    n = screen()
                    return [x for x in n if x["desc"] in ("Who is in it", "Leave call", "Mute", "Camera",
                                                          "Hide video", "Speaker", "Shared files")] or None
                buttons = until(row_now, "the row", 15)
                box = (min(b["box"][0] for b in buttons), min(b["box"][1] for b in buttons),
                       max(b["box"][2] for b in buttons), max(b["box"][3] for b in buttons))
                touch_only()
                png = OUT / f"android-row-over-{picture}-{theme}-theme.png"
                shot(png.stem)
                # Bo's picture, beside the row: what it is drawn over.
                at = drawn().get("at") or [0, 0]
                r = face["rect"]
                under = pixel(png, at[0] + r[0] + r[2] // 2, at[1] + r[1] + r[3] // 4)
                values = luma_of(png, box)
                mid, top = (values[len(values) // 2], values[int(len(values) * 0.99)]) if values else (255, 0)
                print(f"{theme} theme over {pattern}: picture {under}, row {box}: middle {mid}, brightest {top}",
                      flush=True)
                seen = {"black": max(under) < 60, "white": min(under) > 190}.get(pattern, True)
                check(f"{theme} theme, over the {picture} picture {under}: the row is dark with light words "
                      f"(middle {mid}, brightest {top})", seen and mid < 128 and top > 200)
    finally:
        adb("shell", "cmd", "uimode", "night", "no")
        turn(False)
        cam.close()
        hang_up(bo, dee)


def phone_ring_missed(ctx):
    """A ring in a group stops when the caller gives up before anyone else
    is on the call: the ringing screen and its notification go, and the
    phone tells of a missed group call from Bo."""
    bo, _, _ = call_people(ctx)
    phone_ask({"cmd": "say", "who": "Bo", "text": "call me"})
    until(lambda: any(m["text"] == "call me" for m in bo.ask({"cmd": "messages", "who": phone_is_called(bo)})
                      .get("messages", [])), "the phone's message reaches Bo", 40)
    to_people()
    made = bo.ask({"cmd": "group-create", "name": f"Bo, {phone_is_called(bo)}", "people": [phone_is_called(bo)],
                   "for_call": True})
    g = made["group"]
    until(lambda: offer_in(phone_ask, g), "the phone is offered it", 120)
    bo.ask({"cmd": "call-start", "group": g})
    until(lambda: call_of(phone_ask).get("state") == "ringing", "the phone rings", 40)
    until(lambda: says("Answering adds you to this group."), "the ringing screen", 20)
    until(lambda: any("Bo is calling" in n["body"] for n in notices()), "the ring's notification", 20)
    check("the phone rings, with its screen and notification", True)
    bo.ask({"cmd": "call-end"})
    until(lambda: not call_of(phone_ask), "the ring stops", 20)
    ended = phone_ask({"cmd": "call"}).get("ended") or {}
    check("Bo gave up before anyone else was on the call: the ring stops, and the service says missed",
          ended.get("how") == "missed")
    check("the ringing screen goes", until_true(lambda: not says("Answering adds you to this group.")
                                                and not says("Decline"), 15))
    check("and its notification", until_true(lambda: not any("is calling" in n["body"] for n in notices()), 15))
    check("the phone tells of a missed group call from Bo",
          until_true(lambda: any("Missed group call from Bo" in n["body"] for n in notices()), 15))
    shot("android-cg-18-missed-group-call")
    adb("shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(2)
    shot("android-cg-18b-missed-group-call-shade")
    adb("shell", "cmd", "statusbar", "collapse")
    phone_ask({"cmd": "group-decline", "group": g})


def phone_ring_declined_elsewhere(ctx):
    """A ring in a group stops when the group is declined on another of the
    person's devices: a second device of the phone's person, on this
    computer, declines it while it rings on both; the phone's ringing
    screen and notification go, and nothing tells of a missed call."""
    sam, root = ctx["sam"], ctx["root"]
    second = Person(root, "Me2")
    try:
        adb("reverse", f"tcp:{second.port}", f"tcp:{second.port}")
        shown = second.ask({"cmd": "pair-show", "device": "my-desktop"})
        showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
        typed = {}
        import threading
        t = threading.Thread(target=lambda: typed.update(
            phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)))
        t.start()
        t.join(150)
        phone_id = phone_ask({"cmd": "status"}).get("identity")
        paired = until_true(lambda: second.ask({"cmd": "status"}).get("identity") == phone_id, 60)
        check("a second device of the phone's person, on this computer, pairs", paired or print("  typed:", typed))
        paired_at = time.monotonic()
        print(f"paired at {time.strftime('%H:%M:%S')}; the phone dials:", phone_dials(), flush=True)
        second.ask({"cmd": "conditions", "plugged_in": False, "metered": False})
        phone = phone_is_called(sam)
        made = sam.ask({"cmd": "group-create", "name": f"Sam, {phone}", "people": [phone], "for_call": True})
        g = made["group"]
        until(lambda: offer_in(phone_ask, g), "the phone is offered it", 120)
        try:
            until(lambda: offer_in(second.ask, g), "the second device is offered it", 120)
        except TimeoutError:
            print(f"at {time.strftime('%H:%M:%S')} the phone dials:", phone_dials(), flush=True)
            raise
        print(f"the second device is offered it {time.monotonic() - paired_at:.0f} s after pairing", flush=True)
        to_people()
        sam.ask({"cmd": "call-start", "group": g})
        until(lambda: call_of(phone_ask).get("state") == "ringing", "the phone rings", 40)
        until(lambda: says("Answering adds you to this group."), "the ringing screen", 20)
        until(lambda: any("Sam is calling" in n["body"] for n in notices()), "the ring's notification", 20)
        check("the phone rings, with its screen and notification", True)
        shot("android-cg-19-ringing-before-declined-elsewhere")
        rang_there = until_true(lambda: call_of(second.ask).get("state") == "ringing", 20)
        print("the second device rang too:", rang_there, flush=True)
        said = second.ask({"cmd": "group-decline", "group": g})
        print("the second device declines:", said, flush=True)
        until(lambda: not call_of(phone_ask), "the phone's ring stops", 40)
        ended = phone_ask({"cmd": "call"}).get("ended") or {}
        check("declined on another of the person's devices, the ring stops: declined_elsewhere",
              ended.get("how") == "declined_elsewhere" or print("  ended:", ended))
        check("the ringing screen goes", until_true(lambda: not says("Answering adds you to this group.")
                                                    and not says("Decline"), 15))
        check("and its notification", until_true(lambda: not any("is calling" in n["body"] for n in notices()), 15))
        time.sleep(3)
        check("and nothing tells of a missed call", not any("Missed" in n["body"] for n in notices()))
        shot("android-cg-20-declined-elsewhere")
        sam.ask({"cmd": "call-end"})
    finally:
        adb("reverse", "--remove", f"tcp:{second.port}")
        second.stop()


def phone_dials():
    """Whether the phone helps, is alone and when it dials next (status's
    `redial`), and its conditions: what a device it lost waits on."""
    return {"redial": phone_ask({"cmd": "status"}).get("redial"),
            "conditions": phone_ask({"cmd": "conditions"})}


def phone_review(ctx):
    """After a loss, the review (clients.md: "The count of reviews waiting
    shows on a device that survived a removal, and Keep all and This wasn't
    me bring it to none"). A second device of the phone's person, on this
    computer, writes to Sam, makes a shopping list and is lost; the phone removes it as lost
    (Remove… on Your devices); the count shows above the chats and in the
    service; Sam sees the message marked not confirmed; the review lists
    Sam's conversation; Keep all brings the count to none, and Sam's mark
    goes."""
    sam, root = ctx["sam"], ctx["root"]
    second = Person(root, "Me2")
    try:
        adb("reverse", f"tcp:{second.port}", f"tcp:{second.port}")
        shown = second.ask({"cmd": "pair-show", "device": "my-laptop"})
        showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
        typed = {}
        import threading
        t = threading.Thread(target=lambda: typed.update(
            phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)))
        t.start()
        t.join(150)
        phone_id = phone_ask({"cmd": "status"}).get("identity")
        paired = until_true(lambda: second.ask({"cmd": "status"}).get("identity") == phone_id, 60)
        check("a second device of the phone's person, on this computer, pairs", paired or print("  typed:", typed))
        paired_at = time.monotonic()
        print(f"paired at {time.strftime('%H:%M:%S')}; the phone dials:", phone_dials(), flush=True)
        sam_at = sam.ask({"cmd": "status"})["identity"]
        try:
            sam_id = until(lambda: next((c["identity"] for c in second.ask({"cmd": "contacts"}).get("contacts", [])
                                         if c["identity"] == sam_at), None), "the laptop knows Sam", 180)
        except TimeoutError:
            print(f"at {time.strftime('%H:%M:%S')} the phone dials:", phone_dials(), flush=True)
            raise
        print(f"the laptop knows Sam {time.monotonic() - paired_at:.0f} s after pairing", flush=True)
        # Sam is listed once the account space has come, and the space of
        # the conversation with him comes after it: until it has, the
        # laptop's service refuses to write there ("that space is not open
        # yet"). Written once it takes it, not taken as written.
        # And makes a list, deleting one thing again.
        sys.path.insert(0, str(CLIENT_GTK / "scripts"))
        from a_list import a_list
        gone = a_list(second)
        refused = []

        def written():
            said = second.ask({"cmd": "say", "who": bytes.fromhex(sam_id), "text": "from the lost laptop"})
            if not said.get("ok"):
                if "not open yet" not in (said.get("error") or ""):
                    raise SystemExit(f"the laptop's message: {said.get('error')}")
                refused.append(said["error"])
            return said.get("ok")
        until(written, "the laptop writes to Sam", 60)
        print(f"the laptop writes to Sam {time.monotonic() - paired_at:.1f} s after pairing"
              + (f", refused {len(refused)} times before: {refused[0]!r}" if refused else ""), flush=True)
        heard = lambda m: [x for x in sam.ask({"cmd": "messages", "who": phone_is_called(sam)}).get("messages", [])
                           if x["text"] == m]
        until(lambda: heard("from the lost laptop"), "Sam has the laptop's message", 60)
        until(lambda: any(m["text"] == "from the lost laptop"
                          for m in phone_ask({"cmd": "messages", "who": bytes.fromhex(sam_at)}).get("messages", [])),
              "the phone has it too", 60)
        to_people()
        tap_exact("Apps")
        until(lambda: says("Shopping"), "the phone has the list", 60)
        to_people()
        second.stop()
        # The laptop is lost: the phone removes it, as lost.
        to_devices()
        seek_tap("Remove…", exact=True)
        until(lambda: says("Remove my-laptop?"), "asked first", 15)
        shot("android-review-1-remove")
        seek_tap("It was lost or stolen", exact=True)
        seek_tap("Yes, or I'm not sure", exact=True)
        if until_true(lambda: says("Your recovery words"), 8):
            type_in(YOUR_WORDS, phrase(ctx["words"]))
            tap_exact("Remove")
        until(lambda: says("Removed my-laptop."), "the removal said", 30)
        check("Remove… on Your devices removes it, as lost, and says what waits for review",
              bool(says("are set aside, here and for the people you share with, until you say it was you.")))
        tap_exact("OK")
        waiting = until(lambda: phone_ask({"cmd": "status"}).get("reviews_waiting"), "reviews waiting", 60)
        check("the service counts spaces waiting for review", waiting >= 1)
        to_people()
        until(lambda: says("waits for your review") or says("wait for your review"), "the count above the chats", 30)
        check("the count shows above the chats", True)
        shot("android-review-2-count")
        m = heard("from the lost laptop")[0]
        print("Sam's copy:", {k: m.get(k) for k in ("unconfirmed", "not_theirs")}, flush=True)
        check("Sam sees what the lost laptop wrote marked not confirmed", m.get("unconfirmed") is True)
        tap("wait")
        until(lambda: says("Review your spaces"), "the review", 15)
        shot("android-review-3-review")
        check("the review lists what the laptop wrote", bool(seek("from the lost laptop", 15)))
        # The list, in the service's words; at the largest text too.
        # What a person did last is first, whatever the device noted by itself after it.
        listed = f': Deleted "{gone}"'
        said_there = until_true(lambda: seek(listed, 6), 60)
        print("  the list:", [n["text"] for n in screen() if listed in n["text"]], flush=True)
        check("and what it did to the list, by the things' names, the last change first", said_there
              or print("  ", [n["text"] for n in screen() if n["text"]], phone_ask({"cmd": "review"})))
        check("with The last change wasn't me under it", seek("The last change wasn't me", 10)
              and seek("Everything before it is kept.", 10))
        check("the list goes by the name she gave it", seek("Shopping", 10, exact=True))
        shot("android-review-3b-list")
        adb("shell", "settings", "put", "system", "font_scale", "2.0")
        try:
            time.sleep(3)
            check("at the largest text it is there, with the tick under it",
                  seek(listed, 10) and seek("The last change wasn't me", 10))
            shot("android-review-3c-list-large-text")
        finally:
            adb("shell", "settings", "put", "system", "font_scale", "1.0")
            time.sleep(3)
        # The button, not the words above that name it: scrolled to where it is.
        for _ in range(12):
            if not phone_ask({"cmd": "review"}).get("spaces"):
                break
            seek_tap("Keep all", exact=True)
            time.sleep(2)
        check("Keep all brings the count to none",
              until_true(lambda: not phone_ask({"cmd": "status"}).get("reviews_waiting"), 60))
        check("and the review says nothing waits", until_true(lambda: says("Nothing waits for your review."), 20))
        check("Sam's mark goes once it is kept",
              until_true(lambda: heard("from the lost laptop") and not heard("from the lost laptop")[0].get("unconfirmed"), 60))
        shot("android-review-4-kept")
    finally:
        adb("reverse", "--remove", f"tcp:{second.port}")
        second.stop()


def another_device(ctx, root, name, called):
    """A device of the phone's person on this computer, [called] so, once it
    can write to Sam; and Sam's id."""
    import threading
    sam = ctx["sam"]
    p = Person(root, name)
    adb("reverse", f"tcp:{p.port}", f"tcp:{p.port}")
    shown = p.ask({"cmd": "pair-show", "device": called})
    port = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
    t = threading.Thread(target=lambda: phone_ask(
        {"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{port}"}, wait=120))
    t.start()
    t.join(150)
    phone_id = phone_ask({"cmd": "status"}).get("identity")
    until(lambda: p.ask({"cmd": "status"}).get("identity") == phone_id, f"{called} pairs", 60)
    sam_id = bytes.fromhex(sam.ask({"cmd": "status"})["identity"])
    until(lambda: p.ask({"cmd": "say", "who": sam_id, "text": f"hello from the {called}"}).get("ok"),
          f"{called} writes to Sam", 240)
    return p, sam_id


def phone_could_somebody(ctx):
    """A lost device: whether somebody else could have used it (D374), and
    Keep everything. The phone's person guards Sam, and has a laptop, on and
    unlocked. Removed as lost, the second page asks; Back and Cancel on
    either page remove nothing. No, nobody else could have used it: what it
    wrote last is hers, nothing waits for a review, it is cut off, and she
    is told that it held what she needs to guard Sam. Then a tablet that
    wrote to Sam and to Fay and changed her shopping list, which somebody
    might have used: Keep everything stands above the spaces, asks once
    more, and Cancel keeps nothing; the list's last change marked as not
    hers, which leaving the page does not lose, it keeps the rest."""
    sam, root = ctx["sam"], ctx["root"]
    others = []
    texts = lambda: [n["text"] for n in screen() if n["text"]]
    called = lambda: sorted(d["name"] for d in phone_ask({"cmd": "devices"}).get("devices", []))
    waiting = lambda: phone_ask({"cmd": "review"}).get("spaces") or []
    nobody, somebody = "No, nobody else could have used it", "Yes, or I'm not sure"

    def words_if_asked():
        if until_true(lambda: says("Your recovery words"), 8):
            type_in(YOUR_WORDS, phrase(ctx["words"]))
            keyboard_away()
            seek_tap("Remove", exact=True)

    def said(p, who, text):
        return next((m for m in p.ask({"cmd": "messages", "who": who}).get("messages") or [] if m["text"] == text), None)

    try:
        fay, _ = fresh(root, "Fay")
        others.append(fay)
        meet_phone(fay)
        sam.ask({"cmd": "guardians-ask", "who": phone_is_called(sam)})
        until(lambda: phone_ask({"cmd": "guarding"}).get("asked"), "the phone is asked by Sam", 60)
        sams = name_for_phone("Sam")
        phone_ask({"cmd": "guarding-accept", "who": sams})
        laptop, sam_id = another_device(ctx, root, "Me3", "laptop")
        others.append(laptop)
        until(lambda: "laptop" in called(), "the phone lists it", 30)

        to_devices()
        seek_tap("Remove…", exact=True)
        check("the first page asks how the device goes, each answer with what follows",
              until_true(lambda: says("Remove laptop?") and says("What it wrote is kept.")
                         and says("You are asked one thing more."), 20) or print("  ", texts()))
        shot("could-1-how")
        adb("shell", "input", "keyevent", "4")
        check("Back there removes nothing", until_true(lambda: not says("Remove laptop?"), 10) and "laptop" in called())
        for way in ("Back", "Cancel"):
            seek_tap("Remove…", exact=True)
            seek_tap("It was lost or stolen", exact=True)
            check(f"the second asks whether somebody else could have used it ({way} next)",
                  until_true(lambda: says("Could somebody else have used it?") and says(nobody) and says(somebody)
                             and says("Everything it wrote is kept, for good. If something it wrote arrives only later, "
                                      "you are asked about that."), 15) or print("  ", texts()))
            if way == "Back":
                shot("could-2-somebody")
                adb("shell", "input", "keyevent", "4")
            else:
                tap_exact("Cancel")
            check(f"{way} there removes nothing", until_true(lambda: not says(nobody), 10) and "laptop" in called())
        for size, put, back in (("large-text", ("settings", "put", "system", "font_scale", "2.0"),
                                 ("settings", "put", "system", "font_scale", "1.0")),
                                ("narrow", ("wm", "density", "540"), ("wm", "density", "reset"))):
            adb("shell", *put)
            try:
                time.sleep(3)
                to_people()
                to_devices()
                seek_tap("Remove…", exact=True)
                seek_tap("It was lost or stolen", exact=True)
                check(f"{size}: both answers and Cancel are there", seek(nobody, 15) and seek(somebody, 15) and says("Cancel")
                      or print("  ", texts()))
                shot(f"could-2-{size}")
                tap_exact("Cancel")
            finally:
                adb("shell", *back)
                time.sleep(3)

        # No: kept, cut off, no review.
        until(lambda: laptop.ask({"cmd": "say", "who": sam_id, "text": "last moment"}).get("ok"), "the laptop writes on", 30)
        to_people()
        to_devices()
        seek_tap("Remove…", exact=True)
        seek_tap("It was lost or stolen", exact=True)
        seek_tap(nobody, exact=True)
        words_if_asked()
        check("it says what is kept, and that what arrives later is asked about",
              until_true(lambda: says("Removed laptop. Everything it wrote that has arrived is kept. If something it wrote "
                                      "arrives only later, you are asked about that."), 60) or print("  ", texts()))
        check("and that it held what she needs to guard Sam",
              says(f"laptop held what you need to guard {sams}. If somebody ever gets into it, tell them, so they can make "
                   "you their guardian again.") or print("  ", texts()))
        shot("could-3-removed")
        tap_exact("OK")
        check("the laptop is one of hers no more", until_true(lambda: "laptop" not in called(), 20))
        check("what it wrote last is hers", until_true(lambda: any(
            m["text"] == "last moment" and not m.get("unconfirmed")
            for m in phone_ask({"cmd": "messages", "who": sam_id}).get("messages", [])), 30))
        check("nothing waits for a review", not phone_ask({"cmd": "status"}).get("reviews_waiting") and not waiting())
        check("the laptop, still on, is cut off",
              until_true(lambda: not laptop.ask({"cmd": "say", "who": sam_id, "text": "after"}).get("ok"), 60))
        laptop.stop()
        others.remove(laptop)

        # A tablet, which somebody might have used.
        tablet, _ = another_device(ctx, root, "Me4", "tablet")
        others.append(tablet)
        fay_id = bytes.fromhex(fay.ask({"cmd": "status"})["identity"])
        until(lambda: tablet.ask({"cmd": "say", "who": fay_id, "text": "to Fay"}).get("ok"), "it writes to Fay", 120)
        sys.path.insert(0, str(CLIENT_GTK / "scripts"))
        from a_list import a_list
        a_list(tablet)
        for who, text in ((fay_id, "to Fay"), (sam_id, "hello from the tablet")):
            until(lambda: any(m["text"] == text for m in phone_ask({"cmd": "messages", "who": who}).get("messages", [])),
                  f"the phone has {text!r}", 60)
        to_people()
        tap_exact("Apps")
        until(lambda: says("Shopping"), "the phone has the list", 60)
        to_people()
        tablet.stop()
        others.remove(tablet)
        to_devices()
        seek_tap("Remove…", exact=True)
        seek_tap("It was lost or stolen", exact=True)
        # What it answers comes after some seconds, as where it fetches much: the service held still.
        seek(somebody, exact=True)
        service = adb("shell", "pidof", "libcardinald2.so").strip()
        adb("shell", "run-as", PACKAGE, "kill", "-STOP", service)
        try:
            tap_exact(somebody)
            check("while the removal takes long, it says that it goes on",
                  until_true(lambda: says("Removing tablet…") and says("That can take a few seconds."), 6)
                  or print("  ", texts()))
            shot("could-3b-going-on")
        finally:
            adb("shell", "run-as", PACKAGE, "kill", "-CONT", service)
        words_if_asked()
        until(lambda: says("Removed tablet."), "the removal said", 60)
        check("and says so no more once it is done", not says("Removing tablet…"))
        tap_exact("OK")
        until(lambda: len(waiting()) >= 3, "its work waits", 60)
        many = len(waiting())
        print("  waiting:", [s["name"] for s in waiting()], flush=True)
        to_people()
        tap("wait")
        check("Keep everything stands above the spaces",
              until_true(lambda: seek("Keep everything", 10, exact=True)
                         and says(f"Says of all {many} places at once that it was you."), 20) or print("  ", texts()))
        shot("could-4-everything")
        seek_tap("Keep everything", exact=True)
        check("it asks once more, and says it cannot be taken back", until_true(lambda: says("Keep everything?") and says(
            f"This says that what waits in all {many} places was you. It cannot be taken back."), 15) or print("  ", texts()))
        shot("could-5-asked")
        tap_exact("Cancel")
        check("Cancel keeps nothing", len(waiting()) == many)

        # The list's last change was not hers; a look at a conversation keeps the mark.
        def under(words, line):
            """What says `words` nearest below the line that says `line`."""
            nodes = screen()
            at = next((n["box"][1] for n in nodes if n["text"] == line), None)
            below = [n for n in nodes if n["text"] == words and at is not None and n["box"][1] > at]
            return min(below, key=lambda n: n["box"][1]) if below else None
        seek("Shopping", 20, exact=True)
        adb("shell", "input", "swipe", "540", "1500", "540", "900", "400")
        time.sleep(1)
        tick = until(lambda: under("The last change wasn't me", "Shopping"), "the tick on the list's card", 15)
        adb("shell", "input", "tap", *tick["at"])
        check("marked, that card keeps the rest", until_true(lambda: seek("Keep the rest", 5, exact=True), 10))
        to_people()
        tap("wait")
        check("the mark is still there when she comes back", seek("Keep the rest", 20, exact=True))
        seek_tap("Keep everything", exact=True)
        check("then it says that what she marked is left out",
              until_true(lambda: says("What you marked as not you is left out."), 15) or print("  ", texts()))
        shot("could-6-asked-marked")
        tap_exact("Keep everything")
        check("everything is kept", until_true(lambda: not waiting(), 40) or print("  ", waiting()))
        check("and the review says nothing waits", until_true(lambda: says("Nothing waits for your review."), 20))
        shot("could-7-none")
        check("the count is gone", until_true(lambda: not phone_ask({"cmd": "status"}).get("reviews_waiting"), 20))
        to_people()
        tap_exact("Apps")
        seek_tap("Shopping", exact=True)
        check("the change on the list was left out: Butter is on it again", until_true(lambda: says("Butter"), 30)
              or print("  ", texts()))
        shot("could-8-list")
        to_people()
    finally:
        for p in others:
            adb("reverse", "--remove", f"tcp:{p.port}")
            p.stop()


class Capture:
    """With DRIVE_CAPTURE=<file>, the phone's service's replies to what the
    typed records' first piece reads (`conversations`, `groups`,
    `contacts`, `messages` of each conversation, `call`, `files` of the
    top and each folder in it), asked every few seconds while a session
    runs, kept as they came, each different one once: a line of the
    request's name, its message and the reply in hex
    (app/src/test/resources/replies). Asking changes nothing on the phone."""

    def __init__(self):
        import threading
        self.path = os.environ.get("DRIVE_CAPTURE")
        self.stop = threading.Event()
        self.seen = set()
        self.thread = None
        if self.path:
            for line in Path(self.path).read_text().splitlines() if Path(self.path).exists() else []:
                self.seen.add(tuple(line.split("\t")[1:3]))
            self.thread = threading.Thread(target=self.run, daemon=True)
            self.thread.start()

    def ask(self, req):
        msg = cardinal_api.encode_request(req)
        try:
            got = cardinal_api.ask_phone_raw(adb, PACKAGE, msg, 10)
        except Exception:
            return None
        if got is None:
            return None
        key = (msg.hex(), got.hex())
        if key not in self.seen:
            self.seen.add(key)
            with open(self.path, "a") as f:
                f.write(f"{req['cmd']}\t{key[0]}\t{key[1]}\n")
        try:
            return cardinal_api.decode_reply(req["cmd"], got)
        except Exception:
            return None

    def run(self):
        n = 0
        while not self.stop.wait(3):
            self.ask({"cmd": "call"})
            n += 1
            if n % 5 != 1:
                continue
            them = self.ask({"cmd": "conversations"}) or {}
            for c in them.get("conversations") or []:
                self.ask({"cmd": "messages", "who": bytes.fromhex(c["id"])})
            groups = self.ask({"cmd": "groups"}) or {}
            for g in groups.get("groups") or []:
                self.ask({"cmd": "messages", "group": bytes.fromhex(g["group"])})
            self.ask({"cmd": "contacts"})
            top = self.ask({"cmd": "files", "path": ""}) or {}
            for f in (top.get("files") or [])[:12]:
                if f.get("folder"):
                    self.ask({"cmd": "files", "path": f["name"]})

    def end(self):
        if self.thread:
            self.stop.set()
            self.thread.join(30)


class Part:
    def __init__(self, name, areas, run, own=False, needs=()):
        self.name, self.areas, self.run, self.own, self.needs = name, areas, run, own, needs


def in_chat(f):
    """A part that starts in the conversation with Sam."""
    def run(ctx):
        to_sam()
        f(ctx)
    return run


# Every part of the drive, in the order a release run drives them. Those
# not `own` run one after another in one session, after its setup; each
# `own` part runs in a session of its own, the app put on afresh. Each
# part sets up what it needs, so that any of them runs alone. The areas
# are the node's words (scripts/test-tier in the node).
PARTS = [
    Part("messages", ("basics",), in_chat(phone_messages)),
    Part("call", ("calls",), in_chat(phone_call)),
    Part("can_ring", ("calls",), lambda c: phone_can_ring()),
    Part("keyboard", ("basics",), in_chat(lambda c: phone_keyboard(c["sam"], c["them"]))),
    Part("clip", ("basics",), in_chat(lambda c: phone_clip())),
    Part("text_size", ("basics", "calls"), in_chat(lambda c: phone_text_size(c["sam"], c["them"]))),
    Part("video", ("calls",), in_chat(lambda c: phone_video(c["sam"], Path(c["root"]), c["them"])), needs=("gst",)),
    Part("desktop_call", ("calls",), in_chat(lambda c: desktop_call(c["sam"], c["root"])), needs=("gtk",)),
    Part("ring_asleep", ("calls",), in_chat(lambda c: ring_asleep(c["sam"], c["them"]))),
    Part("ring_dark", ("calls",), phone_ring_dark),
    Part("moves_asleep", ("reach",), in_chat(lambda c: moves_asleep(c["sam"]))),
    Part("wakes", ("reach",), in_chat(lambda c: phone_wakes())),
    Part("details", ("contacts", "settings"), in_chat(phone_details)),
    Part("invitations", ("contacts",), phone_invitations, needs=("read_qr",)),
    Part("files", ("files",), files_ready),
    Part("file_history", ("files",), lambda c: phone_file_history(c["sam"], c["them"], c["root"])),
    Part("cache_goes", ("files", "basics"), in_chat(phone_cache_goes)),
    Part("polish", ("files", "basics"), polish_ready),
    Part("system_files", ("files",), system_files_ready),
    Part("groups", ("groups",), groups_ready),
    Part("d89", ("groups",), lambda c: phone_d89(c["sam"], with_lea(c), c["root"])),
    Part("helps", ("reach",), lambda c: phone_helps()),
    Part("notify", ("basics",), lambda c: phone_notify(c["sam"], c["them"], c["root"])),
    Part("reach", ("groups", "reach"), lambda c: phone_reach(c["sam"], c["them"], c["root"], c["family"], c["lea"])),
    Part("group_call", ("calls", "groups"), phone_group_call),
    Part("group_ring", ("calls", "groups"), phone_group_ring),
    Part("call_add_two", ("calls", "groups"), phone_call_add_two),
    Part("call_add_group", ("calls", "groups"), phone_call_add_group),
    Part("keep_group", ("groups", "calls"), phone_keep_group),
    Part("chats_place", ("basics", "groups"), phone_chats_place),
    Part("details_place", ("contacts",), phone_details_place),
    Part("calls_list", ("calls", "groups"), phone_calls_list),
    Part("make_admin", ("groups",), phone_make_admin),
    Part("who_over_video", ("calls", "groups"), phone_who_over_video, needs=("gst",)),
    Part("row_over_picture", ("calls",), phone_row_over_picture, needs=("gst",)),
    Part("ring_missed", ("calls", "groups"), phone_ring_missed),
    Part("taken_down", ("groups", "basics"), lambda c: phone_taken_down(c)),
    # The simplified specification (node simplify, interface 4).
    Part("apps", ("apps",), lambda c: phone_apps(c), needs=("calendar",)),
    Part("reached_again", ("contacts",), lambda c: phone_reached_again(c)),
    Part("meant_for", ("contacts",), lambda c: phone_meant_for(c)),
    Part("not_carried", ("groups",), lambda c: phone_not_carried(c)),
    Part("old_software", ("basics", "settings"), lambda c: phone_old_software(c), needs=("old",)),
    Part("bridge", ("apps",), lambda c: phone_bridge(c), needs=("calendar", "program")),
    Part("shared_spaces", ("apps",), own=True, needs=("program",), run=lambda c: phone_shared_spaces(c)),
    # Deleting and leaving, and sharing or a copy, at an app's asking (D367, D368).
    Part("leaving", ("apps",), own=True, needs=("program",), run=lambda c: phone_leaving(c)),
    Part("giving", ("apps", "basics"), own=True, needs=("program",), run=lambda c: phone_giving(c)),
    # The person's own name for what an app keeps (D370).
    Part("renaming", ("apps", "settings"), own=True, needs=("program",), run=lambda c: phone_renaming(c)),
    # What programs may have, with much of it.
    Part("allowed", ("apps", "settings"), own=True, needs=("program",), run=lambda c: phone_allowed(c)),
    # What was deleted, brought back or erased (D369).
    Part("deleted", ("apps", "settings", "recovery"), own=True, needs=("program",), run=lambda c: phone_deleted(c)),
    # The person's own picture, and what contacts have of it (D371).
    Part("own_picture", ("contacts", "settings"), own=True, run=lambda c: phone_own_picture(c)),
    Part("from_0_1", ("contacts", "basics"), lambda c: phone_from_0_1(c), needs=("v0_1",)),
    # Last but one of its session: it leaves the phone on setup again.
    Part("refused", ("basics",), lambda c: phone_refused()),
    # After refused, on the setup it leaves; alone, the app put on afresh first.
    Part("interface_kinds", ("basics", "reach"), lambda c: phone_interface_kinds(c), needs=("vpn",)),
    Part("pair_stop", ("basics",), lambda c: phone_pair_stop(c)),
    Part("pair_by_address", ("basics",), lambda c: phone_pair_by_address(c)),
    Part("guardians", ("recovery",), own=True, needs=("read_qr",),
         run=lambda c: phone_guardians(c["sam"], c["them"], c["words"], c["sam_words"], c["root"])),
    Part("succession", ("groups",), own=True, run=lambda c: phone_succession(c["sam"], c["them"], c["root"])),
    Part("hosting", ("reach",), own=True, run=lambda c: phone_hosting(c["sam"], c["them"], c["root"])),
    Part("settings", ("settings", "reach"), own=True, run=lambda c: phone_settings(c["sam"], c["them"])),
    Part("names", ("basics", "contacts"), own=True,
         run=lambda c: phone_names(c["sam"], c["them"], c["root"], c["phone_name"])),
    Part("share", ("files",), own=True, needs=("sharer",), run=lambda c: phone_share(c["sam"], c["them"])),
    Part("group_video", ("calls", "groups"), own=True, needs=("gst",),
         run=lambda c: phone_group_video(c["sam"], Path(c["root"]))),
    Part("rotate", ("calls",), own=True, needs=("gst",),
         run=lambda c: phone_rotate(c["sam"], Path(c["root"]), c["them"])),
    Part("busy", ("calls",), own=True, run=lambda c: phone_busy(c["sam"], c["root"])),
    Part("ring_declined_elsewhere", ("calls", "groups"), own=True, run=phone_ring_declined_elsewhere),
    Part("review", ("recovery",), own=True, run=phone_review),
    # Could somebody else have used it, and Keep everything (D374).
    Part("could_somebody", ("recovery",), own=True, run=phone_could_somebody),
    # The same words everywhere: people far apart, back with the 24 words, a loss in groups.
    Part("far_away", ("contacts", "recovery", "reach"), own=True, needs=("read_qr",), run=lambda c: phone_far_away(c)),
    Part("words_help", ("recovery", "contacts"), own=True, run=lambda c: phone_words_help(c)),
    Part("lost_groups", ("recovery", "groups"), own=True, run=lambda c: phone_lost_groups(c)),
    # Copies of each other's things, how many there are, and a phone that is full.
    Part("storage", ("recovery", "settings", "contacts"), own=True, run=lambda c: phone_copies(c)),
    Part("kept_back", ("recovery", "contacts"), own=True, run=lambda c: phone_kept_back(c)),
    Part("full", ("recovery", "settings"), own=True, run=lambda c: phone_full(c)),
    Part("asleep", ("calls",), own=True, run=lambda c: asleep_timing(c["sam"], c["them"])),
]
AREAS = ("basics", "files", "groups", "recovery", "contacts", "reach", "calls", "settings", "apps")
# The switches before DRIVE_ONLY, each now a part's name.
OLD_SWITCHES = {"DRIVE_KEYBOARD": "keyboard", "DRIVE_CLIP": "clip", "DRIVE_TEXT_SIZE": "text_size",
                "DRIVE_SHARE": "share", "DRIVE_GUARDIANS": "guardians", "DRIVE_SUCCESSION": "succession",
                "DRIVE_HOSTING": "hosting", "DRIVE_SETTINGS": "settings", "DRIVE_VIDEO": "video",
                "DRIVE_GROUP_VIDEO": "group_video", "DRIVE_ROTATE": "rotate", "DRIVE_BUSY": "busy",
                "DRIVE_ASLEEP": "asleep", "DRIVE_GROUP": "groups,d89", "DRIVE_NOTIFY": "notify",
                "DRIVE_NAMES": "names", "DRIVE_POLISH": "polish", "DRIVE_QUICK": "reach,refused",
                "DRIVE_NO_DESKTOP": "(left out by naming the parts wanted)"}
ROWS = []


def chosen():
    """The parts asked for, and whether this is a release run (all of them)."""
    for k, v in OLD_SWITCHES.items():
        if os.environ.get(k):
            raise SystemExit(f"{k} is gone: use DRIVE_ONLY={v} (scripts/drive.py --list)")
    words = lambda var: [w.strip() for w in os.environ.get(var, "").split(",") if w.strip()]
    only, areas = words("DRIVE_ONLY"), words("DRIVE_AREA")
    names = ["setup"] + [p.name for p in PARTS]
    for n in only:
        if n not in names:
            raise SystemExit(f"DRIVE_ONLY: no part {n!r} (parts: {', '.join(names)})")
    for a in areas:
        if a not in AREAS:
            raise SystemExit(f"DRIVE_AREA: no area {a!r} (areas: {', '.join(AREAS)})")
    if not only and not areas:
        return PARTS, True
    return [p for p in PARTS if p.name in only or set(p.areas) & set(areas)], False


def cannot_run(p):
    """Why a part cannot run on this computer, or None."""
    for need in p.needs:
        if need == "gst" and not shutil.which("gst-launch-1.0"):
            return "no gst-launch-1.0"
        if need == "gtk":
            gtk = HERE.parent / "client-gtk/target/debug/cardinal2-gtk"
            if not gtk.exists():
                return f"no desktop window at {gtk}"
            if not shutil.which("Xvfb") or not shutil.which("dbus-daemon"):
                return "no Xvfb or dbus-daemon for the desktop window"
        if need == "read_qr" and not READ_QR and not (CLIENT_GTK / "examples/read_qr.rs").exists():
            return f"no QR reader: {CLIENT_GTK} has no examples/read_qr.rs (CLIENT_GTK or READ_QR)"
        if need == "sharer" and not Path(SHARER).exists():
            return f"no {SHARER} (./gradlew :sharer:assembleDebug)"
        if need == "calendar" and "lib/x86_64/libcalendar_b.so" not in subprocess.run(
                ["unzip", "-l", str(APK)], capture_output=True, text=True, timeout=60).stdout:
            return "the app was built without the calendar (CARDINAL_TEST_PROGRAMS=1 scripts/build-daemon.sh)"
        if need == "program" and not PROGRAM_APK.exists():
            return f"no {PROGRAM_APK} (./gradlew :program:assembleDebug)"
        if need == "vpn" and not VPN_APK.exists():
            return f"no {VPN_APK} (./gradlew :vpn:assembleDebug)"
        if need == "old" and not (BIN_OLD and Path(BIN_OLD).exists()):
            return CROSS_VERSION
        if need == "v0_1" and not (V0_1_BIN and Path(V0_1_BIN).exists()):
            return CROSS_VERSION
    return None


# Said of a part that needs another version's software to meet: the 2 line
# never meets 1 line software (D194), and has no earlier release yet, so a
# release run reports it skipped, with nothing to run against.
CROSS_VERSION = ("cross-version skipped: no software from before D113 meets the 2 line (D194; CARDINAL2_BIN_OLD), "
                 "or no Cardinal 0.1 to refuse (D313; CARDINAL_0_1_BIN)")


def row(name, secs, passed, failed, state, why=""):
    ROWS.append((name, secs, passed, failed, state, why))
    print(f"TIME {name} {secs:.0f}", flush=True)
    if state != "ok":
        print(f"{state} {name}: {why}", flush=True)


def recover(name):
    """After a part stopped: the phone taken back to its list, no call left ringing."""
    try:
        shot_hiding(f"android-timed-out-{name}")
        print(adb("exec-out", "run-as", PACKAGE, "tail", "-20", "files/service.log", timeout=10))
        phone_ask({"cmd": "call-end"})
        to_people()
    except Exception as again:
        print(f"after {name}: {again}", flush=True)


def run_part(p, ctx):
    """One part. One that times out or stops is a failure, and the drive
    goes on to the next."""
    print(f"=== {p.name} ({','.join(p.areas)})", flush=True)
    before, t0, why = len(results), time.monotonic(), ""
    try:
        p.run(ctx)
    except TimeoutError as e:
        why = f"timed out: {e}"
        check(f"timed out in {p.name}: {e}", False)
        recover(p.name)
    except (Exception, SystemExit) as e:
        why = f"stopped: {type(e).__name__}: {e}"
        check(f"stopped in {p.name}: {type(e).__name__}: {e}", False)
        recover(p.name)
    mine = results[before:]
    failed = [w for w, ok in mine if not ok]
    if failed and not why:
        why = f"{len(failed)} failed, the first: {failed[0]}"
    if not mine:
        why = "no checks made"
    if why or KEEP_LOGS:
        keep_logs(p.name)
    row(p.name, time.monotonic() - t0, len(mine) - len(failed), len(failed),
        "FAIL" if why else "ok", why)


def keep_logs(name):
    """The logs of the phone's service and of every person of the session,
    in DRIVE_SHOTS/logs-<part>: the session's folder goes when the drive
    ends, and the phone's with the app at the next session's setup."""
    to = OUT / f"logs-{name}"
    try:
        to.mkdir(parents=True, exist_ok=True)
        (to / "phone.log").write_text(adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log", timeout=60))
        for n, person in enumerate(PEOPLE):
            if (person.home / "log").exists():
                shutil.copy(person.home / "log", to / f"{n:02}-{person.name}.log")
        print(f"logs kept in {to}", flush=True)
    except Exception as e:
        print(f"the logs of {name} not kept: {e}", flush=True)


class NoPhone(Exception):
    """The emulator did not come up: no test of the app has run."""


def boot(root):
    """The emulator, started read-only where none is running, and booted;
    a second try where the first does not boot. None when one was running."""
    if SERIAL in subprocess.run(["adb", "devices"], capture_output=True, text=True, timeout=30).stdout:
        until(lambda: adb("shell", "getprop", "sys.boot_completed").strip() == "1", "the running phone boots", 240)
        return None
    for attempt in (1, 2):
        emu = subprocess.Popen(
            [str(SDK / "emulator/emulator"), "-avd", AVD, "-port", PORT, "-no-window", "-no-audio", "-no-boot-anim",
             "-gpu", "swiftshader_indirect", "-read-only", "-no-snapshot", "-no-metrics",
             # Never a real camera: the emulator's own test scene, if anything opens one.
             "-camera-front", "emulated", "-camera-back", "emulated",
             "-memory", os.environ.get("EMULATOR_MEMORY", "4096"), "-cores", "4"],
            stdout=open(Path(root) / f"emu-{attempt}.log", "wb"), stderr=subprocess.STDOUT,
            env={**os.environ, "ANDROID_SDK_ROOT": str(SDK), "ANDROID_HOME": str(SDK)})
        t0 = time.time()
        try:
            until(lambda: emu.poll() is not None or
                  adb("shell", "getprop", "sys.boot_completed").strip() == "1", "the phone boots", 240)
        except TimeoutError:
            pass
        if emu.poll() is None and adb("shell", "getprop", "sys.boot_completed").strip() == "1":
            print(f"booted in {time.time() - t0:.0f} s", flush=True)
            return emu
        said = (Path(root) / f"emu-{attempt}.log").read_text(errors="replace")[-1500:]
        print(f"the emulator did not boot (try {attempt}, {time.time() - t0:.0f} s, "
              f"{'exited ' + str(emu.returncode) if emu.poll() is not None else 'still starting'}):\n{said}",
              flush=True)
        stop_emulator(emu)
    raise NoPhone("the emulator did not boot, twice, in 240 s each")


def stop_emulator(emu):
    if emu is None:
        return
    adb("emu", "kill", timeout=15)
    try:
        emu.wait(20)
    except subprocess.TimeoutExpired:
        emu.kill()
        emu.wait(10)


def main():
    global OUT
    parts, release = chosen()
    if "--list" in sys.argv[1:]:
        print(f"{'setup':<14} {'basics':<18} {'every session':<15} the smoke; DRIVE_ONLY=setup runs it alone")
        for p in parts:
            print(f"{p.name:<14} {','.join(p.areas):<18} {'own session' if p.own else 'shared session':<15}"
                  + (f" needs {', '.join(p.needs)}" if p.needs else ""))
        return 0
    if sys.argv[1:]:
        raise SystemExit(__doc__.strip())
    print(f"drive: {len(parts)} parts{' (release run)' if release else ''}: {', '.join(p.name for p in parts)}",
          flush=True)
    print(f"uptime: {subprocess.run(['uptime'], capture_output=True, text=True).stdout.strip()}", flush=True)
    runnable = []
    for p in parts:
        why = cannot_run(p)
        if why == CROSS_VERSION:
            row(p.name, 0, 0, 0, "SKIP", why)
        elif why:
            row(p.name, 0, 0, 0, "FAIL" if release else "SKIP", f"cannot run here: {why}")
        else:
            runnable.append(p)
    shared = [p for p in runnable if not p.own]
    sessions = ([shared] if shared else []) + [[p] for p in runnable if p.own]
    if not sessions and "setup" in os.environ.get("DRIVE_ONLY", "").split(","):
        sessions = [[]]
    began = time.monotonic()
    root = tempfile.mkdtemp(prefix="ca", dir=TMP)
    emu = None
    try:
        if any("read_qr" in p.needs for p in runnable):
            qr_reader()
        try:
            emu = boot(root)
        except NoPhone as e:
            print(f"ENVIRONMENT: {e}. No part ran: this is not a failure of the app.", flush=True)
            for p in runnable:
                row(p.name, 0, 0, 0, "FAIL", "not run: the emulator did not come up")
            finish(began)
            return 3
        base = OUT
        for session in sessions:
            names = [p.name for p in session]
            # Each session's screenshots apart: they share names.
            OUT = base / (session[0].name if len(session) == 1 and session[0].own else "shared")
            where = Path(tempfile.mkdtemp(prefix="s", dir=root))
            PEOPLE.clear()
            t0 = time.monotonic()
            before = len(results)
            try:
                ctx = phone_setup(where, names)
            except (Exception, SystemExit) as e:
                check(f"setup for {', '.join(names)}: {type(e).__name__}: {e}", False)
                shot("android-setup-stopped")
                mine = results[before:]
                row("setup", time.monotonic() - t0, sum(ok for _, ok in mine), sum(not ok for _, ok in mine),
                    "FAIL", f"{type(e).__name__}: {e}")
                for p in session:
                    row(p.name, 0, 0, 0, "FAIL", "not run: its setup failed")
                stop_people()
                continue
            mine = results[before:]
            row("setup", time.monotonic() - t0, sum(ok for _, ok in mine), sum(not ok for _, ok in mine),
                "ok" if all(ok for _, ok in mine) else "FAIL", "")
            capture = Capture()
            try:
                for p in session:
                    run_part(p, ctx)
            finally:
                capture.end()
                stop_people()
    finally:
        stop_people()
        stop_emulator(emu)
        shutil.rmtree(root, ignore_errors=True)
    return finish(began)


def finish(began=None):
    print("\npart              s   checks   result")
    for name, secs, passed, failed, state, why in ROWS:
        print(f"{name:<14} {secs:>5.0f}  {passed:>4}/{failed:<3}  {state}" + (f"  {why}" if why else ""))
    parts = [r for r in ROWS if r[0] != "setup"]
    bad = [r for r in ROWS if r[4] == "FAIL"]
    skipped = [r for r in ROWS if r[4] == "SKIP"]
    failed = [w for w, ok in results if not ok]
    print(f"\n{len(parts) - len([r for r in parts if r[4] != 'ok'])} parts passed, "
          f"{len([r for r in parts if r[4] == 'FAIL'])} failed, {len(skipped)} skipped"
          + (f"; {time.monotonic() - began:.0f} s" if began else ""))
    print(f"uptime: {subprocess.run(['uptime'], capture_output=True, text=True).stdout.strip()}", flush=True)
    print(f"{len(results) - len(failed)} passed, {len(failed)} failed")
    return 1 if bad or not results else 0



def pixel(picture, x, y):
    """The colour of one pixel of a screenshot, as (r, g, b)."""
    out = subprocess.run(["convert", str(picture), "-format", f"%[fx:int(255*p{{{x},{y}}}.r)],"
                          f"%[fx:int(255*p{{{x},{y}}}.g)],%[fx:int(255*p{{{x},{y}}}.b)]", "info:"],
                         capture_output=True, text=True, timeout=20).stdout
    return tuple(int(v) for v in out.strip().split(","))

# BLAKE3("cardinal draft format: " + short name), as the service names them.
VOICE_ID = "b3e966f6aa7edff73816f82022426be1f9c77dee4822cb654674bf6c17177c94"
VIDEO_ID = "5f9a87a001479485126e0c7c2b6dd8f2efbd5ffafb72960cdd48f021f9142df4"


def call_media(p):
    """A connection that carries `p`'s call's frames, once the service said yes to it."""
    media = cardinal_api.connect(p.sock)
    media.send(cardinal_api.encode_request({"cmd": "call-media"}))
    said = cardinal_api.decode_reply("call-media", cardinal_api.receive(media))
    if not said.get("ok"):
        raise SystemExit(f"call-media: {said.get('error')}")
    return media


def video_report():
    out = adb("exec-out", "run-as", PACKAGE, "cat", "files/video.json").strip()
    try:
        return json.loads(out)
    except ValueError:
        return {}


def takes(ask, key):
    """How many formats `key` (taken or they_take) of a service's call names."""
    return len((ask({"cmd": "call"}).get("call") or {}).get(key) or [])


def received(ask, who):
    """Bytes a service has had from `who`'s devices, all its sessions
    together: the service's own count (contact-status)."""
    devices = ask({"cmd": "contact-status", "who": who}).get("devices") or []
    return sum(d.get("bytes_received") or 0 for d in devices)


def rate(ask, who, secs=5):
    """Bytes a second a service receives from `who`, over `secs`."""
    t0, b0 = time.time(), received(ask, who)
    time.sleep(secs)
    return (received(ask, who) - b0) / (time.time() - t0)


# Voice alone is a few kB a second; a camera's video many times that.
VOICE_ONLY = 20000


def of_the_bars(rgb):
    """Part of Sam's colour bars: a page's colour is near grey, and black is no colour."""
    return max(rgb) - min(rgb) > 60 and max(rgb) > 80


def filled(fill, name, how, quiet=False):
    """Whether Sam's picture fills the area it is shown in: colourful near its
    top and its middle, where shown whole, upright, the top is a bar in the
    page's colour (light, not black). Checked unless `quiet`."""
    area = until(lambda: says("Their camera"), "their picture", 10)[0]["box"]
    picture = OUT / f"{name or 'android-video-check'}.png"
    if name is None:
        OUT.mkdir(parents=True, exist_ok=True)
    shot(picture.stem)
    x = (area[0] + area[2]) // 2
    top = pixel(picture, x, area[1] + (area[3] - area[1]) * 8 // 100)
    # Shown whole and upright, the picture is a band across the middle.
    mid = pixel(picture, x, area[1] + (area[3] - area[1]) * (35 if fill else 50) // 100)
    print(f"{how}, {'filled' if fill else 'whole'}: area {area}, near the top {top}, middle {mid}", flush=True)
    if fill:
        ok = of_the_bars(top) and of_the_bars(mid)
        if not quiet:
            check(f"{how}, Sam's picture fills the screen, no bars", ok)
    else:
        ok = not of_the_bars(top) and min(top) > 200 and of_the_bars(mid)
        if not quiet:
            check(f"{how}, shown whole, the bars are the page's colour, not black", ok)
    if name is None:
        picture.unlink(missing_ok=True)
    return ok


def corner(name):
    """The self-view's corner is cut round: its corner pixel is not the
    picture's, which its edge a little further in is."""
    box = until(lambda: says("Your camera"), "the self-view", 10)[0]["box"]
    picture = OUT / f"{name}.png"
    shot(name)
    c = pixel(picture, box[0] + 1, box[1] + 1)
    edge = pixel(picture, box[0] + 1, (box[1] + box[3]) // 2)
    inside = pixel(picture, box[0] + 20, box[1] + 20)
    far = lambda a, b: sum(abs(p - q) for p, q in zip(a, b))
    print(f"self-view {box}: corner {c}, edge {edge}, inside the corner {inside}", flush=True)
    check(f"the self-view has rounded corners ({name})", far(c, edge) > 40 and far(c, inside) > 40)


def blob(png, box, kind):
    """The width and height of the round thing of `kind` within `box` (x0,
    y0, x1, y1) of a picture: Sam's green ball ("green") or the phone's
    orange disc ("orange"), by the bounds of its pixels. None where it is
    not all there: too few pixels, touching the box's edge, or not filling
    its bounds as a disc does (pi/4)."""
    from PIL import Image
    import numpy as np
    a = np.asarray(Image.open(png).convert("RGB")).astype(int)
    x0, y0, x1, y1 = box
    a = a[y0:y1, x0:x1]
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    if kind == "green":
        m = (g > 150) & (r < 110) & (b < 110)
    else:
        m = (r > 190) & (g > 70) & (g < 190) & (b < 90)
    ys, xs = np.nonzero(m)
    if len(xs) < 200:
        return None
    # The bounds of the most of it, a few stray pixels of a picture's edges left out.
    lx, hx = np.percentile(xs, [0.2, 99.8])
    ly, hy = np.percentile(ys, [0.2, 99.8])
    w, h = hx - lx + 1, hy - ly + 1
    # Near the edge it may run past it, its edge hidden by the system's bars.
    if lx < 40 or ly < 40 or hx > a.shape[1] - 40 or hy > a.shape[0] - 40:
        return None
    fill = len(xs) / (w * h)
    if not 0.68 < fill < 0.86:
        return None
    return round(float(w), 1), round(float(h), 1)


def circle_on_screen(name, kind, box_of, tries=40, want=5, before=None):
    """The round thing's width over height as shown on the phone, the median
    of up to `want` screenshots where it is all there; the screenshots kept
    under `name`."""
    found = []
    for i in range(tries):
        if before:
            before()
        box = box_of()
        picture = OUT / f"{name}-{len(found)}.png"
        shot(picture.stem)
        wh = blob(picture, box, kind) if box else None
        if wh:
            found.append(wh[0] / wh[1])
            print(f"{name}: {kind} {wh[0]:.0f} by {wh[1]:.0f}, {wh[0] / wh[1]:.3f}", flush=True)
            if len(found) >= want:
                break
        else:
            picture.unlink(missing_ok=True)
        time.sleep(0.4)
    if not found:
        return None
    found.sort()
    return found[len(found) // 2]


def circle_in_pictures(folder, kind):
    """The median width over height of the round thing in decoded pictures, and their sizes."""
    from PIL import Image
    ratios, sizes = [], set()
    for png in sorted(Path(folder).glob("*.png"))[::3]:
        with Image.open(png) as im:
            sizes.add(im.size)
            wh = blob(png, (0, 0, im.size[0], im.size[1]), kind)
        if wh:
            ratios.append(wh[0] / wh[1])
    ratios.sort()
    return (ratios[len(ratios) // 2] if ratios else None), len(ratios), sizes


def their_box():
    """Their picture's area, less what lies over it: the status bar, and the
    controls at the bottom with the call's name above them."""
    nodes = screen()
    n = [x for x in nodes if x["desc"] == "Their camera"]
    if not n:
        return None
    x0, y0, x1, y1 = n[0]["box"]
    tops = [x["box"][1] for x in nodes if x["desc"] in ("End call", "Mute")]
    if tops:
        # Upright the call's name is above the buttons; on its side it is beside them.
        upright = y1 - y0 > x1 - x0
        y1 = min(y1, min(tops) - (220 if upright else 40))
    return x0, max(y0, 140), x1, y1


CIRCLES = {}


def round_check(what, ratio):
    """A circle stays round: crop is fine, stretch is a bug. Within 4%."""
    CIRCLES[what] = ratio
    check(f"the circle stays round, {what}: {('%.3f' % ratio) if ratio else 'not measured'}",
          ratio is not None and abs(ratio - 1) < 0.04)


CONTROLS_FADE = 4


def turn(side):
    """The phone turned on its side (True) or upright."""
    adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
    adb("shell", "settings", "put", "system", "user_rotation", "1" if side else "0")
    time.sleep(2.5)


def touch_only():
    """A touch that is taken back (down, then cancelled): it brings the
    controls back, and is never a tap on what lies under it."""
    w, h = (int(x) for x in adb("shell", "wm", "size").split()[-1].split("x"))
    x, y = max(w, h) // 2, min(w, h) // 3
    adb("shell", "input", "motionevent", "DOWN", x, y)
    adb("shell", "input", "motionevent", "CANCEL", x, y)


def brought_back(*words):
    """Whether a touch brings the controls back. They stay four seconds, and on
    a busy computer a look at the screen can take longer: only then is it
    touched again. A look in good time that does not find them is a no."""
    for _ in range(8):
        touch_only()
        t0 = time.monotonic()
        time.sleep(0.4)
        nodes, took = screen(), time.monotonic() - t0
        if any(n["desc"] in words for n in nodes):
            return True
        print(f"  no {words[0]} in a look that took {took:.1f} s", flush=True)
        if took < CONTROLS_FADE - 0.5:
            return False
    return False


def controls_back():
    """On its side the controls may have faded: a tap away from them brings them back, and does only that."""
    if not says("End call") and not says("Leave call"):
        if not brought_back("End call", "Leave call"):
            raise TimeoutError("the controls back")


def decoded(rtp, folder):
    """The pictures GStreamer's decoder makes of RTP kept in a file, as the desktop decodes them."""
    folder.mkdir(exist_ok=True)
    subprocess.run(
        ["gst-launch-1.0", "-q", "filesrc", f"location={rtp}", "!",
         "application/x-rtp-stream,media=video,clock-rate=90000,encoding-name=VP8,payload=96", "!",
         "rtpstreamdepay", "!", "rtpvp8depay", "!", "vp8dec", "!", "videoconvert", "!", "pngenc", "!",
         "multifilesink", f"location={folder}/%04d.png"],
        capture_output=True, timeout=120)
    return folder


def replayer(media, rtp, stop):
    """Sends the RTP kept in a file to the phone as Sam's video, fifteen
    pictures a second, again and again, each time on, as a sender's clock goes."""
    data = Path(rtp).read_bytes()
    packets, at = [], 0
    while at + 2 <= len(data):
        n = int.from_bytes(data[at:at + 2], "big")
        packets.append(bytearray(data[at + 2:at + 2 + n]))
        at += 2 + n
    if not packets:
        return
    ts0 = int.from_bytes(packets[0][4:8], "big")
    span = (int.from_bytes(packets[-1][4:8], "big") - ts0) % (1 << 32) + 6000

    def go():
        loop = 0
        while not stop[0]:
            for i, pk in enumerate(packets):
                if stop[0]:
                    return
                p = bytearray(pk)
                p[2:4] = ((int.from_bytes(pk[2:4], "big") + loop * len(packets)) % 65536).to_bytes(2, "big")
                p[4:8] = ((int.from_bytes(pk[4:8], "big") + loop * span) % (1 << 32)).to_bytes(4, "big")
                try:
                    media.send(cardinal_api.stream_message("call-media", "frame", frame=bytes(p), format=VIDEO_ID))
                except OSError:
                    return
                if p[1] & 0x80:
                    time.sleep(1 / 15)
            loop += 1
    t = __import__("threading").Thread(target=go, daemon=True)
    t.start()
    return t


def circles(media, gsts, camera_of_sam, sink, root, counts):
    """Whether a circle stays round (crop is fine, stretch is a bug), in each
    of the phone's pairings this computer can play: Sam's green ball, sent as
    the desktop sends, shown on the phone upright and turned, filling and
    whole; the phone's orange disc, sent whole (640 by 360) for a 9:16
    receiver and a 16:9 one, decoded as the desktop decodes; and those
    pictures of the phone's sent back to it, as another phone would."""
    old = gsts[0]
    gsts[0] = camera_of_sam("pattern=ball", "foreground-color=0xff00ff00", "background-color=0xff000000")
    old.terminate()
    time.sleep(3)
    round_check("Sam's ball (640x360) on the phone, upright, filling",
                circle_on_screen("circle-1-desktop-to-android-portrait-fill", "green", their_box))
    tap("Their camera")
    time.sleep(1)
    round_check("Sam's ball on the phone, upright, whole",
                circle_on_screen("circle-2-desktop-to-android-portrait-whole", "green", their_box))
    tap("Their camera")
    turn(True)
    try:
        round_check("Sam's ball on the phone, turned, filling",
                    circle_on_screen("circle-3-desktop-to-android-landscape-fill", "green", their_box))
        controls_back()
        tap("Their camera")
        time.sleep(1)
        round_check("Sam's ball on the phone, turned, whole",
                    circle_on_screen("circle-4-desktop-to-android-landscape-whole", "green", their_box))
        controls_back()
        tap("Their camera")
    finally:
        turn(False)

    # The phone's camera, to Sam upright (9:16) and then wide (16:9).
    gone = gsts[0]
    gsts[0] = None
    gone.terminate()
    tap("Camera")
    until(lambda: on("Camera"), "the camera on", 10)
    files = {}
    size_of = {(9, 16): 640, (16, 9): 640}
    for (vw, vh), size in size_of.items():
        media.send(cardinal_api.stream_message("call-media", "viewport", width=vw, height=vh))
        until(lambda: video_report().get("width") == size, f"the phone's pictures {size} wide", 20)
        f = Path(root) / f"to-{vw}x{vh}.rtp"
        before = sink[0]
        sink[0], sink[1] = open(f, "wb"), True
        time.sleep(0.5)
        before.close()
        time.sleep(7)
        files[(vw, vh)] = f
    before = sink[0]
    sink[0] = None
    time.sleep(0.5)
    before.close()
    tap("Camera")
    until(lambda: not on("Camera"), "the camera off", 10)
    for (vw, vh), f in files.items():
        ratio, n, sizes = circle_in_pictures(decoded(f, Path(root) / f"pictures-{vw}x{vh}"), "orange")
        print(f"the phone's disc sent for a {vw}:{vh} receiver: {n} pictures measured, sizes {sizes}, ratio {ratio}",
              flush=True)
        round_check(f"the phone's disc sent for a {vw}:{vh} receiver ({'x'.join(map(str, sorted(sizes)[0])) if sizes else '?'}), "
                    "decoded as the desktop does", ratio)
        check(f"what a {vw}:{vh} receiver decodes keeps the phone's whole 16:9: {sorted(sizes)}",
              bool(sizes) and all(tuple(z) == (640, 360) for z in sizes))
        made = sorted((Path(root) / f"pictures-{vw}x{vh}").glob("*.png"))
        if made:
            shutil.copy(made[len(made) // 2], OUT / f"circle-5-android-sent-{vw}x{vh}.png")

    # Those pictures sent back to the phone, as another phone's.
    for (vw, vh), f in files.items():
        stop = [False]
        replayer(media, f, stop)
        try:
            until(lambda: says("Their camera"), "the phone's own pictures shown back", 20)
            time.sleep(2)
            round_check(f"the phone's pictures for {vw}:{vh} on a phone, upright, filling",
                        circle_on_screen(f"circle-6-android-to-android-{vw}x{vh}-portrait", "orange", their_box))
            turn(True)
            try:
                # Turned, 208 by 360 filling the screen shows only 94 of its
                # 360 rows: the disc is seldom all there, so it is measured shown whole.
                if size_of[(vw, vh)] < 400:
                    controls_back()
                    tap("Their camera")
                    time.sleep(1)
                round_check(f"the phone's pictures for {vw}:{vh} on a phone, turned, "
                            + ("whole" if size_of[(vw, vh)] < 400 else "filling"),
                            circle_on_screen(f"circle-7-android-to-android-{vw}x{vh}-landscape", "orange", their_box))
                if size_of[(vw, vh)] < 400:
                    controls_back()
                    tap("Their camera")
                    time.sleep(1)
            finally:
                turn(False)
            print("what the phone decoded:", video_report().get("theirs"), flush=True)
        finally:
            stop[0] = True
            time.sleep(1)
    print("CIRCLES", json.dumps(CIRCLES), flush=True)


def upright_scene(png):
    """Whether a picture of the turning test scene stands upright, not
    mirrored: blue above, green below, and the red square on the left, just
    above the middle. Its size, and what was seen, for the report."""
    from PIL import Image
    import numpy as np
    a = np.asarray(Image.open(png).convert("RGB")).astype(int)
    h, w = a.shape[:2]
    top, bottom = a[int(h * 0.12), int(w * 0.85)], a[int(h * 0.88), int(w * 0.85)]
    blue = lambda c: c[2] > 150 and c[0] < 100 and c[1] < 100
    green = lambda c: c[1] > 150 and c[0] < 100 and c[2] < 100
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    ys, xs = np.nonzero((r > 150) & (g < 80) & (b < 80))
    red = (float(xs.mean()) / w, float(ys.mean()) / h) if len(xs) > 50 else None
    ok = blue(top) and green(bottom) and red is not None and red[0] < 0.3 and 0.2 < red[1] < 0.55
    return ok, (w, h), f"top {tuple(top)}, bottom {tuple(bottom)}, red at {red}"


def phone_rotate(sam, root, them):
    """The phone turned mid-call (a designer's report: the laptop showed the
    phone's picture on its side): its pictures follow at once, upright for the
    way it is held, whole whatever the receiver's viewport, and
    starting at a key picture. Sam is the desktop receiving, a laptop's 16:9
    window; what the phone sends is kept and decoded as the desktop decodes it.

    First the turning test picture (`camera` saying `turning`): a scene that
    stands still while the phone turns, seen by a sensor fixed in the phone at
    270 degrees, as front cameras mostly are, so each picture received can be
    checked upright (blue above, green below, the red square on the left).
    Then the emulator's own camera, through Camera2: its key pictures change
    shape as the phone turns, kept for a look."""
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    adb("exec-out", f"echo turning | run-as {PACKAGE} sh -c 'cat > files/camera'")
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/video.json")
    turn(False)
    OUT.mkdir(parents=True, exist_ok=True)

    selves = []

    def self_view(name):
        """The self-view as shot: its shape, and the scene in it a mirror's,
        upright (blue above, green below, the red square on its right)."""
        n = [x for x in screen() if x["desc"] == "Your camera"]
        shot(name)
        if not n:
            selves.append((name, None, "no self-view"))
            return
        from PIL import Image
        import numpy as np
        x0, y0, x1, y1 = n[0]["box"]
        a = np.asarray(Image.open(OUT / f"{name}.png").convert("RGB")).astype(int)[y0:y1, x0:x1]
        h, w = a.shape[:2]
        top, bottom = a[int(h * 0.15), int(w * 0.15)], a[int(h * 0.85), int(w * 0.15)]
        r, g, b = a[..., 0], a[..., 1], a[..., 2]
        ys, xs = np.nonzero((r > 150) & (g < 80) & (b < 80))
        red = (round(float(xs.mean()) / w, 2), round(float(ys.mean()) / h, 2)) if len(xs) > 20 else None
        ok = (top[2] > 150 > max(top[0], top[1]) + 50 and bottom[1] > 150 > max(bottom[0], bottom[2]) + 50
              and red is not None and red[0] > 0.7)
        selves.append((name, ok, f"{w} by {h}, top {tuple(top)}, bottom {tuple(bottom)}, red at {red}"))

    def call(name, look=shot):
        """A call Sam answers with video, the phone's camera on, Sam a 16:9
        window; the phone turned and back, what it sends kept, by when it came."""
        tap("Call Sam")
        until(lambda: sam.ask({"cmd": "call"})["call"], "the phone rings Sam", 15)
        sam.ask({"cmd": "call-answer", "format_names": ["voice 1", "video vp8 1"]})
        until(lambda: says("End call"), "the call goes live", 15)
        media = call_media(sam)
        media.settimeout(None)
        got, stop = [], [False]

        def listen():
            while not stop[0]:
                try:
                    said = cardinal_api.read_stream("call-media", cardinal_api.receive(media))
                except (OSError, ValueError):
                    return
                if said and said[0] == "frame" and said[1].get("format", b"").hex() == VIDEO_ID:
                    got.append((time.time(), bytes(said[1]["frame"])))

        import threading
        threading.Thread(target=listen, daemon=True).start()
        media.send(cardinal_api.stream_message("call-media", "viewport", width=16, height=9))
        tap("Camera")
        until(lambda: on("Camera"), "the camera on", 10)
        until(lambda: len(got) > 30, "video from the phone", 30)
        marks = []
        try:
            for side in (True, False, True, False):
                time.sleep(4)
                look(f"{name}-self-{'side' if not side else 'upright'}")
                marks.append(time.time())
                turn(side)
            time.sleep(4)
            look(f"{name}-self-upright-end")
        finally:
            turn(False)
            # Sam's service tells the phone his viewport again and again: kept fresh till the end.
            stop[0] = True
            media.close()
        tap("Camera")
        sam.ask({"cmd": "call-end"})
        until(lambda: says("Message Sam"), "the call ends on the phone", 15)
        rtp = Path(root) / f"{name}.rtp"
        with open(rtp, "wb") as f:
            # From the first key picture, as a decoder would start.
            start = next((i for i, (_, p) in enumerate(got) if vp8_key_size(p)), len(got))
            for _, p in got[start:]:
                f.write(len(p).to_bytes(2, "big") + p)
        keys = [(t, vp8_key_size(p)) for t, p in got if vp8_key_size(p)]
        return got, keys, marks, rtp

    def shapes(keys, marks, what):
        """After each turn a key picture of the new shape soon, and after it
        none of the old: the picture follows at once, from a key picture (a
        VP8 picture changes size only at one). Upright at first too."""
        print(f"{what}: key pictures {[(round(t - marks[0], 1), k) for t, k in keys]}", flush=True)
        upright = lambda k: k == (360, 640)
        side_on = lambda k: k == (640, 360)
        before = [k for t, k in keys if t < marks[0]]
        check(f"{what}, upright at first: all of 360 by 640, though Sam's is 16:9 ({before[:1]})",
              bool(before) and all(upright(k) for k in before))
        for i, m in enumerate(marks):
            side = i % 2 == 0
            want = side_on if side else upright
            nxt = marks[i + 1] if i + 1 < len(marks) else m + 4
            stretch = [(t, k) for t, k in keys if m <= t < nxt]
            first = next(((t, k) for t, k in stretch if want(k)), None)
            later_old = [k for t, k in stretch if first and t > first[0] and not want(k)]
            check(f"{what}, turned {'on its side' if side else 'upright'}: a key picture "
                  f"{first[1] if first else None} {round(first[0] - m, 1) if first else '?'} s after, "
                  f"{'640 by 360' if side else '360 by 640'}, and none of the old shape after it",
                  first is not None and first[0] - m < 2.5 and not later_old)

    # The turning test picture.
    got, keys, marks, rtp = call("android-rotate-test", self_view)
    shapes(keys, marks, "the turning test picture")
    folder = decoded(rtp, Path(root) / "rotate-test")
    made = sorted(folder.glob("*.png"))
    results = [(png, *upright_scene(png)) for png in made]
    bad = [(png.name, size, why) for png, ok, size, why in results if not ok]
    sizes = sorted({size for _, _, size, _ in results})
    print(f"the turning test picture: {len(made)} pictures decoded, sizes {sizes}; "
          f"not upright: {len(bad)} {bad[:5]}", flush=True)
    check("Sam decodes the phone's pictures through every turn", len(made) > 200 and len(sizes) == 2)
    check("every picture Sam decodes stands upright, never on its side or mirrored, "
          "the first after each turn too", made and not bad)
    for png, ok, size, why in results:
        if ok and size[0] > size[1]:
            shutil.copy(png, OUT / "android-rotate-test-received-side.png")
        elif ok:
            shutil.copy(png, OUT / "android-rotate-test-received-upright.png")
    # The self-view follows, a mirror: the red square on its right.
    for name, ok, why in selves:
        print(f"{name}: {why}", flush=True)
    check("the self-view follows each turn, upright, a mirror of what is sent (the red square on its right)",
          len(selves) == 5 and all(ok for _, ok, _ in selves))

    # The emulator's own camera, through Camera2.
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/camera")
    got, keys, marks, rtp = call("android-rotate-camera")
    shapes(keys, marks, "the emulator's camera")
    folder = decoded(rtp, Path(root) / "rotate-camera")
    made = sorted(folder.glob("*.png"))
    from PIL import Image
    sizes = sorted({Image.open(p).size for p in made})
    print(f"the emulator's camera: {len(made)} pictures decoded, sizes {sizes}", flush=True)
    check("Sam decodes the emulator's camera through every turn, in both shapes", len(made) > 100 and len(sizes) == 2)
    # One of each shape, from the middle of each stretch, for a look.
    stretches = []
    for p in made:
        size = Image.open(p).size
        if not stretches or stretches[-1][0] != size:
            stretches.append((size, []))
        stretches[-1][1].append(p)
    for i, (size, ps) in enumerate(stretches):
        shutil.copy(ps[len(ps) // 2], OUT / f"android-rotate-camera-received-{i}-{size[0]}x{size[1]}.png")


def camera_of_sam_now(*pattern):
    """Sam's camera: GStreamer's test picture as VP8 in RTP, each packet after its length."""
    return subprocess.Popen(
        ["gst-launch-1.0", "-q", "videotestsrc", "is-live=true", *pattern, "!",
         "video/x-raw,width=640,height=360,framerate=15/1", "!",
         "vp8enc", "deadline=1", "target-bitrate=500000", "end-usage=cbr", "keyframe-max-dist=30", "!",
         "rtpvp8pay", "mtu=1000", "pt=96", "!", "rtpstreampay", "!", "fdsink", "fd=1"],
        stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)


def rung_with_video(sam, them):
    """Sam starts a call offering video: the phone rings it as any call, with
    Answer alone, which takes voice: nothing of Sam's video is sent to the phone
    until it says Show video. Its camera stays off, and nothing is asked
    while Sam's is off too; once Sam turns his on, the quiet line asks
    before anything is shown."""
    formats = ["voice 1", "video vp8 1"]
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/video.json")
    sam.ask({"cmd": "call-start", "who": them, "format_names": formats})
    until(lambda: says("Is calling you"), "the phone rings", 25)
    check("a call Sam starts offering video rings as any call: 'Is calling you', nothing of video, Answer alone",
          says("Answer") and not says("Answer with voice") and not says("with video")
          and not any(n["text"] == "Video call" for n in screen()))
    shot("android-video-ring")
    tap("Answer")
    until(lambda: says("End call"), "the call goes live", 15)
    until(lambda: takes(sam.ask, "they_take"), "Sam is told what the phone takes", 10)
    print("answered, Sam's call says the phone takes", sam.ask({"cmd": "call"})["call"].get("they_take"), flush=True)
    check("Answer takes voice alone: Sam is told the phone takes voice",
          sam.ask({"cmd": "call"})["call"].get("they_take") == [VOICE_ID] and takes(phone_ask, "taken") == 1)
    time.sleep(1.5)
    check("the phone's own camera is off when it answers", says("Camera") and not on("Camera")
          and not says("Your camera"))
    check("with both cameras off, nothing is asked at the start of the call",
          not says("sharing video") and not says("is hidden"))
    media = call_media(sam)
    media.settimeout(0.5)
    # Sam turns his camera on: his window says so, and sends it.
    media.send(cardinal_api.stream_message("call-media", "camera", camera=True))
    gst = subprocess.Popen(
        ["gst-launch-1.0", "-q", "videotestsrc", "is-live=true", "pattern=smpte", "!",
         "video/x-raw,width=640,height=360,framerate=15/1", "!",
         "vp8enc", "deadline=1", "target-bitrate=500000", "end-usage=cbr", "keyframe-max-dist=30", "!",
         "rtpvp8pay", "mtu=1000", "pt=96", "!", "rtpstreampay", "!", "fdsink", "fd=1"],
        stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
    stop = [False]
    from_phone = [0]

    def send():
        while not stop[0]:
            head = gst.stdout.read(2)
            if len(head) < 2:
                return
            packet = gst.stdout.read(int.from_bytes(head, "big"))
            try:
                media.send(cardinal_api.stream_message("call-media", "frame", frame=packet, format=VIDEO_ID))
            except OSError:
                return

    def listen():
        while not stop[0]:
            try:
                said = cardinal_api.read_stream("call-media", cardinal_api.receive(media))
            except (OSError, ValueError, ConnectionError):
                continue
            if said and said[0] == "frame" and said[1].get("format", b"").hex() == VIDEO_ID:
                from_phone[0] += 1
    import threading
    threading.Thread(target=send, daemon=True).start()
    threading.Thread(target=listen, daemon=True).start()
    try:
        check("Sam turns his camera on: the quiet line asks \"%s\"" % SHARING,
              until_true(lambda: says(SHARING), 15))
        unasked = rate(phone_ask, "Sam")
        r = video_report()
        print(f"consent: Sam's camera on mid-call, the phone's service receives {unasked:.0f} bytes/s from Sam; "
              f"the phone says {r}", flush=True)
        check("Sam turns his camera on mid-call: none of it reaches the phone's service", unasked < VOICE_ONLY)
        check("nor its window: nothing shown, decoded or even come",
              not says("Their camera") and r.get("shown", 1) == 0 and r.get("unshown", 1) == 0)
        check("while the phone sends no video of its own", from_phone[0] == 0 and r.get("sent", 1) == 0)
        check("and the call goes on", says("End call") and (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "live")
        shot("android-video-asks-mid-call")
    finally:
        stop[0] = True
        gst.terminate()
        try:
            gst.wait(5)
        except subprocess.TimeoutExpired:
            gst.kill()
        media.close()
    sam.ask({"cmd": "call-end"})
    until(lambda: not phone_ask({"cmd": "call"}).get("call"), "the call ends", 15)
    time.sleep(2)


SHARING = "Sam is sharing video. Show?"


def phone_video(sam, root, them=None):
    """A video call between the phone and Sam. Sam has no window: this script
    speaks for Sam, sending GStreamer's test picture as VP8 in RTP and keeping
    what the phone sends. The phone's camera is its test picture (a file
    `camera` beside its service), so no camera is opened. Sam's picture is
    GStreamer's colour bars, so a part of the screen that shows it is
    colourful, and one that shows the page is not.

    Viewports (`basics/video.md`): the phone says the shape of the area Sam's
    video fills, upright and turned; Sam says his is upright (9:16), and the
    phone's self-view shows the middle Sam keeps, in a rounded corner, while
    it sends all of its picture, so that Sam could show it whole.

    Consent (`basics/video.md`, Turning it off and Cameras), on the services'
    own counts (contact-status, bytes received): Sam answers with voice, as
    windows do, and with both cameras off nothing is asked. Sam turns his
    camera on and his service takes the phone's video itself; nothing of his
    reaches the phone's service, though he sends it, until the phone says
    Show video on the quiet line ("Sam is sharing video. Show?"), a new answer
    taking video; then many times the bytes. Hide video answers again with
    voice: back to voice alone, and the line asks again. Sam's camera off
    takes his picture away, asking nothing. The phone's camera, turned on,
    shows in its corner but is sent only to one taking video; on a call where
    it is on, Sam's camera coming on is shown without asking. Controls: one compact row over the picture, fading on its
    side when not touched. Circles: Sam's green ball and the phone's orange
    disc stay round as shown and as sent, upright and turned, filled and
    whole, and the phone's own pictures sent back to it. A call Sam starts
    offering video rings as any call, and Answer takes voice alone."""
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    adb("exec-out", "run-as", PACKAGE, "touch", "files/camera")
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/video.json")
    tap("Call Sam")
    ringing = until(lambda: sam.ask({"cmd": "call"})["call"], "the phone rings Sam", 15)
    check("the phone's call offers voice and video", ringing.get("offered") == [VOICE_ID, VIDEO_ID])
    # Sam answers as a window does: voice alone, until he says Show video.
    sam.ask({"cmd": "call-answer", "format_names": ["voice 1"]})
    until(lambda: says("End call"), "the call goes live", 15)
    check("a call that offered video has a Camera button", until(lambda: says("Camera"), "Camera", 10))
    check("and the phone has not turned its camera on by itself", not says("Your camera"))
    until(lambda: takes(phone_ask, "they_take"), "the phone is told what Sam takes", 10)
    check("Sam took voice: the phone is told so, and takes voice itself",
          takes(phone_ask, "they_take") == 1 and takes(phone_ask, "taken") == 1)
    time.sleep(2)
    check("with both cameras off, nothing is asked at the start of the call",
          not says("sharing video") and not says("is hidden") and not says("Show video"))
    shot("android-video-start-quiet")

    media = call_media(sam)
    media.settimeout(None)
    counts = {"audio": 0, "video": 0, "viewports": []}
    kept = Path(root) / "from-phone.rtp"
    stop = [False]
    # Where what the phone sends is kept: switched for each receiver's shape.
    sink = [open(kept, "wb"), False]

    def listen():
        if True:
            while not stop[0]:
                try:
                    said = cardinal_api.read_stream("call-media", cardinal_api.receive(media))
                except (OSError, ValueError):
                    return
                if said is None:
                    continue
                kind, v = said
                if kind == "audio":
                    counts["audio"] += 1
                elif kind == "viewport":
                    counts["viewports"].append((v.get("width"), v.get("height")))
                elif kind == "frame" and v.get("format", b"").hex() == VIDEO_ID:
                    packet = v["frame"]
                    counts["video"] += 1
                    if packet[1] & 0x80:
                        counts["pictures"] = counts.get("pictures", 0) + 1
                    counts["biggest"] = max(counts.get("biggest", 0), len(packet))
                    out = sink[0]
                    # A file begun anew starts at a key picture, as a decoder would.
                    if out and not (sink[1] and not vp8_key_size(packet)):
                        sink[1] = False
                        out.write(len(packet).to_bytes(2, "big") + packet)

    import threading
    listener = threading.Thread(target=listen, daemon=True)
    listener.start()
    # Sam's camera: GStreamer's test picture, as the desktop client sends it.
    def camera_of_sam(*pattern):
        return subprocess.Popen(
            ["gst-launch-1.0", "-q", "videotestsrc", "is-live=true", *pattern, "!",
             "video/x-raw,width=640,height=360,framerate=15/1", "!",
             "vp8enc", "deadline=1", "target-bitrate=500000", "end-usage=cbr", "keyframe-max-dist=30", "!",
             "rtpvp8pay", "mtu=1000", "pt=96", "!", "rtpstreampay", "!", "fdsink", "fd=1"],
            stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
    # Sam's camera, switched for another (or none) by setting it.
    gsts = [camera_of_sam("pattern=smpte")]
    sent = [0]

    def send():
        while not stop[0]:
            gst = gsts[0]
            if gst is None:
                time.sleep(0.05)
                continue
            head = gst.stdout.read(2)
            if len(head) < 2:
                if gst is gsts[0]:
                    return
                continue
            packet = gst.stdout.read(int.from_bytes(head, "big"))
            try:
                media.send(cardinal_api.stream_message("call-media", "frame", frame=packet, format=VIDEO_ID))
            except OSError:
                return
            sent[0] += 1

    # Sam's window says his camera is on: his service takes the phone's video itself.
    media.send(cardinal_api.stream_message("call-media", "camera", camera=True))
    sender = threading.Thread(target=send, daemon=True)
    sender.start()
    try:
        # Nothing of Sam's reaches the phone until it says so: it asks.
        until(lambda: says(SHARING), "the phone asks before showing Sam's video", 30)
        until(lambda: takes(sam.ask, "taken") == 2, "Sam's service takes video, his camera on", 10)
        until(lambda: sent[0] > 60, "Sam's camera goes", 20)
        before = rate(phone_ask, "Sam")
        r = video_report()
        print(f"consent: the phone's service receives {before:.0f} bytes/s from Sam before Show video "
              f"(Sam sent {sent[0]} packets); the phone says {r}", flush=True)
        check("Sam turns his camera on and the phone asks: \"%s\"" % SHARING, True)
        check("and Sam's service, his camera on, takes the phone's video without asking him",
              takes(sam.ask, "taken") == 2 and takes(phone_ask, "they_take") == 2)
        check("before Show video, none of Sam's video reaches the phone's service: voice alone",
              before < VOICE_ONLY)
        check("nor its window: nothing shown, decoded or even come", not says("Their camera")
              and r.get("shown", 1) == 0 and r.get("unshown", 1) == 0 and r.get("showing") is False)
        check("nor a viewport said for it", counts["viewports"] == [])
        check("and the phone's own camera stays off", not says("Your camera") and counts["video"] == 0)
        shot("android-video-0-asks")
        tap("Show video")
        until(lambda: takes(sam.ask, "they_take") == 2, "Sam is told the phone takes video", 10)
        check("Show video is a new answer: the phone takes video too",
              takes(phone_ask, "taken") == 2 and not says("sharing video")
              and (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "live")
        shown = until(lambda: video_report().get("shown", 0) > 30 and video_report(), "pictures on the phone", 30)
        after = rate(phone_ask, "Sam")
        print(f"consent: the phone's service receives {after:.0f} bytes/s from Sam after Show video", flush=True)
        check("after Show video, Sam's video reaches the phone's service: many times the bytes",
              after > 3 * before + VOICE_ONLY)
        print("sent to the phone:", sent[0], "packets; the phone says", shown, flush=True)
        check("the phone shows Sam's pictures", shown["shown"] > 30)
        check("in place of Sam's face", until(lambda: says("Their camera"), "their picture", 10))
        check("and sends nothing while its camera is off", counts["video"] == 0 and shown["sent"] == 0)
        shot("android-video-theirs")
        upright = until(lambda: counts["viewports"], "the phone's viewport", 15)[-1]
        print("the phone's viewport, upright:", upright, flush=True)
        check("the phone tells Sam the shape it shows his video in, upright", upright[0] < upright[1])
        filled(True, "android-video-portrait-fill", "upright")
        tap("Their camera")
        time.sleep(1)
        filled(False, "android-video-portrait-whole", "upright")
        tap("Their camera")
        time.sleep(1)
        check("and tapped again fills it once more", filled(True, None, "upright", quiet=True))
        # Upright, the controls are one slim row at the bottom, and stay.
        check("upright, the call's controls are one compact row over the picture",
              all(says(w) for w in ("Shared files", "Camera", "Hide video", "Mute", "Speaker", "End call")))
        end_at = until(lambda: says("End call"), "End call", 5)[0]["box"]
        check("at the bottom of the screen", end_at[1] > 0.75 * int(adb("shell", "wm", "size").split("x")[-1]))
        shot("android-video-compact-portrait")
        time.sleep(CONTROLS_FADE + 1.5)
        check("upright they do not fade", says("End call"))

        # Sam's window is a phone held upright: the phone's self-view shows what he keeps.
        media.send(cardinal_api.stream_message("call-media", "viewport", width=9, height=16))

        # The phone's sound with its camera off, to compare with it on.
        start = counts["audio"]
        time.sleep(5)
        quiet = counts["audio"] - start
        tap("Camera")
        until(lambda: on("Camera"), "the camera on", 10)
        until(lambda: says("Your camera"), "the self-view", 10)
        # Sam's service took video when his camera came on: the phone's goes to him.
        until(lambda: counts["video"] > 0, "video from the phone", 20)
        # The window's report is written on its own beat, a moment after the first packets.
        check("once Sam takes video, the phone's camera goes to him",
              until_true(lambda: video_report().get("they_take") is True, 5))
        time.sleep(1)
        audio_before, video_before = counts["audio"], counts["video"]
        pictures_before = counts.get("pictures", 0)
        time.sleep(5)
        audio, video = counts["audio"] - audio_before, counts["video"] - video_before
        pictures = counts.get("pictures", 0) - pictures_before
        print(f"in 5 s with the camera off: {quiet} sound frames; with it on: {audio} sound frames, "
              f"{video} video packets, {pictures} pictures, biggest {counts.get('biggest')} bytes; "
              f"the phone says {video_report()}", flush=True)
        check("with its camera on the phone sends ten pictures a second or more", pictures >= 50)
        check("in packets of at most 1000 bytes", counts.get("biggest", 0) <= 1000)
        check("and its sound does not suffer", audio >= 0.9 * quiet)
        check("its own picture is in the corner", says("Your camera"))
        check("their picture still shows", video_report().get("shown", 0) > shown["shown"])
        cut = until(lambda: video_report().get("viewports") == 1 and video_report(), "Sam's viewport heard", 15)
        print("the phone sends, for Sam's 9:16:", cut, flush=True)
        check("the phone sends all of its picture, whatever Sam's 9:16: 640 by 360",
              (cut.get("width"), cut.get("height")) == (640, 360))
        check("with one receiver there is no reticle", cut.get("reticle") is None)
        shot("android-video-both")
        corner("android-video-portrait-pip")
        # Sam's service says his viewport again every five seconds; one not said
        # for twelve is forgotten, so still heard after fifteen means it was.
        time.sleep(15)
        check("Sam's viewport, said again, is still kept after 15 s", video_report().get("viewports") == 1)

        # Turned on its side.
        before = len(counts["viewports"])
        adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
        adb("shell", "settings", "put", "system", "user_rotation", "1")
        try:
            until(lambda: len(counts["viewports"]) > before and counts["viewports"][-1][0] > counts["viewports"][-1][1],
                  "the phone's viewport, turned", 20)
            print("the phone's viewport, turned:", counts["viewports"][-1], flush=True)
            check("turned on its side, the phone tells Sam its new shape", True)
            until(lambda: says("Your camera"), "the self-view, turned", 10)
            # Turning took a while: they may have faded already. A touch, then
            # at once the screenshot and one look, well within their four seconds.
            touch_only()
            time.sleep(0.6)
            shot("android-video-compact-landscape")
            seen = {n["desc"] for n in screen()}
            check("on its side, the controls are one compact row", {"End call", "Mute", "Camera"} <= seen)
            time.sleep(1.5)
            filled(True, "android-video-landscape", "turned")
            corner("android-video-landscape-pip")
            # Not touched, they fade; a touch brings them back.
            t0 = time.time()
            until(lambda: not says("End call"), "the controls fade on its side", CONTROLS_FADE + 10)
            print(f"the controls faded after {time.time() - t0:.1f} s of looking", flush=True)
            check("on its side, the controls fade when not touched", True)
            shot("android-video-landscape-faded")
            check("and a touch brings them back", brought_back("End call"))
        except TimeoutError as e:
            check(f"turned on its side, the phone tells Sam its new shape ({e})", False)
        finally:
            adb("shell", "settings", "put", "system", "user_rotation", "0")
            time.sleep(2)

        tap("Camera")
        until(lambda: says("Camera") and not on("Camera"), "the camera off", 10)
        time.sleep(1)
        before = counts["video"]
        time.sleep(2)
        check("with the camera off again the phone sends no video", counts["video"] == before)
        check("and its own picture goes", not says("Your camera"))

        # Hide video goes back: their picture goes, the phone asks again,
        # and answers with voice, so that Sam's video stops coming.
        tap("Hide video")
        until(lambda: not says("Their camera") and says(SHARING), "the picture hidden", 10)
        until(lambda: takes(sam.ask, "they_take") == 1, "Sam is told the phone takes voice alone", 10)
        hidden = video_report().get("shown", 0)
        time.sleep(1)
        gone = rate(phone_ask, "Sam")
        print(f"consent: the phone's service receives {gone:.0f} bytes/s from Sam after Hide video", flush=True)
        check("Hide video: Sam's picture goes, the phone asks again, nothing more is shown",
              video_report().get("shown", 0) == hidden and not says("Their camera"))
        check("a new answer with voice: Sam's video stops reaching the phone's service",
              gone < VOICE_ONLY and takes(phone_ask, "taken") == 1
              and (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "live")
        shot("android-video-hidden")
        tap("Show video")
        check("and Show video shows it again", until(lambda: says("Their camera"), "their picture again", 15))

        circles(media, gsts, camera_of_sam, sink, root, counts)

        # Sam turns his camera off: his picture goes, and nothing is asked.
        gsts[0] = camera_of_sam("pattern=smpte")
        until(lambda: says("Their camera"), "Sam's picture before his camera goes off", 20)
        gone, gsts[0] = gsts[0], None
        gone.terminate()
        media.send(cardinal_api.stream_message("call-media", "camera", camera=False))
        check("Sam turns his camera off: his picture goes from the phone",
              until_true(lambda: not says("Their camera"), 10))
        time.sleep(2)
        check("and the phone asks nothing", not says("sharing video") and not says("Show video")
              and not says("Their camera"))
        shot("android-video-their-camera-off")
        # On again, the phone's yes stands: shown without asking.
        gsts[0] = camera_of_sam("pattern=smpte")
        media.send(cardinal_api.stream_message("call-media", "camera", camera=True))
        check("on again, Sam's picture comes back without asking, the phone's yes standing",
              until_true(lambda: says("Their camera"), 20) and not says("sharing video"))
    finally:
        stop[0] = True
        for gst in gsts:
            if gst is None:
                continue
            gst.terminate()
            try:
                gst.wait(5)
            except subprocess.TimeoutExpired:
                gst.kill()
        media.close()
        if sink[0]:
            sink[0].close()
    sam.ask({"cmd": "call-end"})
    until(lambda: says("Message Sam"), "the call ends on the phone", 15)

    # What the phone sent is VP8 that GStreamer decodes, as the desktop would.
    pictures = Path(root) / "pictures"
    pictures.mkdir()
    subprocess.run(
        ["gst-launch-1.0", "-q", "filesrc", f"location={kept}", "!",
         "application/x-rtp-stream,media=video,clock-rate=90000,encoding-name=VP8,payload=96", "!",
         "rtpstreamdepay", "!", "rtpvp8depay", "!", "vp8dec", "!", "videoconvert", "!", "pngenc", "!",
         "multifilesink", f"location={pictures}/%04d.png"],
        capture_output=True, timeout=120)
    made = sorted(pictures.glob("*.png"))
    print("pictures GStreamer made of the phone's video:", len(made), flush=True)
    check("GStreamer decodes the phone's video", len(made) > 50)
    if made:
        OUT.mkdir(parents=True, exist_ok=True)
        shutil.copy(made[len(made) // 2], OUT / "android-video-sent.png")

    if them:
        rung_with_video(sam, them)

    # Answered with voice alone and nobody saying Show video: the phone's
    # camera, turned on, goes nowhere.
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/video.json")
    tap("Call Sam")
    until(lambda: sam.ask({"cmd": "call"})["call"], "the phone rings Sam", 15)
    sam.ask({"cmd": "call-answer", "format_names": ["voice 1"]})
    until(lambda: says("End call"), "the call goes live", 15)
    until(lambda: says("Camera"), "Camera", 10)
    tap("Camera")
    until(lambda: says("Your camera"), "the self-view", 10)
    time.sleep(2)
    unasked = rate(sam.ask, them or "Android")
    r = video_report()
    print(f"consent: answered with voice, the phone's camera on, Sam's service receives {unasked:.0f} bytes/s "
          f"from it; the phone says {r}", flush=True)
    check("answered with voice, the phone's camera on: nothing encoded or sent, nothing reaches Sam",
          r.get("they_take") is False and r.get("sent", 1) == 0 and unasked < VOICE_ONLY)
    check("with Sam's camera off, nothing is asked", not says("sharing video") and not says("Show video"))
    # Sam turns his camera on: the phone's own is on, so it asks nothing and shows him,
    # its service taking his video itself.
    media = call_media(sam)
    media.settimeout(0.5)
    gst = camera_of_sam_now("pattern=smpte")
    stop = [False]

    def send():
        while not stop[0]:
            head = gst.stdout.read(2)
            if len(head) < 2:
                return
            packet = gst.stdout.read(int.from_bytes(head, "big"))
            try:
                media.send(cardinal_api.stream_message("call-media", "frame", frame=packet, format=VIDEO_ID))
            except OSError:
                return
    import threading
    media.send(cardinal_api.stream_message("call-media", "camera", camera=True))
    threading.Thread(target=send, daemon=True).start()
    try:
        taken = until_true(lambda: takes(phone_ask, "taken") == 2, 10)
        shown = until_true(lambda: says("Their camera") and video_report().get("shown", 0) > 10, 30)
        r = video_report()
        print(f"the phone's camera on, Sam's comes on: the phone takes {takes(phone_ask, 'taken')} formats; "
              f"the phone says {r}", flush=True)
        check("the phone's camera on, Sam's camera coming on: its service takes his video itself", taken)
        check("and the phone shows it without asking", shown and not says("sharing video"))
        shot("android-video-own-camera-on")
    finally:
        stop[0] = True
        gst.terminate()
        try:
            gst.wait(5)
        except subprocess.TimeoutExpired:
            gst.kill()
        media.close()
    tap("Camera")
    sam.ask({"cmd": "call-end"})
    until(lambda: says("Message Sam"), "the call ends on the phone", 15)
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/camera")


def rtp_payload(packet):
    """The payload of an RTP packet, past its header, its sources and any extension."""
    if len(packet) < 12:
        return b""
    at = 12 + 4 * (packet[0] & 0x0f)
    if packet[0] & 0x10 and len(packet) >= at + 4:
        at += 4 + 4 * int.from_bytes(packet[at + 2:at + 4], "big")
    return packet[at:]


def vp8_key_size(packet):
    """The width and height a VP8 key picture says, from the first packet of
    one (RFC 7741 descriptor, then RFC 6386's frame header); None otherwise."""
    p = rtp_payload(packet)
    if not p:
        return None
    d = p[0]
    at = 1
    if d & 0x80:
        x = p[1]
        at = 2
        if x & 0x80:
            at += 2 if p[at] & 0x80 else 1
        if x & 0x40:
            at += 1
        if x & 0x30:
            at += 1
    if not d & 0x10 or (d & 0x07) != 0:
        return None
    v = p[at:]
    if len(v) < 10 or v[0] & 1 or v[3:6] != b"\x9d\x01\x2a":
        return None
    return int.from_bytes(v[6:8], "little") & 0x3fff, int.from_bytes(v[8:10], "little") & 0x3fff


class OnTheCall:
    """A person on this computer on a group call, with no window: this script
    speaks for them on their service's call-media connection. Their sound is
    GStreamer's tone at `hz`, as Opus, sent while they speak; their camera
    GStreamer's test `pattern`, at small (320 by 180) and large (960 by
    540), each sent only while it is asked of them. They say `view` as their
    viewport, and ask the phone for `level` once they hear it. What the phone
    sends them is kept: how many packets of each size, and the shape of each
    key picture."""

    def __init__(self, p, pattern, hz, view, level):
        self.p, self.view, self.level = p, view, level
        self.speaking = True
        self.stop = False
        self.asked = (False, False)
        self.phone = None
        self.levels_said = []
        self.from_phone = {1: 0, 2: 0}
        self.keys = {1: set(), 2: set()}
        self.sent = {"audio": 0, 1: 0, 2: 0}
        self.media = call_media(p)
        self.media.settimeout(None)
        self.lock = __import__("threading").Lock()
        self.say("viewport", width=view[0], height=view[1])
        # Their camera is on (`basics/video.md#cameras`), sent at each size asked of it.
        self.say("camera", camera=True)
        self.procs = []
        self.go(self.listen)
        audio = self.pipe(["audiotestsrc", "is-live=true", "wave=sine", f"freq={hz}", "volume=0.4", "!",
                           "audio/x-raw,rate=48000,channels=1", "!", "opusenc", "frame-size=20",
                           "bitrate=32000", "!", "rtpopuspay", "pt=111"])
        self.go(lambda: self.send_audio(audio))
        self.cameras = []
        self.picture(pattern)

    def picture(self, pattern):
        """Their camera's picture now GStreamer's `pattern`, on the same call: the camera stays on."""
        for proc in self.cameras:
            proc.terminate()
        self.cameras = []
        for size, (w, h, rate) in ((1, (320, 180, 150)), (2, (960, 540, 700))):
            out = self.pipe(["videotestsrc", "is-live=true", f"pattern={pattern}", "!",
                             f"video/x-raw,width={w},height={h},framerate=10/1", "!",
                             "vp8enc", "deadline=1", f"target-bitrate={rate * 1000}", "end-usage=cbr",
                             "keyframe-max-dist=10", "!", "rtpvp8pay", "mtu=1000", "pt=96"])
            self.cameras.append(self.procs[-1])
            self.go(lambda out=out, size=size: self.send_video(out, size))

    @staticmethod
    def go(f):
        __import__("threading").Thread(target=f, daemon=True).start()

    def pipe(self, middle):
        proc = subprocess.Popen(["gst-launch-1.0", "-q", *middle, "!", "rtpstreampay", "!", "fdsink", "fd=1"],
                                stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
        self.procs.append(proc)
        return proc.stdout

    @staticmethod
    def packets(out):
        while True:
            head = out.read(2)
            if len(head) < 2:
                return
            yield out.read(int.from_bytes(head, "big"))

    def say(self, kind, **fields):
        with self.lock:
            self.media.send(cardinal_api.stream_message("call-media", kind, **fields))

    def send_audio(self, out):
        n = 0
        for packet in self.packets(out):
            if self.stop:
                return
            n += 1
            if not self.speaking:
                continue
            try:
                self.say("audio", audio=n.to_bytes(4, "big") + rtp_payload(packet))
            except OSError:
                return
            self.sent["audio"] += 1

    def send_video(self, out, size):
        for packet in self.packets(out):
            if self.stop:
                return
            if not self.asked[size - 1]:
                continue
            try:
                self.say("frame", frame=packet, format=bytes.fromhex(VIDEO_ID), size=size)
            except OSError:
                return
            self.sent[size] += 1

    def listen(self):
        told = 0.0
        while not self.stop:
            try:
                said = cardinal_api.read_stream("call-media", cardinal_api.receive(self.media))
            except (OSError, ValueError, ConnectionError):
                return
            if said is None:
                continue
            kind, v = said
            if kind == "asked":
                self.asked = (bool(v.get("small")), bool(v.get("large")))
            elif kind == "frame" and v.get("from") == self.phone and v.get("size") in (1, 2):
                self.from_phone[v["size"]] += 1
                shape = vp8_key_size(v["frame"])
                if shape:
                    self.keys[v["size"]].add(shape)
            # The level asked of the phone, said again now and then as a window does.
            if self.phone and time.time() - told > 2:
                told = time.time()
                try:
                    self.say("level", **{"level": self.level, "from": self.phone})
                    self.say("viewport", width=self.view[0], height=self.view[1])
                except OSError:
                    return

    def phone_is(self, voice, level=None):
        self.phone = voice
        if level is not None:
            self.level = level
        self.say("level", **{"level": self.level, "from": voice})

    def key_of_phone(self, size):
        self.say("key", **{"from": self.phone, "size": size})

    def close(self):
        self.stop = True
        for proc in self.procs:
            proc.terminate()
        for proc in self.procs:
            try:
                proc.wait(5)
            except subprocess.TimeoutExpired:
                proc.kill()
        self.media.close()


def drawn():
    """How the phone draws the group call's faces now, as it says each second."""
    return (video_report().get("drawn") or {})


def faces_by_name():
    return {f.get("name"): f for f in drawn().get("faces") or []}


def yellow_in(png, box):
    """How many pixels of `box` (x, y, w, h) of a screenshot are the reticle's yellow."""
    x, y, w, h = box
    out = subprocess.run(["convert", str(png), "-crop", f"{w}x{h}+{x}+{y}", "+repage", "-depth", "8", "rgb:-"],
                         capture_output=True, timeout=30).stdout
    return sum(1 for i in range(0, len(out) - 2, 3)
               if out[i] > 190 and 150 < out[i + 1] < 235 and out[i + 2] < 120)


def phone_group_video(sam, root):
    """A group video call of four (`basics/video.md#groups`): the phone and
    Sam, Ana and Bo on this computer, who have no windows: OnTheCall speaks
    for each, with test pictures and tones, so no camera or microphone is
    opened anywhere. The phone's camera is its test picture.

    All speaking alike, the phone shows the three in a grid, each named from
    the call's voices and asked for large; Ana and Bo quiet, Sam is large and
    asked for large, the others small along the bottom, and the pictures
    come at those sizes. Bo tapped is pinned: large though Sam speaks. With
    the phone's camera on, Ana asks it for large and Bo and Sam for small:
    it encodes both, each its whole picture at 16:9 whatever their viewports,
    and its self-view, cut to the union of those, sits on Bo's corner with
    the reticle. Turned on its side, the faces take
    the screen, one compact row of buttons over their bottom that fades when
    not touched. On a metered link, the phone asks for small at most.

    Consent: each says their camera is on, and the phone asks of them ("Sam,
    Ana and Bo are sharing video. Show?"); until Show video it asks nobody
    for any level, so nobody's pictures are sent to it; Hide video stops
    them again, and it asks again."""
    adb("exec-out", "run-as", PACKAGE, "touch", "files/tone")
    adb("exec-out", "run-as", PACKAGE, "touch", "files/camera")
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/video.json")
    status = phone_ask({"cmd": "status"})
    print("the phone's conditions:", status.get("conditions"), flush=True)
    if (status.get("conditions") or {}).get("metered"):
        phone_conditions(False, metered=False)
    ana, bo = Person(root, "Ana"), Person(root, "Bo")
    calls = []
    try:
        for p in (ana, bo):
            p.cli("init", "--yes", "--name", p.name)
            until(lambda: p.ask({"cmd": "status"}).get("mounted"), f"{p.name} mounts")
        meet(sam, ana)
        meet(sam, bo)
        meet(ana, bo)
        on_phone = {"Sam": name_for_phone("Sam")}
        for p in (ana, bo):
            on_phone[p.name], _ = meet_phone(p)
        print("the phone calls them", on_phone, flush=True)
        phone_name = next(c["name"] for c in sam.ask({"cmd": "contacts"})["contacts"]
                          if c["name"] not in ("Ana", "Bo"))
        g = sam.ask({"cmd": "group-create", "name": "Family", "people": [phone_name, "Ana", "Bo"]})["group"]
        for p in (ana, bo):
            until(lambda: p.ask({"cmd": "groups"})["offers"], f"{p.name} is offered Family", 40)
            join_group(p.ask, g)
        until(lambda: any(o["group"] == g for o in phone_ask({"cmd": "groups"}).get("offers", [])),
              "the phone is offered Family", 40)
        join_group(phone_ask, g)
        until(lambda: all(len(p.ask({"cmd": "group-members", "group": g})["members"]) == 4 for p in (sam, ana, bo))
              and len(phone_ask({"cmd": "group-members", "group": g}).get("members", [])) == 4,
              "everyone sees everyone", 60)

        sam.ask({"cmd": "call-start", "group": g})
        until(lambda: says("Answer"), "the phone rings", 30)
        tap("Answer")
        for p in (ana, bo):
            until(lambda: (p.ask({"cmd": "call"})["call"] or {}).get("state") == "ringing", f"{p.name} is rung", 20)
            p.ask({"cmd": "call-answer"})
        until(lambda: says("Leave call") and says("Camera"), "the group's call goes live on the phone with video", 30)
        check("a group call on the phone has a Camera button", True)
        # Sam is a square face in a desktop grid, Ana a laptop, Bo a phone upright.
        people = {"Sam": OnTheCall(sam, "smpte", 440, (1, 1), 1),
                  "Ana": OnTheCall(ana, "pinwheel", 550, (16, 10), 2),
                  "Bo": OnTheCall(bo, "colors", 660, (9, 16), 1)}
        calls.extend(people.values())
        names = set(on_phone.values())

        # Nothing asked of anyone until Show video.
        until(lambda: says("are sharing video. Show?"), "the phone asks of those sharing video", 20)
        check("their cameras on, the phone asks: " + repr((says("sharing video") or [{}])[0].get("text")), True)
        time.sleep(8)
        r = video_report()
        print("before Show video:", {n: (p.asked, p.sent) for n, p in people.items()}, "the phone:",
              {k: r.get(k) for k in ("shown", "shown_of", "levels_said", "unshown", "showing")}, flush=True)
        check("before Show video the phone asks nobody for pictures: none are sent to it",
              all(p.asked == (False, False) and p.sent[1] == 0 and p.sent[2] == 0 for p in people.values()))
        check("and shows none, saying none are asked", r.get("shown", 1) == 0 and not r.get("levels_said")
              and not any(x.get("picture") for x in (r.get("drawn") or {}).get("faces") or []))
        shot("gv-android-0-hidden")
        tap("Show video")

        def three_named():
            f = faces_by_name()
            return set(f) == names and all(x["picture"] for x in f.values()) and f
        until(three_named, "three faces, named, with their pictures", 60)
        time.sleep(2)
        d = drawn()
        print("all speaking:", json.dumps(d), flush=True)
        f = faces_by_name()
        check("all speaking alike, the phone shows the three in a grid", d.get("mode") == "GRID" and len(f) == 3)
        check("each face is named from the call's voices, as the phone calls them", set(f) == names)
        check("upright, a grid of three is one above another, the room's width",
              len({x["rect"][0] for x in f.values()}) == 1 and len({x["rect"][1] for x in f.values()}) == 3)
        check("each as wide as large asks: each asked for large", all(x["level"] == 2 for x in f.values()))
        until(lambda: all((x["picture"] or [0])[0] >= 900 for x in faces_by_name().values()), "large pictures", 20)
        check("and each picture comes large (960 wide)", True)
        shot("gv-android-1-grid")

        # Ana and Bo quiet: Sam has the floor.
        people["Ana"].speaking = people["Bo"].speaking = False
        sam_n, ana_n, bo_n = on_phone["Sam"], on_phone["Ana"], on_phone["Bo"]
        bo_voice = faces_by_name()[bo_n]["voice"]

        def sam_large():
            f = faces_by_name()
            s, a, b = f.get(sam_n), f.get(ana_n), f.get(bo_n)
            return (drawn().get("mode") == "SPEAKER" and s and a and b and s["level"] == 2
                    and a["level"] == 1 and b["level"] == 1 and s["picture"] and a["picture"] and b["picture"]
                    and s["picture"][0] >= 900 and a["picture"][0] <= 340 and b["picture"][0] <= 340) and f
        f = until(sam_large, "Sam large, at the large size, the others small", 40)
        print("Sam speaking:", json.dumps(f), flush=True)
        s, a, b = f[sam_n], f[ana_n], f[bo_n]
        check("Sam, speaking, is large and asked for large; his picture 960 wide", s["level"] == 2)
        check("Ana and Bo are small along the bottom, asked for small; their pictures 320 wide",
              a["rect"][1] >= s["rect"][1] + s["rect"][3] and b["rect"][1] == a["rect"][1]
              and a["rect"][2] < s["rect"][2] / 1.9)
        check("the large face is first in the layout", drawn()["faces"][0]["name"] == sam_n)
        time.sleep(1)
        shot("gv-android-2-speaker")

        # Bo tapped: pinned, large though Sam speaks.
        tap(f"Face of {bo_n}")

        def bo_pinned():
            f = faces_by_name()
            b, s = f.get(bo_n), f.get(sam_n)
            return (b and s and b["pinned"] and b["level"] == 2 and s["level"] == 1
                    and b["rect"][2] > 1.9 * s["rect"][2]) and f
        until(bo_pinned, "Bo pinned large", 15)
        check("Bo tapped is pinned: large and asked for large, Sam small though he speaks", True)
        check("and the face says it is pinned", says("Pinned"))
        until(lambda: (faces_by_name()[bo_n]["picture"] or [0])[0] >= 900, "Bo's large picture", 20)
        check("Bo's picture comes large once pinned", True)

        # The phone's camera on: Ana asks it for large, Bo and Sam for small.
        tap("Camera")
        until(lambda: on("Camera"), "the camera on", 10)
        voices = sam.ask({"cmd": "call"})["call"].get("voices") or []
        print("Sam's call voices:", voices, flush=True)
        phone_voice = until(lambda: next((bytes.fromhex(v["voice"]) if isinstance(v["voice"], str) else v["voice"]
                                          for v in sam.ask({"cmd": "call"})["call"].get("voices") or []
                                          if v.get("name") not in ("Ana", "Bo")), None), "the phone's voice", 20)
        for who in people.values():
            who.phone_is(phone_voice)

        def both_sizes():
            r = video_report()
            return (r.get("asked") == [True, True] and r.get("sent_small", 0) > 30 and r.get("sent_large", 0) > 30
                    and r.get("reticle") and r)
        r = until(both_sizes, "the phone sends both sizes", 40)
        print("the phone, camera on:", {k: r.get(k) for k in ("asked", "sent_small", "sent_large", "width", "height",
                                                              "reticle", "viewports")}, flush=True)
        check("asked for both sizes, the phone encodes both", True)
        # Three receivers' viewports heard, for the self-view; what is sent is whole.
        check("three receivers' viewports heard, and all of 640 by 360 sent, not their union",
              r.get("viewports") == 3 and (r.get("width"), r.get("height")) == (640, 360))
        until(lambda: people["Ana"].keys[2] and people["Bo"].keys[1] and people["Sam"].keys[1],
              "key pictures of each size reach those who asked", 30)
        print("key pictures' shapes: Ana", people["Ana"].keys, "Bo", people["Bo"].keys, "Sam", people["Sam"].keys,
              "counts", {n: p.from_phone for n, p in people.items()}, flush=True)
        # Large is all the camera has (640 by 352, in sixteens); small 320 by 180's pixels, 320 by 176.
        check("Ana gets the phone's large, 640 by 352; Bo and Sam its small, 320 by 176",
              people["Ana"].keys[2] == {(640, 352)}
              and people["Bo"].keys[1] | people["Sam"].keys[1] == {(320, 176)}
              and people["Bo"].from_phone[2] == 0 and people["Sam"].from_phone[2] == 0)
        every = people["Ana"].keys[2] | people["Bo"].keys[1] | people["Sam"].keys[1]
        check(f"each picture received keeps the camera's whole 16:9, whatever the faces' shapes ({sorted(every)})",
              bool(every) and all(abs(w / h - 16 / 9) < 0.05 for w, h in every))
        made = video_report().get("keys_made", 0)
        people["Ana"].key_of_phone(2)
        until(lambda: video_report().get("keys_made", 0) > made, "a key picture made when asked", 10)
        check("asked for a key picture, the phone makes one", True)
        time.sleep(1.5)
        png = OUT / "gv-android-3-pinned-camera.png"
        shot(png.stem)
        d = drawn()
        bo_rect = faces_by_name()[bo_n]["rect"]
        sv, x0 = d.get("self_view"), d.get("at") or [0, 0]
        print("self-view", sv, "on", d.get("on"), "Bo", bo_rect, "room at", x0, flush=True)
        check("the self-view sits on the pinned face's upper right corner",
              sv and d.get("on") == faces_by_name()[bo_n]["voice"]
              and abs(sv[0] + sv[2] - (bo_rect[0] + bo_rect[2])) < 40 and 0 < sv[1] - bo_rect[1] < 40
              and sv[3] <= bo_rect[3] / 3 + 2)
        n = yellow_in(png, (x0[0] + sv[0], x0[1] + sv[1], sv[2], sv[3])) if sv else 0
        print("yellow pixels in the self-view:", n, flush=True)
        check("with receivers of different shapes, the reticle shows in the self-view", d.get("reticle") and n > 20)
        corner("gv-android-3b-pip")

        # On its side: the faces take the screen, the buttons over their bottom.
        adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
        adb("shell", "settings", "put", "system", "user_rotation", "1")
        try:
            def turned():
                d = drawn()
                f = d.get("faces") or []
                return len(f) == 3 and max(x["rect"][0] + x["rect"][2] for x in f) > 1.2 * max(
                    x["rect"][1] + x["rect"][3] for x in f) and d
            d = until(turned, "the faces laid out on its side", 20)
            # A touch, then at once the screenshot and one look, within their four seconds.
            touch_only()
            time.sleep(0.6)
            shot("gv-android-4-landscape-pinned")
            seen = {n["desc"] for n in screen()}
            check("turned, the faces take the screen, Bo still pinned",
                  faces_by_name()[bo_n]["pinned"] and faces_by_name()[bo_n]["level"] == 2)
            check("with one compact row of buttons over their bottom", {"Leave call", "Hide video", "Mute"} <= seen)
            until(lambda: not says("Leave call"), "the group's controls fade on its side", CONTROLS_FADE + 10)
            check("not touched, the row fades", True)
            shot("gv-android-4b-landscape-faded")
            check("and a touch brings it back", brought_back("Leave call"))
            # Bo let go and everyone speaking: a grid of three side by side.
            # On its side the controls fade in seconds, and a tap while they are
            # faded only brings them back: the face is found first, then the
            # controls brought back and the face tapped at once.
            face = until(lambda: says(f"Face of {bo_n}"), "Bo's face", 10)[0]
            touch_only()
            adb("shell", "input", "tap", *face["at"])
            people["Ana"].speaking = people["Bo"].speaking = True
            until(lambda: drawn().get("mode") == "GRID" and not any(x["pinned"] for x in drawn()["faces"]),
                  "a grid of three on its side", 40)
            controls_back()
            time.sleep(1)
            shot("gv-android-5-landscape-grid")
            f = drawn()["faces"]
            check("tapped again, Bo is let go; all speaking, a grid of three, two above one",
                  len({x["rect"][1] for x in f}) == 2 and len(f) == 3)
        finally:
            adb("shell", "settings", "put", "system", "user_rotation", "0")
            time.sleep(2)
        until(lambda: drawn().get("mode") == "GRID" and len({x["rect"][0] for x in drawn()["faces"]}) == 1,
              "upright again", 20)
        time.sleep(1.5)
        shot("gv-android-6-grid-camera")

        # Metered: small at most.
        phone_conditions(False, metered=True)
        until(lambda: video_report().get("metered") and all(x["level"] <= 1 for x in drawn().get("faces") or [{}])
              and all((x["picture"] or [9999])[0] <= 340 for x in drawn().get("faces") or [{}]),
              "small at most on a metered link", 30)
        check("on a metered link the phone asks everyone for small, and small comes", True)
        said = video_report().get("levels_said") or []
        print("levels said:", said[-12:], flush=True)
        phone_conditions(False, metered=False)
        until(lambda: all(x["level"] == 2 for x in drawn().get("faces") or [{}]), "large again unmetered", 30)
        check("unmetered, large again", True)

        # Hide video: nobody is asked again, and their pictures go.
        tap("Hide video")
        until(lambda: all(p.asked == (False, False) for p in people.values()), "nobody asked after Hide video", 20)
        sent = {n: dict(p.sent) for n, p in people.items()}
        time.sleep(3)
        check("Hide video: the phone asks nobody for pictures any more, and none are sent",
              all(p.sent[1] == sent[n][1] and p.sent[2] == sent[n][2] for n, p in people.items()))
        check("its faces show no pictures, and it says their video is hidden",
              until(lambda: not any(x.get("picture") for x in drawn().get("faces") or []), "no pictures", 10)
              and says("sharing video"))
        shot("gv-android-7-hidden-again")
        tap("Show video")
        until(lambda: all(x.get("picture") for x in drawn().get("faces") or [{}]), "pictures again", 30)
        check("Show video again: their pictures come again", True)

        tap("Leave call")
        until(lambda: not phone_ask({"cmd": "call"}).get("call"), "the phone leaves the call", 20)
        check("Leave call leaves it", True)
        time.sleep(1.5)
        r = video_report()
        print("the phone's report:", json.dumps(r)[:1500], flush=True)
        check("the phone asked for key pictures as sizes started", r.get("keys_asked", 0) > 0)
        check("and was given each size it asked", all(n[0] > 0 for n in (r.get("shown_of") or {}).values())
              and sum(n[1] for n in (r.get("shown_of") or {}).values()) > 0)
        said = [x.split(":") for x in r.get("levels_said") or []]
        bos = [l for v, l in said if v == bo_voice]
        print("Bo's levels said:", bos, flush=True)
        check("it said Bo's level as it changed: large in the grid, small, large pinned, small when metered",
              bos[:3] == ["2", "1", "2"] and "1" in bos[3:])
    finally:
        for c in calls:
            c.close()
        for p in (ana, bo):
            try:
                p.ask({"cmd": "call-end"})
            except Exception:
                pass
            p.stop()
        try:
            sam.ask({"cmd": "call-end"})
        except Exception:
            pass
        adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/camera")


def name_for_phone(name):
    """What the phone calls the person this computer names `name`."""
    return next(c["name"] for c in phone_ask({"cmd": "contacts"}).get("contacts", []) if c["name"].lower() == name.lower())


def phrase(w):
    """The 24 words, as numbered on a page or by `init`."""
    return " ".join(w[i] for i in range(1, 25))


def seek(words, secs=40, exact=False):
    """Scrolls the page until something says this: down first, and back the
    other way each time it moves no further. A page not yet seen to both its
    ends when the time is up is looked through a little longer. A long
    field takes a swipe within it as its own: then one beside it."""
    end, down, before, turns, x = time.time() + secs, True, None, 0, "540"
    while True:
        nodes = screen()
        if any(words in (n["text"], n["desc"]) if exact else words in n["text"] or words in n["desc"] for n in nodes):
            return True
        if time.time() >= end + (30 if turns < 2 else 0):
            return False
        now = [(n["text"], n["desc"], n["box"]) for n in nodes]
        if now != before:
            x = "540"
        elif x == "540":
            x = "30"
        else:
            down, turns, x = not down, turns + 1, "540"
        before = now
        a, b = ("1500", "800") if down else ("800", "1500")
        adb("shell", "input", "swipe", x, a, x, b, "300")
        time.sleep(0.6)


def seek_tap(words, exact=False, secs=40):
    if not seek(words, secs, exact):
        raise TimeoutError(f"to see {words!r}")
    tap_exact(words) if exact else tap(words)


def to_devices():
    """Settings › Devices."""
    to_settings()
    tap_exact("Devices")
    until(lambda: says("Your devices"), "devices", 10)


def to_recovery():
    """Settings › Recovery: guardians, and the people this person guards."""
    to_settings("Recovery")


def until_true(f, secs):
    end = time.time() + secs
    while time.time() < end:
        try:
            if f():
                return True
        except (KeyError, IndexError, StopIteration, TypeError):
            pass
        time.sleep(0.5)
    return False


def fresh(root, name):
    """A person on this computer, set up: their device and what `init` said."""
    p = Person(root, name)
    said = p.cli("init", "--yes", "--name", name)
    until(lambda: p.ask({"cmd": "status"}).get("mounted"), f"{name} mounts")
    return p, {int(n): w for n, w in re.findall(r"\b(\d+)\.\s+([a-z]+)", said)}


def meet(a, b):
    """`b` takes up `a`'s invitation; both are each other's contacts."""
    code = a.ask({"cmd": "invite", "address": f"127.0.0.1:{a.port}", "name": a.name})["code"]
    b.cli("accept", code, "--name", a.name)
    until(lambda: any(c["name"].lower() == b.name.lower() and c["connected"]
                      for c in a.ask({"cmd": "contacts"})["contacts"]), f"{a.name} meets {b.name}", 40)


def meet_phone(p):
    """The phone takes up `p`'s invitation: what the phone calls them, and they the phone."""
    code = p.ask({"cmd": "invite", "address": f"10.0.2.2:{p.port}", "name": p.name})["code"]
    phone_ask({"cmd": "accept", "code": code}, wait=10)
    until(lambda: p.ask({"cmd": "contacts"})["contacts"], f"the phone meets {p.name}", 60)
    on_phone = until(lambda: next((c["name"] for c in phone_ask({"cmd": "contacts"}).get("contacts", [])
                                   if c["name"].lower() == p.name.lower()), None), f"{p.name} on the phone", 30)
    return on_phone, p.ask({"cmd": "contacts"})["contacts"][0]["name"]


def name_for(p, other):
    return next(c["name"] for c in p.ask({"cmd": "contacts"})["contacts"] if c["name"].lower() == other.lower())


def name_guardians(who, names, words, delay=4, reaccept=lambda: None):
    """Names guardians through the service, once each has a fresh persona there."""
    last = {}

    def named():
        req = {"cmd": "guardians-set", "who": names, "threshold": len(names), "delay": delay}
        if words:
            req["words"] = words
        last["r"] = who.ask(req)
        if last["r"].get("ok") is False:
            reaccept()
            return False
        return True

    until(named, f"{who.name} names {names}", 90)
    print(who.name, "named", names, last["r"], flush=True)
    return last["r"]


def ports(p):
    """The ports `p`'s program listens on, a recovery helper's among them."""
    out = subprocess.run(["ss", "-H", "-lnup"], capture_output=True, text=True, timeout=10).stdout
    out += subprocess.run(["ss", "-H", "-lntp"], capture_output=True, text=True, timeout=10).stdout
    return {int(line.split()[3].rsplit(":", 1)[1]) for line in out.splitlines() if f"pid={p.proc.pid}," in line}


def invite_phone_here(new):
    """A new device's invitation for a guardian beside it, which the phone can reach: its
    recovery helper listens on a port of its own, reached from the emulator at 10.0.2.2."""
    new.ask({"cmd": "recover-invite"})
    helper = until(lambda: sorted(ports(new) - {new.port}), "the recovery helper listens", 20)
    return new.ask({"cmd": "recover-invite", "at": f"10.0.2.2:{helper[0]}"})["code"]


def persona_port(g, who):
    """Where `g`'s persona for `who` listens, as its log says: a guardian's
    recovery invitation leads there, not to the guardian's own service."""
    persona = next(x for x in g.ask({"cmd": "guarding"})["guarding"] if x["name"] == who)["persona"]
    said = (g.home / "log").read_text(errors="replace")
    return int(re.findall(rf"personas/{persona}, listening on [0-9.]+:(\d+)", said)[-1])


def same_identity(a, b):
    return bool(a and b) and (a.startswith(b) or b.startswith(a))


def phone_guarding(name):
    return next((g for g in phone_ask({"cmd": "guarding"}).get("guarding", []) if g["name"] == name), None)


def clear_field(words):
    tap(words)
    adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
    adb("shell", "input", "keyevent", *(["67"] * 80))
    time.sleep(0.5)


def phone_guardians(sam, them, words, sam_words, root):
    """Guardians as the service has them (D77-D80), in three parts: the
    phone's own guardians, people the phone guards, and a whole recovery
    from the welcome page with two guardians who are strangers and no host."""
    sam_on_phone = phone_ask({"cmd": "contacts"})["contacts"][0]["name"]
    # DRIVE_GUARD_FROM=guarding or recovering leaves out the parts before it.
    start = ["mine", "guarding", "recovering"].index(os.environ.get("DRIVE_GUARD_FROM", "mine"))
    if start == 2:
        return recovering_on_phone(root)
    others = []
    try:
        cy, _ = fresh(root, "Cy")
        di, di_words = fresh(root, "Di")
        others += [cy, di]
        cy_on_phone, phone_on_cy = meet_phone(cy)
        di_on_phone, phone_on_di = meet_phone(di)
        if start == 0:
            guardians_mine(sam, them, words, sam_on_phone, cy, cy_on_phone, phone_on_cy, di, di_on_phone,
                           phone_on_di, root, others)
        guarding_sam(sam, them, sam_words, sam_on_phone, cy, root, others)
        guarding_change(di, di_words, di_on_phone, phone_on_di, cy)
    finally:
        for p in others:
            p.stop()
    recovering_on_phone(root)


def guardians_mine(sam, them, words, sam_on_phone, cy, cy_on_phone, phone_on_cy, di, di_on_phone,
                   phone_on_di, root, others):
    """Recovery: asking, choosing with the words, a change that waits, and It is not me."""
    to_recovery()
    check("the page says what guardians are, and asks for some",
          seek("If you lose every device and your 24 words") and seek("Ask someone to be a guardian…"))
    shot("android-guardians-1-none")
    tap("Ask someone to be a guardian…")
    until(lambda: says(f"Ask {cy_on_phone}"), "the people to ask", 15)
    shot("android-guardians-2-ask")
    tap_exact(f"Ask {sam_on_phone}")
    tap_exact(f"Ask {cy_on_phone}")
    check("Ask turns to Asked", until_true(lambda: len([n for n in screen() if n["text"] == "Asked"]) == 2, 10))
    tap_exact("Done")
    check("Sam and Cy are asked on their own devices, by the page",
          until_true(lambda: them in sam.ask({"cmd": "guarding"})["asked"]
                     and phone_on_cy in cy.ask({"cmd": "guarding"})["asked"], 40))
    check("Di, not asked, is not told", phone_on_di not in di.ask({"cmd": "guarding"})["asked"])
    sam.ask({"cmd": "guarding-accept", "who": them})
    cy.ask({"cmd": "guarding-accept", "who": phone_on_cy})
    check("the phone's service has both ready to be named",
          until_true(lambda: set(phone_ask({"cmd": "guardians"})["ready"]) >= {sam_on_phone, cy_on_phone}, 60))
    check("and the page says they accepted", seek("Accepted, and can be chosen:"))
    shot("android-guardians-3-ready")

    # The first guardians, chosen with the 24 words.
    seek_tap("Choose guardians…")
    until(lambda: says("Your 24 recovery words"), "the choice", 15)
    check("each says where they stand", says("accepted"))
    tap_exact(sam_on_phone)
    tap_exact(cy_on_phone)
    tap_exact("1 day")
    type_in("Your 24 recovery words", phrase(words))
    keyboard_away()
    shot("android-guardians-4-choose")
    tap_exact("Choose them")
    want = sorted([sam_on_phone, cy_on_phone], key=str.lower)
    check("choosing on the page, with the words, names Sam and Cy",
          until_true(lambda: phone_ask({"cmd": "guardians"})["names"] == want, 30))
    check("the page says who they are",
          seek(f"{want[0]} and {want[1]}, all of them, can give you back who you are, after 1 day."))
    shot("android-guardians-5-chosen")

    # A change, which asks no words and waits for the guardians in office.
    phone_ask({"cmd": "guardians-ask", "who": di_on_phone})
    until(lambda: phone_on_di in di.ask({"cmd": "guarding"})["asked"], "Di is asked", 40)
    di.ask({"cmd": "guarding-accept", "who": phone_on_di})
    sam.ask({"cmd": "guarding-accept", "who": them})
    until(lambda: set(phone_ask({"cmd": "guardians"})["ready"]) >= {sam_on_phone, di_on_phone},
          "Sam and Di have fresh personas there", 60)
    seek_tap("Change guardians…")
    until(lambda: says("Ask them to confirm"), "the change", 15)
    check("a change asks no words", not says("Your 24 recovery words"))
    tap_exact(cy_on_phone)
    tap_exact(di_on_phone)
    shot("android-guardians-6-change")
    tap_exact("Ask them to confirm")
    check("the change waits for her guardians in office",
          until_true(lambda: phone_ask({"cmd": "guardians"})["changes"], 30))
    check("and they stay Sam and Cy meanwhile", phone_ask({"cmd": "guardians"})["names"] == want)
    check("the page says the change waits", seek("A change of your guardians to"))
    shot("android-guardians-7-change-waits")
    seek_tap("It is not me", exact=True)
    check("It is not me objects to the change",
          until_true(lambda: phone_ask({"cmd": "guardians"})["changes"][0]["objected"], 20))
    check("and the page says the guardians wait twice as long",
          seek("You said it is not you, so your guardians wait twice as long."))
    shot("android-guardians-8-not-me")

    # Someone recovers the phone's identity: the page warns, with It is not me.
    newm = Person(root, "NewM")
    others.append(newm)
    code = sam.ask({"cmd": "guarding-invite", "who": them})["code"]
    r = newm.ask({"cmd": "recover-start", "code": code})
    print("a recovery of the phone's identity:", r, flush=True)
    seen = until_true(lambda: phone_ask({"cmd": "guardians"})["recoveries"], 90)
    check("a recovery of the phone's own identity is shown it", seen)
    if seen:
        check("as a warning, with It is not me",
              seek("Someone asked your guardians to recover who you are") and seek("It is not me"))
        shot("android-guardians-9-recovery-not-me")
        seek_tap("It is not me", exact=True)
        check("It is not me objects to the recovery",
              until_true(lambda: phone_ask({"cmd": "guardians"})["recoveries"][0]["objected"], 20))
    newm.ask({"cmd": "recover-cancel"})


def guarding_change(g, g_words, g_on_phone, phone_on_g, cy):
    """Someone the phone guards changes their guardians: the phone accepts
    again on the page, and confirms after the wait and the warning. (Not
    Sam: a recovery after a change of guardians is never asked, node gap.)"""
    g.ask({"cmd": "guardians-ask", "who": phone_on_g})
    until(lambda: g_on_phone in phone_ask({"cmd": "guarding"})["asked"], "the phone is asked", 60)
    to_recovery()
    seek_tap(f"Accept guarding {g_on_phone}", exact=True)
    check(f"Accept on the page accepts guarding {g.name} too",
          until_true(lambda: g_on_phone in phone_ask({"cmd": "guarding"})["accepted"], 30))
    meet(g, cy)
    cy_on_g = name_for(g, "Cy")
    g.ask({"cmd": "guardians-ask", "who": cy_on_g})
    until(lambda: g.name in cy.ask({"cmd": "guarding"})["asked"], "Cy is asked", 40)
    cy.ask({"cmd": "guarding-accept", "who": g.name})
    name_guardians(g, [phone_on_g, cy_on_g], phrase(g_words))
    check(f"the page lists {g.name} among the people it guards",
          seek(f"{g_on_phone}: one of 2 guardians, any 2 of them after 4 seconds."))

    def again():
        if seek(f"Accept guarding {g_on_phone}", 15):
            tap_exact(f"Accept guarding {g_on_phone}")
        cy.ask({"cmd": "guarding-accept", "who": g.name})
        time.sleep(3)
    r = name_guardians(g, [phone_on_g, cy_on_g], None, delay=5, reaccept=again)
    check(f"{g.name}'s change waits for their guardians", r.get("pending") is True)
    check("the phone sees the change", until_true(lambda: phone_guarding(g_on_phone)["changes"], 60))
    check(f"the page says {g.name} asked to change their guardians",
          seek(f"{g_on_phone} asked to change their guardians: 2 guardians, any 2 of them after 5 seconds."))
    shot("android-guarding-13-change")
    seek_tap("Confirm the change…", secs=60)
    until(lambda: says(f"Confirm {g_on_phone}'s change of guardians"), "the warning", 15)
    caution = phone_guarding(g_on_phone)["changes"][0]["caution"]
    check("the dialog shows the service's warning, word for word", caution and says(caution[:40]))
    tap_exact("Confirm the change")
    time.sleep(1)
    check("Confirm does nothing until I understand is ticked",
          not phone_guarding(g_on_phone)["changes"][0]["confirmed_by_me"])
    shot("android-guarding-14-heed")
    tap_exact("I understand")
    tap_exact("Confirm the change")
    check("having understood, the phone confirms the change",
          until_true(lambda: phone_guarding(g_on_phone)["changes"][0]["confirmed_by_me"], 30))
    until(lambda: cy.ask({"cmd": "guarding-confirm-change", "who": g.name, "understood": True}).get("ok")
          is not False, "Cy confirms the change", 30)
    check(f"{g.name}'s change takes effect", until_true(lambda: g.ask({"cmd": "guardians"})["delay"] == 5
                                                         and not g.ask({"cmd": "guardians"})["changes"], 60))


def guarding_sam(sam, them, sam_words, sam_on_phone, cy, root, others):
    """People you guard: a request accepted on the page, a change confirmed after
    the warning, a recovery invitation, Never, Agree and Confirm with the words."""
    sam.ask({"cmd": "guardians-ask", "who": them})
    until(lambda: sam_on_phone in phone_ask({"cmd": "guarding"})["asked"], "the phone is asked", 60)
    to_recovery()
    check("the page says Sam asked the phone to guard him",
          seek(f"{sam_on_phone} asked you to be their guardian."))
    shot("android-guarding-1-asked")
    seek_tap(f"Accept guarding {sam_on_phone}", exact=True)
    check("Accept on the page accepts",
          until_true(lambda: sam_on_phone in phone_ask({"cmd": "guarding"})["accepted"], 30))
    check("and says Sam has not chosen it yet",
          seek(f"You accepted guarding {sam_on_phone}. They have not chosen you yet."))
    meet(sam, cy)
    cy_on_sam = name_for(sam, "Cy")
    sam.ask({"cmd": "guardians-ask", "who": cy_on_sam})
    until(lambda: "Sam" in cy.ask({"cmd": "guarding"})["asked"], "Cy is asked", 40)
    cy.ask({"cmd": "guarding-accept", "who": "Sam"})
    name_guardians(sam, [them, cy_on_sam], phrase(sam_words))
    check("the page lists Sam among the people it guards",
          seek(f"{sam_on_phone}: one of 2 guardians, any 2 of them after 4 seconds."))
    shot("android-guarding-2-guards-sam")

    # A recovery invitation, as text and QR code.
    seek_tap(f"A recovery invitation for {sam_on_phone}", exact=True)
    until(lambda: says(f"For {sam_on_phone}'s new device"), "the invitation", 15)
    time.sleep(1)
    shot("android-guarding-5-invitation")
    codes = read_qr(OUT / "android-guarding-5-invitation.png")
    shown = [n["text"] for n in screen() if n["text"].startswith("cardinal:")]
    check("the recovery invitation is shown, and its QR code holds it exactly", codes and shown == codes[:1])
    tap_exact("Done")

    sam_id = sam.ask({"cmd": "status"})["identity"]

    def take_up(new, whom=True):
        """The phone takes up a new device's invitation in Add someone, saying
        whom it is for where the new device does not know yet."""
        code = invite_phone_here(new)
        to_people()
        new_chat("Use an invitation")
        type_in("Paste what they sent you", code)
        keyboard_away()
        tap("Connect")
        if whom:
            until(lambda: says("Whom is this for?"), "whom it is for", 30)
        return code

    def cy_too(new):
        """Cy's invitation as well: Sam's other guardian meets the new device."""
        code = cy.ask({"cmd": "guarding-invite", "who": "Sam"})["code"]
        r = new.ask({"cmd": "recover-start", "code": code})
        print("with Cy's invitation:", r, flush=True)

    # A first new device, lost before anything is done: Never.
    x = Person(root, "NewX")
    others.append(x)
    x.ask({"cmd": "recover-start"})
    take_up(x)
    shot("android-guarding-6-whom")
    tap_exact(sam_on_phone)
    check("the new device learns whom it recovers from the phone",
          until_true(lambda: same_identity(x.ask({"cmd": "recover"}).get("identity"), sam_id), 60))
    fpx = x.ask({"cmd": "recover"})["fingerprint"]
    alone = until_true(lambda: x.ask({"cmd": "recover"}).get("asked"), 45)
    print("the phone's persona alone gets the recovery asked:", alone, x.ask({"cmd": "recover"}), flush=True)
    cy_too(x)
    seen = until_true(lambda: phone_guarding(sam_on_phone)["recoveries"][0]["fingerprint"] == fpx, 120)
    if not seen:
        print("the new device says:", x.ask({"cmd": "recover"}), flush=True)
        print("the phone says:", phone_ask({"cmd": "guarding"}), flush=True)
    check("the phone sees that recovery", seen)
    to_recovery()
    check("the page shows the five words the new device shows", seek(f"The new device shows “{fpx}”."))
    shot("android-guarding-7-recovery")
    seek_tap("Never confirm this one…")
    until(lambda: says(f"Never confirm this recovery of {sam_on_phone}?"), "never", 15)
    shot("android-guarding-8-never")
    tap_exact("Never confirm it")
    check("Never on the page is kept", until_true(lambda: fpx in phone_guarding(sam_on_phone)["never"], 30))
    # Cy too, as Sam tells both his guardians: else Cy's device shows only that one.
    cy.ask({"cmd": "guarding-never", "who": "Sam", "fingerprint": fpx})
    x.ask({"cmd": "recover-cancel"})
    x.stop()

    # The second: agreed and confirmed on the page, with the five words.
    new = Person(root, "NewS")
    others.append(new)
    cy_too(new)
    until(lambda: new.ask({"cmd": "recover"}).get("asked"), "Cy's device proposes it", 60)
    # The new device knows whom it recovers now: no question of whom.
    take_up(new, whom=False)
    check("an invitation from a new device that knows whom is taken up without asking",
          until_true(lambda: new.ask({"cmd": "recover"})["guardians"] == 2, 60))
    fp = new.ask({"cmd": "recover"})["fingerprint"]
    print("fingerprint", fp, flush=True)
    until(lambda: phone_guarding(sam_on_phone)["recoveries"][0]["fingerprint"] == fp, "the phone sees it", 60)
    to_recovery()
    check("the page shows the second recovery's words", seek(f"The new device shows “{fp}”."))
    shot("android-guarding-9-second")
    seek_tap("Agree…", exact=True)
    until(lambda: says(f"Agree to {sam_on_phone}'s recovery"), "the warning", 15)
    caution = phone_guarding(sam_on_phone)["recoveries"][0]["caution"]
    check("Agree shows the service's warning", caution and says(caution[:40]))
    tap_exact("I understand")
    type_in("The five words they read you", "abandon ability able about above")
    keyboard_away()
    tap_exact("Agree")
    time.sleep(2)
    shot("android-guarding-10-wrong-words")
    check("words not the ones shown are refused",
          not phone_guarding(sam_on_phone)["recoveries"][0]["endorsed_by_me"])
    clear_field("The five words they read you")
    type_in("The five words they read you", fp)
    keyboard_away()
    tap_exact("Agree")
    check("the right words, read out, agree",
          until_true(lambda: phone_guarding(sam_on_phone)["recoveries"][0]["endorsed_by_me"], 30))
    until(lambda: cy.ask({"cmd": "guarding-endorse", "who": "Sam", "fingerprint": fp,
                          "understood": True}).get("ok") is not False, "Cy agrees", 60)
    # The wait ends on Settings › Recovery: the page shows Confirm… by itself.
    check("the wait over, Recovery offers Confirm… without leaving the page", seek("Confirm…", 60))
    shot("android-guarding-10b-confirm")
    seek_tap("Confirm…", exact=True, secs=60)
    until(lambda: says(f"Confirm {sam_on_phone}'s recovery"), "the warning again", 15)
    tap_exact("I understand")
    type_in("The five words they read you", fp)
    keyboard_away()
    tap_exact("Confirm")
    check("after the wait, the phone confirms",
          until_true(lambda: phone_guarding(sam_on_phone)["recoveries"][0]["confirmed_by_me"], 30))
    until(lambda: cy.ask({"cmd": "guarding-confirm", "who": "Sam", "fingerprint": fp,
                          "understood": True}).get("ok") is not False, "Cy confirms", 30)
    check("the recovery is in effect", until_true(lambda: new.ask({"cmd": "recover"}).get("in_effect"), 60))
    check("the page says Sam is back", seek(f"{sam_on_phone} is back, on their new device."))
    shot("android-guarding-11-back")
    held = until_true(lambda: new.ask({"cmd": "recover"}).get("held"), 60)
    r = new.ask({"cmd": "recover-finish", "without_account": not held})
    check("Sam's new device finishes", "words" in r)
    sam.stop()
    others.append(sam)
    check("the phone's service says Sam was recovered",
          until_true(lambda: any(c["name"] == sam_on_phone and c.get("recovered")
                                 for c in phone_ask({"cmd": "contacts"})["contacts"]), 90))
    to_people()
    tap(sam_on_phone)
    sam_c = next(c for c in phone_ask({"cmd": "contacts"})["contacts"] if c["name"] == sam_on_phone)
    check("and his conversation says so, under his name",
          until_true(lambda: says(f"{sam_on_phone} was recovered by guardians"), 20))
    if sam_c.get("recovered_new_guardians"):
        check("with the warning, since his guardians were new to the phone",
              says("These guardians were new to this device when the recovery came"))
    else:
        check("with the day the phone first saw his guardians (recovered_seen)",
              sam_c.get("recovered_seen", 0) > 0 and says("had chosen by"))
    shot("android-guarding-12-recovered")


def recovering_on_phone(root):
    """The phone, new, brings Ana back from its welcome page: two guardians
    who are strangers to each other, no host."""
    everyone = []
    try:
        (ana, ana_words), (bo, _), (eve, _) = fresh(root, "Ana"), fresh(root, "Bo"), fresh(root, "Eve")
        everyone = [ana, bo, eve]
        meet(ana, bo)
        meet(ana, eve)
        for g in (bo, eve):
            ana.ask({"cmd": "guardians-ask", "who": name_for(ana, g.name)})
            until(lambda: "Ana" in g.ask({"cmd": "guarding"})["asked"], f"{g.name} is asked", 40)
            g.ask({"cmd": "guarding-accept", "who": "Ana"})
        name_guardians(ana, [name_for(ana, "Bo"), name_for(ana, "Eve")], phrase(ana_words))
        for g in (bo, eve):
            ana.cli("say", name_for(ana, g.name), "you guard me now")
            until(lambda: next(x for x in g.ask({"cmd": "guarding"})["guarding"] if x["name"] == "Ana")["account_copy"],
                  f"{g.name} holds her account", 120)
        check("Bo and Eve are strangers to each other",
              not any(c["name"].lower() == "eve" for c in bo.ask({"cmd": "contacts"})["contacts"])
              and not any(c["name"].lower() == "bo" for c in eve.ask({"cmd": "contacts"})["contacts"]))
        ana_id = ana.ask({"cmd": "status"})["identity"]
        ana_device = next(d["name"] for d in ana.ask({"cmd": "status"})["devices"] if d.get("this"))
        ana.stop()

        # The phone is new: Cardinal installed afresh.
        adb("uninstall", PACKAGE, timeout=30)
        adb("install", "-g", "-r", APK, timeout=120)
        no_bluetooth()
        quiet_phone(adb)
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: says("Welcome to Cardinal Contact"), "the welcome page", 60)
        seek_tap(LOST_DEVICES)
        seek_tap("My guardians can help", exact=True)
        until(lambda: says("Back with your guardians' help"), "the way back", 15)
        shot("android-recovering-1-asking")
        code = bo.ask({"cmd": "guarding-invite", "who": "Ana", "at": f"10.0.2.2:{persona_port(bo, 'Ana')}"})["code"]
        type_in("What your guardian sent you", code)
        keyboard_away()
        tap_exact("Start")
        check("the welcome page starts a recovery with Bo's invitation",
              until_true(lambda: phone_ask({"cmd": "recover"}).get("under_way"), 60))
        fp = phone_ask({"cmd": "recover"})["fingerprint"]
        print("fingerprint", fp, flush=True)
        check("the fingerprint is five words", len(fp.split()) == 5)
        until(lambda: says("Read these words to each guardian"), "the words to read", 20)
        check("the page shows them to read out", says(fp))
        until(lambda: phone_ask({"cmd": "recover"}).get("asked"), "Bo's device proposes it", 90)
        time.sleep(2)
        check("and how far it has come", says("Asked: a guardian's device proposed your recovery."))
        shot("android-recovering-2-read-these-words")

        seek_tap("Invite a guardian who is here…")
        until(lambda: says("For a guardian here with you"), "the invitation for a guardian here", 20)
        time.sleep(1)
        shot("android-recovering-3-for-a-guardian-here")
        here = read_qr(OUT / "android-recovering-3-for-a-guardian-here.png")
        check("the phone makes an invitation for a guardian there, as a QR code",
              len(here) == 1 and here[0].startswith("cardinal:"))
        tap_exact("Done")

        code = eve.ask({"cmd": "guarding-invite", "who": "Ana", "at": f"10.0.2.2:{persona_port(eve, 'Ana')}"})["code"]
        seek("What the other guardian sent you")
        type_in("What the other guardian sent you", code)
        keyboard_away()
        tap_exact("Add")
        check("another guardian's invitation brings Eve in",
              until_true(lambda: phone_ask({"cmd": "recover"})["guardians"] == 2, 60))
        for g in (bo, eve):
            until(lambda: g.ask({"cmd": "guarding-endorse", "who": "Ana", "fingerprint": fp,
                                 "understood": True}).get("ok") is not False, f"{g.name} agrees", 60)
        time.sleep(2)
        seek("Agreed: 2 of the 2 needed.")
        shot("android-recovering-4-agreed")
        for g in (bo, eve):
            until(lambda: g.ask({"cmd": "guarding-confirm", "who": "Ana", "fingerprint": fp,
                                 "understood": True}).get("ok") is not False, f"{g.name} confirms", 60)
        check("the phone sees it in effect, the account given back",
              until_true(lambda: (lambda v: v.get("in_effect") and v.get("held"))(phone_ask({"cmd": "recover"})), 90))
        seek("Finish")
        # D212: what the lost devices wrote is reviewed afterwards, so nothing
        # is asked of when they were lost.
        check("the page asks nothing of when the devices were lost", not says("When did you lose your devices?"))
        shot("android-recovering-5-in-effect")
        seek_tap("Finish", exact=True)
        check("Finish makes the phone Ana's",
              until_true(lambda: phone_ask({"cmd": "status"}).get("identity") == ana_id, 90))
        until(lambda: says("You are back. Write down your new words"), "the new words", 30)
        new_words = {int(m[1]): m[2] for n in screen() for m in [re.match(r"(\d+)\. (\w+)$", n["text"])] if m}
        check("the new words are shown", len(new_words) >= 20)
        shot_hiding("android-recovering-6-new-words")
        r = phone_ask({"cmd": "recovery-check", "words": phrase(ana_words)})
        check("her old words no longer work", r.get("ok") is False)
        check("her contacts are back, from what her guardians held",
              until_true(lambda: {c["name"].lower() for c in phone_ask({"cmd": "contacts"})["contacts"]}
                         >= {"bo", "eve"}, 90))
        seek_tap("I have written them down", exact=True)
        # D199: three of the new words proved, and only then forgotten on the device.
        until(lambda: says("Check your new words"), "the new words asked for", 15)
        asked = sorted({int(m) for n in screen() for m in re.findall(r"Word number (\d+)", n["text"])})
        check("three of the new words are asked for", len(asked) == 3)
        for n in asked:
            type_in(f"Word number {n}", new_words.get(n, "x"))
        adb("shell", "input", "keyevent", "4")
        seek_tap("Done", exact=True)
        until(lambda: says("Pair your other devices again"), "the devices to pair again", 15)
        check("once proved, the device no longer gives the new words",
              not phone_ask({"cmd": "recover"}).get("words"))
        check("the device she lost is to pair again, by its name", seek(ana_device))
        shot("android-recovering-7-pair-again")
        # D296: one she no longer has is left off, on her word, held by the service.
        seek_tap("I no longer have it", exact=True)
        # Its own line, by its name alone: the set-aside line beneath names it too.
        check("I no longer have it leaves the device off the list",
              until_true(lambda: not [n for n in screen() if n["text"] == ana_device], 20))
        print("the phone's recover after it:", {k: v for k, v in phone_ask({"cmd": "recover"}).items()
                                                 if k in ("no_longer_had", "still_had", "set_aside")}, flush=True)
        seek_tap("Done", exact=True)
        # A new phone with people on it, who can call: it is asked, over the app.
        check("the phone, with her people back, asks to ring while it sleeps",
              until_true(lambda: says(SLEEP_RING), 30))
        if says(SLEEP_RING):
            tap("Not now")
        check("Done opens the app as Ana", until_true(lambda: says("New chat"), 30))
        shot("android-recovering-8-back")
        check("Bo's service says Ana was recovered by guardians she chose",
              until_true(lambda: any(x["name"] == "Ana" and x.get("recovered")
                                     for x in bo.ask({"cmd": "contacts"})["contacts"]), 90))
    finally:
        for p in everyone:
            p.stop()


TEST_ROUTER = "02:00:5e:00:00:01"
READ_MARKERS = "Let others see when I've read their messages"
BLUETOOTH = "Bluetooth: find people nearby with no network"
BLUETOOTH_CLOSED = "Also while Cardinal Contact is closed"
BLUETOOTH_PERMISSIONS = ["android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_ADVERTISE",
                         "android.permission.BLUETOOTH_CONNECT"]


def to_settings(part=None):
    """Settings, from the gear at the top of Chats, and one of its parts."""
    to_people()
    tap("Settings")
    until(lambda: says("Conversations") and says("Devices"), "settings", 10)
    if part:
        seek_tap(part, exact=True)
        # The list's own line under Conversations is gone once the part is shown.
        until(lambda: not says("Text size, read receipts, history"), part, 10)
        time.sleep(0.5)


def nearby_said():
    """In Sam's Connection, "Connected nearby" where the service says `nearby`, and only there."""
    c = next(c for c in phone_ask({"cmd": "conversations"})["conversations"] if c["name"] == "Sam")
    check("the conversation says Connected nearby only where the service says nearby",
          bool(says("Connected nearby, on this network")) == bool(c.get("nearby")))


def markers_on():
    return phone_ask({"cmd": "read-markers"}).get("on")


def about_hosts():
    """About Sam, as the service says of him: "Your always-on devices" only
    where it says what he is told of them (a person's `reach`) and there is
    something to tell. The conversation above said "Connected nearby" only
    where the service says `nearby`."""
    c = next(c for c in phone_ask({"cmd": "conversations"})["conversations"] if c["name"] == "Sam")
    reach = c.get("reach")
    told = isinstance(reach, dict) and (reach.get("shared") or reach.get("waiting") or reach.get("said_no")
                                        or reach.get("named"))
    print("the service says of Sam: nearby", c.get("nearby"), "reach", reach, flush=True)
    for _ in range(3):
        if says("Your always-on devices") or says("Hosting"):
            break
        adb("shell", "input", "swipe", "540", "1800", "540", "700", "400")
        time.sleep(0.8)
    shown = bool(says("Your always-on devices"))
    if told:
        check("About Sam tells of the always-on devices the service says he is told of", shown)
    elif not isinstance(reach, dict):
        check("About Sam has no always-on devices where the service says nothing of them", not shown)
    else:
        print("always-on devices shown:", shown, "(the phone has one only if listed)", flush=True)
    shot("android-9b-about-end")


def phone_settings_seen():
    """Settings from People: the network as the service says it, plainly
    where the phone cannot tell, and read markers off and on."""
    n = phone_ask({"cmd": "network"})
    print("the phone's network:", n, flush=True)
    to_settings()
    shot("android-settings")
    check("Settings is in parts, Devices among them",
          all(seek(w, 15) for w in ("Conversations", "Notifications and calls", "Recovery", "Devices")))
    to_settings("Network")
    if not n.get("known"):
        check("where the phone cannot tell its network, Settings says so",
              says("This phone cannot tell which network it is on, so it never asks a router.")
              and not says("This is my network"))
    else:
        check("Settings says the network the service sees", says("Its router: " + n["router"]))
    check("both router switches are there", says("Ask routers on my networks") and says("This device asks too"))
    to_settings("Notifications and calls")
    sleep_line()
    check("Settings has Quiet message notifications", seek(QUIET_MESSAGES, 15))
    to_settings("Conversations")
    if markers_on() is None:
        check("no read-marker switch where the service has none", not says(READ_MARKERS))
    else:
        tap(READ_MARKERS)
        until(lambda: markers_on() is False, "read markers off", 10)
        check("Settings turns read markers off", True)
        tap(READ_MARKERS)
        until(lambda: markers_on() is True, "read markers on", 10)
        check("and on", True)
    # Back to Chats: a part of Settings goes back to Settings.
    to_people()


def sleep_line():
    """Calls, at the end of Settings: whether the phone lets Cardinal ring
    while it sleeps, as Android says, and asking it to (D86)."""
    allowed = lambda: PACKAGE in adb("shell", "dumpsys", "deviceidle", "whitelist")
    for _ in range(5):
        if says("Allowed: ") or says("Not allowed: "):
            break
        adb("shell", "input", "swipe", "540", "1800", "540", "700", "300")
        time.sleep(0.8)
    was = allowed()
    print("Android leaves Cardinal running asleep:", was, flush=True)
    check("Settings says whether a call rings while the phone sleeps",
          bool(says(SLEEP_ALLOWED if was else SLEEP_NOT_ALLOWED)))
    shot("android-settings-sleep")
    if not was:
        tap(SLEEP_RING)
        # Android's own question.
        tap_anywhere("Allow", 15)
        until(allowed, "Android to leave Cardinal running", 15)
        check("and asks Android, whose yes the line then says",
              bool(until_true(lambda: says(SLEEP_ALLOWED), 15)) and not says(SLEEP_RING))
        shot("android-settings-sleep-allowed")
    full = adb("shell", "appops", "get", PACKAGE, "USE_FULL_SCREEN_INTENT").strip()
    print("full-screen calls:", full, flush=True)
    refused = re.search(r"USE_FULL_SCREEN_INTENT: (deny|ignore|errored)", full) is not None
    check("Calls says a call cannot fill the screen only where Android says so",
          bool(says(FULL_SCREEN_NOT_ALLOWED)) == refused)
    for _ in range(5):
        if says("Notifications and calls") or says(QUIET_MESSAGES):
            break
        adb("shell", "input", "swipe", "540", "700", "540", "1800", "300")
        time.sleep(0.8)


def phone_settings(sam, them):
    """"Is this your network?" and Settings, judged by the phone's service.
    It sees the router the `test-router` file names, so it asks: No from the
    notice is kept. Settings marks the network and unmarks it, turns asking
    routers off and on for all devices and for this one, and read markers off,
    when Sam does not see that the phone read him, and on, when he does."""
    network = lambda: phone_ask({"cmd": "network"})
    router = lambda: phone_ask({"cmd": "router"})
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.5)
    to_people()
    n = network()
    print("the phone's network:", n, flush=True)
    check("the phone's service sees the router it is told of, and asks", n.get("known") and n.get("ask"))
    check("the notice asks, quietly, above the page",
          until(lambda: says("Is this your network?"), "the notice", 15))
    shot("android-settings-1-notice")
    tap_exact("No")
    until(lambda: network().get("answered"), "the answer is kept", 10)
    n = network()
    check("No from the notice is kept: not the person's, and not asked again",
          n["mine"] is False and n["ask"] is False)
    time.sleep(1)
    check("and the notice goes", not says("Is this your network?"))
    shot("android-settings-2-said-no")

    to_settings("Network")
    shot("android-settings-3-page")
    check("Settings says which network this is",
          says("The network this phone is on is not yours.") and says("Its router: " + TEST_ROUTER))
    tap("This is my network")
    until(lambda: network()["mine"] is True, "marked the person's", 10)
    check("Settings marks the network the person's", says("The network this phone is on is yours."))
    tap("This is my network")
    until(lambda: network()["mine"] is False, "marked not theirs", 10)
    check("and not theirs again", network()["answered"] is True)

    tap("Ask routers on my networks")
    until(lambda: router()["everywhere"] is False, "routers off everywhere", 10)
    check("asking routers is turned off for all the person's devices", router()["on"] is False)
    tap("Ask routers on my networks")
    until(lambda: router()["everywhere"] is True, "routers on everywhere", 10)
    check("and on again", True)
    tap("This device asks too")
    until(lambda: router()["this_device"] is False, "routers off here", 10)
    r = router()
    check("this phone alone stops asking", r["everywhere"] is True and r["on"] is False)
    tap("This device asks too")
    until(lambda: router()["this_device"] is True, "routers on here", 10)
    check("and asks again", router()["on"] is True)

    phone_bluetooth()
    phone_storage()

    to_settings("Conversations")
    if markers_on() is None:
        check("no read-marker switch where the service has none", not says(READ_MARKERS))
        return
    check("read markers are on unless turned off", markers_on() is True)
    tap(READ_MARKERS)
    until(lambda: markers_on() is False, "read markers off", 10)
    check("the switch turns read markers off", True)
    shot("android-settings-4-read-markers-off")
    state = lambda text: next((m.get("state") for m in sam.ask({"cmd": "messages", "who": them})["messages"]
                               if m["text"] == text), None)
    to_people()
    sam.cli("say", them, "did you read this?")
    until(lambda: says("did you read this?"), "Sam's message on the phone", 20)
    tap("Sam")
    until(lambda: says("Message Sam"), "the conversation", 10)
    time.sleep(3)
    check("with them off, Sam does not see that the phone read it", state("did you read this?") != "read")
    # Read here all the same: the service keeps where the person read to
    # for their own devices, with no marker for Sam.
    unread = lambda: phone_ask({"cmd": "conversations"})["conversations"][0]["unread"]
    try:
        until(lambda: unread() == 0, "read here", 10)
    except TimeoutError:
        pass
    check("and the phone has nothing unread from him", unread() == 0)
    to_settings("Conversations")
    tap(READ_MARKERS)
    until(lambda: markers_on() is True, "read markers on", 10)
    to_people()
    sam.cli("say", them, "and this?")
    until(lambda: says("and this?"), "the second on the phone", 20)
    tap("Sam")
    until(lambda: state("and this?") == "read", "Sam sees it read", 20)
    check("on again, Sam sees what the phone read", True)
    shot("android-settings-5-read")


def phone_bluetooth():
    """Bluetooth's two switches, judged by the phone's service: off, why it
    cannot be used said plainly; the first asks for the phone's permission,
    by its own dialog, and turns it on while the window is shown (`open`),
    off while it is not; the second keeps it on with the window closed
    (`always`); and off again."""
    bt = lambda: phone_ask({"cmd": "bluetooth"})
    to_settings("Network")
    to_bluetooth()
    b = bt()
    print("the phone's Bluetooth:", b, flush=True)
    check("Bluetooth is off until the person turns it on", b.get("mode") == "off")
    check("with it off, only the first switch is there", says(BLUETOOTH) and not says(BLUETOOTH_CLOSED))
    if b.get("why_not"):
        check("why it cannot be used is said plainly",
              bool(says("Bluetooth can't be used now.")) and bool(says(b["why_not"][1:])))
    shot("android-settings-bt-1-off")
    tap(BLUETOOTH)
    # The phone's own dialog: "Allow Cardinal to find, connect to ... nearby devices?"
    asked = until(lambda: says("Allow") and says("Don"), "the phone asks for its permission", 15)
    check("turning it on asks for the phone's permission", bool(asked))
    shot("android-settings-bt-2-permission")
    tap_exact("Allow")
    until(lambda: bt().get("mode") == "open", "on while open", 15)
    check("the first switch is on while Cardinal is open", bt().get("mode") == "open")
    on = until_true(lambda: bt().get("on"), 30)
    check("and the radio is on while the window is shown", bool(on))
    print("the phone's Bluetooth:", bt(), flush=True)
    # The line is under the second switch, at the end of the page.
    adb("shell", "input", "swipe", "540", "1800", "540", "700", "300")
    time.sleep(0.8)
    check("the page says it is on", bool(until_true(lambda: says("On now:"), 10)))
    shot("android-settings-bt-3-open")
    adb("shell", "input", "keyevent", "3")
    off = until_true(lambda: bt().get("on") is False, 20)
    check("closed, the radio is off", bool(off))
    print("the phone's Bluetooth:", bt(), flush=True)
    back_to_settings()
    check("open again, it is on again", bool(until_true(lambda: bt().get("on"), 30)))
    tap(BLUETOOTH_CLOSED)
    until(lambda: bt().get("mode") == "always", "always", 15)
    check("the second switch keeps it on while Cardinal is closed", bt().get("mode") == "always")
    shot("android-settings-bt-4-always")
    adb("shell", "input", "keyevent", "3")
    time.sleep(6)
    check("closed, the radio stays on", bt().get("on") is True)
    print("the phone's Bluetooth:", bt(), flush=True)
    back_to_settings()
    tap(BLUETOOTH_CLOSED)
    until(lambda: bt().get("mode") == "open", "open again", 15)
    check("the second switch off: on while open again", bt().get("mode") == "open")
    tap(BLUETOOTH)
    until(lambda: bt().get("mode") == "off", "off", 15)
    b = bt()
    check("the first switch turns it off", b.get("mode") == "off" and b.get("on") is False)
    check("and the second goes with it", not says(BLUETOOTH_CLOSED))
    shot("android-settings-bt-5-off")


def to_storage():
    """Settings › Conversations scrolled to its history, at the end of the page."""
    for _ in range(4):
        if says("Empty now on this phone"):
            break
        adb("shell", "input", "swipe", "540", "1800", "540", "700", "300")
        time.sleep(0.8)


def phone_storage():
    """Storage on Settings (D85), judged by the phone's service: each space's
    files, history and log as `space-usage` counts them; history kept for a
    number of days typed, then all of it, then 30 days again; and Empty now,
    which says it reaches this phone alone, asked first."""
    keep = lambda: (phone_ask({"cmd": "status"}).get("old") or {}).get("keep")
    used = phone_ask({"cmd": "space-usage"})["spaces"]
    print("the phone's spaces cost:", used, flush=True)
    to_settings("Storage")
    check("Settings has Storage", bool(says("Storage")))
    counted = lambda: len([n for n in screen() if n["text"].startswith("Files ") and ", history " in n["text"]
                           and ", log " in n["text"]])
    if counted() < min(1, len(used)) and says("Technical details"):
        tap_exact("Technical details")
        time.sleep(0.5)
    check("each space's files, history and log are said", counted() >= min(1, len(used)))
    shot("android-settings-storage-0")
    to_settings("Conversations")
    to_storage()
    check("how long history is kept, as the service says it",
          bool(says("This phone keeps history for " + keep() + ".")))
    shot("android-settings-storage-1")
    tap("Keep history for")
    # The field holds the suggestion: cleared, and 7 typed.
    adb("shell", "input", "keyevent", "123")
    for _ in range(4):
        adb("shell", "input", "keyevent", "67")
    adb("shell", "input", "text", "7")
    time.sleep(0.5)
    keyboard_away()
    tap_exact("Keep")
    until(lambda: keep() == "7 days", "7 days", 10)
    check("history is kept for the days typed", until_true(lambda: says("This phone keeps history for 7 days."), 10))
    to_storage()
    tap_exact("Keep all history")
    until(lambda: keep() == "forever", "forever", 10)
    check("and all of it", bool(until_true(lambda: says("This phone keeps all history."), 10)))
    tap("Keep history for")
    adb("shell", "input", "keyevent", "123")
    for _ in range(4):
        adb("shell", "input", "keyevent", "67")
    adb("shell", "input", "text", "30")
    time.sleep(0.5)
    keyboard_away()
    tap_exact("Keep")
    until(lambda: keep() == "30 days", "30 days again", 10)
    to_storage()
    tap_exact("Empty now on this phone")
    check("Empty now asks first, and says it reaches this phone alone",
          bool(until_true(lambda: says("Your other devices keep theirs"), 10)))
    shot("android-settings-storage-2-empty")
    tap_exact("Empty")
    # Said under the button, at the end of the page, until Settings is left.
    adb("shell", "input", "swipe", "540", "1800", "540", "700", "300")
    time.sleep(0.8)
    check("and says what it let go",
          bool(until_true(lambda: says("on this phone.") and (says("let go on this phone") or
                                                                 says("no history to empty")), 15)))
    shot("android-settings-storage-3-emptied")


def back_to_settings():
    """The app brought back, on Settings."""
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    time.sleep(1.5)
    if not until_true(lambda: says("This network") or says(BLUETOOTH), 5):
        to_settings("Network")
    to_bluetooth()


def to_bluetooth():
    """Settings scrolled to Bluetooth, at the end of the page."""
    for _ in range(3):
        if says(BLUETOOTH):
            break
        adb("shell", "input", "swipe", "540", "1800", "540", "700", "300")
        time.sleep(0.8)


def phone_busy(sam, root):
    """A call that meets someone on another call says so: Cy rings Sam, and
    the phone's call to Sam is ended as busy, which the app tells of."""
    cy = Person(root, "Cy")
    cy.cli("init", "--yes", "--name", "Cy")
    code = sam.ask({"cmd": "invite", "address": f"127.0.0.1:{sam.port}", "name": "Sam"})["code"]
    cy.cli("accept", code, "--name", "Sam")
    until(lambda: any(c["connected"] for c in cy.ask({"cmd": "contacts"})["contacts"]), "Cy meets Sam", 30)
    cy.ask({"cmd": "call-start", "who": cy.ask({"cmd": "contacts"})["contacts"][0]["name"]})
    until(lambda: (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "ringing", "Cy rings Sam", 10)
    tap("Call Sam")
    until(lambda: says("Sam is on another call."), "the phone says Sam is busy", 20)
    shot("android-busy")
    check("a call that meets someone on another call says they are", True)
    cy.ask({"cmd": "call-end"})
    cy.stop()


def phone_clip():
    """Copy to your devices in the share sheet: text shared from any app goes
    on the clipboard the person's devices share, and the phone says so.
    (Another device of the person's cannot be paired here, behind the
    emulator's NAT, so a copy coming the other way is left to the tests of
    the decision.)"""
    adb("shell", "am", "start", "-a", "android.intent.action.SEND", "-t", "text/plain",
        "--es", "android.intent.extra.TEXT", "'shared from the phone'",
        "-n", f"{PACKAGE}/{CLASSES}.ShareToDevices")
    until(lambda: phone_ask({"cmd": "clip"}).get("text") == "shared from the phone", "the copy kept", 20)
    c = phone_ask({"cmd": "clip"})
    check("Copy to your devices in the share sheet copies what was shared", c.get("here") is True)
    time.sleep(1)
    check("and leaves nothing on the screen", says("Message Sam") or says("Chats"))


def phone_share(sam, them):
    """Share with someone, in another app's share sheet: a file with no
    message is put in the folder shared with the person, and the
    conversation shows nothing; words that come with a file are offered as
    the message, and kept, the file is sent in it; words alone are a
    message. The files come from another app (`sharer`, built beside the
    app for this), by content URIs it grants. A file: path, or a URI of
    Cardinal's own, is refused: it would be read with Cardinal's rights."""
    adb("install", "-r", SHARER, timeout=120)
    folder = lambda: "People/" + sam.ask({"cmd": "files", "path": "People"})["files"][0]["name"]
    seen = lambda n: n in [f["name"] for f in sam.ask({"cmd": "files", "path": folder()})["files"]]
    said = lambda: sam.ask({"cmd": "messages", "who": them})["messages"]

    def from_another_app(files, text=None):
        extra = ["--es", "text", f"'{text}'"] if text else []
        adb("shell", "am", "start", "-n", "network.cardinal.sharer/.Share", "--es", "files", f"'{files}'", *extra)

    def share_sheet(*extra):
        adb("shell", "am", "start", "-a", "android.intent.action.SEND", *extra,
            "-n", f"{PACKAGE}/{CLASSES}.ShareWithSomeone")

    before = len(said())
    from_another_app("report.txt=the report")
    until(lambda: says("Share report.txt"), "the share dialog", 20)
    check("Share with someone in the share sheet asks who", True)
    tap_exact("Sam")
    tap("Share")
    until(lambda: seen("report.txt"), "the report at Sam's", 30)
    check("a file with no message is in the folder shared with them", True)
    time.sleep(1)
    check("and the conversation shows nothing", len(said()) == before)

    from_another_app("letter.txt=a letter", "a caption")
    until(lambda: says("Share letter.txt"), "the share dialog again", 20)
    check("words that come with a file are offered as the message, not sent unasked", says("a caption"))
    tap_exact("Sam")
    shot("android-share-with-someone")
    tap("Share")
    until(lambda: any(m["text"] == "a caption" for m in said()), "the letter's message", 30)
    m = next(m for m in said() if m["text"] == "a caption")
    check("kept, the file is sent in it", [a["name"] for a in m["attachments"]] == ["letter.txt"])
    until(lambda: seen("letter.txt"), "the letter in the folder too", 30)
    check("and is in the folder too", True)

    # Handed a file the app sharing it then will not open: nothing is
    # shared, and the app does not fall over (the crash log says, where a
    # restarted process would not).
    adb("logcat", "-b", "crash", "-c")
    adb("shell", "am", "start", "-n", "network.cardinal.sharer/.Share", "--es", "files", "'refused.txt=no'")
    until(lambda: says("Share refused.txt"), "the share dialog, for a file it cannot read", 20)
    tap_exact("Sam")
    tap("Share")
    time.sleep(3)
    crashed = adb("logcat", "-d", "-b", "crash")
    if PACKAGE in crashed:
        print("crash:", crashed[-3000:], flush=True)
    check("a file the sharing app will not open is not shared, and the app goes on",
          PACKAGE not in crashed and not seen("refused.txt"))

    adb("shell", "run-as", PACKAGE, "sh", "-c", "'mkdir -p cache/open && echo mine > cache/open/mine.txt'")
    for refused in (f"file:///data/data/{PACKAGE}/files/cardinal/device.key",
                    f"content://{PACKAGE}.files/open/mine.txt",
                    f"content://0@{PACKAGE}.files/open/mine.txt"):
        share_sheet("-t", "text/plain", "--eu", "android.intent.extra.STREAM", refused)
        time.sleep(2)
        check(f"a URI another app could not hand over itself is refused: {refused.split('/')[2] or 'file'}",
              not says("Share ") and not says("Search people"))
    check("and nothing of Cardinal's own went anywhere",
          not seen("device.key") and not seen("mine.txt") and len(said()) == before + 1)

    share_sheet("-t", "text/plain", "--es", "android.intent.extra.TEXT", "'words from another app'")
    until(lambda: says("Share this"), "the share dialog for words", 20)
    tap_exact("Sam")
    tap("Share")
    until(lambda: any(m["text"] == "words from another app" for m in said()), "the words said", 30)
    check("words shared from another app are a message", True)


def field_box():
    """Where the box written in is: the conversation's one text field."""
    return next((n["box"] for n in screen() if n["class"].endswith("EditText")), None)


def lowest_line():
    """The lowest of Sam's numbered lines wholly in view above the box written in."""
    nodes = screen()
    top = next((n["box"][1] for n in nodes if n["class"].endswith("EditText")), 10**6)
    lines = [n for n in nodes if re.fullmatch(r"line \d+", n["text"]) and n["box"][3] <= top]
    return max(lines, key=lambda n: n["box"][3], default=None)


def phone_keyboard(sam, them):
    """In a conversation longer than the screen: the message at the bottom of
    the view stays there as the keyboard opens and the box written in grows,
    to six lines; after scrolling, the one then at the bottom does; a message
    arriving while reading further up leaves the place alone; and the box is
    not see-through. In the conversation with Sam, keyboard down, box empty."""
    for i in range(1, 31):
        sam.ask({"cmd": "say", "who": them, "text": f"line {i}"})
    until(lambda: [n for n in screen() if n["text"] == "line 30"], "the last line shown", 40)
    time.sleep(1)
    low = lowest_line()
    check("at the end of a conversation, its last message is at the bottom",
          low is not None and low["text"] == "line 30")
    down = field_box()
    tap("Message Sam")
    until(lambda: (field_box() or down)[1] < down[1] - 200, "the keyboard up", 15)
    time.sleep(1)
    low = lowest_line()
    check("the keyboard opening keeps the last message in view, just above the box",
          low is not None and low["text"] == "line 30")
    shot("android-keyboard-1-open")
    one = field_box()
    for _ in range(3):
        adb("shell", "input", "text", "more")
        adb("shell", "input", "keyevent", "66")
    adb("shell", "input", "text", "more")
    time.sleep(1)
    four = field_box()
    low = lowest_line()
    check("the box grows a line at a time", four[3] - four[1] > (one[3] - one[1]) + 100)
    check("and the last message stays just above it", low is not None and low["text"] == "line 30")
    for _ in range(6):
        adb("shell", "input", "keyevent", "66")
        adb("shell", "input", "text", "more")
    time.sleep(1)
    ten = field_box()
    adb("shell", "input", "keyevent", "66")
    adb("shell", "input", "text", "more")
    time.sleep(1)
    eleven = field_box()
    check("past six lines the box grows no more", ten[3] - ten[1] == eleven[3] - eleven[1]
          and ten[3] - ten[1] < 900)
    low = lowest_line()
    check("and the last message is still in view above it", low is not None and low["text"] == "line 30")
    shot("android-keyboard-2-long")
    # Away with what was written, and with the keyboard.
    adb("shell", "input", "keyevent", *(["67"] * 60))
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)

    # Scrolled up to an earlier part: that place is kept.
    w = int(re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1][0])
    adb("shell", "input", "swipe", w // 2, 700, w // 2, 1500, 400)
    time.sleep(1.5)
    low = lowest_line()
    n = int(low["text"].split()[1]) if low else 30
    check(f"scrolling up puts an earlier message at the bottom ({low and low['text']})", n < 28)
    down = field_box()
    tap("Message Sam")
    until(lambda: (field_box() or down)[1] < down[1] - 200, "the keyboard up again", 15)
    time.sleep(1)
    after = lowest_line()
    check("the keyboard opening keeps that earlier message at the bottom",
          after is not None and after["text"] == low["text"])
    shot("android-keyboard-3-earlier")
    sam.ask({"cmd": "say", "who": them, "text": "line 31"})
    time.sleep(3)
    after = lowest_line()
    check("a message arriving while reading further up leaves the place alone",
          after is not None and after["text"] == low["text"])

    # Behind the box: the box's own colour, not a message showing through.
    shot("android-keyboard-4-behind")
    box = field_box()
    # The strip between the box's left edge and the "+", in the bar, and the
    # screen's edge at the same height.
    y = (box[1] + box[3]) // 2
    bar, corner = (pixel(OUT / "android-keyboard-4-behind.png", x, y) for x in (box[0] - 4, 2))
    check(f"the bar is one colour edge to edge, nothing showing through ({bar}, {corner})",
          max(abs(a - b) for a, b in zip(bar, corner)) < 12)

    # One's own message brings the end into view.
    adb("shell", "input", "text", "back%sto%sthe%send")
    tap("Send")
    until(lambda: [n for n in screen() if n["text"] == "back to the end"], "one's own message shown", 15)
    check("sending a message shows the end, with what came while reading", bool(says("line 31")))
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.5)


def colourful(picture, box):
    """Whether a box of a screenshot holds strong colour, as a photo does, and
    not only the pale circle an initial is drawn on."""
    x, y, w, h = box
    r = subprocess.run(["convert", str(picture), "-crop", f"{w}x{h}+{x}+{y}", "-colorspace", "HCL",
                        "-channel", "G", "-separate", "-format", "%[fx:maxima]", "info:"],
                       capture_output=True, text=True, timeout=20)
    return float(r.stdout or 0) > 0.35


def phone_names(sam, them, root, phone_name):
    """D71: the person's name shown and changed on Your devices, beside the
    phone's; Sam called something else, then Clear name; a picture Sam sent
    used as his, and shown in the list."""
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)
    to_settings()
    until(lambda: says("aria") and says("Your name"), "the person's name in Settings", 10)
    shot("android-names-1-devices")
    tap("Change your name")
    until(lambda: says("Your name"), "the name asked", 10)
    time.sleep(0.8)
    adb("shell", "input", "text", "Mia")
    tap_exact("Change")
    until(lambda: phone_ask({"cmd": "me"}).get("name") == "Mia", "the person's name changed", 15)
    check("Change sets the person's name, and not the phone's",
          [d["name"] for d in phone_ask({"cmd": "devices"})["devices"]] == [phone_name])
    tap_exact("Devices")
    check("Settings › Devices shows the phone's name", until_true(lambda: says(phone_name), 10))
    to_people()
    sam_c = lambda: phone_ask({"cmd": "contacts"})["contacts"][0]
    check("Sam is heard as the name he gives himself", sam_c().get("suggested") == "Sam")
    phone_ask({"cmd": "contact", "who": sam_c()["identity"], "name": "Sammy"})
    picture = Path(root) / "sam.jpg"
    subprocess.run(["convert", "-size", "320x320", "gradient:#d13b2a-#2a6fdb", str(picture)],
                   check=True, timeout=20)
    # A changed name is given to each contact after a while (D371), and from
    # then on the old one finds nobody: wait for it, and send to the new one.
    until(lambda: sam.ask({"cmd": "contacts"})["contacts"][0]["name"] == "Mia", "the new name at Sam's", 60)
    said = sam.ask({"cmd": "say", "who": "Mia", "text": "me", "attach": [str(picture)]})
    check("Sam, who gave no name of his own, sees the new one, and his picture is sent to it",
          said.get("ok") is not False)
    tap("Sammy")
    until(lambda: [n for n in screen() if n["desc"] == "sam.jpg"], "the picture shown", 30)
    details("Sammy")
    until(lambda: says("Their name: Sam"), "their own name said", 10)
    shot("android-names-2-about")
    seek_tap("Use their own name")
    until(lambda: sam_c().get("own") is False, "the name cleared", 15)
    check("Use their own name shows the name Sam gives himself, as his", sam_c()["name"] == "Sam")
    until(lambda: says("This is the name they gave themselves."), "said to be his", 10)
    shot("android-names-3-cleared")
    adb("shell", "input", "keyevent", "4")
    pic = until(lambda: [n for n in screen() if n["desc"] == "sam.jpg"], "the picture in the conversation", 15)[0]
    adb("shell", "input", "swipe", *pic["at"], *pic["at"], "1200")
    time.sleep(0.8)
    tap("Use as picture for Sam")
    until(lambda: sam_c().get("picture"), "the picture set", 15)
    check("Use as picture sets Sam's picture", True)
    adb("shell", "input", "keyevent", "4")
    row = until(lambda: [n for n in screen() if n["text"] == "Sam" or n["text"].startswith("Sam, ")], "Sam in the list", 10)[0]
    # The name he gives himself leads, in quotation marks: the phone has none of its own for him.
    check("the list leads with the name Sam gives himself, in quotation marks",
          any(n.get("shown") == "\u201cSam\u201d" for n in screen()))
    time.sleep(1.5)
    shot("android-names-4-list")
    x, y = row["at"]
    check("the list shows Sam's picture in place of his initial",
          colourful(OUT / "android-names-4-list.png", (0, y - 60, max(x - 120, 40), 120)))


def notices():
    """The app's notifications, as Android holds them now: each record's
    heading and what it says of itself."""
    out = adb("shell", "dumpsys", "notification", "--noredact", timeout=40)
    # Only the list of those showing, not the archive of those gone.
    out = out.split("Notification List:", 1)[-1]
    found = {}
    for part in out.split("NotificationRecord(")[1:]:
        head = part.split("\n", 1)[0]
        if f"pkg={PACKAGE}" not in head:
            continue
        key = re.search(r"key=(\S+?):", head)
        tag = re.search(r" tag=(\S+)", head)
        number = re.search(r" id=(\d+)", head)
        found.setdefault(key.group(1) if key else head, {
            "head": head, "body": part, "tag": tag.group(1) if tag else None,
            "id": int(number.group(1)) if number else None,
            "importance": int((re.search(r"importance=(\d+)", head) or re.search(r"importance=(\d+)", part)
                               or [0, 0])[1]),
        })
    return list(found.values())


def over_all(words):
    """Whether something says this in any window, a banner's included."""
    adb("shell", "uiautomator", "dump", "--windows", "/sdcard/ui.xml", timeout=20)
    xml = adb("shell", "cat", "/sdcard/ui.xml", timeout=20)
    return f'text="{words}"' in xml


def pinch(at, start, end, steps=12):
    """Two fingers about [at], [start] pixels apart, moved to [end] apart, one above the other, then lifted:
    injected by the sharer's instrumentation, since the shell may not write to the touchscreen."""
    out = adb("shell", "am", "instrument", "-w", "-e", "cx", at[0], "-e", "cy", at[1], "-e", "from", start,
              "-e", "to", end, "-e", "steps", steps, "network.cardinal.sharer/.Pinch", timeout=60)
    print("pinch:", out.strip().replace("\n", " ")[:160], flush=True)
    return "pinched" in out


def text_size_kept():
    """The conversation text size as this phone keeps it (DataStore), or None before any is kept."""
    raw = subprocess.run(["adb", "-s", SERIAL, "exec-out", "run-as", PACKAGE, "cat",
                          "files/datastore/conversation.preferences_pb"], capture_output=True, timeout=20).stdout
    i = raw.find(b"text_size")
    if i < 0:
        return None
    import struct
    j = raw.find(b"\x15", i)
    return round(struct.unpack("<f", raw[j + 1:j + 5])[0], 2) if j > 0 else None


def phone_text_size(sam, them):
    """Conversation text size (design language §6): a pinch with two fingers on
    the messages grows what is read, live, keeping the message under the fingers
    where it was; it snaps to a stop, shows "Text size 130% · Reset", is kept
    per device, and leaves the top bar as it is. Reset, and the ⋮ menu's Text
    size…, change it without a pinch."""
    to_people()
    tap("Sam")
    until(lambda: says("Message Sam"), "the conversation", 10)
    # Enough to scroll, so that the message under the fingers can be kept there.
    for i in range(10):
        sam.ask({"cmd": "say", "who": them, "text": f"line {i + 1} of what came before"})
    for t in ("one more line to read", "and another, a little longer, to see it wrap at a larger size"):
        sam.cli("say", them, t)
    until(lambda: says("and another, a little longer"), "the messages", 20)
    keyboard_away()
    time.sleep(1)
    bubble = lambda words: next((n for n in screen() if words in n["desc"] or words in n["text"]), None)
    title = lambda: next((n for n in screen() if n["text"].startswith("Sam") and n["box"][1] < 400), None)
    before, bar = bubble("one more line to read"), title()
    print("before the pinch:", before and before["box"], bar and bar["box"], flush=True)
    adb("install", "-r", SHARER, timeout=120)
    if not before:
        return
    check("two fingers pinch on the messages", pinch(before["at"], 200, 300))
    nodes = screen()
    pill = [n for n in nodes if n["text"].startswith("Text size ")]
    check("a pinch shows the pill with the size, and Reset", bool(pill) and any(n["text"] == "Reset" for n in nodes))
    shot("android-text-size-1-pinched")
    after = next((n for n in nodes if "one more line to read" in n["desc"] or "one more line to read" in n["text"]), None)
    print("after the pinch:", after and after["box"], pill and pill[0]["text"], flush=True)
    grown = after and (after["box"][3] - after["box"][1]) > (before["box"][3] - before["box"][1]) * 1.15
    check("the pinch grows the messages", bool(grown))
    bar2 = title()
    check("and not the top bar", bar and bar2 and bar2["box"][3] - bar2["box"][1] == bar["box"][3] - bar["box"][1])
    if after:
        moved = abs(after["box"][1] - before["box"][1])
        print("the message under the fingers moved", moved, "px", flush=True)
        check("the message under the fingers stays about where it was", moved < 120)
    until_true(lambda: (text_size_kept() or 1) > 1.01, 5)
    kept = text_size_kept()
    print("kept on the phone:", kept, flush=True)
    check("the size snaps to a stop and is kept on the phone",
          kept in (1.15, 1.3, 1.6, 2.0) and pill and pill[0]["text"].startswith(f"Text size {round(kept * 100)}%"))
    # The pill shows for three seconds: Reset is tapped where it was, right after a small pinch.
    reset = next((n for n in nodes if n["text"] == "Reset"), None)
    # In the middle of the messages, so that both fingers land on them.
    middle = (540, 1100)
    if reset:
        pinch(middle, 300, 320)
        adb("shell", "input", "tap", *reset["at"])
    check("Reset goes back to 100%", until_true(lambda: text_size_kept() == 1.0, 5))
    pinch(middle, 520, 200)
    check("a pinch in makes it smaller", until_true(lambda: (text_size_kept() or 1) < 1, 5))
    tap_exact("More options")
    tap("Text size…")
    check("Text size… in the menu opens the size without a pinch, with Match the phone",
          until_true(lambda: says("Text size in conversations") and says("Match the phone (100%)"), 10))
    shot("android-text-size-2-sheet")
    tap("Match the phone (100%)")
    check("Match the phone sets it back to 100%", until_true(lambda: text_size_kept() == 1.0, 5))
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.5)
    # A call at large text. Where the call part runs it comes after it, so
    # that the call part's is the first call, which asks about sleep.
    call_at_large_text(sam, them)
    # The conversation opened again, at its end, as the steps after it expect.
    to_sam()


def call_at_large_text(sam, them):
    """The call page at the phone's largest text (200%), upright and on its
    side: every control stays, with its words on one line, and each is at
    least 48 dp; a call that cannot carry video keeps Camera, greyed."""
    per_dp = int(re.findall(r"\d+", adb("shell", "wm", "density"))[-1]) / 160
    want = ("Shared files", "Messages", "Mute", "Camera", "Speaker", "End call")

    def controls(part, tag):
        time.sleep(1.5)
        nodes = screen()
        def target(w):
            """The control that says `w`: the smallest button around its words, or the node itself."""
            n = next((n for n in nodes if w in (n["desc"], n["text"])), None)
            if n is None:
                return None
            a, b, c, d = n["box"]
            around = [m for m in nodes if "Button" in m["class"] and m["box"][0] <= a and m["box"][1] <= b
                      and m["box"][2] >= c and m["box"][3] >= d]
            return min(around, key=lambda m: (m["box"][2] - m["box"][0]) * (m["box"][3] - m["box"][1]), default=n)
        found = {w: target(w) for w in want}
        missing = [w for w, n in found.items() if n is None]
        small = [w for w, n in found.items() if n and min(n["box"][2] - n["box"][0], n["box"][3] - n["box"][1]) < 48 * per_dp - 1]
        print(f"  {part}:", {w: n and n["box"] for w, n in found.items()}, flush=True)
        shot(f"android-call-{tag}")
        check(f"{part}: every control stays, Camera too", not missing or print("  missing:", missing))
        check(f"{part}: each at least 48 dp", not small or print("  small:", small))
        # The round buttons carry their words under the circle: taller than the circle alone.
        round_ = [found[w] for w in ("Mute", "Speaker", "End call") if found[w]]
        check(f"{part}: the round buttons have their words under them",
              round_ and all(n["box"][3] - n["box"][1] > 76 * per_dp for n in round_))

    adb("shell", "settings", "put", "system", "font_scale", "2.0")
    try:
        sam.ask({"cmd": "call-start", "who": them})
        until(lambda: says("Answer"), "the call rings", 30)
        tap("Answer")
        until(lambda: says("End call"), "the call is live", 20)
        controls("at 200% text, upright", "200-upright")
        turn(True)
        controls("at 200% text, on its side", "200-side")
        adb("shell", "settings", "put", "system", "font_scale", "1.0")
        controls("on its side", "side")
    finally:
        turn(False)
        adb("shell", "settings", "put", "system", "font_scale", "1.0")
        time.sleep(1)
        if says("End call"):
            tap("End call")
        time.sleep(2)
        # The first call asks once about ringing while the phone sleeps: not now.
        if until_true(lambda: says(SLEEP_RING), 8):
            tap("Not now")


def phone_notify(sam, them, root):
    """New messages told of as any messaging app does, with the window
    closed: a sound and a banner on the Messages channel, one notification
    for each conversation, Reply and Mark as read on it, taken away once
    read anywhere; nothing for this person's own messages or the
    conversation on the screen; and a call not answered told of as missed."""
    conversations = phone_ask({"cmd": "conversations"})["conversations"]
    sam_c = next(c for c in conversations if c["name"] in ("Sam", "Samuel"))
    sam_id, called = sam_c["id"], sam_c["name"]
    of = lambda tag, kind=10: [n for n in notices() if n["tag"] == tag and n["id"] == kind]
    on_sam = lambda: of(sam_id)
    has = lambda tag, words: [n for n in of(tag) if words in n["body"]]
    sams = lambda: [m["text"] for m in sam.ask({"cmd": "messages", "who": them})["messages"]]
    unread = lambda: next(c["unread"] for c in phone_ask({"cmd": "conversations"})["conversations"]
                          if c["id"] == sam_id)
    shade = lambda: (adb("shell", "cmd", "statusbar", "expand-notifications"), time.sleep(1.5))
    shut = lambda: (adb("shell", "cmd", "statusbar", "collapse"), time.sleep(1))
    to_people()
    adb("shell", "settings", "put", "global", "heads_up_notifications_enabled", "1")
    time.sleep(3)
    try:
        notify_steps(sam, them, sam_id, called, of, on_sam, has, sams, unread, shade, shut)
        notify_wakes(sam, them, sam_id, has)
    finally:
        adb("shell", "settings", "put", "global", "heads_up_notifications_enabled", "0")
    # The group made here is left, so that what comes after finds what it did before.
    for g in phone_ask({"cmd": "groups"}).get("groups", []):
        if g["name"] == "Walk":
            phone_ask({"cmd": "group-leave", "group": g["group"]})
    to_people()


def notify_steps(sam, them, sam_id, called, of, on_sam, has, sams, unread, shade, shut):
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)

    # Written by this person, as by another of their devices: not told of.
    phone_ask({"cmd": "say", "who": sam_id, "text": "written on another device"})
    until(lambda: "written on another device" in sams(), "the person's own message at Sam's", 20)
    time.sleep(3)
    check("this person's own messages are not told of", not on_sam())

    sam.cli("say", them, "Are you coming tonight?")
    first = until(lambda: has(sam_id, "Are you coming tonight?"), "the notification", 30)[0]
    shot("notify-1-banner")
    # Over the home screen, with the shade closed: only a banner says it.
    try:
        until(lambda: over_all("Are you coming tonight?"), "the banner", 8)
        banner = True
    except TimeoutError:
        banner = False
    shot("notify-1b-banner")
    check("it shows as a banner over whatever is on the screen", banner)
    body = first["body"]
    print("the notification:", first["head"], flush=True)
    print("\n".join(l for l in body.splitlines()
                    if re.search(r"channel|mSound|importance|Alert|ertedMs|shortcut|Shortcut|vis=|"
                                 r"android\.(title|text|messages|conversationTitle|isGroup)|actions|"
                                 r"Conversation|interrupt|Interrupt", l))[:4000], flush=True)
    check("a message with the window closed is told of on the Messages channel, with its words",
          "channel=messages-alert" in body or "mId='messages-alert'" in body)
    sound = re.search(r"mSound=(\S+)", body)
    check("importance high, with the phone's own notification sound",
          first["importance"] == 4 and sound and "notification_sound" in sound.group(1))
    # The emulator has no sound card: what Android would play, and that it interrupts.
    # A notification posted again moments later (the app refreshing it) is
    # marked not interruptive, though its first post was: the banner seen
    # above says that one interrupted.
    check("and it sounds and interrupts, as a banner",
          re.search(r"mSound= content://settings/system/notification_sound", body)
          and ("mIsInterruptive=true" in body or banner))
    check("as an Android conversation, with its shortcut", f"shortcut={sam_id} found valid? true" in body)
    check("hidden on the lock screen as the phone's setting says", "vis=PRIVATE" in body)

    sam.cli("say", them, "Bring the map")
    until(lambda: has(sam_id, "Bring the map"), "the second message", 30)
    now = on_sam()
    check("a second message from Sam updates the same notification",
          len(now) == 1 and "Are you coming tonight?" in now[0]["body"])

    shade()
    shot("notify-2-shade")
    tap_anywhere("Reply")
    time.sleep(1)
    adb("shell", "input", "text", "'On%smy%sway'")
    time.sleep(0.8)
    shot("notify-3-replying")
    tap_anywhere("Send")
    until(lambda: "On my way" in sams(), "the reply at Sam's", 30)
    check("Reply on the notification reaches Sam", True)
    until(lambda: has(sam_id, "On my way"), "the reply in the notification", 15)
    check("and the notification shows the reply", "Bring the map" in on_sam()[0]["body"])
    time.sleep(1)
    shot("notify-4-replied")
    shut()

    made = sam.ask({"cmd": "group-create", "name": "Walk", "people": [them]})
    g = made["group"]
    until(lambda: any(o["group"] == g for o in phone_ask({"cmd": "groups"}).get("offers", [])), "the group offered", 30)
    join_group(phone_ask, g)
    sam.ask({"cmd": "say", "group": g, "text": "Meet at the gate"})
    group = until(lambda: has(GROUP_ID + g, "Meet at the gate"), "the group's notification", 30)[0]
    shot("notify-5-group-banner")
    check("a message in a group is told of as the group's conversation, by its name",
          "Walk" in group["body"] and re.search(r"isGroupConversation=Boolean \(true\)", group["body"]))
    check("and Sam's own notification stays apart", len(on_sam()) == 1)
    shade()
    shot("notify-6-shade-both")
    # The newest is on top, with its buttons.
    tap_anywhere("Mark as read")
    until(lambda: not of(GROUP_ID + g), "the group's taken away", 15)
    grp = next(x for x in phone_ask({"cmd": "groups"})["groups"] if x["group"] == g)
    check("Mark as read on a notification marks the conversation read and takes it away", grp["unread"] == 0)
    check("and leaves Sam's", len(on_sam()) == 1)
    shut()

    # Read elsewhere: as another of the person's devices moves the marker.
    phone_ask({"cmd": "mark-read", "who": sam_id})
    until(lambda: not on_sam(), "Sam's taken away", 15)
    check("read anywhere, the notification goes", unread() == 0)

    sam.cli("say", them, "One more thing")
    until(lambda: has(sam_id, "One more thing"), "a new notification", 30)
    shade()
    tap_anywhere("One more thing")
    until(lambda: says(f"Message {called}"), "the conversation opened", 20)
    check("tapping the notification opens the conversation", True)
    until(lambda: not on_sam(), "read on the phone", 15)
    check("and, read on the phone, the notification goes", unread() == 0)
    shot("notify-7-opened")

    sam.cli("say", them, "Seen it?")
    until(lambda: says("Seen it?"), "the message on the screen", 30)
    time.sleep(4)
    check("the conversation on the screen is not told of", not on_sam())

    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    sam.ask({"cmd": "call-start", "who": them})
    until(lambda: (phone_ask({"cmd": "call"}).get("call") or {}).get("state") == "ringing", "the phone rings", 20)
    time.sleep(2)
    sam.ask({"cmd": "call-end"})
    missed = until(lambda: of(sam_id, 11), "the missed call", 20)[0]
    check("a call not answered is told of as missed, on the Messages channel",
          f"Missed call from {called}" in missed["body"]
          and ("channel=messages-alert" in missed["body"] or "mId='messages-alert'" in missed["body"]))
    shade()
    shot("notify-8-missed")
    tap_anywhere("Call back")
    until(lambda: (sam.ask({"cmd": "call"})["call"] or {}).get("state") == "ringing", "Sam rung back", 20)
    check("Call back on it calls back", True)
    sam.ask({"cmd": "call-end"})
    until(lambda: not of(sam_id, 11), "the missed call taken away", 15)
    check("and the missed call goes once the conversation is open", says(f"Message {called}"))


def notify_wakes(sam, them, sam_id, has):
    """A message with the screen off turns it on; with Quiet message
    notifications on in Settings, it is told of on the quiet channel, low
    importance, and the screen stays off. Then the switch off again."""
    def unread():
        c = next(c for c in phone_ask({"cmd": "conversations"})["conversations"] if c["id"] == sam_id)
        return c["unread"]

    def asleep_then(text, what):
        adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
        until(lambda: not awake(), "the screen goes off", 10)
        sam.cli("say", them, text)
        told = until_true(lambda: has(sam_id, text), 30)
        if not told:
            print("not told: unread", unread(), "resumed:",
                  [l.strip() for l in adb("shell", "dumpsys", "activity", "activities").splitlines()
                   if "ResumedActivity" in l][:3],
                  "at sam:", [(m["text"], m.get("state")) for m in sam.ask({"cmd": "messages", "who": them})["messages"]
                              if m["text"] == text], flush=True)
        check(what, told)
        return told

    def at_sam(text):
        return [m.get("state") for m in sam.ask({"cmd": "messages", "who": them})["messages"] if m["text"] == text]

    adb("shell", "locksettings", "set-disabled", "false")
    try:
        # As a person leaves it: the conversation open, the screen turned off.
        # The window may stay resumed a while, or for good where no lock
        # screen comes: nobody sees the message all the same.
        if asleep_then("Still there?", "with the conversation left open and the screen off, a message is told of"):
            check("and turns the screen on", until_true(awake, 10))
            # Lit for the notification, with nobody there: still unread.
            time.sleep(3)
            left, states = unread(), at_sam("Still there?")
            print("left open, screen off: unread", left, "at sam:", states, flush=True)
            check("and it stays unread, and Sam is not told it was read", left > 0 and "read" not in states)
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "wm", "dismiss-keyguard")
        time.sleep(1)
        phone_ask({"cmd": "mark-read", "who": sam_id})
        adb("shell", "input", "keyevent", "KEYCODE_HOME")
        time.sleep(1)
        if asleep_then("Are you awake?", "from the home screen, with the screen off, a message is told of"):
            check("a message with the screen off turns the screen on", until_true(awake, 10))
        shot("notify-9-woken")
    finally:
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "wm", "dismiss-keyguard")
        adb("shell", "locksettings", "set-disabled", "true")
        time.sleep(1)
    phone_ask({"cmd": "mark-read", "who": sam_id})
    to_settings("Notifications and calls")
    seek_tap(QUIET_MESSAGES)
    shot("notify-10-quiet-switch")
    quiet = lambda: "name=\"quiet\" value=\"true\"" in adb(
        "exec-out", "run-as", PACKAGE, "cat", "shared_prefs/notices.xml")
    until(quiet, "the switch kept", 10)
    check("Settings has Quiet message notifications, and turns it on", True)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    adb("shell", "input", "keyevent", "KEYCODE_SLEEP")
    until(lambda: not awake(), "the screen goes off", 10)
    try:
        sam.cli("say", them, "No hurry")
        n = until(lambda: has(sam_id, "No hurry"), "the quiet notification", 30)[0]
        check("quiet, a message is told of on the quiet channel, low importance",
              ("channel=messages-quiet" in n["body"] or "mId='messages-quiet'" in n["body"]) and n["importance"] == 2)
        check("and the screen stays off", not until_true(awake, 6))
    finally:
        adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
        adb("shell", "wm", "dismiss-keyguard")
        time.sleep(1)
    phone_ask({"cmd": "mark-read", "who": sam_id})
    to_settings("Notifications and calls")
    seek_tap(QUIET_MESSAGES)
    until(lambda: not quiet(), "the switch off", 10)
    check("and off again", True)


def phone_hosting(sam, them, root):
    """Hosting a trusted contact by capability (D87), with the phone as
    Grandma. Unplugged, the phone cannot host, and Details says why; plugged
    in, behind the emulator's NAT, it lists itself as reached only through
    its own sessions, giving introductions and relay, with what it sees, and
    offers Sam that; Sam accepts, Settings lists the device serving, and the
    phone ends it. Then Sam's device, plugged in but no host, offers the
    phone the same: About Sam shows the offer with what Sam's devices see,
    no mailbox, and Accept, then End. Then Sam's device, reachable from
    outside, offers a mailbox too: Ben, who knows the phone and not Sam,
    writes while the phone is off; the envelope waits at Sam's device and is
    collected when the phone is back. The phone ends it.

    Each offer is a card in the conversation too, at the offer, with a
    notification: the phone's own reads You offered to keep Sam's mail,
    then Sam accepted; Sam's first is declined from the card, and the next
    accepted in About as before; the one with a mailbox is accepted from
    the card, which then reads Sam keeps your mail. A second device of the
    phone's person, on this computer, is told each answer by the phone."""
    ben = Person(root, "Ben")
    second = Person(root, "Grandma2")

    def live(ask, mine):
        return [h for h in ask({"cmd": "hosting"}).get("hosting", [])
                if bool(h.get("mine")) == mine and not h.get("ended")]

    def about_sam():
        to_chat()
        connection("Sam")

    def offered_by_sam(sees, part):
        """Sam's offer as the phone shows it in Connection, where it is not answered: it is on its card."""
        said = sam.cli("hosting", "offer", them)
        print("sam:", said.strip(), flush=True)
        offer = until(lambda: live(phone_ask, False), "the phone hears of the offer", 40)[0]
        print("the offer at the phone:", offer, flush=True)
        check(f"{part}: the phone's service says what Sam's devices would see", offer.get("sees") == sees)
        until(lambda: seek("Sam offers to host you", 8), "the offer in Connection", 30)
        check(f"{part}: Connection shows the offer, with what Sam's devices would see, in full",
              seek(sees, 10))
        check(f"{part}: and no Accept there: it is answered on its card",
              seek("Answer it on its card in your conversation.", 10) and not says("Accept"))
        return offer

    def to_chat():
        to_people()
        tap("Sam")
        until(lambda: says("Message Sam"), "the conversation", 10)

    def offer_told():
        """Whether the phone tells of Sam's offer in a notification."""
        return any("Sam offers to keep your messages" in n["body"] for n in notices())

    def sams_offer_on_card(part):
        """Sam offers with the phone on the list of people: told of, then a
        card in the conversation with Accept, Decline and More info, which
        says what Sam's devices would see."""
        to_people()
        said = sam.cli("hosting", "offer", them)
        print("sam:", said.strip(), flush=True)
        offer = until(lambda: live(phone_ask, False), "the phone hears of the offer", 40)[0]
        check(f"{part}: the phone tells of the offer in a notification", until_true(offer_told, 30))
        time.sleep(1)
        check(f"{part}: Chats shows it only as the conversation's newest line, with nothing to answer there",
              until_true(lambda: says("Sam offers to keep your messages while you're offline."), 15)
              and not says("Accept") and not says("Decline"))
        to_chat()
        line = "Sam offers to keep your messages while you're offline."
        check(f"{part}: the conversation shows the offer as a card", until_true(lambda: says(line), 20))
        check(f"{part}: with Accept, Decline and More info, the first two named for Sam",
              says("Accept Sam's offer") and says("Decline Sam's offer") and says("More info"))
        live_cards = [n for n in screen() if "Accept Sam's offer" in n["desc"]]
        print("  live cards:", [(n["text"], n["desc"], n["box"]) for n in live_cards], flush=True)
        check(f"{part}: only the newest offer is live: one card with buttons", len({n["box"] for n in live_cards}) == 1)
        check(f"{part}: opening the conversation takes the notification away", until_true(lambda: not offer_told(), 15))
        tap_exact("More info")
        check(f"{part}: More info says what it is in a sentence, and names Sam's device",
              until_true(lambda: says("Sam offers to keep your messages"), 10)
              and says("pass them on when it is back") and says("devices that keep them"))
        check(f"{part}: with no actions of its own", not says("Accept") and not says("Decline"))
        tap_exact("What Sam can see")
        check(f"{part}: What Sam can see says what Sam's devices would see",
              until_true(lambda: says(offer.get("sees", "?")[:60]), 10))
        shot(f"hosting-card-{part.split()[0]}-more")
        # Close is below what was opened: Back closes the sheet as well.
        adb("shell", "input", "keyevent", "4")
        until(lambda: says(line), "the card again", 10)
        return offer

    def second_sees(accepted):
        """Whether the phone's other device has Sam's hosting as answered."""
        # `hosting` lists ended offers too: only one that stands counts.
        theirs = [h for h in second.ask({"cmd": "hosting"}).get("hosting", []) if not h.get("mine") and not h.get("ended")]
        return (any(h.get("accepted") for h in theirs)) if accepted else not theirs

    def ends_from_about(line, part):
        seek(line)
        seek_tap("End hosting", exact=True)
        until(lambda: not live(sam.ask, True) and not live(sam.ask, False), "sam's hosting ended", 30)
        check(f"{part}: End hosting in Connection ends it at Sam's", True)
        check(f"{part}: and Connection no longer says it", until_true(lambda: not says(line), 15))

    try:
        # A second device of the phone's person, here: the phone types its
        # code and reaches the port it is shown on through the emulator's
        # 10.0.2.2, and, for its sessions after, reaches it through its port
        # put back on the phone's own loopback, where this device says it
        # listens.
        adb("reverse", f"tcp:{second.port}", f"tcp:{second.port}")
        shown = second.ask({"cmd": "pair-show", "device": "grandma-desktop"})
        # The code is shown on a port of its own, for the pairing alone.
        showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
        typed = {}
        import threading
        t = threading.Thread(target=lambda: typed.update(
            phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)))
        t.start()
        t.join(150)
        phone_id = phone_ask({"cmd": "status"}).get("identity")
        paired = until_true(lambda: second.ask({"cmd": "status"}).get("identity") == phone_id, 60)
        check("a second device of the phone's person, on this computer, pairs", paired or print("  typed:", typed))
        paired_at = time.monotonic()
        print(f"paired at {time.strftime('%H:%M:%S')}; the phone dials:", phone_dials(), flush=True)
        # Unplugged, so that the phone alone is the device of Grandma's that can host.
        second.ask({"cmd": "conditions", "plugged_in": False, "metered": False})

        ben.cli("init", "--yes", "--name", "Ben")
        code = ben.ask({"cmd": "invite", "address": f"10.0.2.2:{ben.port}", "name": "Ben"})["code"]
        phone_ask({"cmd": "accept", "code": code, "name": "Ben"})
        until(lambda: ben.ask({"cmd": "conversations"})["conversations"], "ben knows the phone", 40)
        grandma = ben.ask({"cmd": "conversations"})["conversations"][0]["name"]
        ben_id = next(c for c in phone_ask({"cmd": "conversations"})["conversations"] if c["name"] == "Ben")["id"]

        # Unplugged, the phone can host nobody: Offer to keep Sam's messages… is greyed, saying why.
        phone_conditions(False)
        mine = phone_ask({"cmd": "hosting"})
        print("the phone's hosting, unplugged:", mine, flush=True)
        check("unplugged, the phone has no device that can host, and says why",
              not mine.get("devices") and mine.get("why_not"))
        to_chat()
        details("Sam")
        seek("Offer to keep Sam's messages…")
        check("where no device of the phone's can keep messages, Details greys Offer to keep Sam's messages… and says why",
              until_true(lambda: says("None of your devices can do this now"), 15))
        shot("hosting-1-cannot")
        seek_tap("Connection", exact=True)
        until(lambda: says("How your devices reach them"), "the connection", 10)
        check("Connection has no button of its own to offer, and gives the service's reason",
              seek(mine["why_not"], 15) and not says("Host Sam"))

        # Plugged in, the phone hosts as it can behind the emulator's NAT.
        phone_conditions(True)
        dev = until(lambda: phone_ask({"cmd": "hosting"}).get("devices"), "the phone can host", 30)[0]
        print("the phone as a host:", dev, flush=True)
        check("plugged in behind a NAT, the phone can host: introductions and relay, no mailbox",
              dev.get("outside") is False and dev.get("services") == ["rendezvous", "relay"]
              and dev.get("sees") == DEVICE_SEES_NO_MAILBOX)
        # Greyed until Details asks again; opened, Connection's list can run
        # below the screen, so it is sought, not looked for.
        opened = False
        for _ in range(6):
            to_chat()
            details("Sam")
            seek_tap("Offer to keep Sam's messages…", exact=True)
            if seek("Sam's trusted contacts will learn where these devices are.", 20):
                opened = True
                break
        check("Offer to keep Sam's messages… in Details opens the devices to offer, once a device can", opened)
        check("the one way to offer: Connection has no Host Sam", not says("Host Sam"))
        listed = (seek(dev["name"], 10) and seek("Only through its own sessions", 10)
                  and seek("Gives: introductions, relay", 10) and seek(DEVICE_SEES_NO_MAILBOX, 10))
        check("the offer lists the phone: reached only through its own sessions, what it gives and sees",
              listed)
        shot("hosting-2-choose")
        seek_tap("Offer", exact=True)
        offer = until(lambda: live(sam.ask, False), "sam hears of the phone's offer", 40)[0]
        check("the phone's offer reaches Sam, on the phone, with no mailbox",
              offer.get("sees") == SEES_NO_MAILBOX or print("  sam has:", offer))
        check("Connection says the offer stands, on the phone",
              until_true(lambda: seek(f"You offered to host Sam on {dev['name']}", 8), 30))
        check("with what host-offer said the phone would see", seek(SEES_NO_MAILBOX, 10))
        shot("hosting-3-offered")
        to_chat()
        check("the conversation shows the phone's offer, waiting",
              until_true(lambda: says("You offered to keep Sam's messages · Waiting"), 20))
        sam.cli("hosting", "accept", them)
        until(lambda: any(h.get("accepted") for h in live(phone_ask, True)), "the phone hosts Sam", 40)
        check("Sam accepts: the line says so, with its time", until_true(lambda: says("Sam accepted · "), 30))
        shot("hosting-3b-card-accepted")
        about_sam()
        check("Sam accepts: the phone hosts Sam", until_true(lambda: seek(f"You host Sam on {dev['name']}", 8), 30))
        to_settings("Helping others")
        check("Settings › Helping others lists whom the phone keeps messages for, with the device serving",
              seek("You keep Sam's messages", 20) and seek(dev["name"], 10) and not says("Accept"))
        shot("hosting-4-settings-host")
        about_sam()
        ends_from_about("You host Sam", "the phone as host")
        phone_conditions(False)

        # Sam's device, plugged in and no host: it offers what it can.
        sam.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
        # Declined from its card.
        sams_offer_on_card("declined from the card")
        shot("hosting-card-1-offer")
        check("the phone's other device has the offer too",
              until_true(lambda: any(not h.get("mine") and not h.get("ended")
                                     for h in second.ask({"cmd": "hosting"}).get("hosting", [])), 40))
        tap("Decline Sam's offer")
        until(lambda: not live(sam.ask, True), "sam's offer declined", 30)
        check("Decline on the card declines it at Sam's", True)
        check("and the card becomes a line with its time, and no buttons",
              until_true(lambda: says("You declined Sam's offer · "), 20) and not says("More info"))
        shot("hosting-card-2-declined")
        check("the phone's other device has no hosting by Sam, doing nothing",
              until_true(lambda: second_sees(False), 30))
        about_sam()
        offered_by_sam(SEES_NO_MAILBOX, "a host behind a NAT")
        shot("hosting-5-offer-no-mailbox")
        to_chat()
        tap("Accept Sam's offer")
        until(lambda: any(h.get("accepted") for h in live(sam.ask, True)), "sam hosts the phone", 30)
        check("a host behind a NAT: the card becomes a line, Sam keeps your messages",
              until_true(lambda: says("✓ Sam keeps your messages"), 20))
        about_sam()
        check("and Connection says Sam hosts you, the device reached only through its sessions",
              until_true(lambda: seek("Sam hosts you", 8), 30) and seek("Only through its own sessions", 10))
        shot("hosting-6-hosted-no-mailbox")
        ends_from_about("Sam hosts you", "a host behind a NAT")

        # Sam's device reachable, by Ben on this computer's loopback and by the
        # phone on its own, put back here: at 10.0.2.2 Ben's service would
        # dial an address of this computer's network. A mailbox too.
        adb("reverse", f"tcp:{sam.port}", f"tcp:{sam.port}")
        sam.cli("host", "--address", f"127.0.0.1:{sam.port}")
        sams_offer_on_card("accepted from the card")
        shot("hosting-card-3-offer")
        tap("Accept Sam's offer")
        until(lambda: any(h.get("accepted") for h in live(sam.ask, True)), "sam hosts the phone", 30)
        check("Accept on the card: Sam hosts the phone", True)
        check("and the card becomes a line, Sam keeps your messages, with its time and no buttons",
              until_true(lambda: says("✓ Sam keeps your messages · "), 20)
              and not says("Accept") and not says("Decline"))
        shot("hosting-card-4-accepted")
        check("the phone's other device sees it accepted, doing nothing", until_true(lambda: second_sees(True), 40)
              or print("  the other device has:", second.ask({"cmd": "hosting"})))
        # Off, so that Ben's message cannot reach the person on it, and waits at Sam's.
        second.stop()
        about_sam()
        check("Connection shows it, with what Sam's devices see", seek(SEES, 10))
        shown = until_true(lambda: seek("Sam hosts you", 8), 30)
        if not shown:
            print("the phone's hosting now:", phone_ask({"cmd": "hosting"}), flush=True)
            print(adb("logcat", "-d", "-s", "Cardinal:I", timeout=20)[-1500:], flush=True)
        check("and Connection says so, with End hosting", shown and seek("End hosting", 10))
        check("with Sam's device reachable from outside, giving a mailbox",
              seek("Reachable from outside", 10) and seek("Gives: mailbox, introductions, relay", 10))
        shot("hosting-8-hosted")
        # The phone names Sam's device to Ben as where it can be found.
        named = lambda: any(r.get("host") for r in
                            ben.ask({"cmd": "contact-status", "who": grandma}).get("their_reach", []))
        until(named, "ben hears of the phone's host", 90)
        check("the phone names Sam's device to its other contacts", True)

        # The phone off: Ben's message waits at Sam's device.
        adb("shell", "am", "force-stop", PACKAGE)
        time.sleep(3)
        ben.cli("say", grandma, "while you were away")
        waiting = lambda: sum(h.get("waiting") or 0 for h in live(sam.ask, True))
        until(lambda: waiting() >= 1, "the envelope waits at sam's device", 90)
        check("with the phone off, a message to it waits at its host", True)

        # Back on: it collects what waited.
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        got = lambda: [m["text"] for m in phone_ask({"cmd": "messages", "who": ben_id}).get("messages", [])]
        until(lambda: "while you were away" in got(), "the phone collects it", 90)
        check("back on, the phone collects the envelope", True)
        # The service says it is taking them in before it does: waited for, not read once.
        log = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log", timeout=30)
        taking = until_true(lambda: "taking in envelopes left with" in log(), 60)
        print("collected:", [l for l in log().splitlines() if "envelopes left with" in l][-3:], flush=True)
        check("from its host's mailbox", taking or until_true(lambda: waiting() == 0, 30))

        # Settings lists it; End from About Sam ends it on both sides.
        to_settings("Helping others")
        check("Settings › Helping others lists who keeps the phone's messages", seek("Sam keeps your messages", 20))
        shot("hosting-9-settings")
        about_sam()
        ends_from_about("Sam hosts you", "a reachable host")
        shot("hosting-10-ended")
        to_chat()
        check("the conversation keeps each offer as a line with its time, the last saying it ended",
              until_true(lambda: seek("You stopped Sam keeping your messages · ", 10), 20)
              and seek("You declined Sam's offer · ", 10))
        check("and none is live: no card has buttons", not says("Accept") and not says("Decline"))
        shot("hosting-11-cards")
        # Every device of both places them the same: after the message the service names.
        placed = [h.get("after") for h in phone_ask({"cmd": "hosting"}).get("hosting", [])]
        check("hosting gives each offer's place and times", all(h.get("offered_at") for h in phone_ask({"cmd": "hosting"}).get("hosting", []))
              and len(placed) >= 4)
    finally:
        adb("reverse", "--remove", f"tcp:{second.port}")
        adb("reverse", "--remove", f"tcp:{sam.port}")
        second.stop()
        ben.stop()


def group_of(ask, name):
    """The group of that name as a service lists it, or an empty one."""
    return next((g for g in ask({"cmd": "groups"}).get("groups", []) if g["name"] == name), {})


def texts_in(ask, group):
    return [(m.get("from"), m["text"]) for m in ask({"cmd": "messages", "group": group}).get("messages", [])]


def role_in(ask, group, name):
    members = ask({"cmd": "group-members", "group": group}).get("members", [])
    return next((m["role"] for m in members if m["name"] == name), None)


def phone_succession(sam, them, root):
    """Groups that move on, with the phone as one member and Sam and Bo on
    this computer. Sam, Choir's owner, takes Bo out: the phone follows by
    itself, says quietly who moved it on and what that changed until OK, shows
    Bo taken out in About the group, and goes on talking with Sam. Sam lowers
    the phone to a reader: it follows, and shows in place of the field that it
    can read and not write. Sam takes the phone out: its Choir has ended,
    saying why, kept to read. Then the phone's own group, Band: Take out of
    the group… and Change role… by taps, each asked first; Sam and Bo follow
    and are told."""
    bo, _ = fresh(root, "Bo")
    try:
        meet(sam, bo)
        sam_on_phone = next(c["name"] for c in phone_ask({"cmd": "contacts"})["contacts"]
                            if c["name"].lower().startswith("sam"))
        first = sam.ask({"cmd": "group-create", "name": "Choir", "people": [them, "Bo"]})["group"]
        until(lambda: any(o["group"] == first for o in bo.ask({"cmd": "groups"})["offers"]), "bo is offered Choir", 40)
        join_group(bo.ask, first)
        until(lambda: any(o["group"] == first for o in phone_ask({"cmd": "groups"}).get("offers", [])),
              "the phone is offered Choir", 40)
        join_group(phone_ask, first)
        bo.ask({"cmd": "say", "group": first, "text": "bo was here"})
        until(lambda: ("Bo", "bo was here") in texts_in(phone_ask, first), "the phone has bo's message", 40)
        to_people()
        tap_exact("Choir")
        until(lambda: says("Message Choir"), "Choir on the phone", 15)
        type_in("Message Choir", "phone was here")
        tap("Send")
        keyboard_away()
        until(lambda: any(t == "phone was here" for _, t in texts_in(sam.ask, first)),
              "sam has the phone's message", 40)
        shot("succession-1-choir")

        # Sam takes Bo out: the group moves on, and the phone follows.
        out = sam.ask({"cmd": "group-remove", "group": first, "who": "Bo"})
        check("the owner takes Bo out of Choir", out.get("ok") is not False and out.get("was") == first)
        second = out["group"]
        until(lambda: group_of(phone_ask, "Choir").get("group") == second, "the phone follows", 60)
        g = group_of(phone_ask, "Choir")
        check("the phone's Choir moved on by itself, saying what it took the place of, and who moved it",
              g.get("was") == first and (g.get("moved") or {}).get("by") == sam_on_phone
              and (g.get("moved") or {}).get("taken_out") == ["Bo"] or print("  phone:", g))
        line = f"{sam_on_phone} moved Choir on: Bo was taken out of it. It carries on here with what it had."
        seen = until_true(lambda: says(line), 20)
        check("the conversation on show follows it, and says quietly who moved it on and what changed",
              seen and says("Message Choir"))
        shot("succession-2-moved-on")
        carried = texts_in(phone_ask, second)
        check("what was said before carries on in it", ("Bo", "bo was here") in carried
              and ("You", "phone was here") in carried or print("  phone has:", carried))
        type_in("Message Choir", "still here")
        tap("Send")
        keyboard_away()
        until(lambda: any(t == "still here" for _, t in texts_in(sam.ask, second)), "sam hears the phone", 40)
        sam.ask({"cmd": "say", "group": second, "text": "me too"})
        until(lambda: says("me too"), "the phone hears sam", 40)
        check("the phone and Sam go on talking in it", True)
        check("Bo does not have what was said after",
              not any(t == "still here" for _, t in texts_in(bo.ask, first)))
        check("Bo's Choir has ended, saying why",
              until_true(lambda: "left out" in (group_of(bo.ask, "Choir").get("ended") or ""), 40))
        details_button("Choir")
        until(lambda: says("Members"), "Details of Choir", 15)
        check("About the group shows Bo taken out", until_true(lambda: says("Taken out of the group: Bo"), 15))
        check("and the phone, a member, has nothing to do about the others",
              not says("What to do about"))
        shot("succession-3-taken-out")
        adb("shell", "input", "keyevent", "4")
        until(lambda: says("Message Choir"), "back in Choir", 15)
        tap_exact("OK")
        check("OK clears how it moved, on the service (group-moved-seen) and on the page",
              until_true(lambda: group_of(phone_ask, "Choir").get("moved") is None, 20)
              and until_true(lambda: not says(line), 15))

        # Sam lowers the phone to a reader: the group moves on again.
        low = sam.ask({"cmd": "group-role", "group": second, "who": them, "role": "reader"})
        check("the owner lowers the phone to a reader", low.get("ok") is not False and low.get("was") == second)
        third = low["group"]
        until(lambda: group_of(phone_ask, "Choir").get("group") == third, "the phone follows again", 60)
        check("the phone is a reader in it", role_in(phone_ask, third, "You") == "reader")
        reader = until_true(lambda: says("You can read Choir, and not write in it."), 20)
        check("in place of the field, the phone says it can read Choir and not write in it",
              reader and not says("Message Choir"))
        check("and says quietly what moved it on",
              until_true(lambda: says(f"{sam_on_phone} moved Choir on: you are now a reader."), 10))
        shot("succession-4-reader")
        no = phone_ask({"cmd": "say", "group": third, "text": "can I?"})
        check("the service refuses a reader's message", no.get("ok") is False or print("  said:", no))
        sam.ask({"cmd": "say", "group": third, "text": "read this"})
        check("a reader still reads", until_true(lambda: says("read this"), 40))

        # Sam takes the phone out: its Choir has ended there.
        gone = sam.ask({"cmd": "group-remove", "group": third, "who": them})
        check("the owner takes the phone out", gone.get("ok") is not False)
        ended = until_true(lambda: group_of(phone_ask, "Choir").get("ended"), 60)
        g = group_of(phone_ask, "Choir")
        check("the phone's Choir has ended, kept under the id it had", ended and g.get("group") == third
              or print("  phone:", g))
        check("the page says it ended and why, kept to read",
              until_true(lambda: says("Choir has ended: ") and says("Nothing new can be written here."), 20))
        check("with nothing to write in, and no call",
              not says("Message Choir") and not says("You can read Choir") and not says("Call everyone")
              and says("read this"))
        shot("succession-5-ended")
        check("the service refuses a message there", phone_ask({"cmd": "say", "group": third, "text": "hi?"})
              .get("ok") is False)
        to_people()
        check("the list says it ended", until_true(lambda: says("Ended · "), 10))

        phone_owns(sam, bo, sam_on_phone)
    finally:
        bo.stop()


def phone_owns(sam, bo, sam_on_phone):
    """The phone's own group: Take out of the group… and Change role… by
    taps, each asked first, saying what it does; Sam's and Bo's devices are
    told, and the page follows the group to its new id."""
    bo_on_phone, phone_on_bo = meet_phone(bo)
    made = phone_ask({"cmd": "group-create", "name": "Band", "people": [sam_on_phone, bo_on_phone]}, wait=5)
    band = made.get("group")
    check("the phone makes Band with Sam and Bo", band or print("  made:", made))
    for p in (sam, bo):
        until(lambda: any(o["group"] == band for o in p.ask({"cmd": "groups"})["offers"]),
              f"{p.name} is offered Band", 40)
        join_group(p.ask, band)
    until(lambda: group_of(phone_ask, "Band").get("members") == 3, "both are in Band", 40)
    to_people()
    tap_exact("Band")
    until(lambda: says("Message Band"), "Band on the phone", 15)
    details_button("Band")
    until(lambda: says("Members"), "Details of Band", 15)
    until(lambda: says(f"What to do about {bo_on_phone}"), "the members, with what may be done", 20)
    shot("succession-6-members")
    tap(f"What to do about {bo_on_phone}")
    until(lambda: says("Take out of the group…"), "the menu", 10)
    check("beside a member, the owner may change their role or take them out",
          says("Change role…") and says("Take out of the group…"))
    shot("succession-7-menu")
    tap("Take out of the group…")
    until(lambda: says(f"Take {bo_on_phone} out of Band?"), "the dialog", 10)
    check("taking someone out asks first, saying what it does",
          says(f"Band carries on without {bo_on_phone}, for everyone else."))
    shot("succession-8-take-out")
    check("nothing changes before it is answered", group_of(phone_ask, "Band").get("group") == band)
    tap_exact("Take out")
    moved = until_true(lambda: group_of(phone_ask, "Band").get("group") not in (None, band), 40)
    g = group_of(phone_ask, "Band")
    check("Take out moves Band on without Bo", moved and g.get("was") == band and g.get("members") == 2
          or print("  phone:", g))
    second = g.get("group")
    check("the page says Bo is out, and stays on About Band",
          until_true(lambda: says(f"{bo_on_phone} is out of Band. It carries on without them."), 10)
          and says("Details") and says("Band"))
    check("About Band, followed to its new id, shows Bo taken out",
          until_true(lambda: says(f"Taken out of the group: {bo_on_phone}"), 20))
    check("the phone, its owner, is not told it moved it", not says("moved Band on"))
    check("Sam's device follows", until_true(lambda: group_of(sam.ask, "Band").get("group") == second, 60))
    check("Bo's Band has ended", until_true(lambda: group_of(bo.ask, "Band").get("ended"), 60))
    shot("succession-9-band-moved")
    until(lambda: says(f"What to do about {sam_on_phone}"), "Sam's menu", 20)
    tap(f"What to do about {sam_on_phone}")
    check("the same menu beside Sam has Change role…",
          until_true(lambda: says("Change role…"), 10))
    tap("Change role…")
    until(lambda: says(f"What may {sam_on_phone} do in Band?"), "the roles", 10)
    check("the roles are offered, with what a lower one does",
          says("Reader: Can read, and cannot write") and says("A lower role moves the group on"))
    shot("succession-10-role")
    tap("Reader: Can read, and cannot write")
    tap_exact("Change")
    third = until_true(lambda: group_of(phone_ask, "Band").get("group") not in (None, second), 40)
    third = group_of(phone_ask, "Band").get("group")
    check("a lower role moves Band on again", third != second and role_in(phone_ask, third, sam_on_phone) == "reader")
    check("the page says so", until_true(lambda: says(f"{sam_on_phone} is now a reader in Band."), 10))
    check("Sam's device follows, and sees himself a reader",
          until_true(lambda: group_of(sam.ask, "Band").get("group") == third
                     and role_in(sam.ask, third, "You") == "reader", 60))
    check("About Band shows Sam a reader", until_true(lambda: says(f"{sam_on_phone} · Reader"), 20))
    shot("succession-11-reader")
    no = sam.ask({"cmd": "say", "group": third, "text": "may I?"})
    check("Sam, a reader, is refused", no.get("ok") is False)


# ---- The simplified specification (node simplify, interface 4) ----

OLD_SOFTWARE = "Runs an older version, which cannot sync with this one: update it"


def calendar_on_phone():
    """Whether the app was built with the calendar program among its own
    libraries, twice (`libcalendar_a.so`, `libcalendar_b.so`: two programs,
    since a device names a program by the file it runs), as the drive's
    build puts them in `jniLibs`. The service names a program by its
    process's file, which on Android it can read only of the app's own
    processes: one started through `run-as` is refused. So the app runs it
    (TestPrograms.kt, in a debuggable build), against `files/s-apps`."""
    listed = adb("exec-out", "run-as", PACKAGE, "ls", "files")
    print("the app's folder:", listed.split(), flush=True)
    return "s-apps" in listed.split()


def calendar(program, *args):
    """Asks the app to run the calendar `program` (cal-a or cal-b): it waits
    on the person's answer, and `finished` gives what it said."""
    lib = "libcalendar_" + program.removeprefix("cal-") + ".so"
    lines = [lib, *args]
    adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/test-program.out")
    said = " ".join(shlex.quote(x) for x in lines)
    adb("exec-out", f"run-as {PACKAGE} sh -c \"printf '%s\\n' {said} > files/test-program.tmp && "
        f"mv files/test-program.tmp files/test-program\"")
    return lib


def finished(lib, secs=90):
    """What a calendar program said, once it ended, and whether it ended well."""
    def said():
        out = adb("exec-out", "run-as", PACKAGE, "cat", "files/test-program.out")
        return out if re.search(r"^exit \d+$", out, re.M) else None
    try:
        out = until(said, f"{lib} to finish", secs)
    except TimeoutError:
        out = adb("exec-out", "run-as", PACKAGE, "cat", "files/test-program.out") + "\n(still running)"
    print("the calendar said:", out.strip()[-400:], flush=True)
    return out, "exit 0" in out


CHOOSE_WHICH = "Choose which…"


def asks_once(name):
    """The one question for a program (D366), over the window, by the name it gives itself."""
    return says(f"Allow {name}?")


def app_question():
    """The question the service has waiting."""
    return (phone_ask({"cmd": "app-questions"}).get("questions") or [{}])[0]


def to_program(name, nth=0):
    """Settings › Applications, and the page of the program on the row that is the `nth` to say `name`."""
    to_settings("Applications")
    until(lambda: len([n for n in screen() if n["text"] == name]) > nth, f"the program {name}", 30)
    at = sorted((n for n in screen() if n["text"] == name), key=lambda n: n["at"][1])[nth]
    adb("shell", "input", "tap", *at["at"])
    until(lambda: says("Details"), f"{name}'s page", 10)
    time.sleep(0.5)


def to_kind(kind):
    """Settings › Applications, and the person's things of one kind: under the programs, one of which may be called so too."""
    to_settings("Applications")
    until(lambda: seek("Recently deleted", 8, exact=True), "Settings › Applications", 30)

    def last():
        return max((n for n in screen() if n["text"] == kind), key=lambda n: n["at"][1], default=None)
    found = until(lambda: last() or (seek(kind, 8, exact=True) and last()), f"the kind {kind}", 30)
    adb("shell", "input", "tap", *found["at"])
    until(lambda: not says(ALLOWED_TITLE) and not says("Your things"), f"the {kind}", 10)
    time.sleep(0.5)


def to_thing(kind, name, secs=30):
    """The page of one thing of the person's: who is in it, which programs may see it, Rename… and Leave…."""
    to_kind(kind)
    until(lambda: seek(name, 6, exact=True), f"{name} among {kind}", secs)
    tap_exact(name)
    until(lambda: says("Who is in it"), f"{name}'s page", 10)


def on_its_page(kind, name, words):
    """Rename…, Leave… or Delete… of a thing."""
    to_thing(kind, name)
    seek_tap(words, exact=True)


def end_of(title):
    """The word at the end of a row: All, Some or None, or how many."""
    nodes = screen()
    rows = [n["at"][1] for n in nodes if n["text"] == title]
    return next((n["text"] for n in nodes for y in rows if abs(n["at"][1] - y) < 60
                 and (n["text"] in ("All", "Some", "None") or n["text"].isdigit())), None)


ALLOWED_TITLE = "Programs you allowed"


def sizes(name, words):
    """What is shown, in the largest text and on a narrow phone: `words` are still found on it, by scrolling."""
    for size, change, back in (("large", ("settings", "put", "system", "font_scale", "2.0"),
                                ("settings", "put", "system", "font_scale", "1.0")),
                               ("narrow", ("wm", "density", "540"), ("wm", "density", "reset"))):
        adb("shell", *change)
        time.sleep(3)
        try:
            shot(f"{name}-{size}")
            missing = [w for w in words if not seek(w, 12)]
            check(f"{name}, {size}: {', '.join(words)}", not missing or print("  missing:", missing))
        finally:
            adb("shell", *back)
            time.sleep(3)


def phone_apps(ctx):
    """Programs on the phone: the command-line calendar asks through the
    application interface, and the window puts its question over whatever is
    shown, once for the program (D366). Allowed, it starts two calendars; a
    second program asks for the same, and Choose which… ticks both: it gets
    the one left ticked. Settings › Applications has a page for each program
    and for each thing, and changes what is given on either: none, all, and
    only those chosen. Then a share, with whom
    chosen. A question left waiting is answered no at the end, so that no
    dialog stays over the parts after."""
    try:
        apps_driven(ctx)
    finally:
        for q in phone_ask({"cmd": "app-questions"}).get("questions", []):
            phone_ask({"cmd": "app-answer", "id": q["id"], "yes": False})


def apps_driven(ctx):
    check("the service's application socket is there", calendar_on_phone())
    to_people()
    p = calendar("cal-a", "new", "Garden club")
    until(lambda: asks_once("Calendar"), "the program's question", 60)
    what = app_question()["what"]
    check("a program's question comes over the window, with the service's sentence as it is",
          any(n["text"] == what for n in screen()) or print("  ", what, [n["text"] for n in screen()]))
    check("with nothing of theirs there, only Allow and Don't allow",
          says("Don't allow") and says("Allow") and not says(CHOOSE_WHICH) and not says("already"))
    shot("one-1-first")
    tap_exact("Allow")
    out, ok = finished(p)
    check("allowed, the program starts Garden club", ok)
    out, ok = finished(calendar("cal-a", "new", "Rota"))
    check("and Rota, with no question", ok and not app_question())

    p = calendar("cal-b", "approve")
    until(lambda: asks_once("Calendar"), "another program's question", 60)
    check("it says how many there are already", says("You have 2 already."))
    shot("one-2-some")
    sizes("one-2-some", ["Calendar", "You have 2 already.", "Allow", CHOOSE_WHICH, "Don't allow"])
    tap_exact(CHOOSE_WHICH)
    both = lambda: says("Garden club") and says("Rota")
    check("Choose which… lists both, and says that it may start new ones",
          until_true(both, 10) and says("What may Calendar have?") and says("and may start new ones."))
    shot("one-3-which")
    sizes("one-3-which", ["What may Calendar have?", "Garden club", "Rota", "Allow"])
    until(both, "the choice, still there", 20)
    tap_exact("Back")
    check("Back goes back to the question", until_true(lambda: asks_once("Calendar"), 10) and app_question())
    tap_exact(CHOOSE_WHICH)
    tap_exact("Garden club")
    shot("one-4-one-left")
    tap_exact("Allow")
    out, ok = finished(p)
    check("the program is let see them", ok and "Your calendars can be seen here." in out)
    rows = lambda: [a for a in phone_ask({"cmd": "approvals"}).get("approvals", []) if a.get("all") is not None]
    given = lambda a: sorted(s["name"] for s in a["spaces"] if s.get("given"))
    # The second program only sees.
    second = lambda: next((a for a in rows() if not a["change"]), {"spaces": []})
    print("approvals:", rows(), flush=True)
    check("the one left ticked, and no other", given(second()) == ["Rota"] and second()["all"] is False)
    check("the first has all, now and later", any(a["change"] and a["all"] for a in rows()))

    to_settings("Applications")
    until(lambda: says(ALLOWED_TITLE), "Settings › Applications", 20)
    check("Settings › Applications has a row for each program and each kind of thing, and no more",
          len([n for n in screen() if n["text"] == "Calendar"]) == 5 and end_of("Calendar") == "2"
          and not says("Garden club") and not says("None") and says("Recently deleted"))
    shot("one-5-settings")
    sizes("one-5-settings", [ALLOWED_TITLE, "Your things", "Calendar", "Recently deleted"])
    # Both call themselves Calendar: the second is the one that only sees.
    for nth in (0, 2):
        to_program("Calendar", nth)
        if [n for n in screen() if n["text"] == "Can see"]:
            break
    check("a program's page says how much it has, in a word, and what it may do", end_of("Calendar") == "Some"
          and says("Take everything back") and not says("Rota"))
    shot("one-6-program")
    tap_exact("Some")
    check("the row opens the one question", until_true(lambda: says("What may Calendar see?"), 10)
          and all(says(w) for w in ("All, now and later", "Only those you choose", "None", "Garden club", "Rota",
                                    "It also has what it starts itself.")))
    shot("one-7-choice")
    sizes("one-7-choice", ["What may Calendar see?", "All, now and later", "Only those you choose", "None", "Rota"])
    seek("What may Calendar see?")
    tap_exact("None")
    check("None takes it back, on the service", until_true(lambda: second().get("revoked"), 20))
    check("and there is nothing to choose then", not says("Rota"))
    out, ok = finished(calendar("cal-b", "approve"))
    check("the program is told no, and nobody is asked", not ok and "you said no" in out and not app_question())
    tap_exact("Only those you choose")
    check("those it had are ticked again", until_true(lambda: given(second()) == ["Rota"] and not second()["revoked"], 20)
          or print("  ", second()))
    # Two quickly: each is shown at once, and both are sent.
    tap_exact("Rota")
    tap_exact("Garden club")
    check("Only those you choose gives it the one ticked now",
          until_true(lambda: given(second()) == ["Garden club"], 20) or print("  ", second()))
    shot("one-8-chosen")
    tap_exact("All, now and later")
    check("and All gives it all", until_true(lambda: second()["all"] and given(second()) == ["Garden club", "Rota"], 20))
    tap("Back")
    check("Back goes to its page, which says so", until_true(lambda: end_of("Calendar") == "All", 10))
    to_thing("Calendar", "Rota")
    check("a thing's page has who is in it, and the programs that may see it", says("Only you")
          and says("Programs that may see it") and says("Can see it, and change nothing"))
    shot("one-9-thing")
    tap_exact("Can see it, and change nothing")
    check("turned off there, the program has the others, and is said to have no new ones",
          until_true(lambda: says("Calendar still has your other Calendar. New ones only if you choose them."), 10)
          and until_true(lambda: given(second()) == ["Garden club"] and not second()["all"], 20))
    with_lea(ctx)
    lea = name_for_phone("Lea")
    p = calendar("cal-a", "share", "Garden club")
    until(lambda: says("Share Garden club"), "the share question", 60)
    check("a share asks with whom, and what they can do", seek(lea, 10) and seek("They can see and change it", 10))
    seek_tap(lea, exact=True)
    shot("simplify-apps-6-share")
    tap_exact("Share")
    out, ok = finished(p)
    check("shared with the person chosen", ok or print("  said:", out))
    to_people()


def phone_reached_again(ctx):
    """Two who are each other's contacts already (D109): Sam's new
    invitation, opened on the phone, reaches him again, makes nothing new,
    and the phone says "Reached Sam again"."""
    sam = ctx["sam"]
    name = sam_called()
    before = [c["identity"] for c in phone_ask({"cmd": "contacts"}).get("contacts", [])]
    sam_before = len(sam.ask({"cmd": "contacts"})["contacts"])
    code = sam.ask({"cmd": "invite", "address": f"10.0.2.2:{sam.port}", "name": "Sam"})["code"]
    to_people()
    adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", code)
    open_with_this_app()
    until(lambda: [n for n in screen() if n["text"] == code], "the invitation in the field", 20)
    keyboard_away()
    tap("Connect")
    seen = until_true(lambda: says(f"Reached {name} again"), 30)
    shot("simplify-reached-again")
    check(f"using an invitation of someone already a contact says \"Reached {name} again\"", seen)
    after = [c["identity"] for c in phone_ask({"cmd": "contacts"}).get("contacts", [])]
    check("and makes no new contact", sorted(after) == sorted(before) or print("  before", before, "after", after))
    check("nor does Sam's device", len(sam.ask({"cmd": "contacts"})["contacts"]) == sam_before)
    to_people()


def phone_meant_for(ctx):
    """Whom an invitation was meant for (D110): Invite someone, for Bob,
    reached through this computer (an adb forward to the phone's port);
    someone who calls themselves Thunder uses it while the app is closed,
    and the phone, opened, says "You meant this for Bob. They call
    themselves Thunder.", keeping Bob: the service kept the event for the
    next window."""
    root = ctx["root"]
    local = socket.socket()
    local.bind(("127.0.0.1", 0))
    port = local.getsockname()[1]
    local.close()
    adb("forward", f"tcp:{port}", f"tcp:{PHONE_PORT}")
    thunder = Person(root, "Thunder")
    try:
        thunder.cli("init", "--yes", "--name", "Thunder")
        to_people()
        new_chat("Invite someone")
        until(lambda: says("Share invitation"), "the invitation made", 20)
        tap("Advanced")
        type_in("Where they can reach this device", f"127.0.0.1:{port}")
        keyboard_away()
        type_in("Who is it for? (optional)", "Bob")
        tap_exact("Use")
        keyboard_away()
        check("the invitation is remade for Bob, and says so",
              until_true(lambda: says("This invitation is for Bob. Only you see this."), 20))
        made = phone_ask({"cmd": "invitations"}).get("invitations", [])
        check("the service keeps whom it is for (invitation meant_for)",
              any(i.get("meant_for") == "Bob" and i.get("outstanding") for i in made) or print("  made:", made))
        shot("simplify-meant-for-1-invite")
        seek_tap("Show code", exact=True)
        code = until(lambda: [n["text"] for n in screen() if n["text"].startswith("cardinal:")], "the code", 15)[0]
        # The app closed: no window watches, and the service keeps what it hears.
        adb("shell", "input", "keyevent", "KEYCODE_HOME")
        time.sleep(3)
        said = thunder.ask({"cmd": "accept", "code": code, "name": "Maria"})
        print("thunder accepts:", said, flush=True)
        until(lambda: any(c.get("suggested") == "Thunder" for c in phone_ask({"cmd": "contacts"}).get("contacts", [])),
              "thunder is the phone's contact", 60)
        time.sleep(2)
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        line = "You meant this for Bob. They call themselves Thunder."
        seen = until_true(lambda: says(line), 60)
        check("opened after, the phone says whom it was meant for and what they call themselves "
              "(new contact, kept for the next window)", seen)
        shot("simplify-meant-for-2-said")
        check("and offers to keep Bob or call them Thunder", says("Keep") and says("Call them Thunder"))
        theirs = next((c for c in phone_ask({"cmd": "contacts"}).get("contacts", [])
                       if c.get("suggested") == "Thunder"), {})
        check("they are the phone's contact by the name it was meant for", theirs.get("name") == "Bob" or print("  ", theirs))
        tap_exact("Keep")
        check("Keep keeps Bob", until_true(lambda: not says(line), 10)
              and next((c["name"] for c in phone_ask({"cmd": "contacts"})["contacts"] if c.get("suggested") == "Thunder"), "") == "Bob")
        to_people()
        shot("simplify-meant-for-3-listed")
    finally:
        adb("forward", "--remove", f"tcp:{port}")
        thunder.stop()


def phone_not_carried(ctx):
    """Work a successor did not carry (D106): the phone writes in Garden club
    while away (airplane mode), and Sam meanwhile takes Kit out; back, the
    phone follows, says "1 thing you wrote was not carried into Garden club
    when it moved on." with Send again, which sends it into the group that
    stands, and the count goes."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    kit, _ = fresh(root, "Kit")
    try:
        meet(sam, kit)
        first = sam.ask({"cmd": "group-create", "name": "Garden club", "people": [them, "Kit"]})["group"]
        until(lambda: any(o["group"] == first for o in kit.ask({"cmd": "groups"})["offers"]), "kit is offered it", 40)
        join_group(kit.ask, first)
        until(lambda: any(o["group"] == first for o in phone_ask({"cmd": "groups"}).get("offers", [])),
              "the phone is offered it", 40)
        join_group(phone_ask, first)
        sam.ask({"cmd": "say", "group": first, "text": "welcome"})
        until(lambda: any(t == "welcome" for _, t in texts_in(phone_ask, first)), "the phone hears sam", 40)
        adb("shell", "cmd", "connectivity", "airplane-mode", "enable")
        time.sleep(3)
        said = phone_ask({"cmd": "say", "group": first, "text": "written while away"})
        print("the phone writes away:", said, flush=True)
        time.sleep(2)
        out = sam.ask({"cmd": "group-remove", "group": first, "who": "Kit"})
        second = out.get("group")
        check("Sam takes Kit out while the phone is away", second and out.get("was") == first or print("  ", out))
        check("Sam has not heard what the phone wrote", not any(t == "written while away" for _, t in texts_in(sam.ask, first)))
        adb("shell", "cmd", "connectivity", "airplane-mode", "disable")
        until(lambda: group_of(phone_ask, "Garden club").get("group") == second, "the phone follows", 120)
        held = until_true(lambda: group_of(phone_ask, "Garden club").get("held_back") == 1, 60)
        check("the phone counts what the successor did not carry (held_back)",
              held or print("  ", group_of(phone_ask, "Garden club")))
        to_people()
        tap_exact("Garden club")
        line = "1 thing you wrote was not carried into Garden club when it moved on."
        check("the conversation says so, with Send again",
              until_true(lambda: says(line), 20) and says("Send again"))
        check("and says nothing of being public", not says("Anyone can read"))
        shot("simplify-not-carried-1")
        tap_exact("Send again")
        check("Send again sends it into the group that stands (group-post-again)",
              until_true(lambda: any(t == "written while away" for _, t in texts_in(sam.ask, second)), 60))
        check("and the count goes", until_true(lambda: not group_of(phone_ask, "Garden club").get("held_back"), 30)
              and until_true(lambda: not says(line), 20))
        check("Kit does not have it", not any(t == "written while away" for _, t in texts_in(kit.ask, second)))
        shot("simplify-not-carried-2-sent")
    finally:
        adb("shell", "cmd", "connectivity", "airplane-mode", "disable")
        kit.stop()
        to_people()


def phone_old_software(ctx):
    """A device of the phone's person that runs 0.1.29 (D113): a desktop
    device on 0.1.29 pairs to the phone. It never gets the account, since
    the two cannot sync, and Your devices says from the pairing on "Runs an
    older version, which cannot sync with this one: update it"; and still
    says it once the phone's service has started again, with the old
    device gone meanwhile, so that nothing could have said it anew."""
    root = ctx["root"]
    old = Person(root, "Old", bin=BIN_OLD)
    try:
        adb("reverse", f"tcp:{old.port}", f"tcp:{old.port}")
        print("the old device's version:", old.cli("version").strip(), flush=True)
        shown = old.ask({"cmd": "pair-show", "device": "old-laptop"})
        showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
        import threading
        typed = {}
        t = threading.Thread(target=lambda: typed.update(
            phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)))
        t.start()
        t.join(150)
        print("the phone typed its code:", typed, flush=True)
        older = lambda: any(d["name"] == "old-laptop" and d.get("old_software")
                            for d in phone_ask({"cmd": "devices"}).get("devices", []))
        said = until_true(older, 180)
        check("a device on 0.1.29 that pairs is said to run older software from the pairing on (device old_software)",
              said or print("  ", phone_ask({"cmd": "devices"})))
        to_devices()
        check("Your devices says it cannot sync, and to update it", until_true(lambda: says(OLD_SOFTWARE), 30))
        shot("simplify-old-software")
        old.stop()
        adb("shell", "am", "force-stop", PACKAGE)
        time.sleep(2)
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: phone_ask({"cmd": "devices"}).get("devices"), "the phone's service again", 60)
        check("the phone's service started again, with the old device gone, still says so",
              older() or print("  ", phone_ask({"cmd": "devices"})))
        to_devices()
        check("and so does Your devices", until_true(lambda: says(OLD_SOFTWARE), 30))
        shot("simplify-old-software-again")
    finally:
        adb("reverse", "--remove", f"tcp:{old.port}")
        print("the old device's last words:", (old.home / "log").read_text(errors="replace")[-1500:], flush=True)
        old.stop()
        to_people()


class ZeroOne:
    """A device on Cardinal 0.1 (V0_1_BIN) on this computer, in a home of
    its own with every one of 0.1's settings named and nothing else of this
    computer's environment, so that it never runs on a person's own service
    or keyring; listening on loopback, which the emulator reaches at
    10.0.2.2."""

    def __init__(self, root, name):
        self.home = Path(root) / name
        (self.home / "data").mkdir(parents=True)
        s = socket.socket()
        s.bind(("127.0.0.1", 0))
        self.port = s.getsockname()[1]
        s.close()
        self.env = {"PATH": "/usr/bin:/bin", "HOME": str(self.home), "CARDINAL_HOME": str(self.home / "data"),
                    "CARDINAL_SOCKET": str(self.home / "s"), "CARDINAL_TEST_MDNS_INTERFACE": "127.0.0.1",
                    "CARDINAL_TEST_ROUTER_MAC": "none", "CARDINAL_TEST_GATEWAY": "127.0.0.1:9",
                    "ALL_PROXY": "http://127.0.0.1:9"}
        self.procs = [subprocess.Popen(
            [V0_1_BIN, "daemon", "--no-discovery", "--no-mount", "--listen", f"127.0.0.1:{self.port}"],
            env=self.env, stdout=open(self.home / "log", "wb"), stderr=subprocess.STDOUT)]
        until((self.home / "s").exists, f"{name} on Cardinal 0.1 starts")

    def cli(self, *args):
        r = subprocess.run([V0_1_BIN, *args], env=self.env, capture_output=True, text=True, timeout=60)
        if r.returncode:
            raise SystemExit(f"0.1 {args}: {r.stdout}{r.stderr}")
        return r.stdout

    def show_code(self):
        """`cardinal pair` on this device, set up nowhere: its code, and the
        port it waits on (shown as `--at <address>:<port>`: this computer's
        address on its network, or loopback where it has none)."""
        shower = subprocess.Popen([V0_1_BIN, "pair"], env=self.env, stdout=subprocess.PIPE,
                                  stderr=subprocess.STDOUT, text=True)
        self.procs.append(shower)
        code = port = None
        end = time.time() + 30
        while (code is None or port is None) and time.time() < end:
            line = shower.stdout.readline()
            if not line:
                raise SystemExit("0.1's pair ended early")
            m = re.fullmatch(r"cardinal pair (\S+)", line.strip())
            code = code or (m and m.group(1))
            m = re.search(r"--at \S+:(\d+)", line)
            port = port or (m and m.group(1))
        return code, port

    def stop(self):
        for p in reversed(self.procs):
            p.terminate()
            try:
                p.wait(10)
            except subprocess.TimeoutExpired:
                p.kill()


def phone_from_0_1(ctx):
    """Cardinal 0.1 meets the phone (D313). A code a device on 0.1 shows,
    typed on the phone: its service refuses it in the node's words, at once
    (the code's attempts untouched), and nobody is added. Your devices'
    Add, which gives no address and so has the code looked for on the
    local network (off on the drive's phone, and out of the emulator's
    reach), shows the service's refusal under the field as it says it. An invitation a device on 0.1 made, pasted in Use
    an invitation: the window says the service's words under the field,
    and no contact is made."""
    root = ctx["root"]
    shower, inviter = ZeroOne(root, "Zed"), ZeroOne(root, "Yan")
    try:
        print("Cardinal 0.1:", shower.cli("version").strip(), flush=True)
        code, port = shower.show_code()
        devices = len(phone_ask({"cmd": "devices"}).get("devices") or [])
        t0 = time.monotonic()
        said = phone_ask({"cmd": "pair-type", "code": code, "at": f"10.0.2.2:{port}"}, wait=60)
        took = time.monotonic() - t0
        print(f"pair-type of 0.1's code, in {took:.1f} s:", said, flush=True)
        check("a code from Cardinal 0.1, typed on the phone, is refused in the node's words (D313)",
              said.get("ok") is False and said.get("error") == FROM_0_1)
        check("at once, before any share", took < 20)
        check("and nobody is added", len(phone_ask({"cmd": "devices"}).get("devices") or []) == devices)

        to_devices()
        seek("Code shown on the new device")
        type_in("Code shown on the new device", code)
        keyboard_away()
        seek_exact("Add")
        shot("from-0-1-adding")
        below = lambda: [n["text"] for n in screen() if n["text"] and (
            "local network" in n["text"] or n["text"] == FROM_0_1 or "speaks something" in n["text"])]
        shown = until_true(below, 90)
        print("under Add:", below() if shown else [n["text"] for n in screen() if n["text"]][:20], flush=True)
        check("Your devices' Add shows the service's refusal under the field", shown)
        shot("from-0-1-add-refused")
        check("and still nobody is added", len(phone_ask({"cmd": "devices"}).get("devices") or []) == devices)

        inviter.cli("init", "--yes", "--name", "Yan", "--device-name", "yan-laptop")
        invitation = inviter.cli("invite", "--address", f"10.0.2.2:{inviter.port}").strip().splitlines()[-1].strip()
        check("Cardinal 0.1 made an invitation", invitation.startswith("cardinal:"))
        contacts = len(phone_ask({"cmd": "contacts"}).get("contacts") or [])
        to_people()
        new_chat("Use an invitation")
        type_in("Paste what they sent you", invitation)
        keyboard_away()
        tap("Connect")
        told = until_true(lambda: says(FROM_0_1), 120)
        print("on screen:", [n["text"] for n in screen() if n["text"]][:12], flush=True)
        check("an invitation from Cardinal 0.1 is told in the service's words under the field (D313)", told)
        shot("from-0-1-invitation-refused")
        check("and no contact is made", len(phone_ask({"cmd": "contacts"}).get("contacts") or []) == contacts)
    finally:
        print("Zed's last words:", (shower.home / "log").read_text(errors="replace")[-800:], flush=True)
        print("Yan's last words:", (inviter.home / "log").read_text(errors="replace")[-800:], flush=True)
        shower.stop()
        inviter.stop()
        to_people()


# ---- Pairing by address, under Advanced (the author, 2026-12-19) ----

# What Advanced says beside a code on show (Model.kt), and Add's address field.
GIVE_AN_ADDRESS = "If the other device cannot find this one, give it one of these addresses."
ADDRESS_FIELD = "The new device's address (optional)"
AN_ADDRESS = re.compile(r"^(\d{1,3}(\.\d{1,3}){3}|\[[0-9A-Fa-f:.%a-z]+\]):\d+$")


def phone_afresh():
    """The app put on afresh, on the welcome page, as a new phone would be."""
    adb("uninstall", PACKAGE, timeout=30)
    adb("install", "-g", "-r", APK, timeout=120)
    no_bluetooth()
    quiet_phone(adb)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("Welcome to Cardinal Contact"), "the welcome page", 60)


RELAY_ON_PHONE = "/data/local/tmp/cardinal-udprelay"


class UdpIn:
    """Datagrams from this computer to a UDP port inside the emulator. Its
    console's `redir` reached nothing the phone listens on (run t1 of
    android2-4: the code's port redirected, and nothing answered), and adb
    forwards only streams; so `udprelay.c` runs on the phone, taking one
    stream through an adb forward, and this end takes datagrams on a
    loopback port of this computer ([port]: `near`, or a free one) and
    carries them, each with its length, both ways."""

    def __init__(self, guest_port, near=0):
        here = Path(__file__).resolve().parent
        out = Path(TMP) / "cardinal-udprelay"
        if not out.exists():
            ndk = Path(os.environ.get("ANDROID_NDK", here.parent.parent / ".tools/android-ndk-r27c"))
            clang = ndk / "toolchains/llvm/prebuilt/linux-x86_64/bin/x86_64-linux-android29-clang"
            subprocess.run([str(clang), "-O2", "-o", str(out), str(here / "udprelay.c")], check=True, timeout=120)
        # Put there once: one that runs cannot be written over.
        if "ok" not in adb("shell", f"test -x {RELAY_ON_PHONE} && echo ok || true"):
            adb("push", str(out), RELAY_ON_PHONE, timeout=60)
            adb("shell", "chmod", "755", RELAY_ON_PHONE)
        s = socket.socket()
        s.bind(("127.0.0.1", 0))
        self.tcp_port = s.getsockname()[1]
        s.close()
        self.proc = subprocess.Popen(["adb", "-s", SERIAL, "shell", RELAY_ON_PHONE, str(self.tcp_port), str(guest_port)],
                                     stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        said = []
        import threading
        t = threading.Thread(target=lambda: said.append(self.proc.stdout.readline()), daemon=True)
        t.start()
        t.join(15)
        if not said or "listening" not in said[0]:
            raise RuntimeError(f"the relay on the phone did not start: {said}")
        adb("forward", f"tcp:{self.tcp_port}", f"tcp:{self.tcp_port}")
        self.stream = socket.create_connection(("127.0.0.1", self.tcp_port), timeout=10)
        self.stream.settimeout(None)
        self.udp = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        self.udp.bind(("127.0.0.1", near))
        self.port = self.udp.getsockname()[1]
        self.carried = [0, 0]
        self.done = False
        threading.Thread(target=self.carry, daemon=True).start()

    def carry(self):
        import select
        peer, got = None, b""
        while not self.done:
            ready, _, _ = select.select([self.udp, self.stream], [], [], 0.5)
            try:
                if self.udp in ready:
                    data, peer = self.udp.recvfrom(65535)
                    self.stream.sendall(len(data).to_bytes(2, "big") + data)
                    self.carried[0] += 1
                if self.stream in ready:
                    more = self.stream.recv(65536)
                    if not more:
                        return
                    got += more
                    while len(got) >= 2 and len(got) >= 2 + int.from_bytes(got[:2], "big"):
                        n = int.from_bytes(got[:2], "big")
                        if peer:
                            self.udp.sendto(got[2:2 + n], peer)
                        self.carried[1] += 1
                        got = got[2 + n:]
            except OSError:
                return

    def close(self):
        self.done = True
        for s in (self.stream, self.udp):
            try:
                s.close()
            except OSError:
                pass
        adb("forward", "--remove", f"tcp:{self.tcp_port}")
        self.proc.terminate()
        try:
            self.proc.wait(10)
        except subprocess.TimeoutExpired:
            self.proc.kill()


def invitation_endpoint(code):
    """Where an invitation says to reach its device (field 3, `{1: carrier,
    2: address, 3: port}`), as `ip:port`; the code is `cardinal:` and the
    unpadded base32 of the record."""
    import base64
    body = code.strip()[len("cardinal:"):].upper()
    r = cardinal_api.decode(base64.b32decode(body + "=" * (-len(body) % 8)))
    at = r[3]
    ip = at[2]
    shown = ".".join(str(b) for b in ip) if isinstance(ip, bytes) and len(ip) == 4 else repr(ip)
    return f"{shown}:{at[3]}"


def phone_interfaces():
    """The emulator's IPv4 interface addresses, as `ip` lists them to the
    shell: `name address/prefix` each, for the record beside what the
    service offers (D316)."""
    out = adb("shell", "ip", "-4", "-o", "addr", "show")
    return [f"{m.group(1)} {m.group(2)}" for m in re.finditer(r"^\d+:\s+(\S+)\s+inet\s+(\S+)", out, re.M)]


def no_loopback(addrs):
    """None of `addrs` is loopback (D316: a code's addresses and an invitation's never are)."""
    return bool(addrs) and not any(a.startswith(("127.", "[::1]")) for a in addrs)


# ---- What the app says of its interfaces (D316, node 747c45f) ----

VPN_APK = HERE / "vpn/build/outputs/apk/debug/vpn-debug.apk"
VPN_PACKAGE = "network.cardinal.vpn"
# The Test VPN's own address (vpn/, Tunnel.kt): a /24 that carries nothing.
VPN_ADDRESS = "10.111.0.2"
NO_ADDRESS = "This device is on no local network or VPN, so it has no address to give."


def kinds_said():
    """What the app says of its interfaces (`files/interface-kinds`, named to
    the service by CARDINAL2_INTERFACE_KINDS): `{name: kind}` in its order;
    None where there is no file, or it is not what the service takes."""
    out = subprocess.run(["adb", "-s", SERIAL, "exec-out", "run-as", PACKAGE, "cat", "files/interface-kinds"],
                         capture_output=True, text=True, timeout=30)
    if out.returncode != 0:
        return None
    body = out.stdout[:-1] if out.stdout.endswith("\n") else out.stdout
    said = {}
    for line in body.split("\n") if body else []:
        m = re.fullmatch(r"(cellular|vpn) (\S{1,15})", line)
        if not m or m.group(2) in said:
            print("  not what the service takes:", repr(out.stdout[:300]), flush=True)
            return None
        said[m.group(2)] = m.group(1)
    return said


def networks_android_lists():
    """The networks Android lists (`dumpsys connectivity`, its network
    agents): `[(interface, transports)]`, transports as it names them
    (CELLULAR, WIFI, VPN)."""
    out = adb("shell", "dumpsys", "connectivity", timeout=60)
    found = []
    for line in out.splitlines():
        if "NetworkAgentInfo{" not in line:
            continue
        name = re.search(r"InterfaceName: (\S+?)[ ,}]", line)
        transports = re.search(r"Transports: ([A-Z_|]+)", line)
        if name and transports and (name.group(1), transports.group(1)) not in found:
            found.append((name.group(1), transports.group(1)))
    return found


def interface_address(name):
    """The emulator's IPv4 address on interface `name`, or None."""
    for line in phone_interfaces():
        n, a = line.split(" ", 1)
        if n == name:
            return a.split("/")[0]
    return None


def vpn(up):
    """The Test VPN (vpn/) turned up or down; on its way up, allowed
    without a dialog (`appops`), as android2-8 did."""
    if up:
        adb("install", "-r", str(VPN_APK), timeout=120)
        adb("shell", "appops", "set", VPN_PACKAGE, "ACTIVATE_VPN", "allow")
    adb("shell", "am", "start", "-W", "-n", f"{VPN_PACKAGE}/.Turn", "-a", "up" if up else "down", timeout=60)


def phone_interface_kinds(ctx):
    """The app names its cellular and VPN interfaces to its service (node
    747c45f; D316): the file CARDINAL2_INTERFACE_KINDS names, written
    before the service starts and again as networks change, from what
    ConnectivityManager says, a VPN tested first. On the emulator the
    carrier's interface is `eth0` (android2-8), which the service took
    for a local network by its name: said cellular, it is offered no
    more, in a code's addresses, while Wi-Fi's `wlan0` is. Mobile data
    off, Android lists the carrier's network no more but eth0 keeps its
    address: the app keeps its word, and eth0 stays out. Started again
    with mobile data off, the app says nothing of eth0 until mobile data
    comes on while Wi-Fi stays the default network: heard (not only the
    default network's callback). A VPN (the Test VPN, vpn/) is said a
    VPN, and its address offered after Wi-Fi's. Wi-Fi off, mobile data
    on: no address at all, where eth0's was offered before. Runs on setup (after
    `refused`); alone, the app is put on afresh first. Leaves it on
    setup, the radios on and the VPN down."""
    try:
        if phone_ask({"cmd": "status"}).get("identity") is not None or not says("Welcome to Cardinal Contact"):
            phone_afresh()
        listed = networks_android_lists()
        print("Android lists:", listed, flush=True)
        print("the emulator's interfaces:", phone_interfaces(), flush=True)
        carrier = [n for n, t in listed if "CELLULAR" in t.split("|") and "VPN" not in t.split("|")]
        wifi = [n for n, t in listed if "WIFI" in t.split("|") and "VPN" not in t.split("|")]
        check("Android lists a carrier's network and a Wi-Fi network, on interfaces of their own",
              len(carrier) == 1 and len(wifi) == 1 and carrier != wifi)
        carrier, wifi = carrier[0], wifi[0]
        carrier_ip, wifi_ip = interface_address(carrier), interface_address(wifi)
        print(f"carrier {carrier} {carrier_ip}; Wi-Fi {wifi} {wifi_ip}", flush=True)
        said = kinds_said()
        print("the app says:", said, flush=True)
        check(f"the app says the carrier's interface ({carrier}) is cellular, and nothing of Wi-Fi's",
              said == {carrier: "cellular"})

        # 1. A code's addresses: Wi-Fi's, not the carrier's.
        code = code_on_show()
        addrs = phone_ask({"cmd": "pair-status"}).get("addrs") or []
        print("the code's addresses:", addrs, flush=True)
        ips = [a.rsplit(":", 1)[0] for a in addrs]
        check(f"the code offers Wi-Fi's address ({wifi_ip})", wifi_ip in ips)
        check(f"and not the carrier's ({carrier_ip}), nor loopback", carrier_ip not in ips and no_loopback(addrs))
        tap_exact("Advanced")
        until(lambda: says(GIVE_AN_ADDRESS), "the addresses", 15)
        listed_here = sorted(n["text"] for n in screen() if AN_ADDRESS.match(n["text"]))
        check("Advanced lists the same", listed_here == sorted(addrs) or print("  listed:", listed_here))
        shot("kinds-1-code")

        # 2. Mobile data off, Wi-Fi on: Android lists the carrier's network no more, but eth0 keeps its
        # address, so the app keeps its word, and a new code still leaves it out.
        tap_exact(CANCEL_PAIRING)
        until(lambda: says("Welcome to Cardinal Contact"), "the start page", 20)
        adb("shell", "svc", "data", "disable")
        until(lambda: not [n for n, t in networks_android_lists() if "CELLULAR" in t.split("|")
                           and "VPN" not in t.split("|")], "the carrier's network gone", 30)
        print("mobile data off; Android lists:", networks_android_lists(), "; interfaces:", phone_interfaces(),
              flush=True)
        time.sleep(3)
        check("mobile data off: the carrier's interface is still said cellular, Android listing it no more",
              kinds_said() == {carrier: "cellular"} or print("  said:", kinds_said()))
        code_on_show()
        addrs = phone_ask({"cmd": "pair-status"}).get("addrs") or []
        print("the code's addresses, mobile data off:", addrs, f"({carrier} {interface_address(carrier)})",
              flush=True)
        ips = [a.rsplit(":", 1)[0] for a in addrs]
        check("and a code made then offers Wi-Fi's address, not the carrier's",
              ips == [wifi_ip] and carrier_ip not in ips)
        tap_exact(CANCEL_PAIRING)
        until(lambda: says("Welcome to Cardinal Contact"), "the start page", 20)

        # Mobile data on while Wi-Fi stays the default network: heard (not only the default network's
        # callback). The app started afresh with no word of eth0 first, mobile data still off.
        adb("shell", "am", "force-stop", PACKAGE)
        adb("exec-out", "run-as", PACKAGE, "rm", "-f", "files/interface-kinds")
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: says("Welcome to Cardinal Contact"), "the start page, the app started again", 30)
        check("started again with mobile data off and no word of eth0, the app says nothing of it",
              until_true(lambda: kinds_said() == {}, 30) or print("  said:", kinds_said()))
        adb("shell", "svc", "data", "enable")
        # The emulator's radio may take a while under load: the app is judged from when Android lists it.
        t0 = time.monotonic()
        until(lambda: carrier in [n for n, t in networks_android_lists() if "CELLULAR" in t.split("|")
                                  and "VPN" not in t.split("|")], "the carrier's network back", 180)
        print(f"Android lists the carrier's network again {time.monotonic() - t0:.0f} s after mobile data on:",
              networks_android_lists(), flush=True)
        t0 = time.monotonic()
        check("mobile data on, Wi-Fi still the default: the carrier's interface is said cellular",
              until_true(lambda: kinds_said() == {carrier: "cellular"}, 30) or print("  said:", kinds_said()))
        print(f"  said {time.monotonic() - t0:.0f} s after Android listed it", flush=True)

        # 3. A VPN: said a VPN, and offered after Wi-Fi.
        vpn(True)
        tun = until(lambda: next((n for n, t in networks_android_lists() if "VPN" in t.split("|")), None),
                    "the Test VPN up", 30)
        print("the VPN's interface:", tun, interface_address(tun), "; Android lists:", networks_android_lists(),
              flush=True)
        check(f"the app says the VPN's interface ({tun}) is a VPN, beside the carrier's",
              until_true(lambda: kinds_said() == {carrier: "cellular", tun: "vpn"}, 30) or print("  said:", kinds_said()))
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: says("Welcome to Cardinal Contact"), "the start page again", 20)
        code_on_show()
        addrs = phone_ask({"cmd": "pair-status"}).get("addrs") or []
        print("the code's addresses, the VPN up:", addrs, flush=True)
        ips = [a.rsplit(":", 1)[0] for a in addrs]
        check(f"the code offers Wi-Fi's address first and the VPN's ({VPN_ADDRESS}) after it, not the carrier's",
              ips[:1] == [wifi_ip] and ips[-1:] == [VPN_ADDRESS] and carrier_ip not in ips)
        tap_exact("Advanced")
        until(lambda: says(GIVE_AN_ADDRESS), "the addresses", 15)
        shot("kinds-2-vpn")
        tap_exact(CANCEL_PAIRING)
        until(lambda: says("Welcome to Cardinal Contact"), "the start page", 20)
        vpn(False)
        until(lambda: not [n for n, t in networks_android_lists() if "VPN" in t.split("|")], "the Test VPN down", 30)
        time.sleep(3)
        check(f"the VPN down, its interface gone: {tun} keeps its word, harmless",
              kinds_said() == {carrier: "cellular", tun: "vpn"} or print("  said:", kinds_said()))

        # 4. Wi-Fi off, mobile data on: no address to give, where the carrier's was offered before.
        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        adb("shell", "svc", "wifi", "disable")
        until(lambda: not interface_address(wifi), "Wi-Fi off", 30)
        print("Wi-Fi off; Android lists:", networks_android_lists(), "; interfaces:", phone_interfaces(), flush=True)
        check("Wi-Fi off: the carrier's interface is still said cellular",
              until_true(lambda: (kinds_said() or {}).get(carrier) == "cellular", 30) or print("  said:", kinds_said()))
        until(lambda: says("Welcome to Cardinal Contact"), "the start page", 20)
        code_on_show()
        addrs = phone_ask({"cmd": "pair-status"}).get("addrs")
        print("the code's addresses, on mobile data alone:", addrs, flush=True)
        check("on mobile data alone a code has no address (the carrier's is never offered)", addrs == [] or not addrs)
        tap_exact("Advanced")
        check("and Advanced says why", until_true(lambda: says(NO_ADDRESS), 15))
        shot("kinds-3-mobile-only")
        tap_exact(CANCEL_PAIRING)
        until(lambda: says("Welcome to Cardinal Contact"), "the start page", 20)
    finally:
        vpn(False)
        adb("shell", "svc", "wifi", "enable")
        adb("shell", "svc", "data", "enable")
        until_true(lambda: "connected to" in adb("shell", "cmd", "wifi", "status"), 60)
        phone_ask({"cmd": "pair-stop"})


def phone_pair_by_address(ctx):
    """Pairing by address, where a device cannot find the other (another
    subnet, no local discovery): both ways, each under a collapsed
    Advanced.

    The phone shows a code (setup's "I already use Cardinal Contact on
    another device"): Advanced, closed at first, lists the addresses its
    service gave (`pair-show` `addrs`), each on a line of its own with
    Copy. A device on this computer, its discovery off (`--no-discovery`),
    types the code with one of them (`cardinal2 pair <code> --at`). The
    emulator's network is behind NAT, so the address is reached through it:
    the shown address's port, carried to this computer's loopback by
    [UdpIn] (UDP, the pairing socket), and so is the phone's service's own
    port, where the link follows, over UDP since D360 (an adb forward has
    it over TCP too).

    Then the phone, its discovery off (its settings), types a code another
    device on this computer shows, in Your devices' Add: with no address the
    service's refusal is shown under the field as it says it (naming the
    command line); with the address under Advanced (field 2 `at`), the
    device is added. Runs after `refused`, which leaves the phone on setup;
    alone, the app is put on afresh first."""
    root = ctx["root"]
    desk, lap = Person(root, "Desk"), Person(root, "Lap")
    relay = link = forward = None
    try:
        if phone_ask({"cmd": "status"}).get("identity") is not None or not says("Welcome to Cardinal Contact"):
            phone_afresh()
        told = adb("exec-out", "run-as", PACKAGE, "cat", "files/cardinal/config.toml")
        check("the phone's service does not look on the local network", "discovery = false" in told.split("\n"))
        desk.cli("init", "--yes", "--name", "Dana", "--device-name", "dana-desk")
        desk_id = desk.ask({"cmd": "status"})["identity"]

        # 1. The phone shows a code; its addresses are under Advanced.
        seek_tap("I already use Cardinal Contact on another device")
        until(lambda: says("Show the code"), "what to call this phone", 15)
        tap_exact("Show the code")
        code = until(lambda: phone_ask({"cmd": "pair-status"}).get("code"), "a code on show", 30)
        until(lambda: says(code), "the code on screen", 15)
        check("a code shows, with Advanced closed: no address in sight",
              says("Advanced") and not says(GIVE_AN_ADDRESS)
              and not any(AN_ADDRESS.match(n["text"]) for n in screen()))
        shot("by-address-1-code")
        tap_exact("Advanced")
        until(lambda: says(GIVE_AN_ADDRESS), "the addresses", 15)
        nodes = screen()
        addrs = [n["text"] for n in nodes if AN_ADDRESS.match(n["text"])]
        print("the phone's addresses:", addrs, flush=True)
        print("the emulator's interfaces:", phone_interfaces(), flush=True)
        check("none of them loopback (D316): a local network's or a VPN's", no_loopback(addrs))
        copies = [n for n in nodes if n["text"] == "Copy" or n["desc"].startswith("Copy ")]
        check("Advanced lists this device's addresses, each on its own line, with one line saying what they are for",
              addrs and len({n["text"] for n in nodes if n["text"] in addrs}) == len(addrs)
              and says(GIVE_AN_ADDRESS))
        check("each with Copy", all(says(f"Copy {a}") for a in addrs) and len(copies) >= len(addrs))
        ports = {a.rsplit(":", 1)[1] for a in addrs}
        check("all at the pairing socket's one port", len(ports) == 1)
        # The first the service gives: a local network's before a VPN's (D316).
        shown = next(a for a in addrs if not a.startswith("["))
        shot("by-address-2-addresses")

        # The shown address, through the emulator's NAT: its port carried here.
        port = int(shown.rsplit(":", 1)[1])
        relay = UdpIn(port)
        host_port = relay.port
        print(f"shown {shown}; carried from 127.0.0.1:{host_port}", flush=True)
        adb("forward", f"tcp:{PHONE_PORT}", f"tcp:{PHONE_PORT}")
        forward = PHONE_PORT
        link = UdpIn(PHONE_PORT, PHONE_PORT)
        adb("reverse", f"tcp:{desk.port}", f"tcp:{desk.port}")
        t0 = time.monotonic()
        r = subprocess.run([desk.bin, "pair", code, "--at", f"127.0.0.1:{host_port}", "--admin"],
                           env=desk.env, capture_output=True, text=True, timeout=180)
        print(f"Desk's pair --at, in {time.monotonic() - t0:.1f} s:", r.returncode, (r.stdout + r.stderr).strip()[-400:],
              f"(datagrams in {relay.carried[0]}, out {relay.carried[1]}; the link's in {link.carried[0]}, "
              f"out {link.carried[1]})", flush=True)
        check("a device with no discovery types the code with the shown address, and adds the phone",
              r.returncode == 0)
        check("the phone joins Desk's person",
              until_true(lambda: phone_ask({"cmd": "status"}).get("identity") == desk_id, 90))
        check("and the phone leaves setup for Chats", until_true(lambda: says("Chats"), 60))
        shot("by-address-3-joined")

        # 2. The phone types a code: with no address, refused in the service's words; with it, added.
        lap_shows = lap.ask({"cmd": "pair-show", "device": "lap-top"})
        lap_port = next(a for a in lap_shows["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
        adb("reverse", f"tcp:{lap.port}", f"tcp:{lap.port}")
        print("Lap shows", lap_shows, flush=True)
        to_devices()
        seek("Code shown on the new device")
        check("Your devices' Add has Advanced, closed", says("Advanced") and not says(ADDRESS_FIELD))
        type_in("Code shown on the new device", lap_shows["code"])
        keyboard_away()
        seek_exact("Add")
        refusal = lambda: [n["text"] for n in screen() if "local network" in n["text"]]
        under = until_true(refusal, 90) and refusal()
        print("under Add, with no address:", under, flush=True)
        asked = phone_ask({"cmd": "pair-type", "code": lap_shows["code"]}, wait=60)
        print("the service, asked the same:", asked, flush=True)
        words = (asked.get("error") or "").strip()
        as_said = words[:1].upper() + words[1:] + ("" if words.endswith(".") else ".")
        check("with no address the service's refusal shows under the field, as it says it",
              under and under[0] == as_said)
        # Since node 6bb0e37 it names no command, only the address the other device shows with its code.
        check("and it names no command, only the address shown with the code",
              under and "cardinal2" not in under[0] and "--at" not in under[0]
              and "address shown with the code" in under[0])
        shot("by-address-4-no-address")
        check("nobody added yet", lap.ask({"cmd": "status"}).get("identity") is None)

        seek("Code shown on the new device")
        type_in("Code shown on the new device", lap_shows["code"])
        keyboard_away()
        seek_exact("Advanced")
        seek(ADDRESS_FIELD)
        type_in(ADDRESS_FIELD, f"10.0.2.2:{lap_port}")
        keyboard_away()
        shot("by-address-5-address")
        seek_exact("Add")
        check("with the address under Advanced, the phone adds the device",
              until_true(lambda: lap.ask({"cmd": "status"}).get("identity") == desk_id, 120))
        check("and lists it", until_true(lambda: any(
            d["name"] == "lap-top" for d in phone_ask({"cmd": "devices"}).get("devices") or []), 60))
        shot("by-address-6-added")
    finally:
        for r in (relay, link):
            if r:
                r.close()
        if forward:
            adb("forward", "--remove", f"tcp:{forward}")
        for p in (desk, lap):
            adb("reverse", "--remove", f"tcp:{p.port}")
            print(f"{p.name}'s last words:", (p.home / "log").read_text(errors="replace")[-600:], flush=True)
            p.stop()


CANCEL_PAIRING = "Cancel"
SHOW_NEW_CODE = "Show a new code"
NOT_FINISHED = "Adding this device did not finish"
ADDRESSES_UNKNOWN = "This code was made before the app last opened, so its addresses are not known here."


def code_on_show():
    """Setup's "I already use Cardinal Contact on another device", then
    Show the code: the code on show, as the service says it and the
    screen shows it."""
    seek_tap("I already use Cardinal Contact on another device")
    until(lambda: says("Show the code"), "what to call this phone", 15)
    tap_exact("Show the code")
    code = until(lambda: phone_ask({"cmd": "pair-status"}).get("code"), "a code on show", 30)
    until(lambda: says(code), "the code on screen", 15)
    return code


def idle_again(what):
    """The welcome page back, and the service showing no code."""
    check(f"{what}: the start page is back", until_true(lambda: says("Welcome to Cardinal Contact"), 20))
    now = phone_ask({"cmd": "pair-status"})
    check(f"{what}: pair-status says idle, with no code and no addresses",
          now.get("state") == "idle" and not now.get("code") and not now.get("addrs") or print("  ", now))
    check(f"{what}: and status has no pairing", phone_ask({"cmd": "status"}).get("pairing") is None)


def main_activity():
    """The window's activity as Android lists it: changes when it is made again."""
    out = adb("shell", "dumpsys", "activity", "activities")
    return sorted(set(re.findall(r"ActivityRecord\{(\w+) [^}]*" + re.escape(f"{CLASSES}.MainActivity"), out)))


def desk_types(desk, code, at, admin=False, secs=150):
    """A device on this computer types a code at an address: its exit code (None where it gave up waiting) and what it said."""
    try:
        r = subprocess.run([desk.bin, "pair", code, "--at", at] + (["--admin"] if admin else []),
                           env=desk.env, capture_output=True, text=True, timeout=secs)
        return r.returncode, (r.stdout + r.stderr).strip()[-300:]
    except subprocess.TimeoutExpired:
        return None, f"still waiting after {secs} s"


def phone_pair_stop(ctx):
    """A clean way out of pairing (D315; the author, 2026-12-19: "The phone
    needs a clean way to exit pairing"). The name step's Back returns to
    the start, asking nothing. The page with a code has Cancel, and the
    system Back: each asks `pair-stop` and returns to the start;
    `pair-status` is idle, and the old code typed on another device at
    its shown address fails. A code on show, the window opened again:
    the code shows again with its addresses under Advanced (`status`'s
    `pairing` field 6), and is followed on. A failed pairing (the code
    typed wrong three times) says so and offers Show a new code beside
    Back. Back clears it (`pair-stop`, D317): `pair-status` idle, no
    `pairing` in `status`, and the window opened again shows the start,
    not the failure. Failed again, Show a new code clears it first too,
    and the new code then pairs. Runs after `refused`, on the setup it
    leaves; alone, the app is put on afresh first."""
    root = ctx["root"]
    desk = Person(root, "Pat")
    relay = link = forward = None
    phone_log = lambda: adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log", timeout=60)
    try:
        if phone_ask({"cmd": "status"}).get("identity") is not None or not says("Welcome to Cardinal Contact"):
            phone_afresh()
        package = adb("shell", "dumpsys", "package", PACKAGE)
        check(f"the app says {APP_VERSION} (versionName, as About shows it)",
              re.search(r"versionName=(\S+)", package)[1] == APP_VERSION)
        desk.cli("init", "--yes", "--name", "Pat", "--device-name", "pat-desk")
        desk_id = desk.ask({"cmd": "status"})["identity"]
        adb("forward", f"tcp:{PHONE_PORT}", f"tcp:{PHONE_PORT}")
        forward = PHONE_PORT
        link = UdpIn(PHONE_PORT, PHONE_PORT)
        adb("reverse", f"tcp:{desk.port}", f"tcp:{desk.port}")

        # 1. The name step: Back, nothing asked yet.
        seek_tap("I already use Cardinal Contact on another device")
        until(lambda: says("Show the code"), "what to call this phone", 15)
        check("the name step has a way back", says("Back"))
        offered = [n["text"] for n in screen() if n["text"]]
        shot("pair-stop-1-name")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        idle_again("the name step's Back")
        seek_tap("I already use Cardinal Contact on another device")
        until(lambda: says("Show the code"), "what to call this phone, again", 15)
        tap_exact("Back")
        idle_again("the name step's Back button")

        # 2. A code, and Cancel. The old code typed at its address then fails.
        code = code_on_show()
        shown = phone_ask({"cmd": "pair-status"})
        print("on show:", shown, flush=True)
        check("pair-status gives the code's addresses while it is on show (field 8)", bool(shown.get("addrs")))
        # Since D316 no loopback: the emulator's own network; all at the code's one port.
        check("none of them loopback (D316)", no_loopback(shown["addrs"]))
        port = int(shown["addrs"][0].rsplit(":", 1)[1])
        check("the page with the code has Cancel", says(CANCEL_PAIRING))
        shot("pair-stop-2-code")
        tap_exact(CANCEL_PAIRING)
        idle_again("Cancel")
        shot("pair-stop-3-cancelled")
        relay = UdpIn(port)
        rc, said = desk_types(desk, code, f"127.0.0.1:{relay.port}")
        print(f"the old code typed at its address: {rc} {said} (datagrams in {relay.carried[0]}, "
              f"out {relay.carried[1]})", flush=True)
        relay.close()
        relay = None
        check("the old code typed on another device at its address fails", rc != 0)
        check("and the phone paired with nobody", "paired with" not in phone_log()
              and phone_ask({"cmd": "status"}).get("identity") is None)
        check("nor did Pat's device add anyone", not [d for d in desk.ask({"cmd": "devices"}).get("devices") or []
                                              if d.get("name") != "pat-desk"])

        # The system Back on a code does the same.
        code = code_on_show()
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        idle_again("the system Back on a code")

        # 3. A code on show, and the window opened again: the code, its addresses, followed.
        code = code_on_show()
        before = main_activity()
        check("Advanced is closed before", not says(GIVE_AN_ADDRESS))
        adb("shell", "am", "start", "--activity-clear-task", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        check("the window is made again", until_true(lambda: main_activity() and main_activity() != before, 20)
              or print("  activities:", before, main_activity()))
        check("opened again, the code on show shows again", until_true(lambda: says(code), 30))
        tap_exact("Advanced")
        until(lambda: says(GIVE_AN_ADDRESS), "the addresses", 15)
        listed = sorted(n["text"] for n in screen() if AN_ADDRESS.match(n["text"]))
        given = sorted(phone_ask({"cmd": "pair-status"}).get("addrs") or [])
        print("listed:", listed, "given:", given, flush=True)
        check("and its addresses are listed under Advanced, as the service gives them", listed and listed == given)
        check("not said to be unknown", not says(ADDRESSES_UNKNOWN))
        shot("pair-stop-4-opened-again")

        # 4. Failed: the code typed wrong three times. Still followed: the page says so.
        def typed_wrong(code, port):
            relay = UdpIn(port)
            try:
                words = code.split("-")
                wrong = "-".join([words[0]] + words[2:] + words[1:2])
                for n in range(3):
                    rc, said = desk_types(desk, wrong, f"127.0.0.1:{relay.port}", secs=90)
                    print(f"wrong code {n + 1}: {rc} {said}", flush=True)
                    if phone_ask({"cmd": "pair-status"}).get("state") == "failed":
                        break
            finally:
                relay.close()
            failed = phone_ask({"cmd": "pair-status"})
            print("after the wrong codes:", failed, flush=True)
            return failed

        port = int(given[0].rsplit(":", 1)[1])
        failed = typed_wrong(code, port)
        check("the code typed wrong three times, the pairing failed", failed.get("state") == "failed")
        check("the page (followed since it opened again) says so", until_true(lambda: says(NOT_FINISHED), 20))
        # The service's reason since node 5b64bbb names no command ("…: show a new code"); the
        # page gives it as a sentence of its own after the app's line.
        why = (failed.get("error") or "").strip()
        print("the service's reason:", repr(why), flush=True)
        check("the service's reason names no command", why and "cardinal" not in why and "`" not in why)
        said = f"{NOT_FINISHED}. {why[:1].upper()}{why[1:]}{'' if why.endswith('.') else '.'}"
        check("the page gives it as said, a sentence after the line", bool(says(said)) or print("  wanted:", said))
        check("the page names no command", not says("cardinal2 pair"))
        check("and shows the code no more", not says(code))
        check("it offers Show a new code beside Back", says(SHOW_NEW_CODE) and says("Back"))
        shot("pair-stop-5-failed")

        # 5. Back clears the failure (D317): idle, no pairing in status, and not brought back.
        cleared = lambda: phone_log().count("the pairing that failed was cleared")
        before_back = cleared()
        tap_exact("Back")
        idle_again("Back on a failed pairing")
        check("the service cleared the failure (pair-stop, D317)", cleared() == before_back + 1)
        before = main_activity()
        adb("shell", "am", "start", "--activity-clear-task", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        check("the window is made again", until_true(lambda: main_activity() and main_activity() != before, 20))
        check("opened again, the start page shows, not the failure",
              until_true(lambda: says("Welcome to Cardinal Contact"), 30) and not says(NOT_FINISHED)
              and not says(SHOW_NEW_CODE))
        shot("pair-stop-6-failure-cleared")

        # 6. Failed again, on a code followed from the start: Show a new code clears it first.
        code = code_on_show()
        port = int((phone_ask({"cmd": "pair-status"}).get("addrs") or [""])[0].rsplit(":", 1)[1])
        failed = typed_wrong(code, port)
        check("failed again", failed.get("state") == "failed" and until_true(lambda: says(NOT_FINISHED), 20))
        before_new = cleared()
        tap_exact(SHOW_NEW_CODE)
        new = until(lambda: (lambda s: s.get("state") == "showing" and s.get("code") != code and s.get("code"))(
            phone_ask({"cmd": "pair-status"})), "a new code", 30)
        check("Show a new code shows one", until_true(lambda: says(new), 20) and not says(NOT_FINISHED))
        check("having cleared the failure first (pair-stop, D317)", cleared() == before_new + 1)
        shot("pair-stop-7-new-code")
        addrs = phone_ask({"cmd": "pair-status"}).get("addrs") or []
        port = int(addrs[0].rsplit(":", 1)[1])
        relay = UdpIn(port)
        rc, said = desk_types(desk, new, f"127.0.0.1:{relay.port}", admin=True, secs=180)
        print(f"the new code typed: {rc} {said} (the link's datagrams in {link.carried[0]}, "
              f"out {link.carried[1]})", flush=True)
        check("the new code pairs", rc == 0)
        check("the phone joins Pat's person",
              until_true(lambda: phone_ask({"cmd": "status"}).get("identity") == desk_id, 90))
        # The name the phone gave, as the device that added it says it.
        check("under the name offered before the failure",
              any(f'"{n}"' in said for n in offered) or print("  offered:", offered))
        check("and the phone leaves setup for Chats", until_true(lambda: says("Chats"), 60))
        shot("pair-stop-8-joined")
    finally:
        for r in (relay, link):
            if r:
                r.close()
        if forward:
            adb("forward", "--remove", f"tcp:{forward}")
        adb("reverse", "--remove", f"tcp:{desk.port}")
        print(f"{desk.name}'s last words:", (desk.home / "log").read_text(errors="replace")[-600:], flush=True)
        desk.stop()


# ---- A program of another app (ApplicationBridge.kt, applications.md) ----

PROGRAM = "network.cardinal.program"
PROGRAM_APK = HERE / "program/build/outputs/apk/debug/program-debug.apk"
# The sentence a question ends with where Android does not keep the program apart.
UNISOLATED = "Any program on this device could read all of your Cardinal data."


def certificate_of(apk):
    """The SHA-256 of the certificate an APK is signed with, small hex, as
    the SDK's apksigner says it (an APK of this minSdk has no v1 signature
    for keytool to read)."""
    tools = sorted((SDK / "build-tools").glob("*/apksigner"),
                   key=lambda p: [int(x) for x in re.findall(r"\d+", p.parent.name)])
    if not tools:
        return None
    out = subprocess.run([str(tools[-1]), "verify", "--print-certs", str(apk)], capture_output=True, text=True,
                         timeout=60).stdout
    m = re.search(r"^Signer #1 certificate SHA-256 digest: ([0-9a-f]{64})$", out, re.M)
    return m.group(1) if m else None


def program_asks(ask, wait=150, **more):
    """Runs the test app's program (program/, Ask.kt) as Android runs any
    app's: it binds to Cardinal, takes a connection, says hello and asks.
    What it learnt, by key (program, isolated, approved, spaces, error)."""
    args = ["shell", "am", "instrument", "-w", "-e", "ask", ask, "-e", "wait", str(wait - 20)]
    for k, v in more.items():
        args += ["-e", k, v]
    out = adb(*args, f"{PROGRAM}/.Ask", timeout=wait)
    said = {k: v.strip() for k, v in re.findall(r"^INSTRUMENTATION_RESULT: (\w+)=(.*)$", out, re.M)}
    print(f"the program ({ask}) said:", said or out[-600:], flush=True)
    return said


def phone_bridge(ctx):
    """A program of another app (the node's bridge, ApplicationBridge.kt):
    a second APK binds to Cardinal, says hello, and is told it is
    isolated, named by its package and signing certificate. A calendar
    started by the app's own test program, not isolated, asks with the
    sentence that any program could read it all; the other app's asks
    without it. Its question comes over the window, naming the app; the
    person picks a calendar and allows; the program lists it, and it is
    kept under its name. It puts a file there and gets it back,
    each handed over open, and is refused where it names a path (D352).
    Then it asks for two applications more, in one question, twice no, and
    no more; Settings › Applications says so, and allows one. A
    question left waiting is answered no at the end."""
    try:
        bridge_driven(ctx)
    finally:
        for q in phone_ask({"cmd": "app-questions"}).get("questions", []):
            phone_ask({"cmd": "app-answer", "id": q["id"], "yes": False})


def bridge_driven(ctx):
    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    check("the service takes other apps' programs (files/a)",
          "a" in adb("exec-out", "run-as", PACKAGE, "ls", "files").split())
    cert = certificate_of(PROGRAM_APK)
    name = f"{PROGRAM} {cert}"
    said = program_asks("hello")
    check("another app's program binds, and its hello says isolated", said.get("isolated") == "true")
    check("named by its package and its signing certificate's SHA-256 (hello program)",
          cert and said.get("program") == name or print("  certificate:", cert))
    to_people()
    # Asked here only where the part before did not run: a program is asked about once.
    p = calendar("cal-a", "new", "Bridge club")
    if until_true(lambda: asks_once("Calendar"), 8):
        check("a program of the app's own is not isolated, and its question says so",
              app_question()["what"].endswith(UNISOLATED) or print("  asked:", app_question()))
        tap_exact("Allow")
    out, ok = finished(p)
    check("allowed, it starts Bridge club", ok)
    import threading
    result = {}
    t = threading.Thread(target=lambda: result.update(program_asks("approve")))
    t.start()
    until(lambda: asks_once("Test calendar"), "the other app's question", 60)
    q = app_question()
    print("its question:", q, flush=True)
    check("its question is under its name, with what is there (app question program)",
          q.get("asks") == "applications" and q.get("program") == name
          and "Bridge club" in [s["name"] for a in q.get("applications") or [] for s in a["spaces"]])
    check("and does not say that any program could read it all", q.get("what") and UNISOLATED not in q["what"])
    check("the window names the app and its package, not a file",
          says(PROGRAM) and not says(cert or "-") or print("  ", [n["text"] for n in screen() if PROGRAM in n["text"]]))
    check("and shows the service's words", says(q["what"]))
    shot("bridge-1-question")
    tap_exact(CHOOSE_WHICH)
    for s in q["applications"][0]["spaces"]:
        if s["name"] != "Bridge club":
            seek_tap(s["name"], exact=True)
    tap_exact("Allow")
    t.join(120)
    check("allowed, the program is approved for the one picked", result.get("approved") not in (None, "nothing")
          or print("  ", result))
    check("and lists it, to change", "Bridge club (change)" in result.get("spaces", "").split(" | "))
    approvals = phone_ask({"cmd": "approvals"}).get("approvals", [])
    check("it is kept under its name, with Bridge club alone",
          [[s["name"] for s in a["spaces"] if s.get("given")] for a in approvals
           if a["program"] == name and a.get("all") is not None and not a["revoked"]] == [["Bridge club"]]
          or print("  approvals:", approvals))
    again = program_asks("hello")
    check("a later connection of the same app is the same program, approved",
          again.get("program") == name and not again.get("error"))
    # D352: it hands over its own files open, and a path is refused, though it is one Cardinal could open.
    secret = f"/data/user/0/{PACKAGE}/files/cardinal/config.toml"
    kept = adb("exec-out", "run-as", PACKAGE, "cat", secret)
    said = program_asks("files", path=secret)
    check("it puts a file of its own, handed over open, and gets the same back",
          said.get("put") == "300000" and said.get("got") == "the same" or print("  ", said))
    check("a file named by its path is refused, to read and to write",
          all("(error 2)" in said.get(k, "") for k in ("by_path", "to_path")) or print("  ", said))
    check("and Cardinal's own file is as it was", kept and adb("exec-out", "run-as", PACKAGE, "cat", secret) == kept)
    more_applications(name)
    to_people()


def document(title, sentence):
    """An application's document, of one kind of thing with its words."""
    field = {1: 1, 2: "what", 3: 1}
    thing = {1: 1, 2: "thing", 3: [0], 5: [field]}
    whole = cardinal_api.Record({0: 14, 1: title, 2: sentence, 4: {1: True, 2: 0}, 5: [thing], 6: "A thing is one thing.\n"})
    return cardinal_api.encode(whole).hex()


def more_applications(program):
    """The other app, with two applications more: one question for both,
    refused twice and asked no more, and one of them allowed in Settings."""
    import threading
    documents = ",".join((document("Chores", "What is to be done, by whom, and when."),
                          document("Recipes", "Your recipes, and what you change in them.")))
    for n in range(2):
        result = {}
        t = threading.Thread(target=lambda: result.update(program_asks("approve", document=documents, name="Lists")))
        t.start()
        until(lambda: asks_once("Lists"), "the question for two more", 60)
        check("one question has both, each with its own sentence, and not what is answered already",
              all(says(w) for w in ("Chores", "What is to be done, by whom, and when.", "Recipes",
                                    "Your recipes, and what you change in them.")) and not says("Bridge club"))
        if n == 0:
            shot("bridge-2-two-more")
            sizes("bridge-2-two-more", ["Chores", "Recipes", "Your recipes, and what you change in them.", "Allow"])
        tap_exact("Don't allow")
        t.join(120)
        check("no", result.get("approved") == "nothing" or print("  ", result))
    check("after a second no, it is told no and nobody is asked",
          program_asks("approve", document=documents, name="Lists").get("approved") == "nothing" and not app_question())
    to_program("Test calendar")
    check("what it was allowed is on its page", end_of("Calendar") == "Some")
    to_program("Lists")
    check("and what it asked for by another name on that one's, refused, as none",
          end_of("Chores") == "None" and end_of("Recipes") == "None" and not says("Take everything back"))
    shot("bridge-3-settings")
    tap_exact("Recipes")
    check("the refused one says why", until_true(lambda: says("You said no, and it does not ask any more."), 10))
    tap_exact("All, now and later")
    check("and is allowed there", until_true(lambda: any(
        a["program"] == program and a.get("title") == "Recipes" and a.get("all") and not a["revoked"]
        for a in phone_ask({"cmd": "approvals"})["approvals"]), 20)
        and until_true(lambda: not says("You said no, and it does not ask any more."), 10))
    documents = ",".join(reversed(documents.split(",")))
    check("as the program is told", program_asks("approve", document=documents, name="Lists").get("approved") == "yes")


class SamsProgram:
    """A program of Sam's at the application interface of his own service
    (apps.md), which implements the calendar the test app does: it starts
    calendars and shares them, with Sam's yes given for him."""
    def __init__(self, sam, document=None, name="Sam's calendar"):
        self.sam = sam
        self.s = cardinal_api.connect(sam.sock.with_name(sam.sock.name + "-apps"), 60)
        document = document or (HERE / "program/src/main/assets/calendar.document").read_bytes()
        self.app = self.ask({0: 1, 1: name, 2: [document]})[4][0]

    def ask(self, rec, yes=None):
        self.s.send(cardinal_api.encode(cardinal_api.Record(rec)))
        # What it asks for once (D366) brings a question the first time alone.
        end = time.time() + 40
        while yes is not None and time.time() < end and not select.select([self.s], [], [], 0.2)[0]:
            q = (self.sam.ask({"cmd": "app-questions"}).get("questions") or [None])[0]
            if q:
                self.sam.ask({"cmd": "app-answer", "id": q["id"], "yes": True, **yes})
        r = cardinal_api.decode(cardinal_api.receive(self.s))
        if r[0] != 0:
            raise SystemExit(f"Sam's program: {r}")
        return r

    def shares(self, name, who):
        """Starts a calendar and shares it with `who`, to change; its handle."""
        space = self.ask({0: 4, 1: self.app, 2: name}, {})[2]
        self.ask({0: 11, 1: space}, {"people": [who], "role": "writer"})
        return space

    def hands_on(self, space, to):
        """Asks to hand it on to the member called `to`, Sam stepping out."""
        them = next(m[1] for m in self.ask({0: 6, 1: space}).get(2) or [] if m.get(2) == to)
        self.ask({0: 16, 1: space, 2: them}, {})

    def cooks(self, space, name, photo=None):
        """Writes a recipe, with the file at `photo` where given; its node."""
        fields = {1: name}
        if photo:
            fields[2] = self.ask({0: 9, 1: space, 2: str(photo)})[2]
        op = cardinal_api.Record({0: 32, 1: 1, 2: bytes(16), 3: "", 4: cardinal_api.Record(fields)})
        return self.ask({0: 8, 1: space, 2: [op]})[2][0]

    def copies(self, space, to, node=None, called=None, holds=None):
        """Sends a copy of a space, or of the one thing `node` in it, called that, to the conversation he calls `to`."""
        rec = {0: 18, 1: space, 2: node, 3: called, 4: holds}
        self.s.send(cardinal_api.encode(cardinal_api.Record({k: v for k, v in rec.items() if v is not None})))
        asked = lambda: next((q for q in self.sam.ask({"cmd": "app-questions"}).get("questions") or [] if q["asks"] == "send-copy"), None)
        q = until(asked, "Sam's question", 40)
        where = next(x["space"] for x in q["spaces"] if x["name"] == to)
        self.sam.ask({"cmd": "app-answer", "id": q["id"], "yes": True, "space": bytes.fromhex(where)})
        r = cardinal_api.decode(cardinal_api.receive(self.s))
        if r[0] != 0:
            raise SystemExit(f"Sam's program: {r}")

    def role(self, space, name):
        return next((m.get(3) for m in self.ask({0: 6, 1: space}).get(2) or [] if m.get(2) == name), None)

    def ended(self, space):
        """Whether his program is told it ended."""
        return any(s[1] == space and s.get(6) for s in self.ask({0: 5}).get(2) or [])

    def left(self, space):
        """The names of those who left it."""
        return [m.get(2) for m in self.ask({0: 6, 1: space}).get(2) or [] if m.get(5)]


def in_front():
    """The package of the window in front of the person."""
    out = adb("shell", "dumpsys", "activity", "activities", timeout=40)
    m = re.search(r"(?:topResumedActivity|mResumedActivity)[=:]\s*ActivityRecord\{\S+ \S+ ([\w.]+)/", out)
    return m[1] if m else None


def the_app_asks(ask, **more):
    """The test app, opened as an app is, asks and brings Cardinal up."""
    extras = [x for k, v in {"ask": ask, **more}.items() for x in ("--es", k, f"'{v}'")]
    adb("shell", "am", "start", "-n", f"{PROGRAM}/.Screen", *extras)


def phone_shared_spaces(ctx):
    """Spaces of applications that somebody shares (D320, D321), and the way
    back to the app that asked. Sam's program shares Harvest with the phone,
    where no app uses Cardinal: a notification says so, its card on Chats
    says who shares what and in which application, and Join opens it here,
    under Apps (D372). The test app asks to start Seedlings:
    Cardinal comes up, and once answered the app is in front again, which is
    given Harvest too; asked while the person opened Cardinal themselves,
    Cardinal stays. A second one Sam shares is joined and is in that app; Sam
    asks the phone to look after it, refused and then taken on. No
    thanks to a third puts it away for good. Then leaving, from Settings ›
    Applications: one that nobody else is in, one of Sam's, which he sees,
    and one shared from here, whose owner says who looks after it. Last, on
    a phone with no contacts, a share says why nobody can be picked, with
    Invite someone."""
    sam, them = ctx["sam"], ctx["them"]
    name = sam_called()
    who = until(lambda: next((c["identity"] for c in sam.ask({"cmd": "contacts"})["contacts"] if c["name"] == them), None),
                "Sam knows the phone", 30)
    prog = SamsProgram(sam)
    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    offers = lambda: [o["name"] for o in phone_ask({"cmd": "app-offers"}).get("offers", [])]
    taken = lambda n: next((t for t in phone_ask({"cmd": "app-taken"}).get("taken", []) if t["name"] == n), None)
    told = lambda n: any(f"{name} wants to share {n} with you" in x["body"] for x in notices())

    to_people()
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    harvest = prog.shares("Harvest", who)
    check("a calendar Sam shares is told of in a notification, with who and what",
          until_true(lambda: told("Harvest"), 60) or print("  notices:", [n["body"][:400] for n in notices()]))
    adb("shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(1.5)
    shot("spaces-1-notification")
    tap(f"{name} wants to share Harvest with you")
    line = f"{name} wants to share Harvest with you."
    check("which opens Chats, where its card says who shares what, and in which application",
          until_true(lambda: says(line) and says("New chat"), 20))
    check("and the application's own sentence", says("Calendar: Events, shared with the people you choose"))
    check("and it offers Join and No thanks, with nothing of an app to find",
          says("Join") and says("No thanks") and not says("No app on this phone"))
    check("its notification is gone, the card being on the screen", until_true(lambda: not told("Harvest"), 15))
    shot("spaces-2-card")
    tap_exact("Join")
    check("Join takes it, for every device (app-taken)", until_true(lambda: taken("Harvest"), 20))
    check("and it is open, under Apps", until_true(lambda: says("More") and says("Harvest"), 20))
    check("the card is gone", not offers())
    shot("spaces-3-joined")
    to_thing("Calendar", "Harvest")
    check("Settings › Applications has it among the person's things, and no program that may see it",
          says(f"{name} · Owner") and says("Programs that may see it") and says("None") and says("Leave…"))
    shot("spaces-4-settings")

    to_people()
    the_app_asks("new-space", space="Seedlings")
    until(lambda: asks_once("Test calendar"), "the app's question, over Cardinal's window", 60)
    check("the app brings Cardinal up for its question", in_front() == PACKAGE)
    check("which says that there is one already", says("You have 1 already."))
    shot("spaces-5-question")
    tap_exact("Don't allow")
    check("a no goes back to it", until_true(lambda: in_front() == PROGRAM, 15) and until_true(lambda: says("error="), 10))
    the_app_asks("new-space", space="Seedlings")
    until(lambda: asks_once("Test calendar"), "its question again", 60)
    tap_exact("Allow")
    check("answered, the app that asked is in front again", until_true(lambda: in_front() == PROGRAM, 15)
          or print("  in front:", in_front()))
    check("and has its answer, and the one Sam shared too",
          until_true(lambda: says("approved=") and says("Harvest (change)") and says("Seedlings (change)"), 20)
          or print("  it says:", [n["text"] for n in screen()]))
    shot("spaces-6-back")
    the_app_asks("new-space", space="Tools")
    check("the next one is started with nothing asked, and the app stays in front",
          until_true(lambda: says("Tools (change)"), 20) and in_front() == PROGRAM and not app_question())
    # The person opens Cardinal, and an app asks from behind: they stay.
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    to_people()
    import threading
    t = threading.Thread(target=lambda: program_asks("share", space="Tools"))
    t.start()
    until(lambda: says("Share Tools"), "a question from behind", 60)
    tap_exact("Cancel")
    t.join(60)
    time.sleep(2)
    check("asked while the person had opened Cardinal, Cardinal stays in front", in_front() == PACKAGE)

    pruning = prog.shares("Pruning", who)
    until(lambda: says(f"{name} wants to share Pruning with you."), "the second one's card", 60)
    tap_exact("Join")
    check("joined, it is open here, and in that app at once", until_true(lambda: says("More") and says("Pruning"), 20)
          and until_true(lambda: (taken("Pruning") or {}).get("programs") == ["Test calendar"], 15) or print("  taken:", taken("Pruning")))
    to_people()
    # Sam asks the phone to look after it, and steps out of it by that.
    asks = f"{name} wants to hand Pruning to you and step out of it. You would look after it. Take it on?"
    until(lambda: any(m.get(2) == them for m in prog.ask({0: 6, 1: pruning}).get(2) or []), "Sam's program sees the phone in it", 60)
    prog.hands_on(pruning, them)
    check("asked to look after one, a card says who asks, and that he steps out",
          until_true(lambda: says(asks), 60) and says("Take it on") and says("No thanks"))
    shot("spaces-6-take-on")
    tap_exact("No thanks")
    check("a no is said, and the card goes", until_true(lambda: says("You said no to taking Pruning on."), 10)
          and until_true(lambda: not says(asks), 20))
    check("and it stays Sam's", not prog.ended(pruning))
    prog.hands_on(pruning, them)
    until(lambda: says(asks), "asked again", 60)
    tap_exact("Take it on")
    check("Take it on says so, and the card goes", until_true(lambda: says("You are taking Pruning on."), 10)
          and until_true(lambda: not says(asks), 30))
    check("Sam's program is told that his ended", until_true(lambda: prog.ended(pruning), 120))
    prog.shares("Frost dates", who)
    until(lambda: says(f"{name} wants to share Frost dates with you."), "the third one's card", 60)
    tap_exact("No thanks")
    check("No thanks puts it away", until_true(lambda: not offers() and not says("Frost dates"), 20) and not taken("Frost dates"))

    # Shared from here: Sam is picked, to change it, which is what the application suggests or not.
    the_app_asks("share", space="Tools")
    until(lambda: says("Share Tools"), "the share question", 60)
    check("a share says what they will see", says("Whoever you share it with will see Tools's whole history"))
    tap_exact(name)
    seek_tap("They can see and change it", exact=True)
    shot("spaces-7-share")
    tap_exact("Share")
    check("shared, the app is in front again", until_true(lambda: in_front() == PROGRAM, 15))
    check("and Sam is offered it", until_true(lambda: [o for o in sam.ask({"cmd": "app-offers"}).get("offers", [])
                                                       if o["name"] == "Tools"], 60))

    def leaving(what):
        """Leave…, or Delete… of what nobody else is in, on its page in Settings › Applications."""
        on_its_page("Calendar", what, "Delete…" if what == "Seedlings" else "Leave…")

    to_kind("Calendar")
    check("the one taken on is listed once, by the id it has now",
          len([n for n in screen() if n["text"] == "Pruning"]) == 1)
    leaving("Seedlings")
    check("one that nobody else is in is deleted, and says so", until_true(lambda: says("Delete Seedlings?"), 10)
          and says(DELETE_SAYS))
    shot("spaces-8-leave-alone")
    tap_exact("Delete")
    check("deleted, no app has it", until_true(lambda: "Seedlings" not in program_asks("hello").get("spaces", "Seedlings"), 20))
    leaving("Harvest")
    check("leaving one of Sam's says that he keeps it", until_true(lambda: says("Leave Harvest?"), 10)
          and says(f"The others keep it. To come back, {name} would have to add you again.")
          and not says("Who looks after it?"))
    shot("spaces-9-leave-sams")
    tap_exact("Leave")
    check("Sam sees it", until_true(lambda: prog.left(harvest), 60))
    leaving("Tools")
    check("its owner is told who looks after it, where there is one alone", until_true(lambda: says("Leave Tools?"), 10)
          and says("Who looks after it?") and says(name))
    shot("spaces-10-who-looks-after")
    tap_exact("Leave")
    check("Sam looks after it then", until_true(lambda: says(f"{name} looks after it now"), 15))
    shot("spaces-11-after")

    # A phone with nobody on it yet.
    phone_put_on_afresh()
    first_device("Nora")
    the_app_asks("new-space", space="Shopping")
    until(lambda: asks_once("Test calendar"), "the question", 60)
    tap_exact("Allow")
    until(lambda: in_front() == PROGRAM, "the app again", 15)
    the_app_asks("share", space="Shopping")
    until(lambda: says("Share Shopping"), "the share question", 60)
    check("with no contacts, a share says why there is nobody to pick",
          says("You have no contacts yet, so there is nobody to share it with."))
    check("and offers no Share that cannot be pressed", not [n for n in screen() if n["text"] == "Share"]
          and says("Invite someone") and says("Not now"))
    shot("spaces-12-nobody")
    tap_exact("Invite someone")
    check("Invite someone leads to the invitation, in Cardinal",
          until_true(lambda: says("Create the invitation") or says("invitation"), 10) and in_front() == PACKAGE)
    shot("spaces-13-invite")


DELETE_SAYS = "You can bring it back for 30 days."
BACK_SAYS = "The others keep it. You can come back for 30 days."
LONG_NAME = "Everything we cook when the whole family comes to stay"


def recipes():
    """The document of Recipes: a recipe has its name, and may have a photo."""
    fields = [{1: 1, 2: "name", 3: 1}, {1: 2, 2: "photo", 3: 8}]
    whole = cardinal_api.Record({0: 14, 1: "Recipes", 2: "The dishes you cook.", 4: {1: True, 2: 1},
                                 5: [{1: 1, 2: "recipe", 3: [0], 5: fields}], 6: "A recipe is one dish.\n"})
    return cardinal_api.encode(whole)


def identity_at(p, name):
    """The identity `p` knows someone by."""
    return until(lambda: next((c["identity"] for c in p.ask({"cmd": "contacts"})["contacts"] if c["name"] == name), None),
                 f"{p.name} knows {name}", 30)


def back_with(line):
    """The app that asked is in front again, and has its answer."""
    return (until_true(lambda: in_front() == PROGRAM, 20) and until_true(lambda: says(line), 20)
            or print("  in front:", in_front(), [n["text"] for n in screen()]))


def what_the_app_says():
    adb("shell", "am", "start", "-n", f"{PROGRAM}/.Screen")
    time.sleep(2)
    print("  the app says:", [n["text"] for n in screen() if n["text"]], flush=True)


def greyed(words):
    """Whether the button that says this cannot be pressed."""
    xml = adb("shell", "cat", "/sdcard/ui.xml", timeout=20) if screen() else ""
    m = re.search(rf'<node[^>]*text="{re.escape(words)}"', xml)
    before = xml[:m.start()].rfind("<node") if m else -1
    return m is not None and 'enabled="false"' in xml[before:m.end() + 400].split("/>")[0]


def phone_leaving(ctx):
    """Deleting or leaving at an app's asking (D367). The test app starts
    Shopping and asks to delete it: Cardinal comes up with Delete Shopping?,
    Cancel goes back with nothing changed, and Delete with it gone. Tools,
    shared with Sam and Lea, is left: somebody has to look after it, and the
    phone, through which the two reached each other, says that they may lose
    touch. One of Sam's is left with nothing to choose. One left elsewhere
    meanwhile takes its question away. Settings › Applications asks the same
    question in the same words. The largest text, and a narrow phone."""
    sam, them = ctx["sam"], ctx["them"]
    name, lea = sam_called(), with_lea(ctx)
    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    prog = SamsProgram(sam)
    to_people()
    the_app_asks("new-space", space="Shopping")
    until(lambda: asks_once("Test calendar"), "the app's question", 60)
    tap_exact("Allow")
    until(lambda: in_front() == PROGRAM and says("Shopping (change)"), "Shopping", 30)

    the_app_asks("leave", space="Shopping")
    check("asked to delete what nobody else is in, Cardinal comes up and says so",
          until_true(lambda: says("Delete Shopping?"), 40) and in_front() == PACKAGE)
    check("with what deleting does, Delete and Cancel, and who asks", says(DELETE_SAYS) and says("Delete") and says("Cancel")
          and says(f"Asked by the app Test calendar ({PROGRAM})"))
    shot("leave-1-delete")
    sizes("leave-1-delete", ["Delete Shopping?", DELETE_SAYS, "Delete", "Cancel"])
    tap_exact("Cancel")
    check("Cancel goes back to the app, with nothing changed", back_with("left=no") and says("Shopping (change)"))
    the_app_asks("leave", space="Shopping")
    until(lambda: says("Delete Shopping?"), "the question again", 40)
    tap_exact("Delete")
    check("Delete deletes it, and goes back", back_with("left=yes") and not says("Shopping (change)"))
    shot("leave-2-deleted")

    # Shared with two who know each other only through the phone.
    the_app_asks("new-space", space="Tools")
    until(lambda: says("Tools (change)"), "Tools", 30)
    ids = [phone_id(name), phone_id("Lea")]
    program_shares("Tools", ids)
    for p in (sam, lea):
        offer = until(lambda: next((o for o in p.ask({"cmd": "app-offers"}).get("offers", []) if o["name"] == "Tools"), None),
                      f"{p.name} is offered Tools", 60)
        p.ask({"cmd": "app-join", "space": offer["space"], "reach": False})
    tools = until(lambda: next((x[1] for x in prog.ask({0: 5}).get(2) or [] if x.get(2) == "Tools"), None)
                  or prog.ask({0: 3, 2: True, 3: prog.app}, {}) and None, "Sam's program has Tools", 60)
    until(lambda: {m.get(2) for m in prog.ask({0: 6, 1: tools}).get(2) or []} >= {them}, "Sam's program sees who is in it", 60)
    time.sleep(3)
    the_app_asks("leave", space="Tools")
    check("one that others keep is left, not deleted", until_true(lambda: says("Leave Tools?"), 40)
          and says(BACK_SAYS) and not says(DELETE_SAYS))
    check("with nobody left to look after it, the person says who", says("Who looks after it?") and says(name) and says("Lea"))
    check("and may not leave before", greyed("Leave"))
    shot("leave-3-who")
    sizes("leave-3-who", ["Leave Tools?", "Who looks after it?", name, "Lea", "Leave", "Cancel"])
    seek_tap(name, exact=True)
    warns = lambda: says("may lose touch with each other here.")
    already = bool(warns())
    tap_exact("Leave")
    if not already and not until_true(lambda: warns() or in_front() == PROGRAM, 15):
        print("  neither warned nor left:", [n["text"] for n in screen()], flush=True)
    if warns() and in_front() == PACKAGE:
        check("told first who may lose touch, with the choice made kept", says("Leave Tools?") and not greyed("Leave"))
        shot("leave-4-touch")
        tap_exact("Leave")
    check("left, the app is in front", back_with("left=yes"))
    print("  warned of losing touch:", "with the question" if already else "after Leave", flush=True)
    check("and Sam looks after it", until_true(lambda: prog.role(tools, "Sam") in ("admin", "owner")
                                               or prog.role(tools, "You") in ("admin", "owner"), 60)
          or print("  members:", prog.ask({0: 6, 1: tools}).get(2)))

    who = identity_at(sam, them)
    harvest = prog.shares("Harvest", who)
    to_people()
    until(lambda: says(f"{name} wants to share Harvest with you"), "Sam's", 60)
    tap_exact("Join")
    until(lambda: "Harvest" in program_asks("hello").get("spaces", ""), "the app has Harvest", 30)
    the_app_asks("leave", space="Harvest")
    check("one of Sam's asks for nobody", until_true(lambda: says("Leave Harvest?"), 40)
          and says(f"The others keep it. To come back, {name} would have to add you again.")
          and not says("Who looks after it?"))
    shot("leave-5-sams")
    # Left on another device of theirs, or by another window, meanwhile.
    print("  left by another window:", phone_ask({"cmd": "app-leave", "space": space_called("Harvest")}), flush=True)
    check("left elsewhere meanwhile, its question goes", until_true(lambda: not says("Leave Harvest?"), 30)
          and not phone_ask({"cmd": "app-questions"}).get("questions"))
    check("and Sam sees it", until_true(lambda: prog.left(harvest), 60))

    the_app_asks("new-space", space="Diary")
    until(lambda: says("Diary (change)"), "Diary", 30)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    on_its_page("Calendar", "Diary", "Delete…")
    check("from Settings, the same question", until_true(lambda: says("Delete Diary?"), 10) and says(DELETE_SAYS)
          and not says("Asked by"))
    shot("leave-6-settings")
    tap_exact("Cancel")
    check("Cancel leaves it", not says("Delete Diary?") and says("Diary"))
    tap_exact("Delete…")
    until(lambda: says("Delete Diary?"), "the question again", 10)
    tap_exact("Delete")
    check("deleted, it says so, and its page closes", until_true(lambda: says("You deleted Diary. It is under Recently deleted."), 10)
          and until_true(lambda: not [n for n in screen() if n["text"] == "Diary"], 15))
    shot("leave-7-settings-after")


YOUR_NAME = "Your name for it"
RENAME_SAYS = "The others keep their own name for it. If you share it with someone new, they get this name."


def phone_renaming(ctx):
    """The person's own name for what an app keeps (D370), in Settings ›
    Applications. Diary, which nobody else is in, is renamed with nothing said
    of others, and not to nothing; Tools, which Sam is in, only with what its
    name does said first, and Sam's keeps its own. A second device of the
    phone's person, on this computer, sees both, and what it renames the phone
    shows, in the list and in questions that wait to share, to send a copy and
    to leave. Of two called Lists, it is the one tapped. The largest text, and
    a narrow phone."""
    sam, them = ctx["sam"], ctx["them"]
    name, doc = sam_called(), recipes()
    asks = lambda ask, **more: the_app_asks(ask, document=doc.hex(), **more)
    second = Person(ctx["root"], "Desk")
    try:
        paired_to_phone(second)
        renames(ctx, sam, them, name, second, asks, SamsProgram(sam, doc, "Sam's lists"))
    finally:
        second.stop()


def paired_to_phone(second):
    """`second`, on this computer, becomes a device of the phone's person."""
    adb("reverse", f"tcp:{second.port}", f"tcp:{second.port}")
    shown = second.ask({"cmd": "pair-show", "device": "desk"})
    showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
    phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)
    me = phone_ask({"cmd": "status"}).get("identity")
    until(lambda: second.ask({"cmd": "status"}).get("identity") == me, "the second device pairs", 90)


def renames(ctx, sam, them, name, second, asks, prog):
    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    to_people()
    asks("new-space", space="Diary")
    until(lambda: asks_once("Test calendar"), "the app's question", 60)
    tap_exact("Allow")
    until(lambda: in_front() == PROGRAM and says("Diary (change)"), "Diary", 30)
    asks("new-space", space="Tools")
    until(lambda: says("Tools (change)"), "Tools", 30)
    asks("write", space="Tools", thing="Spade")
    until(lambda: says("Spade"), "Spade is written", 30)
    diary, tools = space_called("Diary"), space_called("Tools")
    asks("share", space="Tools")
    q = until(lambda: next((q for q in phone_ask({"cmd": "app-questions"}).get("questions", []) if q["asks"] == "share"), None),
              "the share question", 40)
    phone_ask({"cmd": "app-answer", "id": q["id"], "yes": True, "people": [phone_id(name)], "role": "writer"})
    offer = until(lambda: next((o for o in sam.ask({"cmd": "app-offers"}).get("offers", []) if o["name"] == "Tools"), None),
                  "Sam is offered Tools", 60)
    sam.ask({"cmd": "app-join", "space": offer["space"], "reach": False})
    prog.ask({0: 3, 2: True, 3: prog.app}, {})
    sams = lambda: [x.get(2) for x in prog.ask({0: 5}).get(2) or []]
    until(lambda: "Tools" in sams(), "Sam's program has Tools", 60)

    def on_second(space):
        """What the person's other device calls it."""
        r = second.ask({"cmd": "approvals"})
        return next((x["name"] for a in r.get("approvals", []) for x in a.get("spaces") or [] if x["space"] == space), None)

    def typed(text):
        """Over the name there, all of which is chosen."""
        for piece in (text[at:at + 24].replace(" ", "%s") for at in range(0, len(text), 24)):
            adb("shell", "input", "text", "'" + piece + "'")
        time.sleep(0.6)

    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    to_thing("Recipes", "Diary")
    shot("rename-1-list")
    seek_tap("Rename…", exact=True)
    check("Rename… beside Delete… asks for the person's name for it",
          until_true(lambda: says("Rename Diary") and says(YOUR_NAME), 10))
    check("nobody else in it, nothing is said of others", not says(RENAME_SAYS))
    adb("shell", "input", "keyevent", "67")
    time.sleep(0.6)
    check("an empty name cannot be given", greyed("Rename"))
    shot("rename-2-empty")
    typed("Journal")
    shot("rename-3-typed")
    tap_exact("Rename")
    check("renamed, and its page says so", until_true(lambda: says("Journal") and not says("Rename Diary"), 15)
          and not [n for n in screen() if n["text"] == "Diary"])
    on_its_page("Recipes", "Tools", "Rename…")
    check("of one Sam is in, whom the name reaches is said before it is given",
          until_true(lambda: says("Rename Tools") and says(RENAME_SAYS) and says("Rename"), 10))
    shot("rename-4-others")
    sizes("rename-4-others", ["Rename Tools", RENAME_SAYS, "Rename", "Cancel"])
    tap_exact("Cancel")
    check("Cancel leaves it", until_true(lambda: not says("Rename Tools"), 10) and bool(says("Tools")))
    seek_tap("Rename…", exact=True)
    until(lambda: says("Rename Tools"), "the question again", 10)
    typed("For the party")
    tap_exact("Rename")
    check("renamed", until_true(lambda: says("For the party") and not says("Rename Tools"), 15))
    time.sleep(3)
    check("Sam's is called what it was", "Tools" in sams() and "For the party" not in sams())
    second.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
    saw = until_true(lambda: on_second(diary) == "Journal" and on_second(tools) == "For the party", 90)
    check("the person's other device has both names", saw or print("  there:", second.ask({"cmd": "approvals"})))
    to_kind("Recipes")
    second.ask({"cmd": "app-rename", "space": diary, "name": "Notes"})
    check("renamed there, the phone has it, as it is looked at", until_true(lambda: says("Notes") and not says("Journal"), 60))
    shot("rename-5-from-the-other")

    # A question waits while the other device renames what it is about.
    was = "For the party"
    for n, (ask, title) in enumerate((("share", "Share {}"), ("send-copy", "Send a copy of {}"), ("leave", "Leave {}?"))):
        now = f"Shed {n + 1}"
        asks(ask, space=was)
        check(f"{ask}: asked by the name it has", until_true(lambda: says(title.format(was)), 40) or what_the_app_says())
        second.ask({"cmd": "app-rename", "space": tools, "name": now})
        check("renamed while it waits, the question has the new name",
              until_true(lambda: says(title.format(now)) and not says(title.format(was)), 60))
        if ask == "share":
            check("and so has what they will see", says(f"{now}'s whole history"))
        shot(f"rename-6-asked-{n + 1}")
        tap_exact("Cancel")
        check("and Cancel is a no still", until_true(lambda: in_front() == PROGRAM, 20)
              and not phone_ask({"cmd": "app-questions"}).get("questions"))
        was = now

    # Two of one name.
    for _ in range(2):
        asks("new-space", space="Lists")
        time.sleep(4)
    both = lambda: [x["space"] for a in phone_ask({"cmd": "approvals"})["approvals"]
                    for x in a.get("spaces") or [] if x["name"] == "Lists"]
    ids = until(lambda: len(set(both())) == 2 and set(both()), "two called Lists", 30)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    on_its_page("Recipes", "Lists", "Rename…")
    until(lambda: says("Rename Lists"), "the question", 10)
    typed("Second")
    tap_exact("Rename")
    until(lambda: len(set(both())) == 1, "one renamed", 20)
    tap("Back")
    check("one of two called the same is renamed, and one is not",
          until_true(lambda: seek("Second", 8, exact=True) and seek("Lists", 8, exact=True), 20))
    renamed = (ids - set(both())).pop()
    seek_tap("Second", exact=True)
    seek_tap("Rename…", exact=True)
    until(lambda: says("Rename Second"), "the question", 10)
    typed("Lists")
    tap_exact("Rename")
    until(lambda: len(set(both())) == 2, "one name again", 20)
    tap("Back")
    second.ask({"cmd": "app-rename", "space": renamed, "name": "Kept"})
    check("and the one renamed is the one the other device renames", until_true(lambda: seek("Kept", 4, exact=True), 60)
          and set(both()) == ids - {renamed})
    shot("rename-7-two")

    second.ask({"cmd": "app-rename", "space": tools, "name": LONG_NAME})
    until(lambda: seek(LONG_NAME, 8, exact=True), "the long name", 60)
    sizes("rename-8-list", [LONG_NAME])
    seek_tap(LONG_NAME, exact=True)
    sizes("rename-9-thing", ["Who is in it", "Programs that may see it", "Rename…", "Leave…"])


def phone_deleted(ctx):
    """Recently deleted (D369), in Settings › Applications, with a second device of
    the phone's person on this computer. Nothing there says so. Bread, deleted
    at the app's asking, is there with its days, and Bring back gives it to
    the app again with what was in it; deleted from Settings, it comes back
    when the other device brings it back. Erase now asks for the 24 words:
    hidden, wrong ones refused with nothing erased, the right ones erase it
    from both, and stay in no file and no log. One of Sam's names him, and has
    no Bring back; one shared with him adds the phone to it again; one he took
    the phone out of is deleted and brought back to read. With a day of a
    second on the phone, its days run out, and the other device, whose days
    are long, brings it back to it. The largest text, and a narrow phone. No
    picture is taken while the words are typed."""
    sam, them = ctx["sam"], ctx["them"]
    name, doc = sam_called(), recipes()
    asks = lambda ask, **more: the_app_asks(ask, document=doc.hex(), **more)
    second = Person(ctx["root"], "Desk")
    try:
        paired_to_phone(second)
        second.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
        deletes(ctx, sam, them, name, second, asks, SamsProgram(sam, doc, "Sam's lists"), doc)
    finally:
        phone_environment()
        second.stop()


FACES = Path(__file__).resolve().parent / "faces"
WHO_SEES_YOU = ("Your contacts see your name and picture, unless they picked others for you. "
                "Nobody else does, but for the name on an invitation or in a group.")
SEEN_SOON = "Your contacts will see it soon."
SEEN_SOON_COPY = SEEN_SOON + " They may keep a copy of the old picture."


def on_her_side(root):
    """A face as a camera held on its side keeps it: a note says to turn it."""
    import struct
    jpeg = (FACES / "ana-on-her-side.jpg").read_bytes()
    exif = b"Exif\0\0MM\0*" + struct.pack(">IHHHIHHI", 8, 1, 0x112, 3, 1, 6, 0, 0)
    out = Path(root) / "ana.jpg"
    out.write_bytes(jpeg[:2] + b"\xff\xe1" + struct.pack(">H", len(exif) + 2) + exif + jpeg[2:])
    return out


def phone_own_picture(ctx):
    """A person's own picture (D371), with drawn faces that are nobody's
    (scripts/faces). In Settings, one a camera held on its side is chosen: it
    is cut upright, dragged, turned; Cancel changes nothing; used, it is what
    the service takes, and Sam has it as theirs. One from the phone's own
    camera app, on the emulator's drawn scene. Changed, with the name, Sam has
    both. No picture, and one that says it is larger than any, are said to be.
    Then Sam's own: Their picture, Use this picture, which keeps it when he
    changes his, Use theirs again; one damaged on the phone shows his initial.
    Taken away, Sam has none. In a group the person has their own beside
    them. The largest text, and a narrow phone."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    home = adb("exec-out", "run-as", PACKAGE, "pwd").strip() + "/files"

    def put(path):
        """`path` is what the picker gives."""
        adb("push", str(path), "/data/local/tmp/face")
        adb("shell", f"run-as {PACKAGE} sh -c 'cp /data/local/tmp/face files/face; echo {home}/face > files/pick-picture'")

    def pulled(path):
        return subprocess.run(["adb", "-s", SERIAL, "exec-out", "run-as", PACKAGE, "cat", path],
                              capture_output=True, timeout=20).stdout

    mine = lambda: phone_ask({"cmd": "my-picture"}).get("picture")
    mine_bytes = lambda: pulled(mine()) if mine() else b""
    # By their identity: the name changes.
    known = next(c["identity"] for c in sam.ask({"cmd": "contacts"})["contacts"] if them in (c["name"], c.get("suggested")))
    hers = lambda: next(c for c in sam.ask({"cmd": "contacts"})["contacts"] if c["identity"] == known)

    def sam_has(picture, secs=150):
        return until_true(lambda: Path(hers()["picture"]).read_bytes() == picture and hers()["own_picture"] is False, secs)

    def cutting():
        until(lambda: says("Your picture, cut") and says("Use"), "the window that cuts it", 20)
        return next(n for n in screen() if n["desc"] == "Your picture, cut")["box"]

    def choose():
        if mine():
            tap_exact("Change your picture")
        tap_exact("Choose a picture")

    if name_of := phone_ask({"cmd": "me"}).get("name"):
        print("the phone's person is", name_of, flush=True)
    to_settings()
    check("Settings says who sees the name and the picture", bool(says(WHO_SEES_YOU)))
    check("and offers to choose one, or take one", bool(says("Choose a picture") and says("Take a photo")) and not says("Remove your picture"))
    shot("picture-1-none")
    put(on_her_side(root))
    choose()
    x0, y0, x1, y1 = cutting()
    check("the square is a square", abs((x1 - x0) - (y1 - y0)) < 4)
    shot("picture-2-cut")
    x, y = (x0 + x1) // 2, (y0 + y1) // 2
    adb("shell", "input", "swipe", x, y, x, y + 200, "500")
    time.sleep(0.5)
    size = next(n for n in screen() if n["desc"] == "Size")["box"]
    adb("shell", "input", "tap", size[0] + (size[2] - size[0]) // 5, (size[1] + size[3]) // 2)
    time.sleep(1)
    shot("picture-3-nearer")
    before = (OUT / "picture-2-cut.png").read_bytes()
    check("dragged and sized, it is another part", (OUT / "picture-3-nearer.png").read_bytes() != before)
    tap_exact("Turn")
    shot("picture-4-turned")
    tap_exact("Cancel")
    check("Cancel changes nothing", not mine() and until_true(lambda: not says("Your picture, cut"), 5))
    choose()
    cutting()
    tap_exact("Use")
    until(mine, "the service has it", 20)
    check("its contacts will see it soon", until_true(lambda: says(SEEN_SOON), 6))
    shot("picture-5-set")
    first = mine_bytes()
    out = Path(root) / "made.jpg"
    out.write_bytes(first)
    made = subprocess.run(["identify", "-format", "%m %w %h", str(out)], capture_output=True, text=True, timeout=20).stdout
    check("it is what the service takes", made == "JPEG 512 512" and len(first) <= 16384 or print("  ", made, len(first)))
    shutil.copy(out, OUT / "picture-made.jpg")
    left = adb("shell", f"run-as {PACKAGE} find cache/outgoing -name 'own-*'").strip()
    check("the app keeps no copy of its own", "own-" not in left)
    check("Sam has it, as theirs", sam_has(first))

    # The phone's own camera app, on the emulator's drawn scene.
    tap_exact("Change your picture")
    tap_exact("Take a photo")
    if until_true(lambda: says("Your picture, cut") or shutter(), 90):
        cutting()
        shot("picture-6-photo")
        tap_exact("Cancel")
        check("a photo from the camera app is there to cut, and Cancel leaves the picture", mine_bytes() == first)
        left = adb("shell", f"run-as {PACKAGE} ls cache/camera").strip()
        check("and the photo is kept nowhere", not left or print("  ", left))
    else:
        check("a photo from the camera app is there to cut", False)
        to_settings()

    broken = Path(root) / "broken"
    broken.write_bytes(b"This is no picture.")
    put(broken)
    choose()
    check("a file that is no picture is said to be none", until_true(lambda: says("This picture cannot be opened."), 8))
    shot("picture-7-no-picture")
    import struct
    import zlib
    head = b"IHDR" + struct.pack(">IIBBBBB", 60000, 60000, 8, 6, 0, 0, 0)
    broken.write_bytes(b"\x89PNG\r\n\x1a\n" + struct.pack(">I", 13) + head + struct.pack(">I", zlib.crc32(head))
                       + b"\0\0\x10\0IDAT" + b"\0" * 4096)
    put(broken)
    time.sleep(4)
    choose()
    time.sleep(3)
    check("one that says it is larger than any picture is not opened", not says("Your picture, cut") and mine_bytes() == first
          and bool(says("Settings")))

    put(FACES / "dot.jpg")
    choose()
    cutting()
    tap_exact("Use")
    until(lambda: mine_bytes() not in (b"", first), "the picture is changed", 20)
    check("a changed one says a copy of the old may be kept", until_true(lambda: says(SEEN_SOON_COPY), 6))
    shot("picture-8-changed")
    second = mine_bytes()
    tap_exact("Change your name")
    until(lambda: says("Your name"), "the name asked", 10)
    time.sleep(0.8)
    adb("shell", "input", "text", "Mia")
    tap_exact("Change")
    until(lambda: phone_ask({"cmd": "me"}).get("name") == "Mia", "the name changed", 15)
    check("a changed name is said to be seen soon", until_true(lambda: says(SEEN_SOON), 6))
    check("Sam has the new picture", sam_has(second))
    check("and the new name", until_true(lambda: hers().get("suggested") == "Mia", 150))
    sizes("picture-9-settings", ["Your name", "Change your picture", "Remove your picture", WHO_SEES_YOU])

    # In a group, beside oneself.
    group = phone_ask({"cmd": "group-create", "name": "Garden", "people": [phone_id("Sam")]})
    to_people()
    tap_exact("Garden")
    until(lambda: says("Message Garden"), "the group", 15)
    details("Garden")
    seek("Members", 8)
    time.sleep(1)
    shot("picture-10-group")
    check("a member of a group sees themselves in it", bool(says("You")) and bool(group))

    # Sam's own, on the phone.
    sams = lambda: next(c for c in phone_ask({"cmd": "contacts"})["contacts"] if c["name"] == "Sam")
    to_people()
    tap_exact("Sam")
    details("Sam")
    put(FACES / "dot.jpg")
    seek("Set picture…", 10)
    tap_exact("Set picture…")
    check("one picked for Sam, who gives none, can only be removed", until_true(lambda: sams().get("own_picture") is True, 20)
          and until_true(lambda: says("Remove picture"), 15) and not says("Use theirs again"))
    ben = Path(root) / "ben.jpg"
    subprocess.run(["convert", str(FACES / "ben.jpg"), "-resize", "512x512", "-strip", "-quality", "70", str(ben)], check=True, timeout=20)
    sam.ask({"cmd": "my-picture", "picture": str(ben)})
    his = Path(sam.ask({"cmd": "my-picture"})["picture"]).read_bytes()
    check("once Sam gives one, the person's own stays, and his can be had",
          until_true(lambda: says("Use theirs again"), 150) and sams()["own_picture"] is True)
    tap_exact("Use theirs again")
    check("the phone has Sam's, as his", until_true(lambda: pulled(sams()["picture"]) == his and sams()["own_picture"] is False, 150))
    to_people()
    shot("picture-11-list")
    tap_exact("Sam")
    details("Sam")
    until(lambda: seek("Their picture", 10), "Their picture", 20)
    shot("picture-12-theirs")
    sizes("picture-12-theirs", ["Their picture", "Use this picture"])
    seek("Use this picture", 10)
    tap_exact("Use this picture")
    check("Use this picture makes it the person's own for him", until_true(lambda: sams()["own_picture"] is True, 15))
    check("and says so", until_true(lambda: says("Your picture for Sam") and says("Use theirs again"), 10))
    shot("picture-13-own")
    cy = Path(root) / "ana-small.jpg"
    subprocess.run(["convert", str(FACES / "ana-on-her-side.jpg"), "-rotate", "90", "-gravity", "center", "-crop", "900x900+0+0",
                    "+repage", "-resize", "512x512", "-strip", "-quality", "66", str(cy)], check=True, timeout=20)
    sam.ask({"cmd": "my-picture", "picture": str(cy)})
    now = Path(sam.ask({"cmd": "my-picture"})["picture"]).read_bytes()
    time.sleep(75)
    check("he changes his, and the person's choice stays", pulled(sams()["picture"]) == his and sams()["own_picture"] is True)
    tap_exact("Use theirs again")
    check("Use theirs again shows the one he has now",
          until_true(lambda: pulled(sams()["picture"]) == now and sams()["own_picture"] is False, 150))
    check("said to be his", until_true(lambda: says("Their picture"), 10))
    shot("picture-14-theirs-again")

    # Damaged on the phone: his initial, and the app goes on.
    file = sams()["picture"]
    adb("shell", f"run-as {PACKAGE} sh -c 'head -c 300 {file} > files/half; cat files/half > {file}'")
    adb("shell", "am", "force-stop", PACKAGE)
    time.sleep(2)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("New chat"), "Chats again", 60)
    time.sleep(2)
    shot("picture-15-broken")
    check("one damaged on the phone shows his initial", bool([n for n in screen() if n["text"] == "Sam"]))

    to_settings()
    tap_exact("Remove your picture")
    check("taken away, the contacts may keep a copy, which is said", until_true(lambda: says(SEEN_SOON_COPY), 6))
    check("and there is none", until_true(lambda: not mine() and says("Choose a picture"), 10))
    shot("picture-16-removed")
    check("nor has Sam one", until_true(lambda: not hers().get("picture"), 150))


def shutter():
    """Takes the photo in the emulator's camera app, and keeps it; says whether the app has it."""
    nodes = screen()
    hit = next((n for n in nodes if n["desc"] in ("Shutter", "Take photo", "Capture", "Done", "OK", "Confirm")
                or n["text"] in ("Done", "OK", "While using the app", "Only this time", "Allow", "Next", "Got it")), None)
    if hit:
        adb("shell", "input", "tap", *hit["at"])
        time.sleep(2)
    return False


def phone_environment(**env):
    """The service's settings for tests on the phone, from when it next starts."""
    lines = " ".join(f"'{k}={v}'" for k, v in env.items()) or "''"
    adb("exec-out", f"printf '%s\\n' {lines} | run-as {PACKAGE} sh -c 'cat > files/test-environment'")


def phone_again():
    """The app and its service, stopped and started."""
    adb("shell", "am", "force-stop", PACKAGE)
    time.sleep(2)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("New chat"), "Chats again", 60)


def deletes(ctx, sam, them, name, second, asks, prog, doc):
    deleted_at = lambda p: p({"cmd": "deleted-spaces"}).get("spaces") or []
    called = lambda p, what: next((s["space"] for s in deleted_at(p) if s["name"] == what), None)
    on_phone = lambda space: bool(adb("exec-out", f"run-as {PACKAGE} ls -d files/cardinal/spaces/{space} 2>/dev/null").strip())
    there = lambda space: (second.home / "spaces" / space).exists()
    has = lambda what: until_true(lambda: what in program_asks("hello").get("spaces", ""), 30)
    left_line = "Recipes. 30 days left on this device."

    def button(words, what):
        """One of the page's buttons, named for a screen reader with what it is about."""
        return next((n for n in screen() if n["desc"] == f"{words} {what}"), None)

    def press(words, what):
        until(lambda: seek(f"{words} {what}", 6, exact=True), f"{words} {what}", 40)
        adb("shell", "input", "tap", *button(words, what)["at"])
        time.sleep(1)

    def to_deleted():
        to_settings("Applications")
        seek_tap("Recently deleted", exact=True)
        until(lambda: not says(ALLOWED_TITLE), "the page", 10)

    def of_settings(what, words):
        to_thing("Recipes", what, 60)
        seek_tap(words, exact=True)

    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    to_deleted()
    check("Recently deleted is a page of Applications, and says there is nothing", until_true(lambda: says("Nothing here now."), 10))
    shot("deleted-1-none")
    asks("new-space", space="Bread")
    until(lambda: asks_once("Test calendar"), "the app's question", 60)
    tap_exact("Allow")
    until(lambda: in_front() == PROGRAM and says("Bread (change)"), "Bread", 30)
    asks("write", space="Bread", thing="Rye")
    until(lambda: says("Rye"), "Rye is written", 30)
    bread = space_called("Bread")
    until(lambda: there(bread), "the other device has it", 60)

    asks("leave", space="Bread")
    until(lambda: says("Delete Bread?"), "the question", 40)
    tap_exact("Delete")
    check("deleted, the app has it no more", back_with("left=yes") and not says("Bread (change)"))
    to_deleted()
    check("it is under Recently deleted, with its days", until_true(lambda: says("Bread") and says(left_line), 15)
          or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    check("with Bring back and Erase now", bool(button("Bring back", "Bread")) and bool(button("Erase now", "Bread")))
    shot("deleted-2-bread")
    until(lambda: called(second.ask, "Bread"), "the other device hears", 60)
    press("Bring back", "Bread")
    check("Bring back says so, and the list has it no more", until_true(lambda: says("Bread is back."), 15)
          and until_true(lambda: not button("Bring back", "Bread"), 15))
    check("the app has it again", has("Bread"))
    asks("write", space="Bread", thing="Spelt")
    check("with what was in it", until_true(lambda: says("Rye") and says("Spelt"), 30))

    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    of_settings("Bread", "Delete…")
    check("Delete… on its page, since nobody else is in it", until_true(lambda: says("Delete Bread?") and says(DELETE_SAYS), 10))
    tap_exact("Delete")
    until(lambda: called(second.ask, "Bread"), "the other device hears", 60)
    to_deleted()
    until(lambda: button("Bring back", "Bread"), "it on the page", 20)
    second.ask({"cmd": "space-bring-back", "space": bytes.fromhex(bread)})
    check("brought back on the other device, it is back here", until_true(lambda: not button("Bring back", "Bread"), 60)
          and says("Nothing here now.") and has("Bread"))

    of_settings("Bread", "Delete…")
    tap_exact("Delete")
    until(lambda: called(second.ask, "Bread"), "the other device hears", 60)
    to_deleted()
    press("Erase now", "Bread")
    check("Erase now says what it does, and asks for the words", until_true(lambda: says("Erase Bread now?"), 15)
          and says("It can't be brought back. Your other devices erase it when they next connect.")
          and says("Enter your recovery words.") and greyed("Erase now"))
    shot("deleted-3-erase")
    sizes("deleted-3-erase", ["Erase Bread now?", "Enter your recovery words.", "Erase now", "Cancel"])
    type_in(YOUR_WORDS, "not these words")
    check("what is typed is not shown", not says("not these words") and says("3 words of 24"))
    keyboard_away()
    tap_exact("Erase now")
    check("too few words are said to be, in the dialog",
          until_true(lambda: says("That is 3 words; there are 24."), 15) and says("Erase Bread now?"))
    # Opened again and empty: a tap on what is typed puts the cursor in the middle of a word.
    tap_exact("Cancel")
    press("Erase now", "Bread")
    type_in(YOUR_WORDS, " ".join(["abandon"] * 24))
    keyboard_away()
    tap_exact("Erase now")
    check("wrong words are said to be", until_true(
        lambda: says("The words do not fit together: one is wrong or out of place."), 15) and says("Erase Bread now?")
          or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    shot("deleted-4-wrong")
    check("and nothing is erased", on_phone(bread) and there(bread))
    tap_exact("Cancel")
    check("Cancel leaves it", until_true(lambda: bool(button("Erase now", "Bread")), 10))
    press("Erase now", "Bread")
    type_in(YOUR_WORDS, phrase(ctx["words"]))
    keyboard_away()
    check("the words are counted, and not shown", says("24 words of 24") and not says(ctx["words"][1] + " " + ctx["words"][2]))
    tap_exact("Erase now")
    check("the right ones erase it", until_true(lambda: says("Bread is erased from this device."), 30)
          and until_true(lambda: not on_phone(bread) and not button("Erase now", "Bread"), 15))
    shot("deleted-5-erased")
    check("and on the other device", until_true(lambda: not there(bread), 60))
    check("no app has it", "Bread" not in program_asks("hello").get("spaces", "Bread"))
    kept = words_kept(phrase(ctx["words"]))
    check("the words are in no file on the phone, and not in its log", not kept or print("  in", kept))

    who = identity_at(sam, them)
    prog.shares("Party", who)
    to_people()
    until(lambda: says(f"{name} wants to share Party with you"), "Sam's", 60)
    tap_exact("Join")
    of_settings("Party", "Leave…")
    tap_exact("Leave")
    to_deleted()
    check("one of Sam's: he can add the phone again, and there is no Bring back",
          until_true(lambda: says(f"{name} can add you again."), 20) and not button("Bring back", "Party"))
    shot("deleted-6-sams")
    press("Erase now", "Party")
    check("erasing it says that he keeps his", until_true(lambda: says("Others who had it still do."), 15))
    tap_exact("Cancel")

    asks("new-space", space="Tools")
    until(lambda: says("Tools (change)"), "Tools", 30)
    program_shares("Tools", [phone_id(name)], document=doc.hex())
    offer = until(lambda: next((o for o in sam.ask({"cmd": "app-offers"}).get("offers", []) if o["name"] == "Tools"), None),
                  "Sam is offered Tools", 60)
    sam.ask({"cmd": "app-join", "space": offer["space"], "reach": False})
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(4)
    of_settings("Tools", "Leave…")
    check("one the phone started, with Sam in it: it can come back", until_true(lambda: says(BACK_SAYS), 15))
    tap_exact("Leave")
    to_deleted()
    check("left, Bring back would add it again", until_true(lambda: says("Bring back adds you to it again."), 20))
    press("Bring back", "Tools")
    check("and does", until_true(lambda: says("Tools is back."), 20) and has("Tools"))

    club = prog.shares("Club", who)
    prog.cooks(club, "Goulash")
    to_people()
    until(lambda: says(f"{name} wants to share Club with you"), "Sam's other one", 60)
    tap_exact("Join")
    until(lambda: has("Club"), "the app has Club", 30)
    time.sleep(3)
    member = next(m[1] for m in prog.ask({0: 6, 1: club}).get(2) or [] if m.get(2) == them)
    prog.ask({0: 12, 1: club, 2: member}, {})
    to_kind("Recipes")
    check("beside what ended, its kind's page says so", until_true(lambda: says("Club") and says("It ended"), 60))
    tap_exact("Club")
    check("and its own, that it can be read still", until_true(lambda: says("It ended. You can still read it."), 10))
    of_settings("Club", "Delete…")
    check("one that ended says so, and what deleting it does", until_true(lambda: says(
        "It ended for you, and this deletes what you kept to read. You can bring it back for 30 days."), 15)
        or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    shot("deleted-7-ended")
    tap_exact("Delete")
    to_deleted()
    check("deleted, it can be brought back to read",
          until_true(lambda: says("It ended. Bring back lets you read what you had."), 20))
    shot("deleted-8-three")
    press("Bring back", "Club")
    check("and is", until_true(lambda: says("Club is back."), 20) and not called(phone_ask, "Club"))

    # A day of a second on the phone, and the other device's as they are.
    asks("new-space", space="Soups")
    until(lambda: says("Soups (change)"), "Soups", 30)
    asks("write", space="Soups", thing="Borscht")
    until(lambda: says("Borscht"), "Borscht is written", 30)
    soups = space_called("Soups")
    until(lambda: there(soups), "the other device has it", 60)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    phone_environment(CARDINAL2_TEST_RETENTION_DAY_MS="2000", CARDINAL2_TEST_DELETED_MS="300")
    phone_again()
    of_settings("Soups", "Delete…")
    tap_exact("Delete")
    to_deleted()
    days = lambda: [n["text"] for n in screen() if re.match(r"Recipes\. [12]?\d days? left on this device\.", n["text"])]
    check("the days left go down", bool(until_true(days, 30)))
    shot("deleted-9-days")
    check("when they are up it is erased, and listed no more", until_true(lambda: not on_phone(soups), 90)
          and until_true(lambda: not button("Erase now", "Soups"), 20)
          # Where its clock was set back, if only a little, nothing ends for half an hour.
          or print("  what it counts the days by:",
                   adb("exec-out", "run-as", PACKAGE, "cat", "files/cardinal/elapsed.json").strip()))
    until(lambda: called(second.ask, "Soups"), "the other device has it still", 60)
    second.ask({"cmd": "space-bring-back", "space": bytes.fromhex(soups)})
    check("brought back there, it is on the phone again", until_true(lambda: on_phone(soups), 90) and has("Soups"))
    phone_environment()
    phone_again()

    asks("new-space", space=LONG_NAME)
    until(lambda: says(f"{LONG_NAME} (change)"), "the long one", 30)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    phone_ask({"cmd": "app-leave", "space": space_called(LONG_NAME)})
    to_deleted()
    until(lambda: button("Erase now", LONG_NAME), "it on the page", 20)
    sizes("deleted-10-list", [LONG_NAME, left_line, f"Bring back {LONG_NAME}", f"Erase now {LONG_NAME}"])


OTHER_PROGRAM = """
import sys
sys.path.insert(0, {scripts!r})
import cardinal_api
s = cardinal_api.connect({sock!r}, 60)
def ask(rec):
    s.send(cardinal_api.encode(cardinal_api.Record(rec)))
    r = cardinal_api.decode(cardinal_api.receive(s))
    if r[0] != 0:
        raise SystemExit(repr(r))
    return r
apps = ask({{0: 1, 1: {name!r}, 2: [bytes.fromhex(d) for d in {documents!r}]}})[4]
for app, called in {things!r}:
    ask({{0: 4, 1: apps[app], 2: called}})
"""


def other_program(root, p, name, documents, things):
    """A program of `p`'s on this computer (a copy of this interpreter, since
    a program is known by its file), allowed everything, which starts
    `things`: each by its application's place in `documents`, and its name."""
    at = Path(root) / "bin" / name.lower().replace(" ", "-")
    at.parent.mkdir(exist_ok=True)
    shutil.copy2(os.path.realpath(sys.executable), at)
    says_ = OTHER_PROGRAM.format(scripts=str(HERE / "scripts"), sock=str(p.sock.with_name(p.sock.name + "-apps")),
                                 name=name, documents=documents, things=things)
    run = subprocess.Popen([at, "-c", says_], env={**os.environ, "PYTHONHOME": sys.base_prefix},
                           stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    end = time.time() + 60
    while run.poll() is None and time.time() < end:
        for q in p.ask({"cmd": "app-questions"}).get("questions") or []:
            p.ask({"cmd": "app-answer", "id": q["id"], "yes": True})
        time.sleep(0.2)
    if run.poll() is None:
        run.kill()
    if run.wait() != 0:
        raise SystemExit(f"{name}: {run.stdout.read()}")


FEW_RECIPES = ["Baking", "Soups and everything else that takes a whole afternoon", "Breakfasts", "Sauces"]
MORE_RECIPES = ["Grandmother's Christmas cakes, as she wrote them down", "Things to bring to a neighbour",
                "What the children will eat without a word", "Zucchini, for when there is too much of it"]
PLANNER = "Household planner for large families"


def phone_allowed(ctx):
    """Settings › Applications with much in it: six programs, one of them on
    the phone and on another device of the person's, five kinds of things and
    twenty things with long names, some shared, one that ended, three
    deleted. Every page is walked, and Back goes a step up, to where the page
    before was scrolled. What is changed on a thing's page is so on the
    program's. Then all pages in the dark, in the largest text, on a narrow
    phone and on a tablet, on both its sides."""
    second = Person(ctx["root"], "Desk")
    try:
        paired_to_phone(second)
        second.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
        much_allowed(ctx, second)
        allowed_walked(second)
    finally:
        second.stop()


def much_allowed(ctx, second):
    sam, them = ctx["sam"], ctx["them"]
    name = sam_called()
    of = {"Recipes": recipes().hex(), "Shopping": document("Shopping", "What to buy, and who buys it."),
          "Chores": document("Chores", "What is to be done, by whom, and when."),
          "Patterns": document("Patterns", "What you knit, and which row you are at."),
          "Trips": document("Trips", "Where you are going, and what to take.")}
    docs = lambda *kinds: [of[k] for k in kinds]
    start = lambda program, kinds, things: other_program(ctx["root"], second, program, docs(*kinds), things)
    start("Meals", ("Recipes", "Shopping"), [(0, n) for n in MORE_RECIPES] + [(1, "Pharmacy"), (1, "For the garden, once it is warm enough")])
    start(PLANNER, ("Chores", "Shopping"), [(0, "The house by the lake, before anyone arrives in June")])
    start("Stitches", ("Patterns",), [(0, "Blankets"), (0, "Mittens and hats for the winter market")])
    start("Travel", ("Trips", "Shopping"), [(0, "Lisbon")])
    start("Lists", ("Recipes", "Shopping", "Chores"), [(1, "Weekly"), (1, "Hardware store"), (2, "House")]
          + [(0, n) for n in ("Old list", "Things we never cooked and never will", "Test")])
    there = lambda n: next((x["space"] for a in phone_ask({"cmd": "approvals"}).get("approvals", [])
                            for x in a.get("spaces") or [] if x["name"] == n), None)
    for n in ("Old list", "Things we never cooked and never will", "Test"):
        second.ask({"cmd": "app-leave", "space": until(lambda: there(n), f"{n} on the phone", 90)})
    until(lambda: len(phone_ask({"cmd": "deleted-spaces"}).get("spaces") or []) == 3, "three deleted", 60)

    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    the_app_asks("new-space", space=FEW_RECIPES[0], document=of["Recipes"], name="Lists")
    until(lambda: asks_once("Lists"), "the app's question", 60)
    tap_exact("Allow")
    until(lambda: says(f"{FEW_RECIPES[0]} (change)"), FEW_RECIPES[0], 30)
    for n in FEW_RECIPES[1:] + ["Camping food"]:
        the_app_asks("new-space", space=n, document=of["Recipes"], name="Lists")
        until(lambda: there(n), n, 30)
        time.sleep(1)
    program_shares("Camping food", [phone_id(name)], document=of["Recipes"])
    until(lambda: any(o["name"] == "Camping food" for o in sam.ask({"cmd": "app-offers"}).get("offers", [])), "Sam's offer", 60)
    offer = next(o for o in sam.ask({"cmd": "app-offers"})["offers"] if o["name"] == "Camping food")
    sam.ask({"cmd": "app-join", "space": offer["space"], "reach": False})
    # Two of Sam's, one of which he takes the phone out of.
    prog, who = SamsProgram(sam, recipes(), "Sam's lists"), identity_at(sam, them)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    for n in ("Birthday dinner", "Cooking club of the old street"):
        space = prog.shares(n, who)
        offer = until(lambda: next((o for o in phone_ask({"cmd": "app-offers"}).get("offers", []) if o["name"] == n), None), n, 60)
        phone_ask({"cmd": "app-join", "space": offer["space"], "reach": False})
        until(lambda: any(m.get(2) == them for m in prog.ask({0: 6, 1: space}).get(2) or []), "Sam's program sees the phone", 60)
    prog.ask({0: 12, 1: space, 2: next(m[1] for m in prog.ask({0: 6, 1: space})[2] if m.get(2) == them)}, {})
    until(lambda: phone_ask({"cmd": "app-members", "space": there("Cooking club of the old street")})["leaving"]["ended"], "it ended", 90)


def allowed_walked(second):
    to_settings("Applications")
    until(lambda: says(ALLOWED_TITLE) and says("On desk. Chores, Recipes, Shopping"), "all of it", 90)
    check("Settings › Applications: a program that is there twice says where, and another does not",
          until_true(lambda: says("On this phone. Recipes") and says("Recipes, Shopping") and says("Chores, Shopping"), 10)
          or print("  ", [n["text"] for n in screen()]))
    seek("Recently deleted", 8, exact=True)
    check("each kind of thing has how many, and so has Recently deleted",
          {w: end_of(w) for w in ("Recipes", "Chores", "Patterns", "Shopping", "Trips", "Recently deleted")}
          == {"Recipes": "11", "Chores": "2", "Patterns": "2", "Shopping": "4", "Trips": "1", "Recently deleted": "3"}
          or print("  ", [n["text"] for n in screen()]))
    check("no thing is there by its name, nor anything to decide",
          not any([n for n in screen() if n["text"] == w] for w in ("Weekly", "Leave…", "Delete…", "Take everything back")))

    to_kind("Recipes")
    check("a kind's page has each thing, with who else is in it, or that it ended", until_true(
        lambda: says("Baking") and says("With “Sam”") and says("It ended"), 10))
    last = MORE_RECIPES[-1]
    seek(last, 8, exact=True)
    for _ in range(3):
        adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
    time.sleep(1.5)
    at = lambda: [n["box"] for n in screen() if n["text"] == last]
    before = at()
    tap_exact(last)
    until(lambda: says("Who is in it"), "its page", 10)
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    check("Back is where the page was", until_true(lambda: at() == before, 10) or print("  ", before, at()))
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    check("and once more, the first page", until_true(lambda: says("Your things"), 10))

    to_thing("Trips", "Lisbon")
    check("a thing's page has the programs that use its kind, and no other", says("Travel") and says("Only you")
          and not says("Stitches") and not says("Meals"))
    travel = lambda: next(a for a in second.ask({"cmd": "approvals"})["approvals"] if a.get("title") == "Trips" and a.get("spaces") is not None)
    tap_exact("Travel")
    check("turned off here for a program on the other device, it is off there", until_true(
        lambda: not any(s.get("given") for s in travel()["spaces"]) and not travel()["all"], 60))
    to_program("Travel")
    check("the program's page has it", end_of("Trips") == "Some" and end_of("Shopping") == "All")
    tap_exact("Take everything back")
    check("everything is taken back at once", until_true(lambda: says("Travel has nothing of yours now."), 10)
          and until_true(lambda: travel()["revoked"], 60) and end_of("Shopping") == "None")
    check("and there is nothing more to take back", not says("Take everything back"))
    tap_exact("Details")
    check("which program it is, is under Details", until_true(lambda: says("/bin/travel") and says("On desk"), 5))

    pages = [("1-first", lambda: to_settings("Applications"), ["Household planner for large families", "Your things", "Recently deleted"]),
             ("2-program", lambda: to_program("Meals"), ["Recipes", "Take everything back", "Details"]),
             ("3-choice", lambda: (to_program(PLANNER), tap_exact("Chores"), tap_exact("Only those you choose")),
              ["What may Household planner for large families see and change?", "The house by the lake, before anyone arrives in June"]),
             ("4-things", lambda: to_kind("Recipes"), [FEW_RECIPES[1], MORE_RECIPES[-1]]),
             ("5-thing", lambda: to_thing("Recipes", "Camping food"), ["Who is in it", "Programs that may see it", "Rename…", "Leave…"]),
             ("6-ended", lambda: to_thing("Recipes", "Cooking club of the old street"), ["It ended. You can still read it.", "Delete…"]),
             ("7-deleted", lambda: (to_settings("Applications"), seek_tap("Recently deleted", exact=True)),
              ["Things we never cooked and never will", "Erase now Old list"])]
    looks = [("", [], []),
             ("dark", [("cmd", "uimode", "night", "yes")], [("cmd", "uimode", "night", "no")]),
             ("large", [("settings", "put", "system", "font_scale", "2.0")], [("settings", "put", "system", "font_scale", "1.0")]),
             ("narrow", [("wm", "density", "540")], [("wm", "density", "reset")]),
             ("tablet", [("wm", "size", "1600x2560"), ("wm", "density", "320")], [("wm", "size", "reset"), ("wm", "density", "reset")]),
             ("tablet-wide", [("wm", "size", "2560x1600"), ("wm", "density", "320")], [("wm", "size", "reset"), ("wm", "density", "reset")])]
    for look, there, back in looks:
        for c in there:
            adb("shell", *c)
        time.sleep(4 if there else 0)
        try:
            for name, to, words in pages:
                if look == "dark" and name not in ("1-first", "3-choice", "5-thing"):
                    continue
                to()
                time.sleep(1)
                shot(f"allowed-{name}{look and '-' + look}")
                missing = [w for w in words if not seek(w, 12)]
                check(f"{look or 'plain'} {name}: {', '.join(words)}", not missing or print("  missing:", missing))
        finally:
            for c in back:
                adb("shell", *c)
            time.sleep(3)


def phone_id(name):
    """Someone's identity, as the phone knows them."""
    return next(c["identity"] for c in phone_ask({"cmd": "contacts"})["contacts"] if c["name"] == name)


def program_shares(space, people, role="writer", **more):
    """The test app asks to share `space`, with the person's yes given for them."""
    the_app_asks("share", space=space, **more)
    asked = lambda: next((q for q in phone_ask({"cmd": "app-questions"}).get("questions", []) if q["asks"] == "share"), None)
    q = until(asked, "the share question", 40)
    phone_ask({"cmd": "app-answer", "id": q["id"], "yes": True, "people": people, "role": role})


def copies_at(p, who=None):
    """The copies in a person's conversations and groups: what each is called, and its message."""
    found = []
    for c in p({"cmd": "conversations"}).get("conversations", []):
        if who in (None, c["name"]):
            found += [m["copy"] for m in p({"cmd": "messages", "who": c["id"]}).get("messages", []) if m.get("copy")]
    for g in p({"cmd": "groups"}).get("groups", []):
        if who in (None, g["name"]):
            found += [m["copy"] for m in p({"cmd": "messages", "group": g["group"]}).get("messages", []) if m.get("copy")]
    return found


def phone_giving(ctx):
    """Sharing or a copy, and a copy that comes (D368). Before any app here
    uses Cardinal, Sam's copy of Suppers is a card: Keep it keeps it, and In
    Suppers opens it here. The test app asks to share Recipes, holding 2
    recipes: Share it or Send a copy, each with what it means; a copy goes to
    Sam, and nothing is shared; then it is shared. One recipe goes to a
    group. The phone's own card has no button. One recipe that comes is
    added by name where there is one place, or to one of several, or to a new
    one. One with a photo whose sender is gone says
    so, and is kept once he is back. The largest text, and a narrow phone."""
    sam, them = ctx["sam"], ctx["them"]
    name, lea = sam_called(), with_lea(ctx)
    doc = recipes()
    prog = SamsProgram(sam, doc, "Sam's lists")
    suppers = prog.ask({0: 4, 1: prog.app, 2: "Suppers"}, {})[2]
    nodes = {n: prog.cooks(suppers, n) for n in ("Bread", "Soup", "Pie")}
    asks = lambda ask, **more: the_app_asks(ask, document=doc.hex(), **more)

    prog.copies(suppers, them, holds="3 recipes")
    to_sam()
    check("a copy that comes is a card, with what it holds, and Keep it",
          until_true(lambda: says("A copy of Suppers, 3 recipes") and says("Keep it"), 40))
    shot("give-1-card")
    tap_exact("Keep it")
    check("Keep it keeps it, and says where", until_true(lambda: says("In Suppers"), 40))
    shot("give-2-kept-no-app")
    tap_exact("In Suppers")
    check("which opens it, with no app here", until_true(lambda: says("More") and says("Bread"), 20))

    # An app that has the person's recipes, and starts a list of its own.
    adb("install", "-r", str(PROGRAM_APK), timeout=120)
    to_people()
    asks("new-space", space="Recipes")
    until(lambda: asks_once("Test calendar"), "the app's question", 60)
    tap_exact("Allow")
    check("the app has what was kept too", back_with("Suppers (change)") and says("Recipes (change)"))
    for n in ("Rice", "Stew"):
        asks("write", space="Recipes", thing=n)
        until(lambda: says(f"things=") and says(n), f"{n} is written", 30)
    asks("share", space="Recipes", holds="2 recipes")
    check("asked to share, one question with two choices, each with what it means",
          until_true(lambda: says("Share Recipes"), 40) and says("2 recipes")
          and says("Share it") and says("Everyone in it sees every change from now on.")
          and says("Send a copy") and says("Theirs to keep. What anyone changes later stays their own."))
    check("sharing asks with whom, and what they may do", seek("Share with:", 10) and seek("They can see and change it", 10))
    shot("give-3-share")
    sizes("give-3-share", ["Share Recipes", "Share it", "Send a copy", name, "They can see it", "Share", "Cancel"])
    seek_tap("Send a copy")
    check("a copy asks only where to", until_true(lambda: says("Send to:"), 10) and not says("They can see it") and greyed("Send"))
    shot("give-4-copy")
    sizes("give-4-copy", ["Send a copy", "Send to:", name, "Lea", "Send", "Cancel"])
    seek_tap(name, exact=True)
    tap_exact("Send")
    check("sent, the app is in front", back_with("members=1"))
    check("Sam has the copy, and nothing was shared with him",
          until_true(lambda: [c for c in copies_at(sam.ask) if c["called"] == "Recipes" and c["holds"] == "2 recipes"], 40)
          and not [o for o in sam.ask({"cmd": "app-offers"}).get("offers", []) if o["name"] == "Recipes"])

    family = phone_ask({"cmd": "group-create", "name": "Family", "people": [name, "Lea"]})["group"]
    offer = lambda p: next((g for g in p.ask({"cmd": "groups"}).get("offers", []) if g["name"] == "Family"), None)
    for p in (sam, lea):
        until(lambda: offer(p), f"{p.name} is offered Family", 60)
        join_group(p.ask, family)
    asks("send-copy", space="Recipes", thing="Stew")
    check("of one recipe, only the second choice, by the recipe's name",
          until_true(lambda: says("Send a copy of Stew"), 40) and says("Theirs to keep.") and not says("Share it")
          or what_the_app_says())
    check("to a group too", seek("Family (group)", 10))
    seek_tap("Family (group)", exact=True)
    shot("give-5-one")
    tap_exact("Send")
    check("sent, the app is in front with its answer", back_with("sent=yes"))
    check("and both in the group have it", until_true(lambda: all(
        any(c["called"] == "Stew" and c["thing"] for c in copies_at(p.ask, "Family")) for p in (sam, lea)), 60))
    asks("send-copy", space="Recipes")
    until(lambda: says("Send a copy of Recipes"), "the question", 40)
    tap_exact("Cancel")
    check("Cancel sends none", back_with("sent=no"))
    asks("share", space="Recipes", holds="2 recipes")
    until(lambda: says("Share Recipes"), "the question", 40)
    seek_tap(name, exact=True)
    tap_exact("Share")
    check("and shared, Sam is offered it", back_with("members=") and until_true(lambda: [
        o for o in sam.ask({"cmd": "app-offers"}).get("offers", []) if o["name"] == "Recipes"], 60))

    to_sam()
    check("one's own copy has no button", until_true(lambda: says("A copy of Recipes, 2 recipes"), 20)
          and not says("Keep it") and not says("In Recipes"))
    shot("give-6-own")
    tap_exact("In Suppers")
    check("the one kept before opens in Cardinal, with an app for it here too",
          until_true(lambda: says("More") and says("Bread"), 15) and in_front() == PACKAGE)

    # One recipe: with one place, by its name.
    phone_ask({"cmd": "app-leave", "space": space_called("Suppers")})
    prog.copies(suppers, them, nodes["Bread"], "Bread")
    to_sam()
    check("one recipe, with one place for it, is added there by name",
          until_true(lambda: says("Add to Recipes"), 40) and says("A copy of Bread"))
    shot("give-7-add-to")
    tap_exact("Add to Recipes")
    check("added, it says where it is", until_true(lambda: says("In Recipes"), 40) and not says("Add to Recipes"))
    asks("read", space="Recipes")
    check("and it is among them", until_true(lambda: says("Bread | Rice | Stew"), 30))
    asks("new-space", space="Baking")
    until(lambda: says("Baking (change)"), "Baking", 30)
    prog.copies(suppers, them, nodes["Pie"], "Pie")
    to_sam()
    until(lambda: says("Keep it in…"), "the next one's card", 40)
    tap_exact("Keep it in…")
    check("with several places, they are chosen from, and A new one",
          until_true(lambda: says("Baking") and says("Recipes") and says("A new one"), 10))
    shot("give-8-which")
    tap_exact("Baking")
    check("kept in the one chosen", until_true(lambda: says("In Baking"), 40))
    shot("give-9-in-baking")

    # With a photo, from Sam who has gone since.
    photo = Path(ctx["root"]) / "photo.bin"
    photo.write_bytes(os.urandom(12_000_000))
    album = prog.ask({0: 4, 1: prog.app, 2: "Album"}, {})[2]
    prog.cooks(album, "Cake", photo)
    before = len(copies_at(phone_ask, name))
    prog.copies(album, them, holds="1 recipe")
    until(lambda: len(copies_at(phone_ask, name)) > before, "the album's message", 40)
    sam.stop()
    check("a large one says how large", until_true(lambda: says("Keep it"), 20))
    shot("give-10-large")
    tap_exact("Keep it")
    late = f"Not all of it is here yet. Try again when {name} is online."
    check("with Sam gone, that not all of it is here, and it can be tried again",
          until_true(lambda: says(late), 90) and says("Keep it"))
    shot("give-11-not-here")
    if sam.sock.exists():
        sam.sock.unlink()
    slow = {**sam.env, "CARDINAL2_TEST_BLOB_DELAY_MS": "500"}
    sam.env, was = slow, sam.env
    sam.start()
    sam.env = was
    until(lambda: next((c["connected"] for c in phone_ask({"cmd": "conversations"})["conversations"] if c["name"] == name), False),
          "Sam is back", 120)
    n = until(lambda: [x for x in screen() if x["desc"] == "Keep it"], "Keep it", 20)[0]
    adb("shell", "input", "tap", *n["at"])
    check("Fetching… while it comes", until_true(lambda: says("Fetching…"), 8))
    shot("give-12-fetching")
    check("then it is kept", until_true(lambda: says("In Album"), 120))
    shot("give-13-in-album")

    prog = SamsProgram(sam, doc, "Sam's lists")
    long = prog.ask({0: 4, 1: prog.app, 2: LONG_NAME}, {})[2]
    prog.cooks(long, "Roast")
    prog.copies(long, them, holds="1 recipe")
    to_sam()
    until(lambda: says(f"A copy of {LONG_NAME}, 1 recipe"), "the long one", 40)
    sizes("give-14-long", [f"A copy of {LONG_NAME}, 1 recipe", "Keep it"])
    seek_tap("Keep it", exact=True)
    until(lambda: says(f"In {LONG_NAME}"), "it is kept", 40)
    sizes("give-15-long-kept", [f"In {LONG_NAME}"])


def space_called(name):
    """The space the phone calls `name`, among what its apps have."""
    for a in phone_ask({"cmd": "approvals"}).get("approvals", []):
        for x in a.get("spaces") or []:
            if x["name"] == name:
                return x["space"]
    raise TimeoutError(f"no space called {name}")


# People far apart, coming back with the 24 words, what a lost device did to
# groups, and a message taken down (clients.md, "The same words everywhere").

NOBODY_ON = "Nobody at the other end is on right now. Keep this open, and it goes on trying."
NOT_REACHED = "Could not reach them. Ask them to keep the code open on their screen, then try again."
MAKE_IT_FAR = "Make it work from anywhere"
WORKS_NEARBY = "This works while you are near each other, or on the same network."


def person_row(name):
    """Taps someone on Chats, and waits for their conversation."""
    to_people()
    seek_exact(name)
    until(lambda: says(f"Message {name}"), f"the conversation with {name}", 15)


def hosted_by(host, ask, them):
    """`host` is reachable from anywhere and hosts whoever `ask` asks for,
    called `them` there. Its address is this computer's loopback, which counts
    as an address of the whole internet in a test; the phone reaches it at its
    own loopback, through the same port put there."""
    adb("reverse", f"tcp:{host.port}", f"tcp:{host.port}")
    host.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
    if f"127.0.0.1:{host.port}" not in str(host.ask({"cmd": "status"}).get("host")):
        host.cli("host", "--address", f"127.0.0.1:{host.port}")
    host.cli("hosting", "offer", them)
    offered = until(lambda: [h for h in ask({"cmd": "hosting"}).get("hosting", [])
                             if not h.get("mine") and not h.get("ended")], "the offer to host is heard of", 60)[0]
    said = ask({"cmd": "host-accept", "who": offered["name"]})
    if said.get("ok") is False:
        raise SystemExit(f"to accept {host.name}'s offer: {said}")
    until(lambda: any(h.get("accepted") for h in host.ask({"cmd": "hosting"})["hosting"] if h.get("mine")),
          f"{host.name} hosts them", 40)


def restores(new, words, code, *more):
    """`recovery restore --code` on a new device here: whether it came back, and what it said."""
    r = subprocess.run([new.bin, "recovery", "restore", "--code", code, *more], env=new.env, input=words,
                       capture_output=True, text=True, timeout=120)
    return r.returncode == 0, r.stdout + r.stderr


def phone_far_away(ctx):
    """People far apart (D338, D343, D348). Invite someone says that it works
    near each other; with Sam hosting the phone it offers Make it work from
    anywhere, which is for the one invitation, and Bo, whom nothing but Sam
    joins to the phone, takes it up. Then the phone takes up an invitation of
    Dee's, who is not on: it says so and waits, Stop ends it, and again it
    waits until Dee is on. Then Ana has lost her device: the phone shows her
    code, a new device of hers comes back with it through Sam, and leaving the
    page or closing the window ends it."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    people = []

    def invite_page():
        to_people()
        new_chat("Invite someone")
        until(lambda: says("Share invitation"), "the invitation made", 20)

    def code_shown():
        seek_tap("Show code", exact=True)
        got = until(lambda: [n["text"] for n in screen() if n["text"].startswith("cardinal:")], "the code", 15)[0]
        return got

    def use(code):
        to_people()
        new_chat("Use an invitation")
        type_in("Paste what they sent you", code)
        keyboard_away()
        tap_exact("Connect")

    try:
        invite_page()
        check("Invite someone says the invitation works near each other", seek(WORKS_NEARBY, 15))
        check("and offers nothing more, with nobody who could bring people from afar", not says(MAKE_IT_FAR))
        shot("far-1-nearby")

        hosted_by(sam, phone_ask, them)
        until(lambda: phone_ask({"cmd": "invite"}).get("could_pass_on"), "Sam's device could bring people", 60)
        invite_page()
        tap_exact("Advanced")
        seek_tap("Replace with a new invitation", exact=True)
        time.sleep(1)
        offers = "Sam's always-on device can bring them to you from anywhere. Whoever you send this to can see its address."
        check("with Sam hosting the phone, it says who could, and what that shows", seek(offers, 20) and seek(MAKE_IT_FAR, 10))
        shot("far-2-could-pass-on")
        seek_tap(MAKE_IT_FAR, exact=True)
        through = "This works from anywhere, through Sam's always-on device."
        check("Make it work from anywhere makes one that does", until_true(lambda: seek(through, 15), 20))
        check("and there is nothing more to press", not says(MAKE_IT_FAR) and not says(WORKS_NEARBY))
        shot("far-3-from-anywhere")
        code = code_shown()
        bo, _ = fresh(root, "Bo")
        people.append(bo)
        said = bo.ask({"cmd": "accept", "code": code, "name": "Maria"})
        check("Bo, whom only Sam joins to the phone, connects by it",
              said.get("ok") is not False and until_true(lambda: any(c["name"].lower() == "bo" for c in
                  phone_ask({"cmd": "contacts"})["contacts"]), 30) or print("  bo:", said))
        check("Sam knows nobody of that name", not any(c["name"] == "Bo" for c in sam.ask({"cmd": "contacts"})["contacts"]))
        invite_page()
        tap_exact("Advanced")
        seek_tap("Replace with a new invitation", exact=True)
        time.sleep(1)
        check("the next invitation is not from anywhere by itself", seek(MAKE_IT_FAR, 20) and not says(through))

        # Dee, hosted by Sam, invites the phone and is not on.
        dee, _ = fresh(root, "Dee")
        people.append(dee)
        meet(sam, dee)
        hosted_by(sam, dee.ask, "Dee")
        made = until(lambda: (lambda r: r if r.get("through") else None)(
            dee.ask({"cmd": "invite", "address": f"127.0.0.1:{free_port()}", "from_afar": True})),
            "an invitation of Dee's from afar", 60)
        dee.stop()
        knows = lambda: [c["name"] for c in phone_ask({"cmd": "contacts"})["contacts"] if c["name"].lower() == "dee"]
        use(made["code"])
        check("with nobody at the other end on, the phone says so and goes on trying",
              until_true(lambda: seek(NOBODY_ON, 15), 40))
        check("with Stop in place of Connect", seek("Stop", 10) and not says("Connect"))
        shot("far-4-nobody-on")
        seek_tap("Stop", exact=True)
        check("Stop gives the page back, with the invitation still in it",
              until_true(lambda: says("Connect") and not says(NOBODY_ON), 10) and seek(made["code"][:30], 10))
        dee.again(BIN)
        time.sleep(25)
        check("and nothing goes on behind it", not knows())
        dee.stop()
        time.sleep(3)
        seek_tap("Connect", exact=True)
        until(lambda: seek(NOBODY_ON, 15), "it waits again", 40)
        dee.again(BIN)
        check("once Dee is on, they connect with nothing pressed", until_true(knows, 75))
        check("and the phone shows the conversation, or the list", until_true(lambda: says("Dee"), 15))
        shot("far-5-connected")

        # Ana has lost her device.
        ana, ana_words = fresh(root, "Ana")
        people.append(ana)
        on_phone, _ = meet_phone(ana)
        ana_id = ana.ask({"cmd": "status"})["identity"]
        until(lambda: ana.ask({"cmd": "conversations"})["conversations"], "Ana's conversation", 30)
        ana.ask({"cmd": "say", "who": ana.ask({"cmd": "contacts"})["contacts"][0]["name"], "text": "keep this for me"})
        until(lambda: any(c["name"] == on_phone and c.get("connected") for c in
                          phone_ask({"cmd": "contacts"})["contacts"]), "Ana reaches the phone", 40)
        time.sleep(2)
        ana.stop()

        def help_page():
            person_row(on_phone)
            details(on_phone)
            seek_tap(f"Help {on_phone} come back…", exact=True)
            until(lambda: seek("Do this only if you are sure it is", 15), "the warning", 15)

        def help_code():
            seek_tap("Show the code", exact=True)
            until(lambda: seek("On their new device they choose", 15), "the code", 20)
            time.sleep(1)
            shot("far-7-help-code")
            text = until(lambda: seek("cardinal:", 15) and
                         [n["text"] for n in screen() if n["text"].startswith("cardinal:")], "the code in words", 20)[0]
            return text

        help_page()
        check("Help Ana come back… warns first, by her name",
              seek(f"becomes {on_phone} here", 10) and not says("cardinal:"))
        shot("far-6-help-warning")
        code = help_code()
        seen = read_qr(OUT / "far-7-help-code.png")
        check("the QR code holds the same code", seen == [code] or print("  read:", seen))
        check("it works from anywhere, through Sam", seek("This works from anywhere, through Sam.", 10))
        check("and says that it ends when it is closed", seek("It ends when you close this.", 10))
        shot("far-8-help-code-end")
        adb("shell", "input", "keyevent", "4")
        until(lambda: says(f"Help {on_phone} come back…") or says("Name you see"), "Details again", 15)
        time.sleep(2)
        new, _ = Person(root, "Ana2"), None
        people.append(new)
        ok, said = restores(new, phrase(ana_words), code, "--all-gone", "--name", "Ana")
        check("Back ends the code", not ok and "could not reach" in said.lower() or print("  said:", said))

        help_page()
        code = help_code()
        adb("shell", "am", "start", "--activity-clear-task", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: says("New chat"), "a new window", 20)
        time.sleep(2)
        ok, said = restores(new, phrase(ana_words), code, "--all-gone", "--name", "Ana")
        check("closing the window ends it too", not ok and "could not reach" in said.lower() or print("  said:", said))

        help_page()
        code = help_code()
        ok, said = restores(new, phrase(ana_words), code, "--all-gone", "--name", "Ana")
        check("Ana comes back with her words and the code, through Sam",
              ok and "You are back" in said and new.ask({"cmd": "status"})["identity"] == ana_id or print("  said:", said))
        until(lambda: new.ask({"cmd": "contacts"}).get("contacts"), "Ana's contacts", 30)
        new.ask({"cmd": "say", "who": new.ask({"cmd": "contacts"})["contacts"][0]["name"], "text": "I am back"})
        person_row(on_phone)
        check("and they go on in the same conversation",
              until_true(lambda: says("I am back"), 60) and bool(says("keep this for me")))
        shot("far-9-ana-is-back")
    finally:
        adb("reverse", "--remove", f"tcp:{sam.port}")
        for p in people:
            p.stop()


def free_port():
    """A port of this computer's nothing listens on."""
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def phone_taken_down(ctx):
    """A message the group's owner takes down (D335). In the phone's own
    group it takes down one of Sam's, asked first: for everyone the message
    gives way to a line that says so, and Put back brings it back. In Sam's
    group, Sam takes down one of the phone's, and one that the phone was told
    of and had not read, whose notification goes."""
    sam, them = ctx["sam"], ctx["them"]
    lea = with_lea(ctx)
    called = sam_called()
    lea_on_phone = name_for_phone("Lea")
    all_in = lambda ask, g: ask({"cmd": "messages", "group": g}).get("messages", [])
    of = lambda ask, g, text: next((m for m in all_in(ask, g) if m["text"] == text), None)

    def down(ask, g, id):
        m = next((m for m in all_in(ask, g) if m["id"] == id), {})
        return m.get("taken_down") is True and not m["text"]

    def a_group(owner, name, people, joins):
        g = owner({"cmd": "group-create", "name": name, "people": people})["group"]
        for ask in joins:
            until(lambda: any(o["group"] == g for o in ask({"cmd": "groups"}).get("offers", [])), f"{name} is offered", 60)
            join_group(ask, g)
        until(lambda: len(owner({"cmd": "group-members", "group": g}).get("members", [])) == 1 + len(joins),
              f"everyone is in {name}", 40)
        return g

    mine = a_group(phone_ask, "Allotment", [called, lea_on_phone], [sam.ask, lea.ask])
    sam.ask({"cmd": "say", "group": mine, "text": "come to the back gate"})
    to_people()
    tap_exact("Allotment")
    until(lambda: says("come to the back gate"), "Sam's message on the phone", 40)
    until(lambda: of(lea.ask, mine, "come to the back gate"), "Lea has it too", 40)
    first = of(sam.ask, mine, "come to the back gate")["id"]
    tap_exact("come to the back gate", hold=True)
    check("the owner's menu on someone else's message has Remove for everyone…",
          until_true(lambda: says("Remove for everyone…"), 10) and not says("Delete for everyone…"))
    shot("taken-down-1-menu")
    tap_exact("Remove for everyone…")
    check("it asks first, and says what comes of it", until_true(lambda: says("Remove for everyone?"), 10)
          and bool(says(f"Nobody will see this in Allotment any more, and {called} will see that you removed it.")))
    shot("taken-down-2-asks")
    tap_exact("Remove")
    line = f"You removed a message from {called}"
    check("the message gives way to a line that says so", until_true(lambda: says(line), 15)
          and not says("come to the back gate"))
    check("for Sam and for Lea as well", until_true(lambda: down(sam.ask, mine, first) and down(lea.ask, mine, first), 40))
    shot("taken-down-3-line")
    tap_exact("Put back")
    check("Put back brings it back, for everyone",
          until_true(lambda: says("come to the back gate") and not says(line), 15)
          and until_true(lambda: of(sam.ask, mine, "come to the back gate") and of(lea.ask, mine, "come to the back gate"), 40))

    theirs = a_group(sam.ask, "Orchestra", [them, "Lea"] if any(c["name"] == "Lea" for c in sam.ask({"cmd": "contacts"})["contacts"])
                     else [them], [phone_ask])
    to_people()
    # With no message yet it stands below every chat that has one.
    seek_exact("Orchestra")
    until(lambda: says("Message Orchestra"), "Orchestra", 15)
    type_in("Message Orchestra", "I will not sing")
    keyboard_away()
    tap("Send")
    until(lambda: of(sam.ask, theirs, "I will not sing"), "Sam has it", 40)
    tap_exact("I will not sing", hold=True)
    check("a member who is not the owner has no such choice", until_true(lambda: says("Reply"), 10)
          and not says("Remove for everyone"))
    adb("shell", "input", "keyevent", "4")
    said = sam.ask({"cmd": "delete-message", "group": theirs, "id": of(sam.ask, theirs, "I will not sing")["id"]})
    check("Sam takes down the phone's message", said.get("ok") is not False or print("  sam:", said))
    check("whose writer reads that its owner removed it, with nothing to press",
          until_true(lambda: says("The group's owner removed a message from you"), 40) and not says("Put back"))
    shot("taken-down-4-mine")
    to_people()
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    sam.ask({"cmd": "say", "group": theirs, "text": "wrong day, sorry"})
    told = lambda: any("wrong day, sorry" in n["body"] for n in notices())
    until(told, "the phone tells of it", 40)
    sam.ask({"cmd": "delete-message", "group": theirs, "id": of(sam.ask, theirs, "wrong day, sorry")["id"]})
    check("one taken down before it was read is no longer told of", until_true(lambda: not told(), 40))
    to_people()
    gone = until_true(lambda: not says("wrong day, sorry"), 15)
    # With no message left it stands below every chat that has one.
    check("and the list does not show what it said",
          gone and seek("Orchestra", 40, exact=True) and not says("wrong day, sorry"))
    shot("taken-down-5-list")


LOST_DEVICES = "I lost my devices"
HAVE_WORDS = "I have my 24 words"
YOUR_WORDS = "Your 24 recovery words"


def phone_put_on_afresh():
    """The phone as new: Cardinal taken off it and put on again, on its welcome page."""
    adb("uninstall", PACKAGE, timeout=30)
    adb("install", "-g", "-r", APK, timeout=120)
    no_bluetooth()
    quiet_phone(adb)
    # Said to be asked already whether it may ring asleep, as on the phone every part begins with.
    adb("exec-out", "run-as", PACKAGE, "touch", "files/asked-sleep")
    adb("logcat", "-c")
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
    until(lambda: says("Welcome to Cardinal Contact"), "the welcome page", 60)


def first_device(name):
    """From the welcome page to Chats, as someone new."""
    type_in("What should people call you?", name)
    tap("This is my first device")
    until(lambda: says("Write these 24 words down"), "the words", 15)
    words = {int(m[1]): m[2] for m in (re.match(r"(\d+)\. (\w+)$", n["text"]) for n in screen()) if m}
    tap("I have written them down")
    until(lambda: says("Check your words"), "the check", 10)
    for n in [int(m) for x in screen() for m in re.findall(r"Word number (\d+)", x["text"])][:2]:
        type_in(f"Word number {n}", words[n])
    tap("Finish")
    until(lambda: says("New chat"), "Chats", 20)


def words_page(words, code):
    """From the welcome page to the page that asks for the words and the code, with both typed."""
    seek_tap(LOST_DEVICES, exact=True)
    tap_exact(HAVE_WORDS)
    type_in(YOUR_WORDS, words)
    keyboard_away()
    if code:
        seek("Their code")
        type_in("Their code", code)
        keyboard_away()


def words_kept(words):
    """Where the phone holds the 24 words after they were used: its files (not the sockets among them), its log."""
    three = " ".join(words.split()[:3])

    def files_with(what):
        out = adb("exec-out", f"run-as {PACKAGE} grep -rlaF '{what}' . 2>/dev/null", timeout=60)
        return out.split()
    if "./files/cardinal/config.toml" not in files_with("discovery = false"):
        return ["nowhere it could look"]
    return files_with(three) + (["its log"] if three in adb("logcat", "-d", timeout=60) else [])


def phone_words_help(ctx):
    """Back with the 24 words and a contact's code, in first setup (D341).
    Cy's own device is on, and Ben's code leads there: the phone is hers,
    with everything; her other device is shown, still hers, and removed there
    as lost. Then the phone, new again, comes back as Ana, whose only
    device is gone: Ben's device does not answer at first; then nobody has her
    files and people, which the page says before it does anything; a device
    that still works is to add this one; Cancel and Try again later change
    nothing and leave no words behind; and on her word it starts again, with
    Ben reached. The 24 words are in no file and no log."""
    sam, root = ctx["sam"], ctx["root"]
    people = []
    phone_id = lambda: phone_ask({"cmd": "status"}).get("identity")
    try:
        cy, cy_words = fresh(root, "Cy")
        ben, _ = fresh(root, "Ben")
        ana, ana_words = fresh(root, "Ana")
        people += [cy, ben, ana]
        adb("reverse", f"tcp:{cy.port}", f"tcp:{cy.port}")
        cy.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
        cy.cli("host", "--address", f"127.0.0.1:{cy.port}")
        meet(cy, ben)
        meet(ana, ben)
        meet(sam, ben)
        hosted_by(sam, ben.ask, "Ben")
        ana.cli("say", "Ben", "I wrote the recipe down")
        until(lambda: ben.ask({"cmd": "messages", "who": "Ana"}).get("messages"), "Ben has it", 40)
        until(lambda: any(r.get("host") for r in ben.ask({"cmd": "contact-status", "who": "Cy"}).get("their_reach", [])),
              "Ben knows where Cy's device is", 90)
        # Ben, Ana and Sam sing together; Ana and Sam know each other from there alone.
        ben.ask({"cmd": "group-create", "name": "Choir", "people": [name_for(ben, "Ana"), name_for(ben, "Sam")]})
        for p in (ana, sam):
            join_group(p.ask, until(lambda: next((o["group"] for o in p.ask({"cmd": "groups"}).get("offers", [])
                                                  if o["name"] == "Choir"), None), f"{p.name} is offered Choir", 60))
        until(lambda: len(ben.ask({"cmd": "group-members", "group": group_of(ben.ask, "Choir")["group"]})["members"]) == 3,
              "the three are in Choir", 60)
        cy_id, ana_id = (p.ask({"cmd": "status"})["identity"] for p in (cy, ana))
        ana.stop()
        # What Ben's device says of itself leads nowhere from the phone: Sam's passes the phone on.
        helping = lambda who: until(lambda: (lambda r: r if r.get("through") else None)(
            ben.ask({"cmd": "help-back", "who": who, "at": f"127.0.0.1:{free_port()}"})), "a code through Sam", 60)["code"]

        phone_put_on_afresh()
        seek_tap(LOST_DEVICES)
        check("the welcome page's I lost my devices has two ways back",
              seek(HAVE_WORDS, 10) and seek("My guardians can help", 10))
        shot("words-1-two-ways")
        tap_exact("Back")
        words_page(phrase(cy_words), helping("Cy"))
        check("it counts the words typed", until_true(lambda: seek("24 words of 24", 5), 15))
        shot_hiding("words-2-words-and-code")
        seek_tap("Come back", exact=True)
        check("Ben's code finds Cy's own device, and the phone is one of hers",
              until_true(lambda: phone_id() == cy_id, 90) or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        check("it says her other devices are still hers, and go on receiving everything",
              until_true(lambda: says("You are back. Your other devices are still yours too, and each goes on receiving "
                                      "everything"), 30))
        old = next(d["name"] for d in cy.ask({"cmd": "status"})["devices"] if d.get("this"))
        check("the lost one among them, by its name, with Remove there",
              until_true(lambda: seek(old, 5) and seek("Remove…", 5), 60)
              or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        shot("words-3-other-devices")
        adb("shell", "settings", "put", "system", "font_scale", "2.0")
        try:
            time.sleep(3)
            check("at the largest text too, each way is there",
                  bool(seek("I still have it", 10) and seek("Remove…", 10) and seek("Later", 10)))
            shot("words-3-other-devices-large-text")
        finally:
            adb("shell", "settings", "put", "system", "font_scale", "1.0")
            time.sleep(3)
        seek_tap("Later", exact=True)
        check("Later goes to Chats, which asks on", until_true(lambda: says("New chat")
              and says("Is one of your other devices lost?"), 30))
        shot("words-3-chats-ask-on")
        check("her people are there", until_true(lambda: any(c["name"] == "Ben" for c in
              phone_ask({"cmd": "contacts"}).get("contacts", [])), 40))
        called = lambda ask: sorted(d["name"] for d in ask({"cmd": "devices"}).get("devices", []))
        check("and the phone goes by its own name among her devices",
              until_true(lambda: ctx["phone_name"] in called(phone_ask), 70) or print("  devices:", called(phone_ask)))
        tap("Is one of your other devices lost?")
        seek_tap("Remove…", exact=True)
        until(lambda: says(f"Remove {old}?"), "asked first", 15)
        shot("words-3-remove")
        seek_tap("It was lost or stolen", exact=True)
        check("it asks whether somebody else could have used it, and says what is set aside then, and that nothing is lost",
              until_true(lambda: says("Could somebody else have used it?") and says("The last things it wrote")
                         and says("Nothing is lost."), 10))
        shot("words-3-could-somebody")
        seek_tap("Yes, or I'm not sure", exact=True)
        if until_true(lambda: says("Your recovery words"), 8):
            type_in(YOUR_WORDS, phrase(cy_words))
            tap_exact("Remove")
        check("the lost one is removed right there",
              until_true(lambda: says(f"Removed {old}."), 40)
              and until_true(lambda: called(phone_ask) == [ctx["phone_name"]], 30)
              or print("  devices:", called(phone_ask), [n["text"] for n in screen() if n["text"]]))
        shot("words-3-removed")
        tap_exact("OK")
        check("the page says this is her only device now", until_true(lambda: says("this is your only device now"), 15))
        seek_tap("Done", exact=True)
        check("then Chats asks no more", until_true(lambda: says("New chat"), 20)
              and until_true(lambda: not says("Is one of your other devices lost?"), 20))
        kept = words_kept(phrase(cy_words))
        check("her words are in no file and no log on the phone", not kept or print("  found in", kept))

        # Ana, and Ben is not on.
        phone_put_on_afresh()
        code = helping("Ana")
        os.kill(ben.proc.pid, signal.SIGSTOP)
        try:
            words_page(phrase(ana_words), code)
            seek_tap("Come back", exact=True)
            said = until_true(lambda: seek(NOT_REACHED, 15), 90)
            shot_hiding("words-4-not-reached")
            shown = [n["text"] for n in screen() if n["text"]]
            check("with Ben's device not answering, it says what to do, and nothing technical",
                  said and not any(w in l for l in shown for w in ("os error", "127.0.0.1", "10.0.2.2", "timed out", "reach it"))
                  or print("  on screen:", shown))
            check("with the words and the code still there, and nothing changed",
                  seek("24 words of 24", 15) and seek(code[:30], 15) and not phone_id())
        finally:
            os.kill(ben.proc.pid, signal.SIGCONT)
        time.sleep(3)
        seek_tap("Come back", exact=True)
        check("once he answers, Come back goes on: her files and people were not found",
              until_true(lambda: seek("Your files and people were not found", 15), 90)
              or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        check("nothing was changed", not phone_id())
        check("it says what Ben's device can bring back, and asks after her other device",
              seek("what you and Ben share", 10) and seek("You had 1 other device. Does it still work?", 10))
        shot_hiding("words-5-not-found")
        seek_tap("It still works", exact=True)
        check("if it still works, this one is added from it",
              seek("Add this device from that one, and everything comes with it.", 15)
              and seek("Add this device", 10))
        shot_hiding("words-6-add-from-it")
        tap_exact("Back")
        seek_tap("It is gone", exact=True)
        check("if it is gone, it asks once more, with her name",
              until_true(lambda: says("Start again without it?"), 10) and says("What should people call you?"))
        shot_hiding("words-7-start-again")
        tap_exact("Cancel")
        check("Cancel changes nothing", not phone_id() and seek("It is gone", 15))
        seek_tap("Try again later", exact=True)
        until(lambda: says("Welcome to Cardinal Contact"), "the welcome page", 10)
        seek_tap(LOST_DEVICES)
        seek_tap(HAVE_WORDS, exact=True)
        until(lambda: says(YOUR_WORDS), "the words page", 10)
        check("Try again later leaves no words behind", not says(ana_words[1] + " " + ana_words[2]) and not says("words of 24"))
        tap_exact("Back")
        tap_exact("Back")
        words_page(phrase(ana_words), code)
        seek_tap("Come back", exact=True)
        until(lambda: seek("It is gone", 15), "the question again", 60)
        seek_tap("It is gone", exact=True)
        type_in("What should people call you?", "Ana")
        keyboard_away()
        seek_tap("Start again", exact=True)
        seen = until_true(lambda: says("You are back, and in touch with Ben."), 60)
        shot("words-8-back")
        check("on her word she is back, in touch with Ben", seen
              or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        check("and the phone is Ana's", until_true(lambda: phone_id() == ana_id, 30))
        check("the phone goes by its own name", until_true(lambda: called(phone_ask) == [ctx["phone_name"]], 70)
              or print("  devices:", called(phone_ask)))
        person_row("Ben")
        check("what she and Ben said is back", until_true(lambda: says("I wrote the recipe down"), 60))
        type_in("Message Ben", "I am back")
        keyboard_away()
        tap("Send")
        check("and they go on in it", until_true(lambda: any(m["text"] == "I am back" for m in
              ben.ask({"cmd": "messages", "who": "Ana"})["messages"]), 60))
        shot("words-9-ben")
        kept = words_kept(phrase(ana_words))
        check("her words are in no file and no log on the phone", not kept or print("  found in", kept))

        # Nobody had her list of people: those in the groups that come back stand in for it.
        to_people()
        check("Chats says there are people to reach again", until_true(lambda: seek("Getting back: Reach your people", 15), 30))
        if until_true(lambda: phone_ask({"cmd": "groups"}).get("offers"), 90) and seek("Stay in it", 10):
            tap_exact("Stay in it")
        elif seek("Join", 10):
            tap_exact("Join")
        until(lambda: group_of(phone_ask, "Choir"), "Choir is back", 60)
        to_people()
        check("and then how many", until_true(lambda: seek("Getting back: Reach your people (1 person left).", 15), 60)
              or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        tap("Getting back: Reach your people")
        check("Reach your people lists Sam, from Choir, and nobody she has reached",
              until_true(lambda: seek("In Choir", 15), 20) and bool(says("Sam")) and not [n for n in screen() if n["text"] == "Ben"])
        check("with an invitation, a way to ask, and room for anyone else",
              says("Invite…") and says("Ask to meet") and seek("Invite someone else", 10))
        shot("words-10-reach-your-people")
        seek_tap("Ask to meet", exact=True)
        check("Ask to meet asks Ben", until_true(lambda: ben.ask({"cmd": "introductions"}).get("requests"), 60)
              or print("  ben:", ben.ask({"cmd": "introductions"})))
        seek_tap("Done", exact=True)
        check("Done puts it away", until_true(lambda: says("New chat") and not says("Getting back:"), 15))
    finally:
        for p in people + [sam]:
            adb("reverse", "--remove", f"tcp:{p.port}")
        for p in people:
            p.stop()


def phone_lost_groups(ctx):
    """What a lost device did to groups (D334, D338). The phone's person has a
    laptop, which takes Lea out of Garden club, starts Allotment and adds Lea
    to it and to Sam's Chess, hands Book club on to Sam, and, with the phone
    off, takes Lea out of Walks. The phone asks of the hand-on; No leads to
    Your devices, where the laptop is removed as lost, and what stands, what
    waits and what fell is said before and after. Then Undo brings Lea back to
    Garden club, she is taken out of Allotment, Walks is answered in the
    review, and Yes hands Book club on after all."""
    sam, them, root = ctx["sam"], ctx["them"], ctx["root"]
    lea = with_lea(ctx)
    called = sam_called()
    laptop = Person(root, "Laptop")
    meet(sam, lea)

    def looks(p, *others):
        """`p` finds each of these people, whose addresses here only this computer reaches."""
        for o in others:
            subprocess.run([p.bin, "contacts", o.name, "--look", "--at", f"127.0.0.1:{o.port}"], env=p.env,
                           capture_output=True, timeout=30)

    def joins(p, name, owner):
        def offered():
            looks(owner, p)
            return next((o["group"] for o in p.ask({"cmd": "groups"}).get("offers", []) if o["name"] == name), None)
        join_group(p.ask, until(offered, f"{p.name} is offered {name}", 90))

    members = lambda ask, name: [m["name"] for m in ask({"cmd": "group-members", "group": group_of(ask, name)["group"]})
                                 .get("members", []) if not m.get("taken_out")]
    stands = lambda ask, name: bool(group_of(ask, name)) and not group_of(ask, name).get("ended")

    def does(req, what):
        """The laptop asks until it is taken: a group moves on once its people are not in the middle of something."""
        def asked():
            looks(laptop, sam, lea)
            said = laptop.ask(req)
            if said.get("ok") is False:
                print(f"  the laptop, {what}:", said.get("error"), flush=True)
                return None
            return said
        return until(asked, what, 90)

    def below(find, what):
        """Taps the button that belongs to a line: where that is under the edge of the page, a little further down."""
        for _ in range(8):
            n = find()
            if n:
                adb("shell", "input", "tap", *n["at"])
                time.sleep(1)
                return
            adb("shell", "input", "swipe", "540", "1500", "540", "1200", "300")
            time.sleep(0.6)
        raise TimeoutError(what)

    try:
        # The laptop is the phone's person's, and knows Sam and Lea.
        adb("reverse", f"tcp:{laptop.port}", f"tcp:{laptop.port}")
        shown = laptop.ask({"cmd": "pair-show", "device": "laptop"})
        showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
        phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)
        phone_id = phone_ask({"cmd": "status"}).get("identity")
        until(lambda: laptop.ask({"cmd": "status"}).get("identity") == phone_id, "the laptop is paired", 60)
        until(lambda: {c["name"] for c in laptop.ask({"cmd": "contacts"}).get("contacts", [])} >= {called, "Lea"},
              "the laptop knows Sam and Lea", 180)

        for name, people in (("Garden club", [sam, lea]), ("Walks", [sam, lea]), ("Book club", [sam])):
            phone_ask({"cmd": "group-create", "name": name, "people": [called if p is sam else "Lea" for p in people]})
            for p in people:
                g = until(lambda: next((o["group"] for o in p.ask({"cmd": "groups"}).get("offers", [])
                                        if o["name"] == name), None), f"{p.name} is offered {name}", 60)
                join_group(p.ask, g)
        chess = sam.ask({"cmd": "group-create", "name": "Chess", "people": [them]})["group"]
        join_group(phone_ask, until(lambda: next((o["group"] for o in phone_ask({"cmd": "groups"}).get("offers", [])
                                                  if o["name"] == "Chess"), None), "the phone is offered Chess", 60))
        until(lambda: them in members(sam.ask, "Chess"), "the phone is in Chess", 40)
        sam.ask({"cmd": "group-role", "group": chess, "who": them, "role": "admin"})
        for name in ("Garden club", "Walks", "Book club", "Chess"):
            until(lambda: stands(laptop.ask, name), f"the laptop has {name}", 90)
        until(lambda: role_in(laptop.ask, group_of(laptop.ask, "Chess")["group"], "You") == "admin", "an admin of Chess", 60)
        for name in ("Garden club", "Walks"):
            until(lambda: len(members(laptop.ask, name)) == 3, f"everyone is in {name} on the laptop", 60)

        # What the laptop does while the phone sees it.
        out = does({"cmd": "group-remove", "group": group_of(laptop.ask, "Garden club")["group"], "who": "Lea"},
                   "to take Lea out of Garden club")
        until(lambda: group_of(phone_ask, "Garden club").get("group") == out["group"], "the phone follows", 90)
        does({"cmd": "group-create", "name": "Allotment", "people": [called]}, "to start Allotment")
        joins(sam, "Allotment", laptop)
        does({"cmd": "group-add", "group": group_of(laptop.ask, "Allotment")["group"], "people": ["Lea"]}, "to add Lea")
        joins(lea, "Allotment", laptop)
        does({"cmd": "group-add", "group": group_of(laptop.ask, "Chess")["group"], "people": ["Lea"]}, "to add Lea to Chess")
        joins(lea, "Chess", laptop)
        until(lambda: "Lea" in members(phone_ask, "Allotment") and "Lea" in members(phone_ask, "Chess"),
              "the phone sees Lea in both", 90)
        book = group_of(laptop.ask, "Book club")["group"]
        does({"cmd": "group-hand-on", "group": book, "who": called}, "to hand Book club on")
        until(lambda: (looks(laptop, sam), group_of(sam.ask, "Book club").get("take_on"))[1], "Sam is asked to take it on", 60)
        sam.ask({"cmd": "group-take-on", "group": book, "yes": True})
        until(lambda: any(o["name"] == "Book club" for o in laptop.ask({"cmd": "groups"}).get("offers", [])),
              "the laptop is offered Sam's", 90)
        theirs = next(o["group"] for o in laptop.ask({"cmd": "groups"})["offers"] if o["name"] == "Book club")
        join_group(laptop.ask, theirs)
        until(lambda: group_of(phone_ask, "Book club").get("to_confirm"), "the phone is to ask", 90)

        # And what it does while the phone is off.
        adb("shell", "am", "force-stop", PACKAGE)
        time.sleep(2)
        out = does({"cmd": "group-remove", "group": group_of(laptop.ask, "Walks")["group"], "who": "Lea"},
                   "to take Lea out of Walks")
        walks = out["group"]
        until(lambda: (looks(laptop, sam), group_of(sam.ask, "Walks").get("group") == walks)[1], "Sam follows", 90)
        laptop.stop()
        sam.stop()
        lea.stop()

        adb("shell", "am", "start", "-n", f"{PACKAGE}/{CLASSES}.MainActivity")
        until(lambda: phone_ask({"cmd": "status"}).get("identity") == phone_id, "the phone is back", 40)
        to_people()
        tap_exact("Book club")
        asks = f"Your laptop handed Book club to {called}. Was this you?"
        check("a hand-on by another device of theirs is asked of them, with Yes and No",
              until_true(lambda: says(asks), 20) and seek("Yes", 5) and seek("No", 5))
        shot("lost-1-was-this-you")
        tap_exact("No")
        check("No says what to do about it", until_true(lambda: says("Then someone else may have your laptop"), 10))
        shot("lost-2-not-me")
        tap_exact("Your devices")
        until(lambda: says("Remove…"), "Your devices", 15)
        seek_tap("Remove…", exact=True)
        until(lambda: says("Remove laptop?"), "asked first", 20)
        time.sleep(1)
        lines = {
            "Garden club": "Your lost laptop removed Lea from Garden club. That stands. Undo it, if it wasn't you.",
            "Allotment": "Your lost laptop added Lea to Allotment. Take them out, if this wasn't you.",
            "Chess": f"Your lost laptop added Lea to Chess. If this wasn't you, ask {called} to take them out.",
            "Book club": f"Your lost laptop handed Book club to {called}. That is undone, unless you say in Book club that it was you.",
        }
        shot("lost-3-before-removal")
        # Allotment is hers, begun on the laptop; Chess is Sam's.
        ahead = {"Allotment": "laptop added Lea to Allotment; you can take them out afterwards.",
                 "Chess": "laptop added Lea to Chess; they stay until its owner takes them out."}
        for name, line in ahead.items():
            check(f"before the removal it says what becomes of {name}", seek(line, 25)
                  or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        seek_tap("It was lost or stolen", exact=True)
        for name in ("Garden club", "Book club"):
            check(f"and, with whether somebody else could have used it, of {name}", seek(lines[name], 25)
                  or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        shot("lost-3b-before-removal-end")
        seek_tap("Yes, or I'm not sure", exact=True)
        if until_true(lambda: says("Your recovery words"), 8):
            type_in(YOUR_WORDS, phrase(ctx["words"]))
            keyboard_away()
            seek_tap("Remove", exact=True)
        until(lambda: seek("Removed laptop.", 15), "the removal said", 40)
        shot("lost-4-removed")
        for name, line in lines.items():
            check(f"and after it, of {name}", seek(line, 25)
                  or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        check("with where to answer", seek("You can answer this at the top of Chats.", 20))
        seek_tap("OK", exact=True)

        # At the top of Chats: what stands, and whom it added.
        to_people()
        heading = "What a device you lost changed in your groups. Undo any of it that wasn't you."
        check("above the chats, what stands, to undo", until_true(lambda: seek(heading, 15), 30)
              and seek("Your lost laptop removed Lea from Garden club.", 15))
        shot("lost-5-top-of-chats")
        before = group_of(phone_ask, "Garden club")["group"]
        sam.again(BIN)
        lea.again(BIN)
        seek_tap("Undo", exact=True)
        check("Undo moves Garden club on again, and Lea is offered it",
              until_true(lambda: group_of(phone_ask, "Garden club")["group"] != before, 40)
              and until_true(lambda: any(o["name"] == "Garden club" for o in lea.ask({"cmd": "groups"}).get("offers", [])), 90))
        check("whom it added is listed too, to take out or to ask Sam", seek(lines["Allotment"], 25) and seek(lines["Chess"], 25))
        shot("lost-6-members")
        seek(lines["Allotment"], 25)
        # Sam and Lea were both added to Allotment by it: hers is the button after her line.
        def hers():
            nodes = screen()
            at = next((n["box"][1] for n in nodes if n["text"] == lines["Allotment"]), None)
            below = [n for n in nodes if n["text"] == "Take them out" and at is not None and n["box"][1] > at]
            return min(below, key=lambda n: n["box"][1]) if below else None
        below(hers, "Take them out, under Lea")
        check("Take them out asks first", until_true(lambda: says("Take Lea out of Allotment?"), 10))
        shot("lost-7-take-out")
        tap_exact("Take out")
        check("and takes her out", until_true(lambda: "Lea" not in members(phone_ask, "Allotment"), 60)
              or print("  members:", members(phone_ask, "Allotment")))
        to_people()
        listed = lambda: (phone_ask({"cmd": "recover"}).get("kept_members") or []) + (phone_ask({"cmd": "recover"}).get("kept_changes") or [])
        for _ in range(3):
            if listed() and seek("OK", 10):
                tap_exact("OK")
                time.sleep(1)
        check("OK clears both from the list", until_true(lambda: not listed(), 20) and not says(heading)
              or print("  left:", listed()))

        # Walks: nothing vouched for that change, so it waits for the review.
        until(lambda: any(c.get("waits") for c in group_of(phone_ask, "Walks").get("did_not_stand_changes") or []),
              "the phone hears of what waits", 90)
        to_people()
        seek_tap("Walks", exact=True)
        waits = "Your lost laptop removed Lea from Walks, and the group waits for you to say so."
        check("Walks says what waits for them, with Review", until_true(lambda: says(waits), 20) and says("Review"))
        shot("lost-8-waits")
        tap_exact("Review")
        until(lambda: says("Review your spaces"), "the review", 15)
        check("the review asks: Keep or Not me", seek(waits, 20) and seek("Not me", 10) and says("Keep"))
        check("and says it once", not says("Moved it"))
        shot("lost-9-review")
        # Its own card's button, below its line.
        def keep():
            nodes = screen()
            at = next((n["box"][1] for n in nodes if n["text"] == waits), None)
            below = [n for n in nodes if n["text"] == "Keep all" and at is not None and n["box"][1] > at]
            return min(below, key=lambda n: n["box"][1]) if below else None
        seek(waits, 20)
        below(keep, "Keep all, for Walks")
        check("kept, the change stands: Lea is out of Walks, for Sam too",
              until_true(lambda: group_of(phone_ask, "Walks").get("group") == walks
                         and group_of(sam.ask, "Walks").get("group") == walks, 90)
              or print("  phone:", group_of(phone_ask, "Walks"), "sam:", group_of(sam.ask, "Walks")))

        # Book club: the hand-on fell with the laptop, and is theirs to say again.
        to_people()
        seek_tap("Book club", exact=True)
        fell = f"Your lost laptop handed Book club to {called}. That was undone. Was it you?"
        check("Book club says that the hand-on was undone, and asks", until_true(lambda: says(fell), 30) and says("Yes")
              or print("  phone:", group_of(phone_ask, "Book club")))
        shot("lost-10-hand-on-undone")
        tap_exact("Yes")
        # The laptop had joined Sam's group for them: where the phone had not vouched for that before the loss, it asks again.
        offered = lambda: any(o["name"] == "Book club" for o in phone_ask({"cmd": "groups"}).get("offers", []))
        within = lambda: group_of(phone_ask, "Book club").get("group") == theirs
        check("Yes, and it is Sam's again, with the phone in it or asked to stay", until_true(lambda: within() or offered(), 90)
              or print("  phone:", phone_ask({"cmd": "groups"})))
        if not within():
            print("the phone is asked to stay in it", flush=True)
            check("and it asks on Chats, not on an empty page", until_true(lambda: says("New chat"), 15) and seek("Stay in it", 15)
                  or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
            shot("lost-11-stay-in-it")
            tap_exact("Stay in it")
        check("and it is in Sam's Book club, as an admin",
              until_true(lambda: within() and role_in(phone_ask, theirs, "You") == "admin", 60)
              or print("  phone:", group_of(phone_ask, "Book club")))
        check("where the line is gone", until_true(lambda: not says(fell), 20))
        shot("lost-12-sams-again")
    finally:
        adb("reverse", "--remove", f"tcp:{laptop.port}")
        laptop.stop()


def phone_writes(name, size):
    """Puts a file of random bytes into the phone's own files. Of 30 kB or
    more: the copies of a very small one are not counted."""
    there = Path(TMP) / name
    there.write_bytes(os.urandom(size))
    adb("push", str(there), f"/data/local/tmp/{name}")
    there.unlink()
    adb("exec-out", f"cat /data/local/tmp/{name} | run-as {PACKAGE} sh -c 'cat > files/{name}'")
    adb("shell", "rm", f"/data/local/tmp/{name}")
    said = phone_ask({"cmd": "put", "from": f"/data/user/0/{PACKAGE}/files/{name}", "to": ""}, wait=10)
    adb("exec-out", "run-as", PACKAGE, "rm", f"files/{name}")
    return said


def storing_of(ask, mine):
    """The last agreement to keep a copy one way, ended or not."""
    return next((s for s in reversed(ask({"cmd": "storing"}).get("storing") or []) if bool(s.get("mine")) == mine), {})


def held_by(s):
    return max([d.get("held") or 0 for d in s.get("devices") or []] or [0])


def to_top():
    for _ in range(3):
        adb("shell", "input", "swipe", "540", "700", "540", "1900", "150")
    time.sleep(0.5)


def phone_copies(ctx):
    """Keeping a copy of each other's things (D331 to D333), and how many
    copies there are (D329, D330). With no file yet, Settings ›
    Storage says that her things are on this device only. Then the phone has
    three files: Storage says they have one copy, on this device, with two ways
    to more: Your devices, and a message to Sam that is only written for her.
    She asks for three copies, then lets Cardinal choose. Sam offers to keep a copy: a
    notification, and a card with what his devices see; she says yes, and
    Storage says everything has two copies and who keeps them; Stop says what
    it would leave. Sam stops, and offers again: No thanks. Then the phone
    offers to keep a copy of Sam's things, with what each is told; it is given
    more room with no new yes, stops, and deletes what it kept."""
    sam, them = ctx["sam"], ctx["them"]
    called = sam_called()
    ask_words = "Could your always-on device keep a copy of my things?"
    phone_conditions(True)
    sam.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
    to_settings("Storage")
    check("with no file yet, Storage says that her things are on this device only",
          until_true(lambda: seek("Your things are on this device only.", 8), 60)
          or print("  copies:", phone_ask({"cmd": "status"}).get("copies")))
    check("which the words would not bring back, with the two ways to more",
          seek("If you lost this device, your 24 words would not bring them back by themselves.", 10)
          and seek("Add a device", 10) and seek("Ask someone to keep a copy…", 10))
    shot("storage-0-no-files")
    to_people()
    for i, n in enumerate(("Boat.jpg", "Garden.jpg", "Letter.odt")):
        phone_writes(n, 400_000 + i)
    tally = lambda: (phone_ask({"cmd": "status"}).get("copies") or {}).get("tally") or {}
    check("the phone's service counts her files", until_true(lambda: tally().get("files") == 3, 40)
          or print("  copies:", phone_ask({"cmd": "status"}).get("copies")))
    want = lambda: phone_ask({"cmd": "copies"})

    # Whether there are enough.
    to_settings("Storage")
    check("Storage says in one sentence that her files have one copy",
          seek("3 files have only one copy, on this device.", 30))
    check("and that the words would not bring them back",
          seek("your 24 words would not bring them back by themselves", 10))
    check("with the two ways to more", seek("Add a device", 10) and seek("Ask someone to keep a copy…", 10))
    shot("storage-1-one-copy")
    check("Cardinal chose how many", seek("On all your devices together. Cardinal chose this"))
    seek("Copies of what you write: one more")
    check("so nothing offers to let it choose", not says("Let Cardinal choose"))
    tap("Copies of what you write: one more")
    check("she asks for three", until_true(lambda: want()["copies"] == 3 and not want()["copies_chosen"], 15))
    check("and the number is no longer Cardinal's, but the other is",
          until_true(lambda: seek("On all your devices together", 8, exact=True), 10)
          and not says("On all your devices together. Cardinal chose this") and seek("Cardinal chose this", 10, exact=True))
    seek("Let Cardinal choose")
    shot("storage-2-three")
    tap("Let Cardinal choose")
    check("Let Cardinal choose: Cardinal's again",
          until_true(lambda: want()["copies_chosen"] and says("On all your devices together. Cardinal chose this"), 15))
    check("nobody keeps a copy for anybody yet", seek("You keep a copy for nobody, and nobody keeps one for you."))

    # The ways to more.
    to_top()
    seek_tap("Add a device")
    check("Add a device opens Your devices", until_true(lambda: says("Your devices"), 10))
    adb("shell", "input", "keyevent", "4")
    check("and Back comes back to Storage", until_true(lambda: says("Storage") and not says("Devices"), 10) and seek("Copies of what you write", 20))
    seek_tap("Ask someone to keep a copy…")
    until(lambda: says(called), "whom to ask", 10)
    tap_exact(called)
    keyboard_away()
    shot("storage-3-whom-to-ask")
    tap("Write to them")
    check("the conversation opens with the words in its field", until_true(lambda: says(ask_words), 15))
    keyboard_away()
    shot("storage-4-the-words")
    texts = lambda: [m["text"] for m in sam.ask({"cmd": "messages", "who": them})["messages"]]
    check("nothing is sent by itself", not any(t.startswith(ask_words) for t in texts()))
    tap("Send")
    check("she sends it, and Sam has it", until_true(lambda: any(t.startswith(ask_words) for t in texts()), 20))

    # Sam offers.
    to_people()
    sam.ask({"cmd": "store-offer", "who": them, "bytes": 50_000_000})
    check("the phone tells of the offer in a notification",
          until_true(lambda: any("offers to keep a copy of your things" in n["body"] for n in notices()), 40))
    to_sam()
    card = f"{called} offers to keep a copy of your things on one of their devices, up to 50.0 MB."
    check("her conversation shows the offer as a card", seek(card, 20)
          or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    shot("storage-5-the-card")
    check("with what his devices see", seek(storing_of(phone_ask, False)["sees"], 15))
    check("and its two answers", seek("Yes, thank you", 15) and seek("No thanks", 10))
    seek_tap("Yes, thank you", exact=True)
    check("she says yes", until_true(lambda: storing_of(sam.ask, True).get("accepted"), 20))
    check("the card becomes a line", until_true(lambda: not says("No thanks"), 15))
    check("Sam's device comes to hold her things", until_true(lambda: held_by(storing_of(sam.ask, True)) > 1_200_000, 90))
    shot("storage-6-accepted")
    to_settings("Storage")
    check("Storage says everything has two copies",
          until_true(lambda: seek("Everything you wrote has 2 copies or more.", 8), 90)
          or print("  copies:", phone_ask({"cmd": "status"}).get("copies")))
    check("with nothing more to do", not says("Add a device"))
    check("and that Sam's device keeps them", seek(f"{called}'s device", 15))
    shot("storage-7-two-copies")
    to_top()
    phone_writes("Recipe.odt", 200_000)
    check("a new file is said to be new, not to have all its copies",
          until_true(lambda: says("1 file is new, and still being copied.")
                     and says("Everything else you wrote has 2 copies or more."), 20))
    shot("storage-8-a-new-file")
    check("and once it is there, everything has two again",
          until_true(lambda: says("Everything you wrote has 2 copies or more."), 90))
    line = f"{called} keeps a copy of your things, 1."
    check("and it says how much he keeps", seek(line))
    shot("storage-9-who-keeps")
    tap(line)
    until(lambda: says("Keeping copies"), "the page of what stands", 10)
    check("where it is said again what his devices see", seek(storing_of(phone_ask, False)["sees"], 15))
    seek_tap("Stop…")
    left = f"{called} will stop keeping a copy of your things. 4 files would then have only one copy."
    check("Stop says what it leaves with one copy", until_true(lambda: says(left), 10)
          or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    shot("storage-10-stop")
    tap("Cancel")
    check("Cancel stops nothing", not storing_of(phone_ask, False)["ended"])
    adb("shell", "input", "keyevent", "4")
    check("Back is Storage again", until_true(lambda: says("Storage") and not says("Stop…"), 10) and seek("Copies of what you write", 20))
    sam.ask({"cmd": "store-end", "who": them, "mine": True, "delete": True})
    to_top()
    check("Sam stops: her files have one copy again", until_true(lambda: says("4 files have only one copy"), 60))
    to_sam()
    check("and her conversation says he no longer keeps one",
          until_true(lambda: says(f"{called} no longer keeps a copy of your things"), 20))
    time.sleep(2)
    sam.ask({"cmd": "store-offer", "who": them, "bytes": 20_000_000})
    until(lambda: seek("No thanks", 15), "a card of its own for the new offer", 30)
    seek_tap("No thanks", exact=True)
    check("No thanks ends it", until_true(lambda: storing_of(sam.ask, True)["declined"], 20))
    check("and the card reads that she declined", until_true(lambda: says(f"You declined {called}'s offer"), 15))
    shot("storage-11-declined")

    # The phone offers.
    for i, n in enumerate(("Barn.jpg", "Field.jpg")):
        (sam.home / "files" / n).write_bytes(os.urandom(300_000 + i))
    sam.cli("flush")
    offer = f"Keep a copy of {called}'s things…"
    details(called)
    seek(offer)
    shot("storage-12-details")
    seek_tap(offer, exact=True)
    says_now = phone_ask({"cmd": "storing"})
    check("the offer says what the phone keeps, in the service's words", seek(says_now["keeps"], 15))
    to_top()
    check("and no more at first than the phone has room for",
          any(n["text"].replace(".", "").isdigit() and float(n["text"]) < 100 for n in screen()))
    check("and what Sam is told", seek(f"{called} is told: {says_now['sees']}", 10))
    shot("storage-13-the-offer")
    to_top()
    clear_field("Keep up to")
    keyboard_away()
    check("no size: the form says what to give", seek("Give a size, such as 100.", 10))
    type_in("Keep up to", "0.05")
    keyboard_away()
    seek_tap("Offer", exact=True)
    check("she offers 50 MB", until_true(lambda: storing_of(sam.ask, False).get("bytes") == 50_000_000, 30))
    waits = f"You offered to keep a copy of {called}'s things on "
    check("Details says it waits", until_true(lambda: seek(waits, 15), 20))
    sam.ask({"cmd": "store-accept", "who": them})
    keeps = f"You keep a copy of {called}'s things"
    check("Sam says yes, and the phone comes to hold his things",
          until_true(lambda: held_by(storing_of(phone_ask, True)) > 600_000, 90))
    check("Details says how much, of the room given", until_true(lambda: seek(keeps + ", 6", 15) and says(" kB of 50.0 MB."), 30))
    shot("storage-14-keeping")
    seek_tap(keeps)
    until(lambda: seek("Change…", 15), "what can be done", 20)
    shot("storage-15-what-stands")
    tap("Change…")
    clear_field("Keep up to")
    keyboard_away()
    type_in("Keep up to", "0.06")
    keyboard_away()
    shot("storage-16-change")
    seek_tap("Save", exact=True)
    check("60 MB, with no new yes", until_true(lambda: storing_of(sam.ask, False).get("bytes") == 60_000_000
                                               and storing_of(sam.ask, False)["accepted"], 20))
    check("and Help Sam come back… is there", seek(f"Help {called} come back…", 10))
    seek_tap("Stop…")
    check("Stop says that he is told, and when it goes",
          until_true(lambda: says(f"You will stop keeping a copy of {called}'s things. {called} is told, and what is here goes after"), 10))
    shot("storage-18-stop-keeping")
    seek_tap("Stop", exact=True)
    check("it ends, for both", until_true(lambda: storing_of(sam.ask, False)["ended"], 30))
    check("what the phone kept is still there, and said to be",
          until_true(lambda: says(f"What you kept of {called}'s things is still here, "), 20))
    shot("storage-19-still-here")
    seek_tap("Delete it now", exact=True)
    check("Delete it now deletes it", until_true(lambda: held_by(storing_of(phone_ask, True)) == 0, 20))
    check("and the line goes, with a new offer only for the asking",
          until_true(lambda: not says("is still here"), 20) and seek(offer, 10) and not says("Keep up to"))
    to_people()


def phone_kept_back(ctx):
    """Everything back from someone who stores (D341). The phone keeps a copy
    for Dee, whose device is lost: its page for that leads to the code, and
    says that everything it keeps comes with it; her new device takes a code
    of the phone's, and her file is there. Then the phone, new again, comes back as Ana
    with the code of Ben, who kept a copy for her: her lost device is
    shown, and her file is there."""
    root = ctx["root"]
    people, near = [], free_port()
    photo = os.urandom(300_000)
    phone_id = lambda: phone_ask({"cmd": "status"}).get("identity")

    def keeps(by, whose, owner, named):
        """`by` keeps a copy for `whose`, whose device `owner` is, and has their file."""
        (owner.home / "files" / "Boat.jpg").write_bytes(photo)
        owner.cli("flush")
        by({"cmd": "store-offer", "who": whose, "bytes": 1_000_000_000})
        until(lambda: storing_of(owner.ask, False), "the offer is heard of", 40)
        owner.ask({"cmd": "store-accept", "who": named})
        until(lambda: held_by(storing_of(by, True)) > 300_000, f"{whose}'s things are kept", 90)
        time.sleep(3)

    try:
        phone_conditions(True)
        dee, dee_words = fresh(root, "Dee")
        people.append(dee)
        dees, phones = meet_phone(dee)
        until(lambda: phone_ask({"cmd": "storing"}).get("can"), "the phone can keep copies", 40)
        keeps(phone_ask, dees, dee, phones)
        dee_id = dee.ask({"cmd": "status"})["identity"]
        dee.stop()
        person_row(dees)
        details(dees)
        seek_tap(f"You keep a copy of {dees}'s things")
        until(lambda: says("Keeping copies"), "the page of what stands", 15)
        seek_tap(f"Help {dees} come back…", exact=True)
        check("Help Dee come back… is on the page of what the phone keeps, and warns first",
              until_true(lambda: seek("Do this only if you are sure it is", 15), 15))
        comes = f"Everything you keep for {dees} comes back with it."
        check("and says that everything kept comes back with it", seek(comes, 10))
        shot("kept-back-1-warning")
        seek_tap("Show the code", exact=True)
        until(lambda: seek("On their new device they choose", 15), "the code", 20)
        check("as it does beside the code", seek(comes, 10))
        shot("kept-back-2-code")
        check("and the code is there", seek("cardinal:", 15))
        adb("shell", "input", "keyevent", "4")
        check("Back is the page it was opened from", until_true(lambda: says("Keeping copies"), 10))
        # The same code, but that it names where the phone is reached from this
        # computer: its own address is one inside the emulator.
        adb("forward", f"tcp:{near}", f"tcp:{PHONE_PORT}")
        code = phone_ask({"cmd": "help-back", "who": dees, "at": f"127.0.0.1:{near}"})["code"]
        new = Person(root, "Dee2")
        people.append(new)
        ok, said = restores(new, phrase(dee_words), code)
        check("Dee's new device comes back with it, with everything",
              ok and "files are coming back" in said and new.ask({"cmd": "status"})["identity"] == dee_id
              or print("  said:", said))

        def back():
            try:
                return (new.home / "files" / "Boat.jpg").read_bytes() == photo
            except OSError:  # not listed yet, or listed before any of it has come
                return False
        check("and her file is there", until_true(back, 60))

        ben, _ = fresh(root, "Ben")
        ana, ana_words = fresh(root, "Ana")
        people += [ben, ana]
        ben.ask({"cmd": "conditions", "plugged_in": True, "metered": False})
        meet(ben, ana)
        until(lambda: ben.ask({"cmd": "storing"}).get("can"), "Ben's device can keep copies", 40)
        keeps(ben.ask, name_for(ben, "Ana"), ana, "Ben")
        ana_id = ana.ask({"cmd": "status"})["identity"]
        ana.stop()
        phone_put_on_afresh()
        # What Ben's device lists of its own leads nowhere from the phone: where it was just reached does.
        code = ben.ask({"cmd": "help-back", "who": name_for(ben, "Ana"), "at": f"10.0.2.2:{ben.port}"})["code"]
        words_page(phrase(ana_words), code)
        seek_tap("Come back", exact=True)
        check("Ben's code brings Ana back on the phone, and nobody is asked for anything more: her other device is shown",
              until_true(lambda: phone_id() == ana_id, 60) and until_true(lambda: says("You are back. Your other devices"), 30)
              or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
        seek_tap("Later", exact=True)
        until(lambda: says("New chat"), "Chats", 30)
        tap("Files")
        check("Files has her file", until_true(lambda: says("Boat.jpg"), 60))
        check("of its size", any(f["name"] == "Boat.jpg" and f["size"] == len(photo)
                                 for f in phone_ask({"cmd": "files"})["files"]))
        there = f"/data/user/0/{PACKAGE}/files/check.jpg"

        def came():
            phone_ask({"cmd": "save", "path": "Boat.jpg", "to": there}, wait=20)
            return hashlib.sha256(photo).hexdigest() in adb("exec-out", "run-as", PACKAGE, "sha256sum", there)
        check("and it is what she had, to the last byte", until_true(came, 60))
        shot("kept-back-3-files")
    finally:
        adb("forward", "--remove", f"tcp:{near}")
        for p in people:
            p.stop()


def phone_full(ctx):
    """A phone that is full and holds the only copy (D353), with room for next
    to nothing, as a computer of its person's has too. Two films are written
    while the computer is off: Chats says that the phone is full, and that no
    other device could be asked; Storage goes on saying it, and to turn the
    computer on. With it on, itself without room, 2 files are not on her other
    devices, and stay. Given room, the computer takes them up, Look again
    makes room, and nothing says full any more. Nothing offers to remove them
    anyway."""
    root = ctx["root"]
    desk = Person(root, "Desktop")

    def room(n):
        (desk.home / "config.toml").write_text(f'[daemon]\nretention = "on-demand"\non_demand_budget = {n}\n')

    def on():
        if desk.sock.exists():
            desk.sock.unlink()
        desk.start()
        LIVE.append(desk)
        until_true(lambda: desk.ask({"cmd": "conditions", "plugged_in": True, "metered": False}), 20)

    # Its room is read as it starts.
    desk.stop()
    room(1000)
    on()
    adb("reverse", f"tcp:{desk.port}", f"tcp:{desk.port}")
    shown = desk.ask({"cmd": "pair-show", "device": "Desktop"})
    showing = next(a for a in shown["addrs"] if a.startswith("127.0.0.1:")).rsplit(":", 1)[1]
    phone_ask({"cmd": "pair-type", "code": shown["code"], "at": f"10.0.2.2:{showing}"}, wait=120)
    phone_id = phone_ask({"cmd": "status"}).get("identity")
    until(lambda: desk.ask({"cmd": "status"}).get("identity") == phone_id, "the computer is paired", 60)
    phone_conditions(True)
    time.sleep(3)
    desk.stop()
    old = lambda: phone_ask({"cmd": "status"}).get("old") or {}
    only = lambda: (old().get("only_here") or {}).get("files") or 0
    for n in ("Lake.mp4", "Snow.mp4"):
        phone_writes(n, 3_000_000)
    phone_ask({"cmd": "free-space"}, wait=30)
    check("the phone's service could ask nobody", until_true(lambda: old().get("unchecked"), 30)
          or print("  old:", old()))
    device = ctx["phone_name"]
    full = f"This device, {device}, is full. "
    nobody = full + "No other device that keeps your files could be asked just now, so everything here stays until one can."
    to_people()
    check("a card above the chats says it is full, and that everything stays", until_true(lambda: says(nobody), 40)
          or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    shot("storage-20-full-on-chats")
    tap("Open Storage")
    check("Open Storage leads there", until_true(lambda: says("Look again"), 10))
    check("which says to turn on the Desktop", until_true(lambda: says("Turn on Desktop, if it has room for them."), 20))
    check("with the ways to more room, once",
          len([n for n in screen() if n["text"] == "Add a device"]) == 1
          and len([n for n in screen() if n["text"] == "Ask someone to keep a copy…"]) == 1)
    shot("storage-21-nobody-to-ask")

    # On, and without room itself.
    on()

    def looks():
        tap("Look again")
        time.sleep(1.5)
        return only() == 2
    check("Look again: the service asked the computer, which has neither", until_true(looks, 90)
          or print("  old:", old()))
    check("the page says how much stays, and until when",
          until_true(lambda: says("2 files here, 6.0 MB, are not on your other devices yet, so removing them to make room "
                                  "would lose them. They stay here until they are somewhere else too."), 20)
          or print("  on screen:", [n["text"] for n in screen() if n["text"]]))
    check("and that nothing could be removed", until_true(lambda: says("Nothing could be removed yet."), 10))
    check("nothing offers to remove it anyway", not says("anyway"))
    shot("storage-22-only-here")
    to_people()
    check("and it is not said again above the chats", not says(full))

    # Given room, the computer takes them up.
    desk.stop()
    room(1 << 30)
    on()
    blobs = lambda: sum(f.stat().st_size for f in (desk.home / "blobs").rglob("*") if f.is_file())
    check("given room, the computer takes them up", until_true(lambda: blobs() > 6_000_000, 120))
    to_settings("Storage")

    def made():
        if says("Look again"):
            tap("Look again")
        time.sleep(1.5)
        return not only() and not old().get("unchecked")
    check("Look again makes room", until_true(made, 60))
    check("and nothing says full any more", until_true(lambda: not says(full), 20))
    shot("storage-23-room-again")
    to_people()


if __name__ == "__main__":
    sys.exit(main())
